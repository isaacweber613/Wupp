//! Live locations other people share. Receiving only.
//!
//! WhatsApp sends the first position as a normal message. The moves after it use a separate key
//! ("frskmsg") and only go to a phone that has the map open; the engine has no code for that key.
//! So this reads the first position, any newer one that arrives as a normal message or an edit,
//! and the final one that comes with the history.

use serde_json::{json, Value};
use whatsapp_rust::waproto::whatsapp as wa;

pub fn body(live: &wa::message::LiveLocationMessage) -> String {
    let caption = live.caption.as_deref().unwrap_or("").trim();
    let label = if caption.is_empty() { "Live location".to_string() } else { format!("Live location — {caption}") };
    format!(
        "{:.5}, {:.5} ({label})",
        live.degrees_latitude.unwrap_or(0.0),
        live.degrees_longitude.unwrap_or(0.0),
    )
}

/// What the app needs to show and follow it. `started` is when the sharing began, in ms, which is
/// the same for every position of one share.
pub fn details(live: &wa::message::LiveLocationMessage, ts_ms: i64) -> Value {
    let offset_ms = i64::from(live.time_offset.unwrap_or(0)) * 1000;
    json!({
        "seq": live.sequence_number.unwrap_or(0),
        "started": ts_ms - offset_ms,
        "updated": ts_ms,
        "until": 0,
        "ended": false,
        "accuracy": live.accuracy_in_meters.unwrap_or(0),
    })
}

/// The history knows how long it was shared for and where it ended.
pub fn add_history(message: &mut Value, web: &wa::WebMessageInfo) {
    if !message["interactive"]["live"].is_object() {
        return;
    }
    let ts = message["timestamp"].as_i64().unwrap_or(0);
    if let Some(secs) = web.duration.filter(|d| *d > 0) {
        message["interactive"]["live"]["until"] = json!(ts + i64::from(secs) * 1000);
    }
    if let Some(last) = web.final_live_location.as_option() {
        message["body"] = json!(body(last));
        let live = &mut message["interactive"]["live"];
        live["ended"] = json!(true);
        live["seq"] = json!(last.sequence_number.unwrap_or(0));
        live["updated"] = json!(ts + i64::from(last.time_offset.unwrap_or(0)) * 1000);
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    use whatsapp_rust::waproto::protobuf::MessageField;

    fn at(lat: f64, seq: i64, offset: u32) -> wa::message::LiveLocationMessage {
        let mut live = wa::message::LiveLocationMessage::default();
        live.degrees_latitude = Some(lat);
        live.degrees_longitude = Some(-74.0);
        live.sequence_number = Some(seq);
        live.time_offset = Some(offset);
        live
    }

    #[test]
    fn every_position_of_one_share_has_the_same_start() {
        assert_eq!(details(&at(40.0, 1, 0), 1_000_000)["started"], details(&at(40.1, 2, 60), 1_060_000)["started"]);
    }

    #[test]
    fn history_adds_the_end_and_the_last_position() {
        let first = at(40.0, 1, 0);
        let mut m = json!({ "timestamp": 1_000_000, "body": body(&first), "interactive": { "live": details(&first, 1_000_000) } });
        let mut web = wa::WebMessageInfo::default();
        web.duration = Some(900);
        web.final_live_location = MessageField::some(at(41.0, 9, 300));
        add_history(&mut m, &web);
        assert_eq!(m["body"], "41.00000, -74.00000 (Live location)");
        assert_eq!(m["interactive"]["live"]["until"], 1_900_000);
        assert_eq!(m["interactive"]["live"]["ended"], true);
        assert_eq!(m["interactive"]["live"]["updated"], 1_300_000);
    }

    #[test]
    fn other_messages_are_left_alone() {
        let mut m = json!({ "timestamp": 1, "body": "hi" });
        let mut web = wa::WebMessageInfo::default();
        web.duration = Some(900);
        add_history(&mut m, &web);
        assert_eq!(m, json!({ "timestamp": 1, "body": "hi" }));
    }
}
