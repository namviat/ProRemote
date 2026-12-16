# ProRemote Studio

`com.proremote.app` · A tactile, offline-first Universal IR Remote Studio for Android.

ProRemote Studio is built around a freeform remote canvas: drag, resize, recolor and re-label physical-feeling buttons, then fire real IR signals through a built-in blaster, a USB-C OTG IR bridge, or a 3.5 mm audio-jack emitter.

## The experience

- **Rubber-and-click industrial UI** inspired by Braun hardware and Teenage Engineering: layered matte gradients, inset gloss, spring-loaded press physics, dual-stage haptics and synthesized mechanical clicks with a quick mute.
- **Use Mode / Studio Mode**: use the remote, or switch to a magnetic snap-to-grid editor.
- **Freeform canvas**: circle, squircle, vertical rocker, horizontal pill, wide bar and 4-way circular D-pad controls. Every button can be moved, resized, recolored, given a glyph or text label, and assigned IR data.
- **Directional controls**: rockers and D-pads expose separate IR signals for each direction; the D-pad supports UP / DOWN / LEFT / RIGHT / OK.
- **Universal IR engine**: Android `ConsumerIrManager`, USB host IR bridges, and 3.5 mm audio-jack IR emitters. Every timing sequence is transmitted off the UI thread.
- **Live learning**: capture from a USB-C OTG IR receiver or a 3.5 mm IR receiver when the connected hardware provides one. Transmit-only phones are told clearly and can fall back to manual codes or presets.
- **Manual signal lab**: NEC-style hex (`0x20DF10EF`), raw microsecond arrays (`9000, 4500, 560, 560`), carrier frequency, test fire, and a brand quick-assign library.
- **Instant local persistence**: profiles, button coordinates, styles, IR patterns and settings are serialized to AndroidX DataStore. The app is 100% offline and starts with a complete LOUNGE / TV remote.

## Architecture

```
app/src/main/java/com/proremote/app
├── AppContainer.kt               Manual DI / single hardware graph
├── ProRemoteApplication.kt
├── MainActivity.kt
├── data/
│   ├── Models.kt                 @Serializable profiles, buttons, signals, settings
│   ├── StarterProfiles.kt        Designed first-run remote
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
    ├── components/              Tactile surface, button renderer, icon library
    ├── screens/                 Canvas, button lab, hardware bay, remote wall
    └── theme/                   Industrial palette, type and shapes
```

- **Kotlin + Jetpack Compose + Material 3** for the full UI.
- **StateFlow + ViewModel** for unidirectional state; hardware work runs on `Dispatchers.IO` / `Default`.
- **DataStore Preferences + kotlinx.serialization** for atomic, offline persistence without a database migration burden.
- **No code-generation DI**; a small `AppContainer` keeps the build fast and deterministic.
- **No binary wrapper jar**: the cloud workflow installs Gradle 8.9, so every tracked project file is plain text.

## Build

The project intentionally has no checked-in Gradle wrapper jar. Use a local Gradle 8.9 installation, or let GitHub Actions do it.

```bash
gradle :app:assembleDebug
```

The APK lands at `app/build/outputs/apk/debug/app-debug.apk`.

GitHub Actions workflow: `.github/workflows/build-apk.yml` on every push. It installs JDK 17, Android SDK 35, Gradle 8.9, runs `:app:assembleDebug`, uploads `ProRemote-debug-apk` as an artifact, and refreshes the rolling [`latest-dev`](https://github.com/namviat/ProRemote/releases/tag/latest-dev) prerelease with `ProRemote-latest.apk` attached for one-tap download.

### Instant browser preview

Open [`preview.html`](preview.html) directly in a desktop browser. It is a self-contained tactile UI sandbox with the same palette, rubber button treatment, Use/Studio toggle, draggable snap-to-grid canvas, shape spawning, color editing and synthesized click acoustics. No server, APK build or external assets are needed.

## IR hardware notes

- **Built-in emitter**: uses `ConsumerIrManager`; requires `android.permission.TRANSMIT_IR`.
- **USB-C OTG**: Android USB host APIs are used directly. Outbound timing is framed as `PIR1` + little-endian carrier Hz (4 bytes) + little-endian pulse count (2 bytes) + 16-bit little-endian durations. HID bridges receive the same payload through a SET_REPORT control transfer. Incoming data is accepted as `PIR1` frames or as big-endian 16-bit duration pairs. A compatible bridge firmware is required; generic USB-serial chips without an IR bridge protocol will enumerate but may not decode the signal.
- **3.5 mm**: the IR timing pattern is rendered as an amplitude-modulated square wave through `AudioTrack`; learning uses `AudioRecord` envelope detection. A wired audio accessory and, for learning, `RECORD_AUDIO` permission are required. Audio DAC sample-rate limits can affect the carrier fidelity of passive audio-jack emitters.
- Consumer phones often have transmit-only IR or no IR hardware at all. ProRemote detects what is present and never pretends that a receiver exists.

## License

Private project. All rights reserved.
