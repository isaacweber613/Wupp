//! Finding channels: suggestions, search, a look inside, and unfollowing. Following and muting
//! already have their own calls. One tap is one request (two for a look inside).

use serde_json::{json, Value};
use whatsapp_rust::mex_operation;
use whatsapp_rust::proto_helpers::MessageExt;
use whatsapp_rust::features::{NewsletterRole, NewsletterVerification};
use whatsapp_rust::wacore::iq::mex_operations::{
    fetch_newsletter_directory_search_results as search_op, fetch_recommended_newsletters as recommended_op,
};
use whatsapp_rust::wacore_binary::JidExt;

use crate::jid_helpers::{canonical_jid_str, parse_jid_flexible};
use crate::messaging::classify_message;
use crate::runtime::BridgeRuntime;

const PAGE: i64 = 20;
const PREVIEW_POSTS: u32 = 10;

fn picture_url(path: &str) -> String {
    match path.trim() {
        "" => String::new(),
        p if p.starts_with("https://") => p.to_string(),
        p if p.starts_with('/') => format!("https://pps.whatsapp.net{p}"),
        _ => String::new(),
    }
}

/// WhatsApp sends numbers here sometimes as numbers, sometimes as text.
fn number(v: &Value) -> u64 {
    v.as_u64().or_else(|| v.as_str().and_then(|s| s.parse().ok())).unwrap_or(0)
}

fn truthy(v: &Value) -> bool {
    v.as_bool().unwrap_or(false) || v.as_str().is_some_and(|s| s.eq_ignore_ascii_case("true"))
}

/// One page of the answer: the channels, and where the next page starts ("" on the last one).
fn read_page(answer: &Value) -> Value {
    let channels: Vec<Value> = answer["result"]
        .as_array()
        .into_iter()
        .flatten()
        .filter_map(|n| {
            let jid = n["id"].as_str().filter(|id| id.ends_with("@newsletter"))?;
            let state = n["state"]["type"].as_str().unwrap_or("ACTIVE");
            let t = &n["thread_metadata"];
            let name = t["name"]["text"].as_str().unwrap_or_default().trim();
            if name.is_empty() || !state.eq_ignore_ascii_case("active") {
                return None;
            }
            let picture = [&t["preview"], &t["picture"]]
                .iter()
                .filter_map(|p| p["direct_path"].as_str())
                .map(picture_url)
                .find(|u| !u.is_empty())
                .unwrap_or_default();
            Some(json!({
                "jid": jid,
                "name": name,
                "description": t["description"]["text"].as_str().unwrap_or_default(),
                "followers": number(&t["subscribers_count"]),
                "verified": t["verification"].as_str().is_some_and(|v| v.eq_ignore_ascii_case("verified")),
                "picture": picture,
            }))
        })
        .collect();
    let page = &answer["page_info"];
    let next = if truthy(&page["hasNextPage"]) { page["endCursor"].as_str().unwrap_or_default() } else { "" };
    json!({ "channels": channels, "next": next })
}

pub async fn run(runtime: &BridgeRuntime, action: &str, args: &Value) -> Result<Value, String> {
    let client = runtime.client_arc().ok_or_else(|| "client not connected".to_string())?;
    let text = |key: &str| args[key].as_str().unwrap_or_default().trim().to_string();
    match action {
        "suggested" => {
            let mut input = recommended_op::Input::default();
            input.limit = Some(PAGE);
            let mut vars = recommended_op::Variables::default();
            vars.fetch_status_metadata = Some(false);
            vars.input = Some(input);
            let answer = client
                .mex()
                .execute(mex_operation!(recommended_op).request(vars))
                .await
                .map_err(|e| format!("channel suggestions failed: {e}"))?;
            let data = answer.data.ok_or_else(|| "channel suggestions came back empty".to_string())?;
            // There is no way to ask this list for its next page.
            let mut page = read_page(&data["xwa2_newsletters_recommended"]);
            page["next"] = json!("");
            return Ok(page);
        }
        "search" => {
            let words = text("text");
            if words.is_empty() {
                return Err("nothing to search for".to_string());
            }
            let mut input = search_op::Input::default();
            input.search_text = Some(words);
            input.limit = Some(PAGE);
            input.start_cursor = Some(text("cursor")).filter(|c| !c.is_empty());
            let mut vars = search_op::Variables::default();
            vars.fetch_status_metadata = Some(false);
            vars.input = Some(input);
            let answer = client
                .mex()
                .execute(mex_operation!(search_op).request(vars))
                .await
                .map_err(|e| format!("channel search failed: {e}"))?;
            let data = answer.data.ok_or_else(|| "channel search came back empty".to_string())?;
            return Ok(read_page(&data["xwa2_newsletters_directory_search"]));
        }
        _ => {}
    }

    let jid = parse_jid_flexible(&text("jid"))?;
    if !jid.is_newsletter() {
        return Err(format!("not a channel: {action}"));
    }
    match action {
        "preview" => {
            let nl = client.newsletter().get_metadata(&jid).await.map_err(|e| format!("channel lookup failed: {e}"))?;
            // Some channels don't let strangers read their posts; the rest still shows.
            let posts = client.newsletter().get_messages(&jid, PREVIEW_POSTS, None).await.unwrap_or_default();
            let name = canonical_jid_str(&jid.to_string());
            let posts: Vec<Value> = posts
                .iter()
                .filter_map(|p| {
                    let base = p.message.as_ref()?.get_base_message();
                    let (kind, body, caption, ..) = classify_message(base, "", &name, &name, false);
                    (kind != "UNKNOWN").then(|| {
                        json!({
                            "id": p.server_id,
                            "kind": kind,
                            "text": if body.is_empty() { caption } else { body },
                            "time": p.timestamp * 1000,
                            "reactions": p.reactions.iter().map(|r| r.count).sum::<u64>(),
                        })
                    })
                })
                .collect();
            let picture = [&nl.preview_url, &nl.picture_url]
                .into_iter()
                .flatten()
                .map(|p| picture_url(p))
                .find(|u| !u.is_empty())
                .unwrap_or_default();
            Ok(json!({
                "jid": name,
                "name": nl.name,
                "description": nl.description.unwrap_or_default(),
                "followers": nl.subscriber_count,
                "verified": nl.verification == NewsletterVerification::Verified,
                "picture": picture,
                "following": matches!(nl.role, Some(NewsletterRole::Subscriber | NewsletterRole::Admin | NewsletterRole::Owner)),
                "muted": nl.muted.unwrap_or(false),
                "posts": posts,
            }))
        }
        "unfollow" => {
            client.newsletter().leave(&jid).await.map_err(|e| format!("unfollow failed: {e}"))?;
            Ok(json!({}))
        }
        other => Err(format!("unknown channel action: {other}")),
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn a_page_keeps_only_channels_that_can_be_opened() {
        let page = read_page(&json!({
            "page_info": { "hasNextPage": "true", "endCursor": "abc" },
            "result": [
                { "id": "1@newsletter", "thread_metadata": {
                    "name": { "text": "News" }, "subscribers_count": "1200", "verification": "VERIFIED",
                    "picture": { "direct_path": "/v/t61/x.jpg" } } },
                { "id": "2@newsletter", "state": { "type": "SUSPENDED" }, "thread_metadata": { "name": { "text": "Gone" } } },
                { "id": "3@newsletter", "thread_metadata": { "name": { "text": " " } } },
                { "id": "4@g.us", "thread_metadata": { "name": { "text": "Not a channel" } } },
                { "id": "5@newsletter", "thread_metadata": { "name": { "text": "Small" }, "subscribers_count": 7 } },
            ]
        }));
        let list = page["channels"].as_array().unwrap();
        assert_eq!(list.len(), 2);
        assert_eq!(list[0]["followers"], 1200);
        assert_eq!(list[0]["verified"], true);
        assert_eq!(list[0]["picture"], "https://pps.whatsapp.net/v/t61/x.jpg");
        assert_eq!(list[1]["followers"], 7);
        assert_eq!(page["next"], "abc");
    }

    #[test]
    fn the_last_page_and_an_empty_answer_have_no_next() {
        assert_eq!(read_page(&json!({ "page_info": { "hasNextPage": false, "endCursor": "abc" } }))["next"], "");
        assert_eq!(read_page(&Value::Null)["channels"].as_array().unwrap().len(), 0);
    }

    #[test]
    fn only_whatsapp_or_https_pictures() {
        assert_eq!(picture_url("http://example.com/a.jpg"), "");
        assert_eq!(picture_url(""), "");
    }
}
