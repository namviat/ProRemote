# ProRemote Studio

`com.proremote.app` · A blank-slate, Photoshop-grade Universal IR Remote Studio for Android.

ProRemote no longer ships with a pre-made remote. It opens on an empty dotted hardware canvas with a single tactile **+ CREATE REMOTE** key. Build unlimited remotes locally, switch between them with a watch-style carousel, and fire real IR through built-in, USB-C OTG, or 3.5 mm audio-jack hardware.

## The experience

- **Blank slate**: no starter remotes. The first launch is an empty canvas with one tactile create key.
- **Inline naming**: tap the remote title in the header or the switcher face to rename it; names persist with the remote.
- **Use Mode is locked**: buttons deliver rubber squish physics, layered depth shadows, dual-stage haptics and synthesized mechanical clicks. Quick mute is always available. Nothing can be accidentally edited.
- **Watch-face switcher**: long-press the empty canvas in Use Mode to zoom the remote wall into a horizontal, haptic-detent carousel. Swipe between remotes, tap a face to open it, or tap **+ NEW REMOTE**.
- **Per-remote chassis**: Matte Cream, Anodized Silver Aluminum, Soft-Touch Matte Black and Brushed Gunmetal finishes are stored with each remote.
- **Studio Mode**: freeform snap-to-grid canvas with magnetic alignment guides, independent width/height resize, proportional resize, smooth rotation with 15°/45°/90° detents, duplicate, layer front/back and delete.
- **Hardware shape library**: circle, squircle, capsule, rounded rectangle, wide bar, sculpted plus, chevron/wedge, arc segment, solid D-pad, ring D-pad, cross D-pad, vertical dual rocker and horizontal dual rocker.
- **Pure blank primitives**: spawned keys contain no baked-in icon or label. Symbols and text are added as separate elements from the toolbar or the inspector.
- **Direct element editing**: select a symbol or text element on the canvas to drag it, resize it, rotate it and change its color or size from a floating quick bar. The selected key's corner badge deletes the whole key.
- **Unified two-tab inspector**:
  - **STYLE** · element strip, searchable/categorized symbol library, text content and size, typography, body/ink colors, HEX/HSL editing, glossy accent, individual corner radii, edge crop, inner bevel and elevation.
  - **IR SIGNAL** · live capture from USB-C OTG or 3.5 mm receivers, plus one universal manual entry that auto-detects NEC hex, Pronto hex or raw microsecond timings, with per-direction signals for D-pads and rockers.
- **Offline-first persistence**: profiles, chassis, button geometry, styles, signals and settings are serialized to AndroidX DataStore. No account or network is required.

## Architecture

```
app/src/main/java/com/proremote/app
├── AppContainer.kt               Manual DI / hardware graph
├── ProRemoteApplication.kt
├── MainActivity.kt
├── data/
│   ├── Models.kt                 Serializable profiles, shapes, buttons, signals, settings
│   └── ProfileRepository.kt      DataStore + kotlinx.serialization, serialized writes
├── feedback/
│   └── TactileFeedback.kt        Vibrator + synthesized WAV clicks through SoundPool
├── ir/
│   ├── IrCodec.kt                NEC encoder, hex/raw parsing, brand presets, SIRC
│   ├── BuiltInIrHardware.kt      ConsumerIrManager
│   ├── UsbIrHardware.kt          USB host bulk/HID endpoints, permission relay, RX capture
│   ├── AudioJackIrHardware.kt    AudioTrack carrier synthesis, AudioRecord learning
│   ├── IrHardwareManager.kt      Detection, routing, transmit/learn outcomes
│   └── IrHardwareTypes.kt
└── ui/
    ├── RemoteViewModel.kt        StateFlow state, persistence intents, IR dispatch
    ├── ProRemoteRoot.kt          App chrome, mode switch, studio toolbar
    ├── components/              Tactile surface, shape primitives, button renderer, symbol library
    ├── screens/                 Transform canvas, button lab, hardware bay, remote wall, watch switcher
    └── theme/                   Industrial palette, chassis finishes, type and shapes
```

- **Kotlin + Jetpack Compose + Material 3**.
- **StateFlow + ViewModel** with hardware work on `Dispatchers.IO` / `Default`.
- **DataStore Preferences + kotlinx.serialization** for atomic offline persistence.
- **No code-generation DI**; a small `AppContainer` keeps builds fast and deterministic.
- **No binary Gradle wrapper jar**: every tracked project file is plain text.

## Build

The project intentionally has no checked-in Gradle wrapper jar. Use a local Gradle 8.9 installation, or let GitHub Actions do it.

```bash
gradle :app:assembleDebug
```

The APK lands at `app/build/outputs/apk/debug/app-debug.apk`.

GitHub Actions workflow: `.github/workflows/build-apk.yml` runs on every push, installs JDK 17, Android SDK 35 and Gradle 8.9, runs `:app:assembleDebug`, uploads `ProRemote-debug-apk`, and refreshes the rolling [`latest-dev`](https://github.com/namviat/ProRemote/releases/tag/latest-dev) release with `ProRemote-latest.apk` attached.

A local-only `preview.html` browser sandbox is intentionally ignored by Git; it is not part of the published repository.

## IR hardware notes

- **Built-in emitter**: `ConsumerIrManager`; requires `android.permission.TRANSMIT_IR`.
- **USB-C OTG**: Android USB host APIs are used directly. Outbound timing is framed as `PIR1` + little-endian carrier Hz (4 bytes) + little-endian pulse count (2 bytes) + 16-bit little-endian durations. HID bridges receive the same payload through a SET_REPORT control transfer. Incoming data is accepted as `PIR1` frames or big-endian 16-bit duration pairs. A compatible bridge firmware is required.
- **3.5 mm**: the IR timing pattern is rendered as an amplitude-modulated square wave through `AudioTrack`; learning uses `AudioRecord` envelope detection. A wired audio accessory and, for learning, `RECORD_AUDIO` permission are required. DAC sample-rate limits can affect carrier fidelity.
- Many phones are transmit-only or have no IR hardware. ProRemote detects what is present and never pretends that a receiver exists.

## License

Private project. All rights reserved.
