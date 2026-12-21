# Brand & GPL-3.0 Compliance Audit

Audit of `/data/user/0/ai.antigem/files/home/projects/antigem` for all occurrences of **AntiGem** / **antigem** / **Jarvis**, logos/icons, and upstream URLs, followed by all **GPL-3.0** notices that must remain intact.

---

## Part 1: Brand, Logo/Icon & Upstream URL Occurrences

### 1.1 Manifest & Gradle Build Files
- **`app/src/main/AndroidManifest.xml`**:
  - `.antigem` and `.jsonl.antigem` file-extension `<intent-filter>` patterns (lines 101–111, 146).
  - `JarvisService`, `JarvisTileService` (`android:label="Aisha"`, `android:icon="@drawable/ic_jarvis_mic"`), `JarvisTalkActivity` (lines 374–378, 408–428).
  - `application/vnd.antigem.agapp` MIME type (line 620) and `antigem-miniapp://app/...` deep-link scheme (line 687).
  - `ManageSpaceActivity` hardcoded `android:label="AntiGem Space Manager"` (line 741).
  - Comments referencing `AntiGem` and `antigem://` (lines 211–212, 452–453, 476–477, 578, 598, 604–605, 614, 710).
- **`app/build.gradle.kts`**:
  - `namespace = "ai.aishaai"`, `applicationId = "ai.aishaai"`, debug `applicationId = "ai.aishacd"` (comments still mention `AntiGem`, `ai.aishadv`, `AntiGem-v<version>-chroot.apk`, `AntiGem Beta`, `AntiGem Dev` at lines 121, 180, 193, 206, 231, 1239–1240).
  - `netcapUrl = "https://github.com/antigem/antigem/releases/download/netcap-v$netcapVersion/netcap-$netcapVersion-android-$netcapArch.xz"` (line 154).
  - `signingConfigs.release.keyAlias = "antigem"` (line 200).
  - Go build ldflags `-X antigem/netcap/cli.Version=...` (line 516); test/lint exclusion `**/.antigem-state/**` (line 650).
  - `GenerateSettingsIndexTask` `jarvis` field/key (lines 989, 1000, 1046, 1080, 1093–1094, 1097).
- **`settings.gradle.kts`**: `rootProject.name = "Aisha Code"` (line 33); comment referencing `AntiGem` (line 35).
- **`app/proguard-rules.pro`**: Comments referencing `AntiGem` (lines 1, 109).
- **`netcap/testapp/build.gradle.kts`** & **`netcap/testapp/settings.gradle.kts`**: Comments referencing `AntiGem`.

### 1.2 Resources (`values*`, `xml*`, `assets/i18n/en.json`)
- **`app/src/main/res/values/strings.xml`**:
  - `app_name` = `Aisha Code` (line 2)
  - `anti_term_name` = `AntiTerm` (line 3)
  - `termux_name` = `Termux` (line 5)
  - `Aisha Android Automation`, `Aisha script`, `Aisha scripts` (lines 6–7, 24–25)
- **`app/src/beta/res/values/strings.xml`** & **`app/src/debug/res/values/strings.xml`**: `app_name` = `Aisha Code` (stale comments in `src/debug/` mention `ai.aishadv`).
- **`app/src/main/res/xml/file_paths.xml`**: `<root-path name="chroot" path="data/local/antigem" />` (line 13).
- **`app/src/main/assets/i18n/en.json`**:
  - **166 keys** contain `antigem` in the key path (e.g., `crash.activity.oopsAntigemTrippedOverSomething`, `settings.updateSettings.antigemChecksDescribeInTheBackground`, `updater.updateCheckWorker.notifiesWhenANewAntigemVersion`).
  - **19 string values** contain `antigem` (e.g., `jarvis.settings.eGCallMeSantoshReply`, `ide.screen.savedIntoAntigemRunJsonIn`, `settings.language.antigemLanguageIdJson`, `x11.desktopManager.findingTheLatestCompanionAntigemPackage`, `netcap.cert.step3`, `codex.providers.officialClientNote`).
  - **569 keys** contain `jarvis` (`jarvis.*`), and **1 string value** (`jarvis.controller.jarvisAppToolsJarvisMcpAre`) references `jarvis_mcp`.

### 1.3 Drawables, Icons, Mipmaps, Logos & Splash
- **Launcher & Adaptive Icons (Aisha-branded):**
  - `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`, `ic_launcher_round.xml`
  - `app/src/main/res/mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/ic_launcher.png`, `ic_launcher_round.png`
  - `app/src/main/res/drawable/aisha_logo.png`
  - `app/src/main/res/drawable/ic_launcher_foreground.xml`, `ic_launcher_background.xml` (Aisha "Prism")
  - Classic Termux launcher alias: `app/src/main/res/mipmap-anydpi-v26/ic_termux_launcher{,_round}.xml`, `app/src/main/res/mipmap/ic_termux_launcher{,_round}.xml`, `app/src/main/res/drawable/ic_termux_{foreground,background}.xml`
- **Splash & Notification:**
  - `app/src/main/res/drawable/splash_background.xml`, `splash_wordmark.xml` (`"AISHA"`), `splash_prism_animated.xml`, `values/splash_colors.xml`, `interpolator/splash_{ease,soft}.xml`
  - `app/src/main/res/drawable/ic_notif_aisha.xml`, `ic_notif_attention.xml`
- **Jarvis-named Drawables:**
  - `app/src/main/res/drawable/ic_jarvis_mic.xml`
  - `app/src/main/res/drawable/ic_shortcut_jarvis.xml`
- **Docs/README Images:** `docs/readme/aisha-logo.png`, `docs/readme/hero.webp`, `docs/readme/icon.svg`, `docs/readme/screens/`.

### 1.4 Updater & `version.json`
- **`version.json`**: Stable (`version_code: 161`, `version_name: "2.0.8"`) and beta (`version_code: 172`, `version_name: "2.0.9-beta.11"`) changelogs reference `AntiGem`, `ai.antigem`, and `Jarvis` (lines 11, 15, 17, 20, 32, 35, 36, 39).
- **`app/src/main/java/ai/aishaai/data/updater/AppUpdateManager.kt`**:
  - `DEFAULT_VERSION_URL = ""` (line 22) and `apkUrl(...) = ""` (lines 201–202) are blanked out.
  - `User-Agent` is `"aisha-Updater/${BuildConfig.VERSION_NAME}"` (lines 120, 209, 226, 257).
- **`app/src/main/java/ai/aishaai/data/updater/UpdateCheckWorker.kt`** & **`app/src/main/java/ai/aishaai/ui/settings/UpdateSettingsScreen.kt`**: Use `L.*` keys containing `Antigem`.

### 1.5 Crash Reporting & Hardcoded Upstream GitHub / Hugging Face URLs
- **`app/src/main/java/ai/aishaai/crash/CrashActivity.kt`**: `ISSUES_URL = ""` (line 158, blanked out); uses `L.crash.activity.oopsAntigemTrippedOverSomething` (line 193).
- **Hardcoded Upstream URLs in Kotlin / Gradle:**
  - `app/build.gradle.kts:154`: `https://github.com/antigem/antigem/releases/download/netcap-v...`
  - `app/src/main/java/ai/aishaai/data/local/LocalEnvironmentManager.kt:79, 92, 94, 95`: `https://github.com/antigem/antigem/releases/download/...`, `https://github.com/antigem/antigem/releases/tag/rootfs-v2`, `https://huggingface.co/datasets/santoshkurmi/rootfs-v2/...`
  - `app/src/main/java/ai/aishaai/data/local/chroot/ChrootInstaller.kt:96`: `PREBUILT_REPO = "antigem/antigem"`
  - `app/src/main/java/ai/aishaai/data/x11/X11DesktopManager.kt:63, 65`: `FORK_REPO = "antigem/termux-x11"`, `https://github.com/antigem/termux-x11/releases/latest/download/antigem-termux-x11-sharedUid.apk`
  - `app/src/main/java/ai/aishaai/ui/settings/SettingsDialog.kt:1851`: `https://github.com/antigem/termux-api/releases`
  - `app/src/main/java/ai/aishaai/i18n/LanguageRepo.kt:30`: `REPO = "antigem/antigem_languages"`
  - `app/src/main/java/ai/aishaai/ui/browser/PluginRepositories.kt:81–82`: `"antigem/antigem_plugins"`, `"dipeshkrydv/antigem_plugins"`
  - `app/src/main/java/ai/aishaai/ui/settings/AndroidDevScreen.kt:494`: `"antigem/antigem_plugins"`
  - `app/src/main/java/ai/aishaai/data/rea/ReaManager.kt:55`: `DEFAULT_SOURCE = "antigem/antigem_plugins@main"`
  - `app/src/main/java/ai/aishaai/data/miniapps/MiniAppStore.kt:22`: `REPO = "antigem/antigem_mini_apps"`
  - `app/src/main/java/ai/aishaai/ui/components/pet/pack/PetStore.kt:27, 29`: `DEFAULT_REPO = "antigem/antigem_pets"`, `OLD_DEFAULT_REPO = "SantoshKurmi/antigem_pets"`
  - `app/src/main/java/ai/aishaai/ui/components/pet/pack/PetMcp.kt:446`: `https://github.com/antigem/antigem_pets`

### 1.6 Documentation & GitHub Templates
- **`README.md`**: Mentions `Jarvis` (line 21), links to `https://github.com/rykeyjohnson-creator/antigem/actions` and `git clone --branch aisha ... https://github.com/rykeyjohnson-creator/antigem.git` (lines 36, 46), and notes `ai.aishadv` (line 39).
- **`CONTRIBUTING.md`** & **`ISSUE_GUIDE.md`**: Still titled/written for `AntiGem`, linking to `github.com/antigem/antigem`, `antigem_languages`, `antigem_plugins`, `antigem_mini_apps`, `antigem_pets`, `antigem/.github`, Discord, and WhatsApp.
- **`AGENTS.md`**, **`CHANGELOG.md`**, **`oops.md`**: Contain `AntiGem`/`antigem`/`Jarvis` references.
- **`.github/ISSUE_TEMPLATE/*.yml`** & **`.github/workflows/{release.yml,issue-needs-info.yml}`**: Reference `AntiGem`, `Jarvis`, `github.com/antigem/antigem`, and `AntiGem-<tag>-mapping.zip`.
- **`docs/`**, **`user_docs/`**, **`extension_docs/`**, **`mini_app_docs/`**:
  - `docs/index.html` (still branded `AntiGem`, links to `santoshkurmi.github.io/antigem/` and `github.com/santoshkurmi/antigem`, and lines 548/552 say `Apache License 2.0`).
  - `docs/jarvis.md`, `docs/chroot.md`, `docs/remote-server.md`, `docs/safety*.md`, `docs/change-package-name-and-icon.md`, `docs/network_interceptor/06-android.md`, `user_docs/11-jarvis-voice-assistant.md`, `user_docs/13-settings-reference.md`, `extension_docs/antigem-api.md`, `mini_app_docs/*`.

### 1.7 Code References (Kotlin, Go, JS, Scripts, Proto)
- **Schemes, MIME Types, Formats, Markers:** `antigem://` (`HomeLinks.kt`, `HomeLaunchActivity.kt`), `antigem-miniapp://` (`MiniAppLaunchActivity.kt`, `MiniAppActivity.kt`), `antigem-notif://` (`MiniAppNotify.kt`), `antigem-alarm://` (`MiniAppScheduler.kt`), `antigem-netcap` (`NetcapVpnService.kt`), `application/vnd.antigem.agapp` (`MiniAppSigning.kt`), `.antigem` / `.jsonl.antigem` / `"antigem_trajectory"` (`MainActivity.kt`, `ConversationShareHelper.kt`), `antigem.invalid` / `/_antigem/*` (`MiniApps.kt`, `MiniAppNet.kt`, `MiniAppFs.kt`, `MiniAppBackgroundWorker.kt`), `antigem-memory` (`AgentMemory.kt`, `MemorySync.kt`), `antigem.privatespace*` (`PrivateSpace.kt`, `SpaceCrypto.kt`), `ai.aishaai.jarvis.*` (`JarvisService.kt`, `JarvisTileService.kt`).
- **User-Agents:** `"antiGem-Go-Supervisor"` (`agy_ide_bridge/pkg/hub/manager.go:373`), `"AntiGem"` (`agy_ide_bridge/pkg/plugins/repo.go`), `"AntiGem-Troubleshoot"` (`agy_ide_bridge/pkg/handlers/debug_report.go:850`), `"AntiGemAPIs/1.0"` (`netcap/internal/apis/build.go:192`).
- **Notification Channels & Wake Locks:** `"antigem_termux_service_channel"` (`AishaService.kt`), `"antigem_bootstrap_install"` (`LocalEnvironmentManager.kt`), `"jarvis_hands_free"` & `"antigem:jarvis"` (`JarvisService.kt`), `"antigem:agy-voice-call"` (`AgyVoiceCallService.kt`).
- **SharedPreferences / Keystore / Paths:** `antigem_browser_{shortcuts,history}` (`BrowserSessionManager.kt`), `antigem_run_panel` (`RunScreen.kt`), `antigem_chroot` & `/data/local/antigem` (`ChrootManager.kt`), `antigem_private_space_*` (`SpaceHardwareKeys.kt`), `antigem_netcap*` (`NetcapCert.kt`, `NetcapRootCapture.kt`, `NetcapManager.kt`), `~/.antigem/`, `~/.antigem_bridge/`, `/opt/antigem`, `~/antigem_home`, `Download/Antigem/backups`, `antigem_vscreen` (`VScreen.kt`), `TermuxRelocation.RELEASE_PACKAGES = listOf("ai.antigem", "ai.aishaai")` (`TermuxRelocation.kt` — intentional for relocating upstream rootfs/backups).
- **Jarvis & Bridge Internals:** `app/src/main/java/ai/aishaai/data/jarvis/*`, `app/src/main/java/ai/aishaai/ui/jarvis/*`, `app/src/main/java/ai/aishaai/data/teams/JarvisTeams.kt`, `AndroidLocalBridgeServer.kt` (`jarvis_mcp`, `/jarvis`), `agy_ide_bridge/` (76 Go files), `netcap/` (`module antigem/netcap`), `app/src/main/assets/{browser-mcp,browser-runtime,miniapp-sdk,mini-apps,chroot,bin,extensions}/*`, `scripts/*`, `proto_generator/*` (`MODEL_GOOGLE_JARVIS_*`).

---

## Part 2: Notices That MUST Stay for GPL-3.0 Compliance

1. **License Files:**
   - `LICENSE` (root GNU GPL-3.0, Free Software Foundation, Inc.)
   - `termux-terminal-emulator/LICENSE.md` (GPLv3-only + Apache-2.0 notice for Jackpal/Android-Terminal-Emulator)
   - `termux-terminal-emulator/termux-shared/LICENSE.md` (GPLv3-only + MIT exception list)
   - `termux-terminal-emulator-build/LICENSE-APACHE-2.0.txt`
   - `termux-am/LICENSE` (Apache-2.0)
   - `docs/chrome_extension_api/chrome/LICENSE` (MIT, Microsoft Corporation)
2. **Bundled Third-Party & Corresponding-Source Notices (`app/src/main/assets/licenses/voicestudio/`):**
   - All 8 files (`Apache-2.0.txt`, `NOTICE.txt`, `ONNX-Runtime-MIT.txt`, `native-Corresponding-source.txt`, `native-espeak-ng-for-piper.txt`, `native-onnxruntime.txt`, `native-piper-phonemize.txt`, `native-sherpa-onnx.txt`), required for **eSpeak NG (GPL-3.0)**, VoiceStudio, sherpa-onnx, ONNX Runtime, piper-phonemize, and LAME.
   - `app/src/main/assets/eruda/LICENSE` (MIT, liriliri).
3. **Source Copyright Headers:**
   - `app/src/main/java/com/termux/view/support/PopupWindowCompatGingerbread.java` (Copyright (C) 2015 The Android Open Source Project)
   - `termux-am/app/src/main/java/com/termux/termuxam/{Am,BaseCommand,ShellCommand}.java` (Copyright 2007/2013/2015 The Android Open Source Project)
   - `termux-terminal-emulator/termux-shared/src/main/java/com/termux/shared/shell/StreamGobbler.java` (Copyright (C) 2012-2019 Jorrit "Chainfire" Jongma)
   - `termux-terminal-emulator/termux-shared/src/main/java/com/termux/shared/file/filesystem/{FileAttributes,FileKey,FilePermission,FilePermissions,FileTime,UnixConstants}.java` (Copyright Oracle and/or its affiliates — `DO NOT ALTER OR REMOVE COPYRIGHT NOTICES OR THIS FILE HEADER.`)
   - `termux-terminal-emulator/gradlew` & `gradlew.bat` (Copyright 2015 the original author or authors)
   - `docs/chrome_extension_api/chrome/index.d.ts` (Microsoft Corporation MIT copyright)
   - `scripts/render_bundle/build_render_bundle.sh` (generates `LICENSE.txt` for Mermaid MIT, TikZJax GPL-3.0+, circuitikz/chemfig/simplekv LPPL)
4. **Modification & Attribution Notices (GPL-3.0 §5a / §5c):**
   - `README.md` (lines 11–12, 55–56): `**Modified from AntiGem (2026-12-11)**`, `Copyright (C) 2026 Santosh Kurmi`, and GNU GPL-3.0 attribution.
   - `app/src/main/java/ai/aishaai/ui/settings/SettingsDialog.kt` (line 10533): In-app About notice `"Modified from AntiGem · 2026-12-11"`.
   - `CONTRIBUTING.md` (line 95): GNU GPL-3.0-or-later contribution notice.
   - Upstream Termux attributions in `app/build.gradle.kts`, `settings.gradle.kts`, `termux-terminal-emulator/`, `termux-am/`, and `app/src/main/java/com/termux/view/*`.
