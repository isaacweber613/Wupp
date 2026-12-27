//! Polls in channels. A channel has no key: WhatsApp's server counts the votes and sends the totals
//! with each poll, and a vote names the poll by its number in the channel. So that number is kept
//! here, next to the options, and a vote is one small message. Nobody sees who voted for what.

use std::collections::HashMap;
use std::sync::Arc;

use diesel::prelude::*;
use diesel::sql_types::{BigInt, Text};
use serde_json::{json, Value};
use whatsapp_rust::wacore::poll::compute_option_hash;
use whatsapp_rust::wacore::store::error::StoreError;
use whatsapp_rust::waproto::whatsapp as wa;
use whatsapp_rust::Jid;
use whatsapp_rust_sqlite_storage::SharedSqlite;

use crate::jid_helpers::parse_jid_flexible;
use crate::polls::{self, PollDefinition};
use crate::runtime::{looks_like_rate_limit_error, BridgeRuntime};

#[derive(QueryableByName)]
struct ChannelPollRow {
    #[diesel(sql_type = Text)]
    poll_id: String,
    #[diesel(sql_type = Text)]
    chat_jid: String,
    #[diesel(sql_type = BigInt)]
    server_id: i64,
    #[diesel(sql_type = Text)]
    options_json: String,
}

impl ChannelPollRow {
    fn options(&self) -> Vec<String> {
        serde_json::from_str(&self.options_json).unwrap_or_default()
    }
}

pub fn create_tables(conn: &mut SqliteConnection) -> Result<(), StoreError> {
    diesel::sql_query(
        "CREATE TABLE IF NOT EXISTS wa_channel_poll (
            poll_id TEXT PRIMARY KEY,
            chat_jid TEXT NOT NULL,
            server_id INTEGER NOT NULL,
            options_json TEXT NOT NULL
        )",
    )
    .execute(conn)
    .map_err(|e| StoreError::Database(Box::new(e)))?;
    Ok(())
}

/// Keeps what a vote needs. Nothing is sent.
pub async fn remember(runtime: &BridgeRuntime, poll_id: &str, chat: &Jid, server_id: u64, def: &PollDefinition) {
    let Some(shared) = runtime.shared_db_arc() else { return };
    let (id, chat, options) = (poll_id.to_string(), chat.to_string(), Value::from(def.options.clone()).to_string());
    let _ = shared
        .run(move |conn| {
            diesel::sql_query(
                "INSERT OR REPLACE INTO wa_channel_poll (poll_id, chat_jid, server_id, options_json) VALUES (?1, ?2, ?3, ?4)",
            )
            .bind::<Text, _>(id)
            .bind::<Text, _>(chat)
            .bind::<BigInt, _>(server_id as i64)
            .bind::<Text, _>(options)
            .execute(conn)
            .map_err(|e| StoreError::Database(Box::new(e)))?;
            Ok(())
        })
        .await;
}

async fn load(shared: &SharedSqlite, poll_id: &str) -> Option<ChannelPollRow> {
    let id = poll_id.to_string();
    shared
        .read(move |conn| {
            diesel::sql_query("SELECT poll_id, chat_jid, server_id, options_json FROM wa_channel_poll WHERE poll_id = ?1")
                .bind::<Text, _>(id)
                .get_result::<ChannelPollRow>(conn)
                .optional()
                .map_err(|e| StoreError::Database(Box::new(e)))
        })
        .await
        .ok()
        .flatten()
}

async fn load_channel(shared: &SharedSqlite, chat: &Jid) -> Vec<ChannelPollRow> {
    let chat = chat.to_string();
    shared
        .read(move |conn| {
            diesel::sql_query("SELECT poll_id, chat_jid, server_id, options_json FROM wa_channel_poll WHERE chat_jid = ?1")
                .bind::<Text, _>(chat)
                .get_results::<ChannelPollRow>(conn)
                .map_err(|e| StoreError::Database(Box::new(e)))
        })
        .await
        .unwrap_or_default()
}

/// The server's totals as `{"option": count}`, with a zero for every option nobody picked.
/// Totals for an option the poll doesn't have are left out.
pub fn totals(options: &[String], votes: &[([u8; 32], u64)]) -> Value {
    let counts: HashMap<&[u8], u64> = votes.iter().map(|(hash, n)| (hash.as_slice(), *n)).collect();
    options
        .iter()
        .map(|o| (o.clone(), json!(counts.get(compute_option_hash(o).as_slice()).copied().unwrap_or(0))))
        .collect::<serde_json::Map<_, _>>()
        .into()
}

/// The hashes of the picked options. An option that isn't in the poll is refused.
fn picked_hashes(options: &[String], wanted: &[String]) -> Result<Vec<[u8; 32]>, String> {
    if wanted.iter().any(|w| !options.contains(w)) {
        return Err("vote names an option that isn't in the poll".into());
    }
    Ok(options.iter().filter(|o| wanted.contains(o)).map(|o| compute_option_hash(o)).collect())
}

/// Votes, changes the vote, or takes it back with an empty list. None when this isn't a channel poll.
pub async fn vote(runtime: &Arc<BridgeRuntime>, poll_id: &str, wanted: &[String]) -> Option<Result<String, String>> {
    let shared = runtime.shared_db_arc()?;
    let row = load(&shared, poll_id).await?;
    Some(send_vote(runtime, &row, wanted).await)
}

async fn send_vote(runtime: &Arc<BridgeRuntime>, row: &ChannelPollRow, wanted: &[String]) -> Result<String, String> {
    if runtime.is_rate_limited() {
        return Err("vote failed: rate limited, try again later".into());
    }
    let client = runtime.client_arc().ok_or_else(|| "client not connected".to_string())?;
    let hashes = picked_hashes(&row.options(), wanted)?;
    let chat = parse_jid_flexible(&row.chat_jid)?;
    client
        .newsletter()
        .send_poll_vote_raw(&chat, row.server_id as u64, &hashes)
        .await
        .map(|id| id.to_string())
        .map_err(|e| format!("vote failed: {e}"))
}

/// Asks once which options this account picked in the channel's recent polls, also from the phone.
pub async fn fetch_my_votes(runtime: &Arc<BridgeRuntime>, chat: &Jid, limit: u32) {
    let (Some(client), Some(shared)) = (runtime.client_arc(), runtime.shared_db_arc()) else { return };
    let mine = match client.newsletter().get_my_addons(chat, limit).await {
        Ok(m) => m,
        Err(e) => {
            let e = e.to_string();
            if looks_like_rate_limit_error(&e) {
                runtime.trip_rate_limit(60);
            }
            log::warn!("own channel votes could not be read: {e}");
            return;
        }
    };
    let polls = load_channel(&shared, chat).await;
    for addon in mine {
        let Some(vote) = addon.poll_vote else { continue };
        let Some(row) = polls.iter().find(|r| r.server_id as u64 == addon.server_id) else { continue };
        let picked: Vec<String> = row
            .options()
            .into_iter()
            .filter(|o| vote.option_hashes.contains(&compute_option_hash(o)))
            .collect();
        polls::emit_vote(runtime, &row.chat_jid, &row.poll_id, "", "", true, &picked, vote.timestamp as i64 * 1000);
    }
}

/// The final result a channel posts for a poll: its question, options and totals.
pub fn result_snapshot(base: &wa::Message) -> Option<&wa::message::PollResultSnapshotMessage> {
    base.poll_result_snapshot_message
        .as_option()
        .or_else(|| base.poll_result_snapshot_message_v3.as_option())
}

/// A result's options in order, and their totals.
pub fn snapshot_totals(snapshot: &wa::message::PollResultSnapshotMessage) -> (Vec<String>, Value) {
    let rows: Vec<(String, i64)> = snapshot
        .poll_votes
        .iter()
        .filter_map(|v| Some((v.option_name.clone().filter(|n| !n.is_empty())?, v.option_vote_count.unwrap_or(0).max(0))))
        .collect();
    let counts = rows.iter().map(|(n, c)| (n.clone(), json!(c))).collect::<serde_json::Map<_, _>>();
    (rows.into_iter().map(|(n, _)| n).collect(), counts.into())
}

#[cfg(test)]
mod tests {
    use super::*;

    fn options() -> Vec<String> {
        vec!["Yes".into(), "No ❤️".into(), "Maybe".into()]
    }

    #[test]
    fn totals_name_every_option_and_drop_unknown_ones() {
        let votes = [(compute_option_hash("No ❤️"), 7), (compute_option_hash("Other"), 3)];
        assert_eq!(totals(&options(), &votes), json!({ "Yes": 0, "No ❤️": 7, "Maybe": 0 }));
    }

    #[test]
    fn a_vote_carries_only_options_of_the_poll() {
        assert_eq!(picked_hashes(&options(), &["Maybe".into()]).unwrap(), vec![compute_option_hash("Maybe")]);
        assert!(picked_hashes(&options(), &[]).unwrap().is_empty());
        assert!(picked_hashes(&options(), &["Other".into()]).is_err());
    }

    #[test]
    fn a_result_keeps_its_order_and_counts() {
        let vote = |name: &str, n: i64| {
            let mut v = wa::message::poll_result_snapshot_message::PollVote::default();
            v.option_name = Some(name.into());
            v.option_vote_count = Some(n);
            v
        };
        let mut snapshot = wa::message::PollResultSnapshotMessage::default();
        snapshot.poll_votes = vec![vote("B", 4), vote("", 9), vote("A", 1)];
        let (names, counts) = snapshot_totals(&snapshot);
        assert_eq!(names, vec!["B", "A"]);
        assert_eq!(counts, json!({ "B": 4, "A": 1 }));
    }
}
