//! Changes to groups, profile photos and stars, each one started by a tap in the app.
//!
//! Nothing here runs in the background or repeats: one call is one request to WhatsApp.

use crate::jid_helpers::{canonical_jid_str, parse_jid_flexible};
use crate::runtime::BridgeRuntime;
use serde_json::json;
use whatsapp_rust::Jid;
use whatsapp_rust::wacore::iq::groups::{
    GroupCreateOptions, GroupDescription, GroupParticipantOptions, GroupSubject, ParticipantChangeResponse,
};
use whatsapp_rust::PreviousDescription;
use whatsapp_rust::wacore::types::message_ref::{MessageId, MessageRef};
use whatsapp_rust::wacore_binary::JidExt;

pub(crate) fn people(csv: &str) -> Result<Vec<Jid>, String> {
    csv.split(',')
        .map(str::trim)
        .filter(|s| !s.is_empty())
        .map(parse_jid_flexible)
        .collect()
}

/// The people WhatsApp turned down, with its code. 403 means their privacy setting only allows an invite.
fn refused(changes: &[ParticipantChangeResponse]) -> serde_json::Value {
    changes
        .iter()
        .filter(|c| !c.is_ok())
        .map(|c| {
            json!({
                "jid": canonical_jid_str(&c.jid.to_string()),
                "phoneJid": c.phone_number.as_ref().map(|j| canonical_jid_str(&j.to_string())).unwrap_or_default(),
                "code": c.error.clone().unwrap_or_default(),
            })
        })
        .collect()
}

fn read_picture(path: &str) -> Result<Vec<u8>, String> {
    let bytes = std::fs::read(path).map_err(|e| format!("read picture failed: {e}"))?;
    // WhatsApp takes only JPEG here, and the engine does not check it.
    if !bytes.starts_with(&[0xFF, 0xD8]) {
        return Err("the picture is not a JPEG".to_string());
    }
    Ok(bytes)
}

pub async fn run(
    runtime: &BridgeRuntime,
    action: &str,
    jid: &str,
    value: &str,
    people_csv: &str,
) -> Result<String, String> {
    let client = runtime
        .client_arc()
        .ok_or_else(|| "client not connected".to_string())?;
    if !runtime.is_authenticated_now() {
        return Err("client not authenticated".to_string());
    }
    let fail = |what: &str, e: &dyn std::fmt::Display| format!("{what} failed: {e}");
    let who = people(people_csv)?;
    if action == "own_picture" {
        let done = if value.is_empty() {
            client.profile().remove_profile_picture().await
        } else {
            client.profile().set_profile_picture(read_picture(value)?).await
        };
        done.map_err(|e| fail("set own picture", &e))?;
        return Ok("{}".to_string());
    }
    if action == "create" {
        let subject = value.trim();
        if subject.is_empty() {
            return Err("a group needs a name".to_string());
        }
        let mut options = GroupCreateOptions::new(subject);
        options.participants = who.into_iter().map(GroupParticipantOptions::new).collect();
        let made = client
            .groups()
            .create_group(options)
            .await
            .map_err(|e| fail("create group", &e))?;
        return Ok(json!({
            "jid": canonical_jid_str(&made.metadata.id.to_string()),
            "subject": made.metadata.subject.unwrap_or_else(|| subject.to_string()),
        })
        .to_string());
    }

    if action == "star" || action == "unstar" {
        // `value` is the message id, and the one person is who sent it. Nobody means you did.
        let chat = parse_jid_flexible(jid)?;
        let id = MessageId::new(value).map_err(|e| fail("message id", &e))?;
        let target = MessageRef::new(&chat, id, who.first(), who.is_empty()).map_err(|e| fail("star", &e))?;
        let done = if action == "star" {
            client.chat_actions().star_message(&target).await
        } else {
            client.chat_actions().unstar_message(&target).await
        };
        done.map_err(|e| fail("star", &e))?;
        return Ok("{}".to_string());
    }

    let group = parse_jid_flexible(jid)?;
    if !group.is_group() {
        return Err(format!("not a group: {action}"));
    }
    let groups = client.groups();
    let changes = match action {
        "add" => groups.add_participants(group, &who).await.map_err(|e| fail("add", &e))?,
        "remove" => groups.remove_participants(group, &who).await.map_err(|e| fail("remove", &e))?,
        "promote" => groups.promote_participants(group, &who).await.map_err(|e| fail("promote", &e))?,
        "demote" => groups.demote_participants(group, &who).await.map_err(|e| fail("demote", &e))?,
        "subject" => {
            let subject = GroupSubject::new(value.trim()).map_err(|e| fail("group name", &e))?;
            groups.set_subject(group, subject).await.map_err(|e| fail("rename", &e))?;
            Vec::new()
        }
        "description" => {
            let text = value.trim();
            let description = if text.is_empty() {
                None
            } else {
                Some(GroupDescription::new(text).map_err(|e| fail("description", &e))?)
            };
            groups
                .set_description(group, description, PreviousDescription::Resolve)
                .await
                .map_err(|e| fail("description", &e))?;
            Vec::new()
        }
        "picture" => {
            let done = if value.is_empty() {
                groups.remove_profile_picture(group).await
            } else {
                groups.set_profile_picture(group, read_picture(value)?).await
            };
            done.map_err(|e| fail("group picture", &e))?;
            Vec::new()
        }
        "leave" => {
            groups.leave(group).await.map_err(|e| fail("leave", &e))?;
            Vec::new()
        }
        other => return Err(format!("unknown group action: {other}")),
    };
    Ok(json!({ "refused": refused(&changes) }).to_string())
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn people_skips_blanks_and_rejects_nonsense() {
        assert_eq!(people(" 15550001@s.whatsapp.net, ,99@lid,").unwrap().len(), 2);
        assert!(people("").unwrap().is_empty());
    }

    #[test]
    fn only_jpeg_pictures_are_sent() {
        let dir = std::env::temp_dir();
        let png = dir.join("tealo_not_jpeg.bin");
        std::fs::write(&png, [0x89, b'P', b'N', b'G']).unwrap();
        assert!(read_picture(png.to_str().unwrap()).is_err());
        std::fs::remove_file(png).ok();
    }
}
