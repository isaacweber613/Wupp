<div align="center">

<img src="app/src/main/res/drawable/wupp_logo.png" alt="Tealo app icon" width="112" />

# Tealo

An open-source Android app that links to your WhatsApp account as a second device.

[Download](https://github.com/isaacweber613/Wupp/releases/latest) · [What works](docs/PARITY.md) · [Changes](CHANGELOG.md)

</div>

> [!NOTE]
> Tealo is an unofficial personal fork of [Wupp](https://github.com/hanzalaramz/Wupp) by hanzalaramz, made from its last MIT-licensed version (`731dc64`). For the official Wupp, use that link. Tealo is not affiliated with Wupp, WhatsApp, Meta or YoWhatsApp.

## What it is

You keep the official WhatsApp app on your phone and link Tealo to it, the same way you link WhatsApp Web. It has a familiar chat layout, plus privacy options: hide blue ticks, typing and last seen, keep deleted messages, lock the app or a single chat.

- [docs/PARITY.md](docs/PARITY.md) lists every feature, what is missing, and what a linked device can't do.
- It needs Android 8.0 or newer.
- It installs beside the official app and beside Wupp.

## Before you use it

Linking an unofficial app is against WhatsApp's terms, and WhatsApp can limit or ban an account for it. The app keeps Wupp's limits on how fast it sends and asks for things, which lowers that risk but doesn't remove it.

## Build it

You need JDK 21, the Android SDK with NDK 27, and Rust with the `aarch64-linux-android` target. [ARCHITECTURE.md](ARCHITECTURE.md) explains the parts, and [.github/workflows/ci.yml](.github/workflows/ci.yml) has the exact build steps.

To look at the screens without an account, start a debug build with the boolean extra `demo_ui` set to true.

## Credits and license

MIT, see [LICENSE](LICENSE). Almost all of the app is the work of hanzalaramz and the Wupp contributors. Ideas for backup, retries and other extras come from [whatsapp-companion](https://github.com/mohammedayman-dev/whatsapp-companion) (MIT, Copyright (c) 2026 Wupp Contributors). The engine is [whatsapp-rust](https://github.com/oxidezap/whatsapp-rust). The Tealo icon and the chat background drawings were made for this fork.
