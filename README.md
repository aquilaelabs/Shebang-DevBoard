<img src="docs/logo/shebang-icon.svg" width="96" alt="The Shebang mark: # and ! interlocked">

# Shebang DevBoard

An Android keyboard for developers, written in Kotlin. Its only permission is `VIBRATE`: no network code, no
analytics, and what it learns stays on the phone.

- **Glide typing** that shows the word before you lift, with suggestions, next-word predictions and autocorrect
  that knows where you tapped.
- **Code mode** (`#!` key): every digit and printable ASCII symbol on one page, plus arrow keys. No shift, no
  autocorrect.
- **Terminal bar**: Esc, Tab, Ctrl, Alt, arrows, F1-F12 and snippets, sent as real key events so Termux gets
  them. It also opens emoji, clipboard history and settings.
- **Fits the field**: raw keys in terminals, no suggestions in passwords, a number pad for numbers, and `@` in
  email fields, which offer the addresses you have typed there before.
- **Dictionaries you choose**: everyday words, optional packs (names, dev and terminal words, computer terms,
  slang) and your own word lists.
- **Learns as you type**: your words, and where your taps and glides land. Review or delete it in
  Settings > Learning and privacy.
- **One-handed mode**, twelve themes, and autofill suggestions in the strip (Android 11+).
- **Shebang Voice** (optional): speech typing with Whisper, run on the phone by a separate app, so only that app
  has the microphone permission. It has no network access either.

## Screenshots

From the 0.5.4 release on Android 16.

| | | |
|---|---|---|
| <img src="docs/screenshots/glide.png" width="270" alt="Gliding with the trail and a live preview"> | <img src="docs/screenshots/suggestions.png" width="270" alt="Next-word suggestions after a space"> | <img src="docs/screenshots/code-mode.png" width="270" alt="Code mode"> |
| Glide: the word shows before you lift | Next-word suggestions | Code mode, under the terminal bar |
| <img src="docs/screenshots/clipboard.png" width="270" alt="Clipboard history"> | <img src="docs/screenshots/paste-chip.png" width="270" alt="Paste chip for a recent copy"> | <img src="docs/screenshots/emoji.png" width="270" alt="Emoji panel"> |
| Clipboard history with pins | A chip offers what you just copied | The emoji panel |
| <img src="docs/screenshots/one-handed.png" width="270" alt="One-handed mode"> | <img src="docs/screenshots/day-theme.png" width="270" alt="The Day theme"> | <img src="docs/screenshots/setup.png" width="180" alt="Setup"> |
| One-handed, docked left | The Day theme | Setup in three steps |
| <img src="docs/screenshots/settings.png" width="180" alt="Settings"> | <img src="docs/screenshots/dictionaries.png" width="180" alt="Dictionaries"> | <img src="docs/screenshots/appearance.png" width="180" alt="Appearance settings"> |
| Settings | Dictionaries | Appearance |

## Install

Install the DevBoard APK from [Releases](https://forge.nuffle.me/aquilae-dev/Shebang-DevBoard/releases) (the
Voice APK is optional), then open **Shebang DevBoard** and follow its three steps. To update, install the newer
APK over the old one: settings and learned words stay.

## Build

Needs JDK 17+ and the Android SDK (platform 37, build-tools 36); Voice also needs NDK 29.0.14206865 and
CMake 4.1.2.

```sh
tools/fetch_voice_model.sh                 # Voice's speech model (57 MB, not in git)
./gradlew assembleDebug test lint          # before every push: CI is local while on forge.nuffle.me
./gradlew :app:connectedDebugAndroidTest   # the keyboard in real fields, on an emulator
./gradlew installDebug
adb shell ime enable dev.shebang.devboard/.ime.DevBoardService
adb shell ime set dev.shebang.devboard/.ime.DevBoardService
```

## Docs

- [Glide typing and learning](docs/glide-and-learning.md): how a stroke is decoded, with the benchmarks
- [Decisions](docs/decisions.md): every choice that was not obvious, and why
- [Code layout](docs/code-layout.md), [data and models](docs/data-and-models.md), [Shebang Voice](docs/voice.md),
  [design language](docs/design-language.md), [manual checklist](docs/manual-checklist.md), [logo](docs/logo/)
- [Privacy policy](PRIVACY.md) and [credits](THIRD_PARTY_NOTICES.md)
- The [wiki](https://forge.nuffle.me/aquilae-dev/Shebang-DevBoard/wiki): the guide for people using the keyboard

## Licence

MIT (`LICENSE`). The data and libraries it uses keep their own licences, all permissive or public domain; the
CC BY ones ask for credit wherever the app or its data is redistributed. See
[THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
