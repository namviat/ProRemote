# ProRemote

**A tactile, hardware-authentic universal IR remote studio for Android.**

ProRemote turns your phone into a precision remote: a full-screen, always-on control surface for everyday use, plus a studio-grade canvas for designing your own remotes key by key, zone by zone, and signal by signal.

[![Download the latest APK](https://img.shields.io/badge/Download-Latest%20APK-F0542B?style=for-the-badge&logo=android&logoColor=white)](https://github.com/namviat/ProRemote/releases/download/latest-dev/ProRemote-latest.apk)

## Highlights

- **Always-use, full-screen remote** - opens straight into a live, bezel-free dot-grid surface with a single floating menu key.
- **Tactile Studio canvas** - drag, resize, rotate, layer, duplicate, and sculpt keys on a magnetic snap grid with smart alignment guides.
- **Multi-zone D-pads and rockers** - geometry-accurate hit testing, per-zone IR codes, press-and-hold repeat, and directional 3D tilt physics.
- **Universal IR input** - NEC hex, Pronto hex, or raw microsecond timings, plus live signal capture where hardware supports it.
- **Watch-face remote switcher** - long-press the canvas to flip through your remotes like a haptic carousel.
- **Instant auto-save** - every edit is persisted locally to DataStore; no account, no network, no manual save.
- **Per-remote hardware finishes** - matte cream, anodized silver, soft-touch black, and brushed gunmetal.

## Supported IR hardware

| Hardware | Transmit | Learn |
| --- | --- | --- |
| Built-in Android IR blaster (`ConsumerIrManager`) | Yes, when present | No |
| USB-C OTG IR adapter | Yes, on supported bridges | Yes, on supported bridges |
| 3.5 mm audio-jack IR emitter / receiver | Yes | Yes, with `RECORD_AUDIO` |

Many phones have no IR hardware at all. ProRemote detects what is actually present and never pretends a receiver exists - manual codes and brand presets always work offline.

## Build

Requirements:

- JDK 17
- Android SDK 35
- Gradle 8.9 (the repository intentionally ships no binary wrapper jar)

```bash
gradle :app:assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

CI (`.github/workflows/build-apk.yml`) builds on every push and refreshes the rolling [`latest-dev`](https://github.com/namviat/ProRemote/releases/tag/latest-dev) release with `ProRemote-latest.apk`.

## Architecture

```
app/src/main/java/com/proremote/app
├── AppContainer.kt               Manual DI / hardware graph
├── MainActivity.kt
├── data/                         Models + DataStore repository
├── feedback/                     Haptics + synthesized mechanical clicks
├── ir/                           NEC/Pronto/raw codecs, built-in/USB/audio hardware
└── ui/                           Compose app shell, canvas, editor, switcher, theme
```

- **Kotlin + Jetpack Compose + Material 3**
- **StateFlow + ViewModel** with IR work on `Dispatchers.IO`
- **DataStore Preferences + kotlinx.serialization** for atomic offline persistence
- **Manual `AppContainer` DI** - no code generation

## Contributing

Bug reports, IR protocol requests, and pull requests are welcome. See [CONTRIBUTING.md](CONTRIBUTING.md).

## License

[GNU General Public License v3.0](LICENSE) - forks and derivatives stay open source.
