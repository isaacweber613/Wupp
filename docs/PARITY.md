# Parity list: this fork, the stock app and classic YoWhatsApp

First written 2026-12-25. References: the stock Android app 2.26.49.97 (colors read from its
resources) and YoWhatsApp 7.96 to 9.62 (9.62 was also run
offline in a throwaway emulator, never with an account). No code, artwork or files from
either app are in this repo.

**Status:** `done` = built and checked on screen with made-up chats. `built` = in the code, not yet
checked in use here. `missing` = can be built. `impossible` = a linked device can't do it.

## Base version and license

This fork starts at upstream commit `731dc64` (2026-12-07), the last one under the MIT License.
Later upstream versions use PolyForm Strict, which doesn't allow changes or republishing, so
**never merge or copy from upstream after that commit**. The `main` branch is only GitHub's mirror
of upstream; work happens on `develop`. The engine, `whatsapp-rust`, is MIT and can be updated.

## Look, screen by screen

| Screen | Stock app | Here | Status |
|---|---|---|---|
| Theme | Light or dark with the phone | Standard theme: same palette, follows the phone | built |
| Chat list header | App name, three dots | Same places, own name | done |
| Search and filters | Rounded search field, chips, archived row | Same sizes and spacing | done |
| Chat rows | Round photo, name, preview, time and badge | Same sizes and weights, colored default photos | done |
| Bottom bar | Chats, Updates, Communities, Calls, You | Same five, own drawings of the icons, your photo on You | done |
| Selecting chats | Action bar on the first long-press | Same, from the first chat | built |
| Chat header | Back arrow, photo, name, video, call, menu | Same. Last seen only shows while you are not hiding your own | done |
| Bubbles | Tail on top corner, own green, grey or white | Same sizes, gaps and tail | done |
| Replies | Box to the bubble edge, colored bar and name | Same | done |
| Voice messages | Photo with mic, play, bars, blue or green dot | Same | done |
| Recording | Panel with timer, bars, pause; hold and slide | Same | built |
| Vibration | Short buzz on swipe to reply, recording, reactions | Same lengths and strengths | built |
| Chat background | Line drawings | 40 own drawings | done |
| Message bar | Emoji, text, attach, camera, green mic circle | Same order and sizes | done |
| Attach sheet | Grid of round icons | Same order; schedule, quality and silent mention come last | built |
| Updates | Status list with rings, two buttons, channels | Same list and sizes. Channels only when turned on | built |
| Calls | Actions on top, then recent calls | New call, filters, then the list | built |
| Settings | Profile, then a plain list | Only the regular options; the extra ones are in Tealo settings. Sub-pages still use cards | built |
| Contact and group info | Large photo, action buttons, media strip, rows, members | Same order, own icons | built |

## Features

| Feature | Status | Notes |
|---|---|---|
| Text, photos, videos, voice notes, files, contacts, location | built | |
| Select, save or share many voice notes, photos and files at once | built | In a chat or on the media page of a contact; view-once is left out |
| Replies, reactions, edits, delete for everyone, forwards, polls, pins | built | |
| Reply privately to a group message | built | Needs a real test: the other phone should show the group's name on the quote |
| Trim a video or remove its sound before sending | built | |
| A photo or video shows in the chat at once and is shrunk or converted behind it; uploads and texts go out side by side | built | Order inside one chat is kept |
| Photos and videos sent as a document keep the original file | built | |
| Reaction notifications, photos and stickers in notifications | built | Reactions can be turned off in Settings > Notifications. View-once media never shows |
| Read all | built | In the chat list menu. Clears the badges here, sends no read receipts |
| Power and volume keys silence a ringing call | built | |
| Music pauses while recording a voice message | built | |
| Round video messages: play, record up to 60 seconds, switch camera, lock, cancel | built | Attach > Video message turns the mic into a camera button. A setting makes a tap on the mic do it, like the stock app. No played receipt is sent. Needs a real test |
| Voice and video calls | built | |
| Clear call history | built | In the menu of the Calls tab |
| Add status screen: recent photos, albums, camera, text, layout, voice | built | No Music: needs WhatsApp's licensed songs |
| Post, view and reply to statuses | built | Swipe up to reply |
| @ list above the message box, every member A to Z | done | Checked on screen |
| Long messages open in steps, huge ones are cut to WhatsApp's maximum | done | Checked with 9,000 and 3 million characters |
| Videos pause music and keep the screen on | done | Checked in the system's sound and window state |
| Typing: kept per person in groups, ends when you leave the chat | built | Unit tested. Needs a second phone |
| Voice messages always download | built | Unit tested |
| Calls keep the phone and Wi-Fi awake, speaker fallback | built | Needs a real call |
| Repost someone's text, photo or video status | built | Opens in the add status screen first. Goes out as your own status, without the stock app's reshared mark: the engine has no support for it. Not offered for view-once, close friends or list statuses |
| Disappearing messages, archive, mute, block, privacy settings | built | |
| Chat lists, drafts, chat lock, app lock | built | |
| Open and save view-once media | built | Works only when WhatsApp sends this device the keys. It often sends a notice without them, and then the photo opens only in the official app. Needs a real test. |
| Create a group, add or remove people, admin rights, name, photo, description, leave | built | Tested with made-up chats only; needs a try on a real account |
| Mute status updates, synced with the phone | built | Earlier mutes are fetched once |
| Starred messages that sync | built | Stars set before linking show up only when WhatsApp sends them again |
| Change your profile photo | built | Same |
| Follow, leave and find channels | built | Suggestions, search and preview. Only when channels are turned on |
| Polls in channels: vote, change or take back a vote, totals, posted results | built | Needs a real channel to test. Totals refresh when the channel is opened |
| Community management | built | Off until you turn on the Communities tab. Create, add, remove and join groups, members, edit, leave, close |
| Events | built | Create, edit, cancel, answer, call link. A guest count is shown but cannot be set |
| Receiving live location | built | Shows the position, last update and end. Moves after the first position use a group cipher the engine cannot read yet |
| Sharing your live location | not possible | The engine has no live location cipher, and WhatsApp lists it as unsupported on linked devices of the Business app |
| Register a number, be the main phone, change number, two-step PIN | impossible | Stays in the official app |
| Google Drive chat backup | impossible | History comes from the main phone |
| Payments | impossible | |
| Unlimited old history | impossible | The main phone decides how much it shares |

## Classic YoWhatsApp options

| Option | Status |
|---|---|
| Hide blue ticks, played ticks, typing and recording, also per chat | built |
| Freeze last seen | built |
| Keep deleted messages and statuses, edit history with times and colored changes | built |
| Airplane mode for this app only | done, icon in the Teal header |
| Show blue ticks after reply | built |
| Hide the Forwarded label | built |
| Bubble, tick, icon and font styles, custom colors | built, fewer styles |
| Message scheduler, app lock, chat lock, call blocking | built |
| Hide status views | built |
| Hide the second tick | missing |
| Not see blue ticks on your own messages | built, off by default; message info still shows them |
| Hide someone's status updates completely | built, on this phone only |
| Choose the app icon and name | built, eight own icons |
| Tabs in archived chats | built, off by default |
| Floating navigation bar in one solid color | built |
| Teal theme with top tabs (`#008069`, with `#075E54` as a choice) | done |
| One options hub: grey page, white cards, live preview | done |
| Contact online toast | built, for people you pick; needs last seen not frozen |
| Message a number | built |
| Your own name in the header | built |
| Hidden chats opened from the title | built |
| Photo corners slider | built |
| Pause and speed buttons on video statuses | built, pick the speeds in settings |
| Status splitter | built, 90 seconds per part |
| Auto reply | built, once per person while it is on |
| Back up and restore chats and media in one locked file | built, without the login |
| Failed scheduled messages try again, five tries | built |
| Waiting scheduled message above the message box | built |
| Reconnect before signing out after a rejected login | built, two spaced tries |
| Report page when the app can't open | built |
| Media space by chat and by type, clear only that | built |
| Clear the media of selected messages, keep the messages | built |
| Media vault: sort, pick several, delete all, delete older than | built, works on the open folder |
| Space used by every account, clear another account's media | built |
| Leftover files removed once a day | built, only files no chat in any account uses |
| Save the current look as a named theme | built |
| Glass blur strength | built |
| Swipe a chat to pin or archive | built, off by default |
| Strip with connection and unread count | built, off by default |
| Search filters: all, messages, media | built |
| Fingerprint or PIN when opening a locked chat | built, when App Lock is on |
| Your own photo for a chat, sound per chat, nicknames for group members | built, stay on the phone |
| Named sticker packs | built |
| Emoji search by meaning, 7 languages | built |
| Home screen widget with the newest chats | built, no locked or archived chats |
| Message box styles | missing |
| Always online, mass sending above WhatsApp's limits | left out on purpose: raises the ban risk |

Where the look came from: YoWhatsApp 9.62, run offline without an account, showed the options hub
and its Privacy, Themes, Universal, Styles, Home, Header, Rows, Conversation, Action bar, Bubbles,
Entry and About pages live, and the header through its own preview. The home screen, the chat screen
and the plus button sit behind login, so those follow its layout files and old videos.

## Kept as is

Every upstream rate limit, cooldown and unknown-number warning stays on. See `ARCHITECTURE.md`.
