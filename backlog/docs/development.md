---
id: doc-5
title: "Development"
type: guide
---

Requirements and first pairing: the root README.

## Commands

| Command | Does |
| --- | --- |
| `scripts/install-tv.sh [serial]` | Builds release, installs on the TV found by mDNS (or the given serial), launches |
| `./gradlew :app:testDebugUnitTest` | Unit tests (`--tests '*TwitchPlaylistsTest'` for one class) |
| `./gradlew :app:assembleDebug` | Debug APK, needed for `adb shell run-as` |
| `scripts/screenshot.sh [serial]` | Retakes `docs/following.jpg` in demo mode (restarts the app twice) |
| `scripts/make-icon.py` | Regenerates the icon and the banner |

## Environment

- No Android Studio: JDK 21, SDK in `~/Library/Android/sdk`, `adb` in `platform-tools/` (not on PATH).
- Test device: Chromecast "Living Room TV" (4K, Android 14), over Wireless debugging, already paired. Its adb port changes: let the script find it. `adb` often lists it twice: always pass `-s <serial>`.
- Always install the release variant (R8, debug key): debug Compose builds are visibly slow. Both share the signature, so one installs over the other and keeps the session.
- Remote keys: `adb shell input keyevent DPAD_CENTER`, `input text <word>`. Screenshots: `adb exec-out screencap -p`.

## Tests

Pure logic only: `WatchProgress`, `TwitchChat`, `TwitchVods`, `TwitchPlaylists`, `Format`.

## Demo mode

`am start ... --ez demo true`: the Following tab shows a placeholder account and random public channels (4 live), so screenshots carry nothing personal. Home still shows the real watch history.

## Build settings

Package `dev.androidtv.twitch`, minSdk 26, targetSdk 35, version 0.2.0 (code 2), Java 17.
