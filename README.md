# Astra 3DGS — PICO Space Pro 1.0

A native PICO Space Pro viewer for local 3D Gaussian Splatting (`.spz`) scenes,
with a macOS companion app that pushes scenes over Wi-Fi ADB.

> Independent prototype. Not affiliated with or endorsed by PICO.
> PICO is a trademark of its respective owner.

[中文说明](README.zh-CN.md)

## Download

- [Astra 3DGS APK](https://github.com/HuaCLuoX/Astra3DGS/releases/download/v1.0/Astra-3DGS-Pico-Space-Pro-1.0.apk)
- [macOS Pusher — Apple Silicon](https://github.com/HuaCLuoX/Astra3DGS/releases/download/v1.0/Astra-3DGS-Mac-Pusher-1.0.zip)

## What it does

```text
Browse local .spz Gaussian splatting scenes on PICO Space Pro
Select scenes from an in-headset panel
Drag scenes with a one-hand pinch
Scale with panel buttons
Save and restore scene position
Push scenes from macOS over Wi-Fi ADB
Switch scenes from the Mac app
```

## Interaction

```text
Look down → open the control panel
Panel → select scene / refresh / scale / close
One-hand pinch → drag
Pinch threshold: 0.92 start, 0.75 release
Drag gain: 50x (0.1 m hand movement → 5 m scene movement)
Scale: 0.8x / 1.75x
```

## Architecture

```text
PICO
  Kotlin + Jetpack Compose
  PICO Spatial SDK 6.3.4
  GaussianSplattingComponent
  HandTrackingProvider
  AttachmentPanel

macOS
  SwiftUI
  Wi-Fi ADB
  Push scenes to the app-private directory
  Write selected.txt
  Launch the headset app
```

Scene directory:

```text
/sdcard/Android/data/com.huac.picomemory/files/scenes/
```

## Requirements

```text
PICO Space Pro
macOS
Wi-Fi ADB
Your own .spz scenes
```

## Setup

See [SETUP.md](SETUP.md) for the full setup guide.

```text
1. Install the APK with adb
2. Enable wireless debugging on the headset
3. Open Astra 3DGS Pusher on macOS
4. Set the headset ADB address
5. Put .spz files in ~/PicoMemoryScenes
6. Push and open the app from the headset library
```

## Build

```text
JDK 21
Android SDK 35
Gradle 8.13 (wrapper)
PICO Spatial SDK 6.3.4
```

Create `local.properties`:

```properties
sdk.dir=/path/to/Android/sdk
```

Release builds require your own signing key. The repository does not contain
a `.jks` file or passwords.

```bash
./gradlew :app:assembleRelease
./gradlew :app:testReleaseUnitTest
```

## macOS companion

Source: `companion/mac/main.swift`

The companion app:

```text
Connects to the headset over ADB
Pushes .spz files from ~/PicoMemoryScenes
Opens Astra 3DGS on the headset
```

## Known limitations

```text
Requires the macOS companion for scene push
No Windows or mobile pusher
No in-headset system file import (PICO destroys the spatial container)
No two-hand scaling
No bundled demo scene
Not published on the PICO Store
```

## License

Apache License 2.0. See [LICENSE](LICENSE) and [NOTICE](NOTICE).

PICO Spatial SDK and other third-party dependencies remain under their own
licenses.
