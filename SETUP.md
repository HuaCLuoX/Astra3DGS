# Setup

> Astra 3DGS is a prototype, not a consumer-ready app.
> It currently requires PICO Space Pro + macOS + your own `.spz` scenes.

## Requirements

```text
PICO Space Pro
macOS (Apple Silicon or Intel)
Mac and headset on the same Wi-Fi
Developer mode / wireless debugging enabled on the headset
Android platform-tools (adb) on the Mac
One or more .spz scene files
```

Not supported:

```text
Windows
Mobile pusher
Headset-only usage without a Mac
```

## 1. Install the headset APK

On macOS:

```bash
adb devices
adb install -r dist/Astra-3DGS-Pico-Space-Pro-1.0.apk
```

Open **Astra 3DGS** from the headset app library.

Do not start it with `adb shell am start`; PICO VrGuardian blocks shell-launched
VR activities.

## 2. Enable wireless debugging

On the headset:

```text
Settings → Developer → Wireless debugging / USB debugging
```

For the first connection, use USB:

```bash
adb devices
adb tcpip 5555
adb connect <headset-ip>:5555
adb devices
```

The headset IP is shown in Wi-Fi settings, usually `192.168.x.x`.

## 3. Prepare the scene folder

On macOS:

```bash
mkdir -p ~/PicoMemoryScenes
```

Put `.spz` files there.

No scenes are included in this repository; Gaussian scenes usually come from
your own capture/reconstruction and may have copyright restrictions.

## 4. Open the macOS app

Download:

```text
Astra-3DGS-Mac-Pusher-1.0.zip
```

Unzip and open `Astra 3DGS Pusher.app`.

The prebuilt app is **Apple Silicon**. Intel Mac users can build from source.

If macOS blocks the first launch:

```text
Right-click → Open
```

or:

```bash
xattr -dr com.apple.quarantine "/path/to/Astra 3DGS Pusher.app"
```

The app is ad-hoc signed, not notarized.

In the app:

```text
Headset address: the ADB address from adb devices, e.g. 192.168.1.23:5555
Scene folder: defaults to ~/PicoMemoryScenes
```

Click **Push now**, or just open the app. It will:

```text
Connect to the headset
Push .spz files from ~/PicoMemoryScenes
Open Astra 3DGS on the headset
```

## 5. Use it in the headset

```text
Look down → open the control panel
Panel → select scene / refresh / scale / close
One-hand pinch → drag
```

## Troubleshooting

### Nothing appears in the headset

```text
1. Check that ~/PicoMemoryScenes contains .spz files
2. Check that the Mac app pushed successfully
3. Tap Refresh in the headset panel
```

### Mac cannot connect

```bash
adb devices
adb connect <headset-ip>:5555
```

Wireless debugging may turn off after a headset reboot.

### App opens to a blank scene / is blocked

Open it from the headset app library, not from ADB.

PICO blocks shell-launched non-MR VR activities.

### No Mac?

This version does not support headset-only usage.
Possible future work:

```text
Bundle a demo scene
Windows / mobile pusher
In-headset file import
```

## For publishers

A release should include:

```text
APK
macOS pusher app or build instructions
SETUP.md
Scene licensing notes
```

An APK alone is not enough for a normal user to configure this.
