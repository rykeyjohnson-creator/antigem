# Aisha Code

<p align="center">
  <img src="docs/readme/aisha-logo.png" alt="Aisha Code logo" width="180">
</p>

**Aisha Code — code, build and automate from Android.**

> Your mobile coding workspace: a real Linux terminal, editor, browser and AI agents in one app.

**Modified from AntiGem (2026-12-11)**
Copyright (C) 2026 Santosh Kurmi

## Features

- AI coding chats with Antigravity, Claude Code, OpenCode, Codex and DeepSeek Harness integrations.
- Linux terminal with Termux packages, Git, Python, Node.js and Go.
- Touch-friendly code editor with project files and Git workflows.
- Built-in browser for previews and agent-controlled web tasks.
- Notes, files, themes, widgets, shortcuts and floating chat.
- Voice controls through Jarvis, plus teams and background tasks.
- Plugins, skills, MCP tools and mini apps.
- Optional Ubuntu chroot and Linux desktop support on compatible rooted devices.

## Screenshots

Add Aisha Code screenshots here:

<!-- screenshot: home screen -->
<!-- screenshot: coding chat -->
<!-- screenshot: terminal -->
<!-- screenshot: browser preview -->

## Install

Download the latest debug APK from the repository's [Actions artifacts](https://github.com/rykeyjohnson-creator/antigem/actions).
Open the downloaded APK on Android and allow installation from this source when Android asks.

The release application ID is `ai.aishaai`. Debug builds use `ai.aishadv`, so both can be installed separately.

## Build from source

Requirements: JDK 21, Android SDK API 36, Android NDK `27.1.12297006`, and Go 1.26.5 or newer.

```bash
git clone --branch aisha --recurse-submodules https://github.com/rykeyjohnson-creator/antigem.git
cd antigem
./gradlew assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/`.

## Attribution and license

Aisha Code is licensed under [GNU GPL-3.0](LICENSE). The original `LICENSE`, copyright notices and third-party
licenses remain unchanged. This project was **Modified from AntiGem (2026-12-11)**.
