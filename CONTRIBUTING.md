# Contributing to ProRemote

Thanks for helping make ProRemote better. This project is a hardware companion app, so small details matter: a clear bug report or a tested IR protocol is genuinely valuable.

## Ways to contribute

- **Bug reports** - use the Bug Report issue template. Include your device model, Android/HyperOS version, and IR hardware type.
- **IR protocol or feature requests** - use the Feature / IR Protocol Request template. Carrier frequency, timings, and a sample code help a lot.
- **Code** - open an issue first for larger changes so we can agree on the approach.

## Development setup

Requirements:

- JDK 17
- Android SDK 35
- Gradle 8.9

```bash
gradle :app:assembleDebug
```

Run the app on a device with `adb install -r app/build/outputs/apk/debug/app-debug.apk`.

### Signing

The release keystore is not part of the repository. CI restores it from encrypted GitHub Actions secrets, and local builds fall back to your default Android debug key. Never commit a keystore, password, or generated APK.

### Project map

- `app/src/main/java/com/proremote/app/data` - serialized models and the DataStore repository
- `app/src/main/java/com/proremote/app/ir` - IR codecs and hardware integrations
- `app/src/main/java/com/proremote/app/feedback` - haptics and click synthesis
- `app/src/main/java/com/proremote/app/ui` - Compose screens, canvas, editor, switcher, and theme

## Ground rules

- Keep saved remotes compatible. `RemoteButton` and `ProfileStore` changes must deserialize old DataStore payloads with sensible defaults.
- Do not break IR routing or hardware detection. If you cannot test a hardware path, say so in the pull request.
- Multi-zone hit testing, press physics, and per-zone signals are behavior-sensitive - include before/after notes.
- Match the existing visual language: warm porcelain, graphite, one signal-orange accent, mono spec labels, hairlines.
- Keep `preview.html`, `.tools/`, and local deploy helpers out of commits.

## Pull request checklist

- [ ] `gradle :app:assembleDebug` passes
- [ ] Existing remotes still open and fire
- [ ] No secrets, keystores, or APKs committed
- [ ] Screenshots or a short clip for UI changes when possible

## License

By contributing you agree that your work is licensed under the [GNU GPLv3](LICENSE).
