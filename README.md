# BlueOS

**English** | [Русский](README.ru.md) · [Website](https://m89wppy.github.io/BlueOS/) · [Telegram](https://t.me/BlueOSfirmware)

A fan-made Android 17 ROM inspired by **Blue Archive**, built on **LineageOS 24.0** with Google Play included. Developed primarily on the **Google Pixel 6a**, with ports for several other phones and a TrebleDroid GSI.

<table>
<tr>
<td align="center" width="33%"><img src="docs/screenshots/home-chibi.jpg" alt="3D chibi and widgets"><br><sub>3D chibi and widgets</sub></td>
<td align="center" width="33%"><img src="docs/screenshots/lobby.jpg" alt="Lock-screen lobby"><br><sub>Lock-screen lobby</sub></td>
<td align="center" width="33%"><img src="docs/screenshots/lock-moe.jpg" alt="Moe clock"><br><sub>Moe clock</sub></td>
</tr>
</table>

<sub>Captured on a Pixel 6a. Characters, scenes, and custom wallpapers are imported separately.</sub>

## Download

| Device | Release | Guide |
| --- | --- | --- |
| **Google Pixel 6a** (`bluejay`) | [BlueOS 1.1](https://github.com/m89wppy/BlueOS/releases/tag/v1.1-bluejay) | [Install](docs/install/INSTALL.md) |
| **Google Pixel 6** (`oriole`) | [BlueOS 1.0](https://github.com/m89wppy/BlueOS/releases/tag/v1.0-oriole) | [Install](docs/install/INSTALL-Pixel6.md) |
| **Samsung Galaxy S20 FE Snapdragon** (`r8q`) | [BlueOS 1.0](https://github.com/m89wppy/BlueOS/releases/tag/v1.0-r8q) | [Install](docs/install/INSTALL-S20FE.md) |
| **Xiaomi Redmi Note 8 / 8T** (`ginkgo`, `willow`) | [BlueOS 1.0](https://github.com/m89wppy/BlueOS/releases/tag/v1.0-ginkgo) | [Install](docs/install/INSTALL-RedmiNote8.md) |
| **Xiaomi 12 Pro** (`zeus`) | [BlueOS 1.0](https://github.com/m89wppy/BlueOS/releases/tag/v1.0-zeus) | [Install](docs/install/INSTALL-Xiaomi12Pro.md) |
| **TrebleDroid GSI** (`arm64_bvN4`) | [BlueOS 1.1](https://github.com/m89wppy/BlueOS/releases/tag/v1.1-gsi-treble) | [DSU guide](docs/install/GSI.md) |
| **POCO X3 Pro** (`vayu`, `bhima`) | [BlueOS 0.9.0](https://github.com/m89wppy/BlueOS/releases/tag/v0.9.0-vayu) | [Install](docs/install/INSTALL-POCOX3Pro.md) |
| **Xiaomi Mi 9 Transparent Edition** (`cepheus`) | [BlueOS 0.9.0](https://github.com/m89wppy/BlueOS/releases/tag/v0.9.0-cepheus) | [Install](docs/install/INSTALL-Mi9.md) |
| **OnePlus 9 Pro** (`lemonadep`) | [BlueOS 0.9.0](https://github.com/m89wppy/BlueOS/releases/tag/v0.9.0-lemonadep) | [Install](docs/install/INSTALL-OnePlus9Pro.md) |
| **Google Pixel 6 Pro** (`raven`) | [BlueOS 0.8.1](https://github.com/m89wppy/BlueOS/releases/tag/v0.8.1-raven) | [Install](docs/install/INSTALL-Pixel6Pro.md) |

Back up your data before flashing — unlocking the bootloader and formatting wipe the phone. GSI compatibility varies by device.

## What's new in 1.1

BlueOS 1.1 introduces **Blue-chan** (BlueOS's own original mascot with 7-language voices and full voice assistant support), **Fastfetch 2.0** and new custom lock-screen clocks, a redesigned **Dynamic Island 1.1**, original **iOS & One UI** app transition animations, a full **HSV color picker**, and a searchable/sortable **Character Assets** picker.

- **Blue-chan (original BlueOS mascot):** bundled Spine model and 7-language voices (`ru`, `en`, `es`, `zh`, `ja`, `ko`, `hi`), dedicated widget, full voice assistant support (wake phrases, dedicated voice/prompt settings, live lip-sync), and smart character widget text layout.
- **Fastfetch 2.0 & new lock-screen clocks:** unified Fastfetch clock (11 layouts, 10 themes, 9 frames, 9 digit styles, firm BlueOS vector/ASCII/pixel logos & Arona/Plana/Blue-chan ASCII art with Edge/Window/Fade framing), plus **Schale HUD** and **7×9 Dot Matrix** clocks and fixed lock-screen preview.
- **Dynamic Island 1.1:** redesigned Timer, Stopwatch, Call, and Screen Record cards matching Music, liquid source switching, app-to-island close animation with absorb bounce, widget-grade 32-band equalizers, seamless marquee, and DeskClock foreground timer/stopwatch stability.
- **Original app animations (iOS & One UI):** clean ground-up BlueOS One UI and Apple-spring iOS app open/close animations with seamless 2-layer Gaussian blur, swipe momentum inheritance, continuous squircle corners, and zero third-party ROM animation code (stock Android remains untouched as an option).
- **Customization & polish:** full 2D HSV custom color picker with live before/after preview, live Light/Dark & palette refresh for home folders, searchable/filterable/sortable Character Assets import/delete picker (7 categories, 6 sort modes), and fixed Wallpaper & Style opening animation.

<details>
<summary>What's new in 1.0.1</summary>

BlueOS 1.0.1 expands the voice assistant, brings 5 new languages, adds custom nicknames and separate Arona/Plana widgets, speeds up Dynamic Island adaptive colors, and fixes System Update local/OTA installs and 1.0 visual bugs.

- **Voice assistant overhaul:** 26 LLM providers (popular, global, Russian, and local) with searchable pickers, connection test, fixed OpenRouter, LAN HTTP and optional API key for local/custom APIs, plus Android TTS / offline Vosk dictation / text-only mode without ElevenLabs; role & custom system prompt templates; quick command/routine chips; 7 assistant languages and custom wake phrases per character; offline Vosk speech model import/download.
- **5 new UI languages (7 total):** Simplified Chinese (`zh-CN`), Korean (`ko`), Japanese (`ja`), Hindi (`hi`), and Spanish (`es`), alongside Russian and English — across UI, settings, widgets, assistant, and character replies.
- **Custom nickname instead of “Sensei”:** optional setting in BlueOS settings (Character & Clock) across the lock screen, widgets, character chips, assistant, shutdown screen, and System Update.
- **Independent Arona & Plana widgets:** dedicated **Arona** and **Plana** widgets usable side by side on the home screen, plus per-widget Material 3 Expressive controls on the Character widget.
- **Faster Dynamic Island colors & cleaner Settings:** quicker dynamic color adaptation in Dynamic Island, BlueOS Settings reorganized into 4 categories with a direct Voice Assistant entry.
- **Fixes:** fixed Local Update & OTA downloads in System Update (`init.lineage-updater.rc`) and removed Updater SELinux log spam; fixed black wallpaper preview on first install, wallpaper equalizer landscape-exit artifacts, and equalizer freezing after audio stops.

</details>

<details>
<summary>Full 1.0 feature overview</summary>

### Dynamic Island

- Shows music, timers, stopwatch, screen recording, and active calls in a capsule around the front camera. Swipe or tap tabs in the expanded card to switch between them.
- Expanded card controls for playback, timers (pause, resume, +1 min), stopwatch, stopping recordings, and active calls.
- Supports widget style, OLED black, manual or dynamic colors, album-art tinting, and six music visualizers.
- Per-screen options for lock screen, notification shade, Quick Settings, landscape, auto-hide, and Lobby. Hides on AOD and replaces duplicate system chips.
- Dismiss with a swipe up, long press, double tap, or close button; tap around the camera to bring it back while tasks keep running.

### Gestures, windows & home screen

- Edge app sidebar on either side of the screen: tap to open full screen, or hold/drag toward the center for a floating window. Pinned apps and look are configurable.
- Floating windows from Recents and the sidebar — move, resize, minimize, maximize, or close.
- Hold the Back gesture to open a three-slot fan menu (flashlight, screenshot, floating window, sidebar, Home, notes); a short swipe works normally.
- Resizable folders and icons on the home screen (with reset to `1×1`), direct launch from visible folder slots, choice of system or smooth app transitions, and fixes for folder clipping and themed icons.
- Multi-select on the home screen to move, distribute, remove, or uninstall icons as a group.
- Custom icon corner radius, separate blur and outline for icons and folders, optional widget style for context menus and volume panels, and BlueOS widgets grouped under the BlueOS logo (the old Gifts widget was removed).

### Settings, wallpaper & colors

- Dedicated BlueOS section in system Settings with grouped categories and search.
- Three live previews in Wallpaper & style (Lobby, lock screen, home screen) reflecting active clocks, characters, chibis, weather, visualizers, and Dynamic Island.
- Shared background and accent colors across widget-styled surfaces, separate colors for clock hours/minutes/halo, and screen-adaptive tinting for the island, sidebar, and fan menu.
- Individual colors for clouds/fog, sun rays, rain, and snow (or automatic), plus region deletion moved next to the preview in the wallpaper jelly editor.
- Export and restore BlueOS settings as JSON (wallpapers and character files are imported separately).

### Arona, Plana, chibis & boot animation

- Character volume can follow the ringer or be set independently in the mixer (works in silent mode too), with reactions for plugging in, 100% charge, and ≤15% battery.
- Material 3 Expressive pickers for characters, chibis, and Lobbies with search, sorting, voice/music tags, bulk or single import/removal, and automatic boot-ending detection.
- 3D chibi fixes: consistent model scale and ground contact, fixed missing textures/parts and glitched clips, per-page speech bubbles, and support for standing on large folders.
- Optional full-color boot animation ending with Arona or Plana imported from a character ZIP.
- Restored the stock fingerprint icon (experimental Halo and Tab icons were removed). Face unlock opens Android's built-in setup where the hardware supports it (not on Pixel 6a).

### Voice assistant

- Voice and text chat with Arona and Plana with selectable voices, speaking styles, expressions, and lip sync. Local Russian wake phrases (**“Окей, Арона”** / **“Окей, Плана”**) work on the unlocked home screen with hands-free follow-ups.
- ElevenLabs for speech recognition and TTS; DeepSeek, Lebrel, AgentRouter, OpenCode Go, or any compatible custom API for chat; built-in search, SearXNG, Tavily, or Brave Search.
- Commands for alarms, timers, stopwatch, media playback and sleep timer, launching apps, brightness, volume, flashlight, Do Not Disturb, and phone/Bluetooth earbud battery.
- Calendar events, time and location reminders, text notes, PDF search in Downloads, confirmed calls, SMS/Telegram drafts, explaining text on screen, saving links/events, and saved multi-step routines.

### Updates & performance

- Restyled System Update screen with Arona and Plana status lines; devices without an OTA feed now show "no updates available" instead of a server error.
- Cut redundant redraws and per-frame work across Dynamic Island, blur, weather, visualizers, widgets, and the 3D chibi engine, and fixed chibi engine cleanup.

</details>

## Character files

No Blue Archive models, voices, music, or wallpapers are shipped in the source or builds. You can import your own files right on the phone via **Wallpaper & style → Character → Add character files** — see [docs/ASSETS.md](docs/ASSETS.md), or check the [Telegram channel](https://t.me/BlueOSfirmware) for ready-to-import packs.

BlueOS is an unofficial fan project and is not affiliated with Nexon, Yostar, or NEXON Games.

## Building & porting

- [Build guide](docs/BUILDING.md) and [porting guide](docs/PORTING.md)
- [Guide for AI coding agents](AGENTS.md)
- [1.1 release tree](https://github.com/m89wppy/BlueOS/tree/v1.1-bluejay) · [Acknowledgements](docs/THANKS.md)

**Repository layout**
- `config/blueos.mk` — hooks BlueOS into a LineageOS build (one line in `vendor/extra/product.mk`).
- `patches/<project>/*.patch` — patches over LineageOS/AOSP (SystemUI, Launcher3, ThemePicker, Settings, DeskClock, Etar, Glimpse, Updater, recovery); applied automatically by `source build/envsetup.sh`.
- `libs/arona` — shared library for settings, color roles, motion, weather, characters, and Lobbies.
- `ports/` — device-specific porting notes and fixes.
- `overlay/`, `fonts/`, `media/`, `prebuilts/` (Spine runtime, offline wake-word model), `sepolicy/`, `tools/`, `updates/`.

## License

- BlueOS's own code and media (© 2026 m89wppy) are licensed under Apache 2.0 with an attribution condition ([LICENSE](LICENSE)): if you redistribute BlueOS or a fork/port based on it, keep [NOTICE](NOTICE) and credit **BlueOS by m89wppy** with a link to [github.com/m89wppy/BlueOS](https://github.com/m89wppy/BlueOS). Personal use on your own phone requires nothing.
- Modified LineageOS/AOSP code stays under Apache 2.0; bundled fonts use SIL OFL (`OFL.txt`); Moe clock digits come from [Moe-Counter](https://github.com/journey-ad/Moe-Counter) (MIT).
- `prebuilts/spine` uses [Spine Runtimes](https://esotericsoftware.com/spine-runtimes-license) by Esoteric Software — see [docs/NOTICE.md](docs/NOTICE.md) for third-party license details.
