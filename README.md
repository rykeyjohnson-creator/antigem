<div align="center">

<img src="docs/readme/icon.svg" alt="Aisha Code app icon" width="112">

**Modified from AntiGem on 2026-12-11.**
# Aisha Code

*A gem that defies gravity. A full coding environment, light enough to carry in your pocket.*

**An AI coding workspace for Android: Antigravity, Claude Code, OpenCode, Codex and DeepSeek Harness agents, a real Linux terminal, a code editor and a browser the agent can control, all in one app.**

[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Go](https://img.shields.io/badge/Bridge-Go-00ADD8?style=flat-square&logo=go&logoColor=white)](https://go.dev)
[![License](https://img.shields.io/badge/License-GPLv3-blue?style=flat-square)](LICENSE)
[![Releases](https://img.shields.io/github/v/release/antigem/antigem?style=flat-square&label=Download)]()

[Download]() · [Website]() · [Docs & guides]() · [Changelog](CHANGELOG.md) · [Aisha Code for PC](https://github.com/antigem/antigem_for_pc) · [Plugin SDK](extension_docs/README.md) · [Discord]() · [WhatsApp community]() · [Donate]()

<br>

[![Join the Aisha Code Discord](https://img.shields.io/badge/Join%20the%20Aisha Code%20Discord-5865F2?style=for-the-badge&logo=discord&logoColor=white)]()

**Get help, share what you build, request features and hear about new releases first.**

<br>

<img src="docs/readme/hero.webp" alt="Aisha Code on a phone: code editor, live browser preview, Claude Code chat, Linux terminal and model picker" width="100%">

</div>

---

## See it in action

<div align="center">

A full tour on a real phone: launch, chats, settings and themes, then Claude Code builds an animated solar system from one prompt, and it runs in the app's own terminal and browser. Real recording, sped up.

<video src="https://github.com/user-attachments/assets/821731b9-9713-4988-b358-09dc62aef006" width="360" controls autoplay loop muted playsinline></video>

</div>

---

## Screenshots

<table>
  <tr>
    <td colspan="4" align="center"><b>🤖 Agents that actually code</b></td>
  </tr>
  <tr>
    <td align="center" width="25%"><img src="docs/readme/screens/agent_picker.webp" alt="Pick Antigravity, Claude Code, OpenCode or Codex" width="200"><br><sub>Pick your agent</sub></td>
    <td align="center" width="25%"><img src="docs/readme/screens/chat_agent_working.webp" alt="Claude Code working: thinking, to-do list and file edits" width="200"><br><sub>Thinking, to-dos and live edits</sub></td>
    <td align="center" width="25%"><img src="docs/readme/screens/chat_agent_summary.webp" alt="Claude Code summary with token stats" width="200"><br><sub>Tool cards and token stats</sub></td>
    <td align="center" width="25%"><img src="docs/readme/screens/model_picker_usage.webp" alt="Model picker with 5-hour and weekly plan usage" width="200"><br><sub>Models and plan usage</sub></td>
  </tr>
  <tr>
    <td colspan="4" align="center"><b>🛠️ Build, run and preview on the phone</b></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/readme/screens/code_editor.webp" alt="Code editor with tabs and syntax highlighting" width="200"><br><sub>Code editor</sub></td>
    <td align="center"><img src="docs/readme/screens/terminal_fastfetch.webp" alt="Linux terminal running fastfetch and a web server" width="200"><br><sub>Real Linux terminal</sub></td>
    <td align="center"><img src="docs/readme/screens/browser_live_preview.webp" alt="Built-in browser previewing the app the agent built" width="200"><br><sub>Live preview in the browser</sub></td>
    <td align="center"><img src="docs/readme/screens/solar_system.webp" alt="Animated solar system the agent built from one prompt" width="200"><br><sub>Built from one prompt</sub></td>
  </tr>
  <tr>
    <td colspan="4" align="center"><b>⚙️ Make it yours</b></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/readme/screens/themes_light.webp" alt="Theme gallery with light and dark themes" width="200"><br><sub>Light and dark themes</sub></td>
    <td align="center"><img src="docs/readme/screens/settings.webp" alt="Settings" width="200"><br><sub>Settings</sub></td>
    <td align="center"><img src="docs/readme/screens/mcp_presets.webp" alt="One-tap MCP server presets" width="200"><br><sub>One-tap MCP servers</sub></td>
    <td align="center"><img src="docs/readme/screens/jarvis_settings.webp" alt="Jarvis voice assistant settings" width="200"><br><sub>Jarvis voice assistant</sub></td>
  </tr>
</table>

---

## What you get

A short tour of everything in the app. Every title opens its full guide on the [website](). For AI tools, the whole documentation is also one text file: [llms-full.txt]() (index: [llms.txt]()).

### Five coding agents

Each one is the real CLI of its maker, running in the app's Linux environment. The app reads their structured output, so replies, approvals, questions, subagents and diffs show up as a proper chat, not terminal text. Turn on any of them in **Settings → Agents**.

| Agent | In short |
| :--- | :--- |
| [**Antigravity**]() | Google's `agy` CLI on your Google plan: live quota, security presets and cloud agents. |
| [**Claude Code**]() | Anthropic's `claude` CLI: your Claude plan or Console account, or OpenRouter, Kimi, DeepSeek and GLM with your own key. |
| [**OpenCode**]() | The open-source agent: 200+ providers, local models with Ollama or LM Studio, and free models with no account. |
| [**Codex**]() | OpenAI's `codex` CLI with your ChatGPT account: plan mode, `/review` and queued messages. |
| [**DeepSeek Harness**]() | DeepSeek's `dsh`: 24 built-in providers or your own OpenAI, Anthropic or Gemini endpoint. In the normal (arm64) app for now. |

- [**Bring your own models**](): use other providers, local models and free models with your own keys.
- [**On-device models**](): chat offline with a model that runs on the phone's GPU.

### Chat and voice

- [**Chat**](): streaming replies, tool cards with diffs, approvals, plan mode, subagents, images, costs and slash commands.
- [**Jarvis**](): use the whole app by voice and hand over long tasks, even with the screen off.
- [**Teams**](): AI members you work with like colleagues, each with a role, a memory and their own agent.
- [**Global context**]() and [**agent memory**](): standing instructions and memory shared by every agent.

### Build on the phone

- [**Linux terminal**](): Termux packages with `pkg`, Python, Node, Git and Go. No root and no proot.
- [**Code editor and Git**](): a touch-friendly editor, diffs, commit, pull and push, plus [GitHub]() sign-in.
- [**Browser**](): preview your site, let the agent click around, or drive it with Playwright and Puppeteer.
- [**Build Android apps**](): Kotlin / Compose, Flutter and React Native, built on the phone.
- [**Ubuntu chroot**](): on rooted phones, a real Ubuntu with `apt`, `glibc` and `sudo` at full speed.
- [**Linux desktop**](): XFCE or LXQt and Linux GUI apps through Termux:X11.
- [**Checkpoints**](): a hidden copy of the project before every message, to undo what an agent did.

### Tools for your agents

- [**Built-in MCP servers**](): one tap gives every agent the browser, the terminal, your phone, your notes, themes, pets and more.
- [**Plugins**]() and [**skills**](): add tools and know-how to the agents, from a ZIP or a GitHub repository ([Plugin SDK](extension_docs/README.md)).
- [**Mini apps**](): small apps that run like real Android apps, from the store or built by an agent.
- [**Reverse engineering**](): REA lets agents unpack APKs and dig into Flutter, React Native and native code.
- [**Android automation**](): agents tap, type and read the phone, or use apps on a hidden virtual screen (beta).
- [**Network Interceptor**](): see, edit and replay what the apps on your phone send, and let agents read the traffic.

### Your phone, your way

- [**Themes**](): light, dark and custom themes, with drawn wallpapers or your own picture.
- [**Pets**](): Gemmy and friends show which chats need you, even over other apps, with more in the Pet Store.
- [**Floating chat**](): chat and keep notes on top of any other app.
- [**Home screen**](): widgets for chats and scripts, any chat as an icon, and your files in other apps.
- [**Private Space**](): passwords, API keys and 2FA codes, encrypted and out of reach of the agents.
- [**Your language**](): languages made by the community, or let an agent translate the app.
- [**Notes and files**](): notes, to-dos and a file manager, also open to the agents.
- [**Backups**]() and [**data protection**](): back up the environment, projects and chats, and guard against an accidental uninstall.

### Run the agents elsewhere

- [**Connect to PC**](): use the agents on your PC from the phone, with [Aisha Code for PC](https://github.com/antigem/antigem_for_pc) (a VS Code extension, or in your browser without VS Code). Same chats on both.
- [**Server mode**](): run the agents on your own VPS, so they keep working while the phone sleeps. Full guide: [docs/remote-server.md](docs/remote-server.md).
- **Cloud agents**: run [Antigravity]() chats on a Google cloud machine.

> [!CAUTION]
> A server on the internet is a target. Before you put the bridge on one, read the security part of the [server guide](docs/remote-server.md) and test your protections yourself.

---

## Download

Get the latest APK from [Releases](). [Which APK to pick](), and [how to install it](). Coming from the old `com.termux` build? See [Moving from the old app]().

**Termux inside, not a Termux fork.** The app is written from scratch and uses Termux's terminal libraries, bootstrap and packages. It installs as `com.sanjeev.aisha.code` next to the Termux app, and rewrites each package for its own path instead of using proot, so everything runs at full speed. The common `termux-*` commands are built in; for the rest, install Aisha Code's [Termux:API](https://github.com/antigem/termux-api/releases) and [Termux:X11](https://github.com/antigem/termux-x11/releases/latest) companions ([details]()).

---

## How it works

The app talks to a local Go server, the bridge, which starts the agents and relays their work. More on the website: [How it works]().

```
┌──────────────────────────────────────────────────────────────────────────┐
│                           Aisha Code Android app                            │
│         Compose UI · terminal · editor · browser · MCPs · Jarvis         │
└───────────────────────┬─────────────────────────────────┬────────────────┘
                        │ HTTP / WebSocket                │ HTTP / WS
                        │ localhost:1234                  │ localhost:1235
┌───────────────────────┴────────────────────────┐   ┌────┴────────────────┐
│              agy_ide_bridge (Go)               │   │   Antigravity hub   │
│      Git · files · plugins · agent relays      ├──►│      agy --hub      │
│       starts and supervises every agent        ├─┐ │  (Google's agy CLI) │
└───────┬──────────────────┬──────────────────┬──┘ │ └─────────────────────┘
        │ stream-json      │ HTTP + SSE       │    └─ JSON-RPC (stdio) ─┐
        │                  │                  │ JSON-RPC (stdio)        │
┌───────┴────────┐ ┌───────┴────────┐ ┌───────┴────────┐ ┌──────────────┴─┐
│  Claude Code   │ │    OpenCode    │ │     Codex      │ │DeepSeek Harness│
│  one process   │ │   one shared   │ │   one shared   │ │   one shared   │
│    per chat    │ │ opencode serve │ │codex app-server│ │   dsh process  │
└────────────────┘ └────────────────┘ └────────────────┘ └────────────────┘
```

---

## Building from source

**Requirements:** JDK 21, the Android SDK (API 37), Android NDK 27.1.12297006 for the Termux terminal library and Go 1.26.5 or newer for the bridge.

```bash
git clone https://github.com/antigem/antigem.git
cd antigem
git submodule update --init --depth 1 termux-am termux-terminal-emulator

# Build the debug APK, or build and install it on a connected phone
./gradlew assembleDebug
./gradlew installDebug

# x86_64 instead of arm64
./gradlew assembleDebug -Pabi=x86_64
```

The APK is written to `app/build/outputs/apk/debug/`. The arm64 debug build is its own app, **Aisha Code Dev** (`com.sanjeev.aisha.code`), so it installs next to the release one. Debug builds include the Ubuntu chroot's bridge; a release build adds it with `-Pchroot=true`. `./scripts/build_all_apks.sh` builds and copies the APK to `output/` (`--release`, `--x86_64` and `--chroot` choose the build). The project layout and more: [Build from source]().

**Your own package name, app name or icon:** the package name must be exactly 10 characters, the length of `com.termux`, or the Linux terminal and the agents break. What to change and why: [docs/change-package-name-and-icon.md](docs/change-package-name-and-icon.md).

---

## Related projects

Aisha Code comes in parts that link to each other:

| Project | What it is | Repository |
|---|---|---|
| **Aisha Code** (Android app) | The coding agents, a Linux terminal, an editor and a browser on your phone. With **Connect to PC** it also uses the agents of a PC that runs Aisha Code for VS Code. | [antigem/antigem](https://github.com/antigem/antigem) |
| **Aisha Code for PC** | The same agents and chat on your computer: a VS Code extension, or lightweight in your browser without VS Code. Its **Connect phone** lets the app on your phone use them. | [antigem/antigem_for_pc](https://github.com/antigem/antigem_for_pc) · install: [VS Code Marketplace](https://marketplace.visualstudio.com/items?itemName=santoshkurmi.antigem-vscode-extension), [Open VSX](https://open-vsx.org/extension/santoshkurmi/antigem-vscode-extension) |
| **Aisha Code Browser Bridge** (Chrome extension) | Lets agents in Aisha Code for VS Code use your real Chrome. Not needed by the Android app, which has its own browser. | [antigem/antigem-browser-extension](https://github.com/antigem/antigem-browser-extension) · not in the Chrome Web Store yet: installed with *Load unpacked* from Aisha Code for VS Code |
| **Aisha Code Languages** | The app's translations, made by the people who use it and downloaded from **Settings → Language → Get more languages** (the app ships only English). Also the step-by-step guide to adding or improving a language, the file format and the check every translation passes. | [antigem/antigem_languages](https://github.com/antigem/antigem_languages) |
| **Aisha Code mini apps** | The official mini apps (Habits, Pocket Notes, Sky, Gallery, Focus, Dev Toolbox, Explorer, Showcase), installed from **Mini Apps → Get apps**. Also the guide to building and publishing your own: real app sources using every SDK feature, signed `.agapp` packages, the catalog format and the `agapp.mjs publish` tool. | [antigem/antigem_mini_apps](https://github.com/antigem/antigem_mini_apps) |

---

## Contributing

Issues, ideas and pull requests are welcome. Before you open an issue, read the [issue guide](ISSUE_GUIDE.md). Before you write code, read [CONTRIBUTING.md](CONTRIBUTING.md): every pull request needs an issue that a maintainer approved first. **Translations** go to [Aisha Code Languages](https://github.com/antigem/antigem_languages): its README shows how to add or update a language, with or without git. For help, join the [Discord server]() or the [WhatsApp community](?s=cl&p=a&mlu=4&ilr=4).

**Docs and guides:** the user guide lives on the [website](): how to install and set up Aisha Code, every screen and setting, the agents, MCP, plugins, mini apps, how-to guides and troubleshooting. Its source is a separate repository, [antigem/antigem_website](https://github.com/antigem/antigem_website). The docs are new and need improvement: if you figured something out, found a page that's wrong or unclear, or want to add a guide or screenshots, please contribute there (every docs page has an **Edit this page on GitHub** link).

## Privacy

Versions before **2.0.8-beta.2** used [TelemetryDeck](https://telemetrydeck.com) to count installs and updates (never chats, prompts, code, files, account emails or API keys). From **2.0.8-beta.2** on it is removed: the app has no analytics or tracking at all and sends nothing about you or how you use it.

Why? Honestly, you showed up too fast. So many of you installed Aisha Code that the monthly limit of the analytics plan was used up within a few days, and the bigger plan costs more than the maintainer's monthly momo budget 🥟. So we stopped counting you and decided to just be happy you're here.

## Support Aisha Code

Aisha Code is free, open-source, has no ads and no tracking. It runs on tea, late nights, help from kind [contributors](https://github.com/antigem/antigem/graphs/contributors), and an alarming amount of electricity. Agents don't run on air — they run on electricity, and electricity (and momos) run on money.

If Aisha Code has saved you some time, rescued you from a laptop-less emergency, or just made coding on your phone feel unfairly cool, you can help restore the maintainer's momo budget:

[![Buy Me a Momo](https://img.shields.io/badge/Buy%20Me%20a%20Momo-%F0%9F%A5%9F%20buymemomo.com%2Fantigem-FF6B8A?style=for-the-badge)]()

**Broke too?** Totally fair. Starring the repo, telling a friend about Aisha Code, or reporting a bug helps just as much — no momos were harmed in this decision.

## Disclaimer

Aisha Code is an independent project. It is not affiliated with, endorsed by or sponsored by Google, Anthropic, OpenAI, OpenCode, DeepSeek or any other AI provider. Antigravity, Claude, Claude Code, Codex, DeepSeek and other product names are trademarks of their owners and are used here only to say which tools the app works with.

Aisha Code does not include these tools. You install each one from its official source and sign in with that tool's own login, and the app gives you an interface on top of it. Your use of each tool and account is covered by that provider's own terms, the same as when you use the tool from a terminal.

Aisha Code is free software, provided as is, without warranty, as described in the [license](LICENSE).

## License

Copyright (C) 2026 Santosh Kurmi. Licensed under the [GNU General Public License v3.0](LICENSE) or any later version.
