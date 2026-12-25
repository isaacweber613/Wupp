//! One door from the app to communities, events and finding channels: `area.action` plus a JSON
//! object. Every call comes from a tap. While WhatsApp has asked for a pause nothing is sent.

use std::sync::Arc;

use serde_json::Value;

use crate::runtime::{looks_like_rate_limit_error, BridgeRuntime};
use crate::{channel_finder, chat_events, communities};

pub async fn run(runtime: &Arc<BridgeRuntime>, action: &str, args_json: &str) -> Result<String, String> {
    if !runtime.is_authenticated_now() {
        return Err("client not authenticated".to_string());
    }
    if runtime.is_rate_limited() {
        return Err("rate limited, try again later".to_string());
    }
    let args: Value = serde_json::from_str(args_json).map_err(|e| format!("bad arguments: {e}"))?;
    let (area, what) = action.split_once('.').ok_or_else(|| format!("unknown action: {action}"))?;
    let done = match area {
        "community" => communities::run(runtime, what, &args).await,
        "channel" => channel_finder::run(runtime, what, &args).await,
        "event" => match what {
            "answer" => {
                let text = |key: &str| args[key].as_str().unwrap_or_default();
                chat_events::answer(runtime, text("id"), text("answer")).await
            }
            "create" | "edit" | "cancel" => {
                let form: chat_events::EventForm =
                    serde_json::from_value(args).map_err(|e| format!("bad event: {e}"))?;
                if what == "create" {
                    chat_events::create(runtime, form).await
                } else {
                    chat_events::change(runtime, form, what == "cancel").await
                }
            }
            other => Err(format!("unknown event action: {other}")),
        },
        other => Err(format!("unknown area: {other}")),
    };
    if let Err(e) = &done
        && looks_like_rate_limit_error(e)
    {
        runtime.trip_rate_limit(60);
    }
    done.map(|v| v.to_string())
}
