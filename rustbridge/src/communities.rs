//! Communities: making one, its groups and its members. Each call is one tap in the app; nothing
//! here repeats or runs in the background.

use serde_json::{json, Value};
use whatsapp_rust::features::{CommunityError, CommunitySubgroup, CreateCommunityOptions, GroupParticipant};
use whatsapp_rust::wacore::iq::groups::GroupDescription;
use whatsapp_rust::wacore_binary::JidExt;
use whatsapp_rust::Jid;

use crate::group_admin::people;
use crate::jid_helpers::{canonical_jid_str, parse_jid_flexible};
use crate::runtime::BridgeRuntime;

fn canon(jid: &Jid) -> String {
    canonical_jid_str(&jid.to_string())
}

fn person_json(p: &GroupParticipant) -> Value {
    json!({
        "jid": canon(&p.jid),
        "phoneJid": p.phone_number.as_ref().map(canon).unwrap_or_default(),
        "admin": p.is_admin(),
        "owner": p.is_super_admin(),
    })
}

fn group_json(g: &CommunitySubgroup) -> Value {
    json!({
        "jid": canon(&g.id),
        "name": g.subject,
        "size": g.participant_count.unwrap_or(0),
        "announcements": g.is_default_sub_group,
        "general": g.is_general_chat,
        "hidden": g.is_hidden_group,
    })
}

/// The same person can be in many of the groups. An entry with admin rights wins.
fn unique_people(list: Vec<Value>) -> Vec<Value> {
    let mut out: Vec<Value> = Vec::new();
    let mut index = std::collections::HashMap::new();
    for p in list {
        let key = p["jid"].as_str().unwrap_or_default().to_string();
        match index.get(&key) {
            Some(&i) => {
                let old: &mut Value = &mut out[i];
                for right in ["admin", "owner"] {
                    if p[right] == true {
                        old[right] = json!(true);
                    }
                }
            }
            None => {
                index.insert(key, out.len());
                out.push(p);
            }
        }
    }
    out
}

fn failures(list: &[whatsapp_rust::features::SubgroupFailure]) -> Vec<Value> {
    list.iter().map(|f| json!({ "jid": canon(&f.jid), "code": f.code })).collect()
}

pub async fn run(runtime: &BridgeRuntime, action: &str, args: &Value) -> Result<Value, String> {
    let client = runtime.client_arc().ok_or_else(|| "client not connected".to_string())?;
    let fail = |e: CommunityError| format!("community {action} failed: {e}");
    let text = |key: &str| args[key].as_str().unwrap_or_default().trim().to_string();
    let who = people(&text("people"))?;

    if action == "create" {
        let mut options = CreateCommunityOptions::new(text("name")).map_err(fail)?;
        if !text("description").is_empty() {
            options = options.with_description(GroupDescription::new(text("description")).map_err(|e| e.to_string())?);
        }
        let name = options.name.as_str().to_string();
        return match client.community().create(options).await {
            Ok(made) => Ok(json!({ "jid": canon(&made.metadata.id), "name": name })),
            // It exists already, so a second try would make a second community.
            Err(CommunityError::ConfigurationFailed { created_jid, .. }) => {
                Ok(json!({ "jid": canon(&created_jid), "name": name, "descriptionFailed": true }))
            }
            Err(e) => Err(fail(e)),
        };
    }

    let community = parse_jid_flexible(&text("jid"))?;
    if !community.is_group() {
        return Err(format!("not a community: {action}"));
    }
    let api = client.community();
    match action {
        "info" => {
            let meta = client
                .groups()
                .fetch_metadata(&community)
                .await
                .map_err(|e| format!("community info failed: {e}"))?;
            let groups = api.get_subgroups(&community).await.map_err(fail)?;
            Ok(json!({
                "jid": canon(&meta.id),
                "name": meta.subject.clone().unwrap_or_default(),
                "description": meta.description.clone().unwrap_or_default(),
                "size": meta.participant_count.unwrap_or(0),
                "membersCanAddGroups": meta.allow_non_admin_sub_group_creation,
                "people": meta.participants.iter().map(person_json).collect::<Vec<_>>(),
                "groups": groups.iter().map(group_json).collect::<Vec<_>>(),
            }))
        }
        "members" => {
            let list = api.get_linked_groups_participants(&community).await.map_err(fail)?;
            Ok(json!({ "people": unique_people(list.iter().map(person_json).collect()) }))
        }
        "link" => {
            let done = api.link_subgroups(&community, &who).await.map_err(fail)?;
            Ok(json!({ "done": done.linked_jids.iter().map(canon).collect::<Vec<_>>(), "failed": failures(&done.failed_groups) }))
        }
        "unlink" => {
            let done = api.unlink_subgroups(&community, &who, false).await.map_err(fail)?;
            Ok(json!({ "done": done.unlinked_jids.iter().map(canon).collect::<Vec<_>>(), "failed": failures(&done.failed_groups) }))
        }
        "create_group" => {
            let name = text("name");
            let made = api.create_subgroup(name.clone(), &who, &community).await.map_err(fail)?;
            Ok(json!({ "jid": canon(&made.metadata.id), "name": name }))
        }
        "join" => {
            let group = parse_jid_flexible(&text("group"))?;
            match api.join_subgroup(&community, &group).await {
                Ok(meta) => Ok(json!({ "jid": canon(&meta.id), "name": meta.subject.unwrap_or_default() })),
                Err(CommunityError::MembershipApprovalRequired(_)) => Ok(json!({ "pending": true })),
                Err(e) => Err(fail(e)),
            }
        }
        "leave" => {
            client
                .groups()
                .leave(&community)
                .await
                .map_err(|e| format!("community leave failed: {e}"))?;
            Ok(json!({}))
        }
        "deactivate" => {
            api.deactivate(&community).await.map_err(fail)?;
            Ok(json!({}))
        }
        other => Err(format!("unknown community action: {other}")),
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn people_in_several_groups_are_listed_once_with_their_rights() {
        let p = |jid: &str, admin: bool| json!({ "jid": jid, "phoneJid": "", "admin": admin, "owner": false });
        let out = unique_people(vec![p("1@lid", false), p("2@lid", true), p("1@lid", true), p("2@lid", false)]);
        assert_eq!(out.len(), 2);
        assert_eq!(out[0]["admin"], true);
        assert_eq!(out[1]["admin"], true);
    }
}
