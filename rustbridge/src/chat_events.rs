//! Events in chats: reading the ones people send, their answers, and making, changing or
//! cancelling your own.
//!
//! An event works like a poll: it carries a 32-byte secret and every answer is locked with it.
//! So the key is kept in the same tables as poll keys (`options_json` holds the event's details),
//! and answers reach the app as ordinary poll votes whose only option is GOING, NOT_GOING or MAYBE.

use std::sync::Arc;

use serde::Deserialize;
use serde_json::{json, Value};
use whatsapp_rust::features::{EventCreationParams, EventResponseType};
use whatsapp_rust::send::EditRequest;
use whatsapp_rust::types::message::MessageInfo;
use whatsapp_rust::voip::CallLinkMedia;
use wa::message::secret_encrypted_message::SecretEncType;
use whatsapp_rust::wacore::message_edit::{decrypt_secret_encrypted, MessageEditContext};
use whatsapp_rust::wacore::secret_enc_addon::ModificationType;
use whatsapp_rust::wacore::event::decrypt_event_response_with_secret;
use whatsapp_rust::wacore::types::message_ref::{MessageId, MessageRef};
use whatsapp_rust::waproto::protobuf::MessageField;
use whatsapp_rust::waproto::whatsapp as wa;
use whatsapp_rust::{Jid, MessageSecret};

use crate::contacts_groups::resolve_dm_chat_pair_local;
use crate::jid_helpers::{canonical_jid_str, parse_jid_flexible};
use crate::polls::{self, PendingVoteRow, PollMetaRow};
use crate::runtime::{now_millis, BridgeRuntime};

/// What the app sends when someone fills in the event form. Times are in milliseconds.
#[derive(Deserialize, Default)]
#[serde(default, rename_all = "camelCase")]
pub struct EventForm {
    pub chat: String,
    pub id: String,
    pub name: String,
    pub description: String,
    pub start: i64,
    pub end: i64,
    pub place: String,
    /// The map position an event made on the phone already has. An edit must not lose it.
    pub address: String,
    pub lat: f64,
    pub lng: f64,
    /// "", "audio" or "video": ask WhatsApp for a call link and put it in the event.
    pub call: String,
    /// The call link an edited event already has.
    pub link: String,
}

/// WhatsApp counts event times in seconds; some senders use milliseconds.
fn to_ms(t: Option<i64>) -> i64 {
    match t.unwrap_or(0) {
        t if t <= 0 => 0,
        t if t < 100_000_000_000 => t * 1000,
        t => t,
    }
}

/// The event as the app draws it.
pub fn details(ev: &wa::message::EventMessage) -> Value {
    let loc = ev.location.as_option();
    json!({
        "name": ev.name.clone().unwrap_or_default(),
        "description": ev.description.clone().unwrap_or_default(),
        "start": to_ms(ev.start_time),
        "end": to_ms(ev.end_time),
        "place": loc.and_then(|l| l.name.clone()).unwrap_or_default(),
        "address": loc.and_then(|l| l.address.clone()).unwrap_or_default(),
        "lat": loc.and_then(|l| l.degrees_latitude).unwrap_or(0.0),
        "lng": loc.and_then(|l| l.degrees_longitude).unwrap_or(0.0),
        "link": ev.join_link.clone().unwrap_or_default(),
        "canceled": ev.is_canceled.unwrap_or(false),
    })
}

fn answer_name(answer: EventResponseType) -> Option<&'static str> {
    match answer {
        EventResponseType::GOING => Some("GOING"),
        EventResponseType::NOT_GOING => Some("NOT_GOING"),
        EventResponseType::MAYBE => Some("MAYBE"),
        _ => None,
    }
}

fn answer_from_name(name: &str) -> Result<EventResponseType, String> {
    match name {
        "GOING" => Ok(EventResponseType::GOING),
        "NOT_GOING" => Ok(EventResponseType::NOT_GOING),
        "MAYBE" => Ok(EventResponseType::MAYBE),
        other => Err(format!("unknown answer: {other}")),
    }
}

/// Checks the form before anything is sent.
pub fn check_form(form: &EventForm) -> Result<(), String> {
    if form.name.trim().is_empty() {
        return Err("an event needs a name".into());
    }
    if form.start <= 0 {
        return Err("an event needs a start time".into());
    }
    if form.end != 0 && form.end <= form.start {
        return Err("an event can't end before it starts".into());
    }
    Ok(())
}

fn some_text(text: &str) -> Option<String> {
    let t = text.trim();
    (!t.is_empty()).then(|| t.to_string())
}

fn place(form: &EventForm) -> Option<wa::message::LocationMessage> {
    let on_map = form.lat != 0.0 || form.lng != 0.0;
    let (name, address) = (some_text(&form.place), some_text(&form.address));
    if name.is_none() && address.is_none() && !on_map {
        return None;
    }
    let mut loc = wa::message::LocationMessage::default();
    loc.name = name;
    loc.address = address;
    if on_map {
        loc.degrees_latitude = Some(form.lat);
        loc.degrees_longitude = Some(form.lng);
    }
    Some(loc)
}

/// Every spelling of a person's id worth trying: as given, then their phone number and @lid.
async fn spellings(runtime: &BridgeRuntime, jids: &[&str]) -> Vec<String> {
    let mut out: Vec<String> = Vec::new();
    for jid in jids.iter().filter(|j| !j.is_empty()) {
        let (canon, alt) = resolve_dm_chat_pair_local(runtime, jid, &[]).await;
        for j in [jid.to_string(), canon, alt] {
            if !j.is_empty() && !out.contains(&j) {
                out.push(j);
            }
        }
    }
    out
}

async fn read_answer(runtime: &Arc<BridgeRuntime>, event_id: &str, meta: &PollMetaRow, row: &PendingVoteRow) {
    let creators = spellings(runtime, &[&meta.creator_jid]).await;
    let people = spellings(runtime, &[&row.voter, &row.voter_alt]).await;
    for creator in &creators {
        for person in &people {
            let Ok(answer) = decrypt_event_response_with_secret(
                &row.enc_payload, &row.enc_iv, &meta.secret, event_id, creator, person,
            ) else {
                continue;
            };
            let Some(name) = answer.response.and_then(answer_name) else { return };
            let mut picked = vec![name.to_string()];
            if let Some(n) = answer.extra_guest_count.filter(|n| *n > 0) {
                picked.push(format!("+{n}"));
            }
            let ts = answer.timestamp_ms.filter(|t| *t > 0).unwrap_or(row.ts);
            polls::emit_vote(runtime, &meta.chat_jid, event_id, &row.voter, &row.voter_alt, row.from_me != 0, &picked, ts);
            return;
        }
    }
    log::warn!("An event answer could not be read");
}

/// Keeps an event's key, then reads the answers that came before it.
pub async fn remember(
    runtime: &Arc<BridgeRuntime>,
    event_id: &str,
    chat_jid: &str,
    creator_jid: &str,
    secret: &[u8],
    ev: &wa::message::EventMessage,
) {
    if event_id.is_empty() || creator_jid.is_empty() || secret.len() != 32 {
        return;
    }
    let Some(shared) = runtime.shared_db_arc() else { return };
    if !polls::save_meta(&shared, event_id, chat_jid, creator_jid, secret, details(ev).to_string(), 1).await {
        return;
    }
    let Some(meta) = polls::load_meta(&shared, event_id).await else { return };
    for row in polls::take_pending(&shared, event_id).await {
        read_answer(runtime, event_id, &meta, &row).await;
    }
}

/// One incoming answer. Never a chat bubble; nothing is sent.
pub async fn handle_answer(runtime: &Arc<BridgeRuntime>, info: &MessageInfo, enc: &wa::message::EncEventResponseMessage) {
    let Some(event_id) = enc
        .event_creation_message_key
        .as_option()
        .and_then(|k| k.id.clone())
        .filter(|id| !id.is_empty())
    else {
        return;
    };
    let (Some(enc_payload), Some(enc_iv)) = (enc.enc_payload.clone(), enc.enc_iv.clone()) else { return };
    let row = PendingVoteRow {
        voter: info.source.sender.to_non_ad().to_string(),
        voter_alt: info.source.sender_alt.as_ref().map(|j| j.to_non_ad().to_string()).unwrap_or_default(),
        from_me: i32::from(info.source.is_from_me),
        enc_payload,
        enc_iv,
        ts: info.timestamp.as_millis(),
    };
    let Some(shared) = runtime.shared_db_arc() else { return };
    match polls::load_meta(&shared, &event_id).await {
        Some(meta) => read_answer(runtime, &event_id, &meta, &row).await,
        None => polls::hold_pending(&shared, event_id, row).await,
    }
}

/// Answers WhatsApp sent along with an event in the history. They come already readable.
pub fn apply_history_answers(runtime: &BridgeRuntime, chat_jid: &str, event_id: &str, answers: &[wa::EventResponse]) {
    for a in answers {
        let (Some(key), Some(msg)) = (a.event_response_message_key.as_option(), a.event_response_message.as_option()) else {
            continue;
        };
        let from_me = key.from_me.unwrap_or(false);
        let person = if from_me {
            String::new()
        } else {
            polls::history_voter(chat_jid, key.participant.as_deref(), key.remote_jid.as_deref())
        };
        let Some(name) = msg.response.and_then(answer_name).filter(|_| from_me || !person.is_empty()) else { continue };
        let ts = msg.timestamp_ms.or(a.timestamp_ms).unwrap_or(0);
        polls::emit_vote(runtime, chat_jid, event_id, &person, "", from_me, &[name.to_string()], ts);
    }
}

/// Someone changed or cancelled an event. Only whoever made it may do that.
pub async fn handle_edit(runtime: &Arc<BridgeRuntime>, info: &MessageInfo, event_id: &str, ev: &wa::message::EventMessage) {
    let Some(shared) = runtime.shared_db_arc() else { return };
    let Some(meta) = polls::load_meta(&shared, event_id).await else { return };
    let creators = spellings(runtime, &[&meta.creator_jid]).await;
    let sender = info.source.sender.to_non_ad().to_string();
    let sender_alt = info.source.sender_alt.as_ref().map(|j| j.to_non_ad().to_string()).unwrap_or_default();
    if !spellings(runtime, &[&sender, &sender_alt]).await.iter().any(|p| creators.contains(p)) {
        log::warn!("Ignored an event change from someone who did not make the event");
        return;
    }
    emit_update(runtime, &meta.chat_jid, event_id, ev);
}

/// A change the engine passed on still locked, because it never saw the event's key (events from
/// before this device was linked). True when `base` was such a change.
pub async fn handle_locked_edit(runtime: &Arc<BridgeRuntime>, info: &MessageInfo, base: &wa::Message) -> bool {
    let Some(locked) = base
        .secret_encrypted_message
        .as_option()
        .filter(|m| m.secret_enc_type == Some(SecretEncType::EVENT_EDIT))
    else {
        return false;
    };
    let event_id = locked.target_message_key.as_option().and_then(|k| k.id.clone()).unwrap_or_default();
    let (Some(payload), Some(iv)) = (locked.enc_payload.as_deref(), locked.enc_iv.as_deref()) else { return true };
    let Some(shared) = runtime.shared_db_arc() else { return true };
    let Some(meta) = polls::load_meta(&shared, &event_id).await else { return true };
    let sender = info.source.sender.to_non_ad().to_string();
    let sender_alt = info.source.sender_alt.as_ref().map(|j| j.to_non_ad().to_string()).unwrap_or_default();
    let editors = spellings(runtime, &[&sender, &sender_alt]).await;
    for creator in spellings(runtime, &[&meta.creator_jid]).await {
        for editor in &editors {
            let ctx = MessageEditContext {
                original_msg_id: &event_id,
                original_sender_jid: &creator,
                editor_jid: editor,
            };
            let Ok(inner) = decrypt_secret_encrypted(payload, iv, &meta.secret, ModificationType::EventEdit, &ctx) else {
                continue;
            };
            let edited = inner.protocol_message.as_option().and_then(|p| p.edited_message.as_option()).unwrap_or(&inner);
            if let Some(ev) = edited.event_message.as_option() {
                handle_edit(runtime, info, &event_id, ev).await;
            }
            return true;
        }
    }
    true
}

fn emit_update(runtime: &BridgeRuntime, chat_jid: &str, event_id: &str, ev: &wa::message::EventMessage) {
    runtime.emit_json(
        "MESSAGE_CARD_UPDATE",
        json!({
            "chatJid": canonical_jid_str(chat_jid),
            "id": event_id,
            "body": ev.name.clone().unwrap_or_default(),
            "interactive": { "event": details(ev) },
        }),
    );
}

async fn call_link(runtime: &BridgeRuntime, call: &str) -> Result<Option<String>, String> {
    let media = match call {
        "" => return Ok(None),
        "audio" => CallLinkMedia::Audio,
        "video" => CallLinkMedia::Video,
        other => return Err(format!("unknown call kind: {other}")),
    };
    let client = runtime.client_arc().ok_or_else(|| "client not connected".to_string())?;
    let link = client.voip().create_call_link(media).await.map_err(|e| format!("call link failed: {e}"))?;
    Ok(Some(link.url()))
}

/// Sends a new event. One request, plus one more when a call link is wanted.
pub async fn create(runtime: &Arc<BridgeRuntime>, form: EventForm) -> Result<Value, String> {
    check_form(&form)?;
    let client = runtime.client_arc().ok_or_else(|| "client not connected".to_string())?;
    let to = parse_jid_flexible(&form.chat)?;
    let link = call_link(runtime, &form.call).await?;
    let params = EventCreationParams::builder()
        .name(form.name.trim().to_string())
        .maybe_description(some_text(&form.description))
        .start_time(form.start / 1000)
        .maybe_end_time((form.end > 0).then_some(form.end / 1000))
        .maybe_location(place(&form))
        .maybe_is_scheduled_call(link.is_some().then_some(true))
        .maybe_join_link(link)
        .build();
    let made = client.events().create(to.clone(), params).await.map_err(|e| format!("send event failed: {e}"))?;
    let id = made.send_result().message_id.to_string();
    let ev = made.send_result().message.event_message.as_option().cloned().unwrap_or_default();
    remember(runtime, &id, &to.to_string(), &made.creator().to_non_ad().to_string(), made.secret().as_bytes(), &ev).await;
    Ok(json!({ "id": id, "event": details(&ev) }))
}

/// Changes or cancels an event you made.
pub async fn change(runtime: &Arc<BridgeRuntime>, form: EventForm, cancel: bool) -> Result<Value, String> {
    check_form(&form)?;
    let client = runtime.client_arc().ok_or_else(|| "client not connected".to_string())?;
    let shared = runtime.shared_db_arc().ok_or_else(|| "storage not ready".to_string())?;
    let meta = polls::load_meta(&shared, &form.id)
        .await
        .ok_or_else(|| "this event's key was not received".to_string())?;
    let link = if form.link.is_empty() { call_link(runtime, &form.call).await? } else { Some(form.link.clone()) };
    let mut ev = wa::message::EventMessage::default();
    ev.name = Some(form.name.trim().to_string());
    ev.description = some_text(&form.description);
    ev.start_time = Some(form.start / 1000);
    ev.end_time = (form.end > 0).then_some(form.end / 1000);
    ev.location = place(&form).into();
    ev.is_schedule_call = link.is_some().then_some(true);
    ev.join_link = link;
    ev.is_canceled = Some(cancel);
    let mut content = wa::Message::default();
    content.event_message = MessageField::some(ev.clone());

    let chat = parse_jid_flexible(&meta.chat_jid)?;
    let creator: Jid = parse_jid_flexible(&meta.creator_jid)?;
    let secret = MessageSecret::try_from(meta.secret.as_slice()).map_err(|e| e.to_string())?;
    let id = MessageId::new(&form.id).map_err(|e| e.to_string())?;
    let target = MessageRef::new(&chat, id, Some(&creator), true).map_err(|e| e.to_string())?;
    client
        .edit_message(EditRequest::new(target, content).with_secret(&creator, &secret))
        .await
        .map_err(|e| format!("change event failed: {e}"))?;
    emit_update(runtime, &meta.chat_jid, &form.id, &ev);
    Ok(json!({ "id": form.id, "event": details(&ev) }))
}

/// Answers an event. A later answer replaces an earlier one.
pub async fn answer(runtime: &Arc<BridgeRuntime>, event_id: &str, answer: &str) -> Result<Value, String> {
    let kind = answer_from_name(answer)?;
    let client = runtime.client_arc().ok_or_else(|| "client not connected".to_string())?;
    let shared = runtime.shared_db_arc().ok_or_else(|| "storage not ready".to_string())?;
    let meta = polls::load_meta(&shared, event_id)
        .await
        .ok_or_else(|| "this event's key was not received".to_string())?;
    let chat = parse_jid_flexible(&meta.chat_jid)?;
    let creator = parse_jid_flexible(&meta.creator_jid)?;
    client
        .events()
        .respond_raw(chat, event_id, &creator, &meta.secret, kind, None)
        .await
        .map_err(|e| format!("answer failed: {e}"))?;
    polls::emit_vote(runtime, &meta.chat_jid, event_id, "", "", true, &[answer.to_string()], now_millis());
    Ok(json!({}))
}

#[cfg(test)]
mod tests {
    use super::*;

    fn form(name: &str, start: i64, end: i64) -> EventForm {
        EventForm { name: name.into(), start, end, ..Default::default() }
    }

    #[test]
    fn form_is_checked_before_sending() {
        assert!(check_form(&form("Dinner", 1_800_000_000_000, 0)).is_ok());
        assert!(check_form(&form("Dinner", 1_800_000_000_000, 1_800_003_600_000)).is_ok());
        assert!(check_form(&form("  ", 1_800_000_000_000, 0)).is_err());
        assert!(check_form(&form("Dinner", 0, 0)).is_err());
        assert!(check_form(&form("Dinner", 1_800_000_000_000, 1_700_000_000_000)).is_err());
    }

    #[test]
    fn details_use_milliseconds_whatever_was_sent() {
        let mut ev = wa::message::EventMessage::default();
        ev.name = Some("Dinner".into());
        ev.start_time = Some(1_800_000_000);
        ev.end_time = Some(1_800_003_600_000);
        let mut loc = wa::message::LocationMessage::default();
        loc.name = Some("Home".into());
        ev.location = MessageField::some(loc);
        let d = details(&ev);
        assert_eq!(d["start"], 1_800_000_000_000i64);
        assert_eq!(d["end"], 1_800_003_600_000i64);
        assert_eq!(d["place"], "Home");
        assert_eq!(d["canceled"], false);
        assert_eq!(details(&wa::message::EventMessage::default())["start"], 0);
    }

    #[test]
    fn an_edit_keeps_the_place_on_the_map() {
        let mut f = form("Dinner", 1, 0);
        assert!(place(&f).is_none());
        f.place = "Home".into();
        assert_eq!(place(&f).unwrap().degrees_latitude, None);
        (f.address, f.lat, f.lng) = ("1 Main St".into(), 40.5, -73.5);
        let loc = place(&f).unwrap();
        assert_eq!((loc.address.as_deref(), loc.degrees_latitude, loc.degrees_longitude), (Some("1 Main St"), Some(40.5), Some(-73.5)));
    }

    #[test]
    fn answers_round_trip() {
        for name in ["GOING", "NOT_GOING", "MAYBE"] {
            assert_eq!(answer_name(answer_from_name(name).unwrap()), Some(name));
        }
        assert!(answer_from_name("YES").is_err());
        assert_eq!(answer_name(EventResponseType::UNKNOWN), None);
    }
}
