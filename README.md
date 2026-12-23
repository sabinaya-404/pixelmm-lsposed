<div align="center">
  <img src="docs/logo.svg" width="150" alt="PixelMM icon">
  <h1>PixelMM</h1>
  <hr>
  <p><strong>Pixel-style squiggly media progress bar for HyperOS, powered by LSPosed</strong></p>
  <p>
    <a href="https://github.com/sabinaya-404/pixelmm-lsposed/releases/latest"><img src="https://img.shields.io/github/v/release/sabinaya-404/pixelmm-lsposed" alt="Latest release"></a>
    <a href="LICENSE"><img src="https://img.shields.io/github/license/sabinaya-404/pixelmm-lsposed" alt="License"></a>
    <img src="https://img.shields.io/badge/Platform-Android-green" alt="Platform Android">
    <img src="https://img.shields.io/badge/Framework-LSPosed-7C3AED" alt="Framework LSPosed">
    <img src="https://img.shields.io/badge/ROM-HyperOS%201-E76F51" alt="ROM HyperOS 1">
    <a href="https://github.com/sabinaya-404/pixelmm-lsposed/actions/workflows/build.yml"><img src="https://github.com/sabinaya-404/pixelmm-lsposed/actions/workflows/build.yml/badge.svg" alt="Build"></a>
  </p>
</div>

**Status:** Latest release `v0.4.0` (modern libxposed API; requires an LSPosed host with API 102+). Verified by the maintainer on one device and ROM; reports from other devices are welcome (see below).

## What it does

HyperOS SystemUI still contains Google's `SquigglyProgress` class, but its media card never uses it. This module hooks SystemUI at runtime and does three things:

- Installs that existing class as the media seekbar's progress drawable.
- Turns the wave on only while music is playing, and flattens it when paused or scrubbing.
- Rounds the ends of the track, which would otherwise be cut flat.

Nothing in `/system` is modified, and the module can be switched off at any time.

## Screenshots

### Lock Screen

**Before**

![Before - Lock Screen](docs/screenshots/before_lockscreen.jpg)

**After**

![After - Lock Screen](docs/screenshots/after_lockscreen1.jpg)

![After - Lock Screen](docs/screenshots/after_lockscreen2.jpeg)

### Notification Shade

**Before**

![Before - Notification Shade](docs/screenshots/before_notification_shade.jpg)

**After**

![After - Notification Shade](docs/screenshots/after_notification_shade.jpeg)

## Tested on

- Redmi Note 11 4G (spes)
- Xiaomi.eu HyperOS 1
- Android 13
- Build: `V816.0.11.0.TGKMIXM`

Verified on the notification shade, lock screen, and the expanded Control Center detail panel.
The collapsed Control Center tile itself has no progress bar on HyperOS 1, so there is nothing to squiggle there.

Other devices and builds have not been tested and may not work.

### Community reports

Devices and ROMs that users have actually tried (newest first). `profile=baseline` in the log summary means SDK 33, the maintainer-verified configuration above; `profile=unknown` means an untested SDK — reports for those are especially useful.

| Device | ROM | Android | Result | Summary line |
| --- | --- | --- | --- | --- |
| — | — | — | No community reports yet. | — |

## Install

Requires Magisk with Zygisk enabled and LSPosed (Zygisk build).

**Download:** [Latest release](https://github.com/sabinaya-404/pixelmm-lsposed/releases/latest)

1. Download and install the APK from the Releases page.
2. Open LSPosed Manager.
3. Enable PixelMM and select System UI in its scope.
4. Reboot your device.
5. Play some music and check the media player.

### Build from source

Requires JDK 17 and the Android SDK (platform 37.0).

```bash
git clone https://github.com/sabinaya-404/pixelmm-lsposed.git
cd pixelmm-lsposed
./gradlew assembleDebug
```

The debug APK will be available at `app/build/outputs/apk/debug/app-debug.apk`.

### Release build

Release builds are signed with a keystore configured in `local.properties` (this file is gitignored and must never be committed). It must define:

```properties
RELEASE_STORE_FILE=<path to your .jks/.keystore>
RELEASE_KEY_ALIAS=<key alias>
RELEASE_STORE_PASSWORD=<store password>
RELEASE_KEY_PASSWORD=<key password>
```

`verifyReleaseSigning` runs automatically before packaging and fails the build with the missing property names if any of these are absent or the keystore file does not exist.

```bash
./gradlew assembleRelease
```

On Windows use `gradlew.bat assembleRelease` instead. The signed APK will be available at `app/build/outputs/apk/release/app-release.apk`. Rename it to `PixelMM.v<versionName>.apk` (for example `PixelMM.v0.3.2.apk`) before attaching it to a GitHub release. Each version gets its own release; never replace an older release's APK.

## Test on your device and report back

PixelMM is verified only on the device and ROM listed under "Tested on" above. Testing on other devices/ROMs — and reporting the result either way — is the fastest way to widen support. Failed hooks never crash SystemUI: a hook that cannot attach is skipped and the rest still install.

1. Install the latest release APK, enable PixelMM in LSPosed Manager with **System UI** in scope, and reboot.
2. Play music and check the media player on the lock screen, in the notification shade, and in the expanded Control Center panel. (See "Tested on" for the collapsed tile note.)
3. Open the **LSPosed log**, filter by `PixelMM`, and copy the `PixelMM:` lines. The important one is the summary, for example:

   ```
   PixelMM: summary 3/3 attached version=0.4.0 sdk=33 build=TKQ1.221114.001 release-keys incremental=V816.0.11.0.TGKMIXM profile=baseline
   PixelMM: panel summary 2/2 attached
   ```

   If either count is short, include the `hook=... failed ...` lines as well.
4. [Open an issue](https://github.com/sabinaya-404/pixelmm-lsposed/issues/new) and paste the following filled in:

   ```
   Device (name + codename):
   ROM (name + version, e.g. Xiaomi.eu HyperOS 2 / V816...):
   Android version:
   Working? (yes/no, and where you checked: lock screen / notification shade / expanded Control Center)
   PixelMM log lines:
   <paste here>
   ```

## Disabling the module

Turn it off in LSPosed Manager and restart SystemUI. If the manager cannot be reached, run:

```bash
adb uninstall com.sabinaya.pixelmm
```

Then reboot.

## Notes

How the media card works and how the hooks were found is written up in `docs/research/`.

## Credits and license

The squiggly progress bar is Google's design from the Android Open Source Project. This repository does not contain that code. The module uses the copy already shipped in the device's SystemUI, through reflection.

The module's own code is Copyright 2026 Sabinaya Khadka and is licensed under Apache-2.0 (see `LICENSE` and `NOTICE`). Contributions are accepted under the same license; see `CONTRIBUTING.md`.

This project is not affiliated with Xiaomi or Google, and Pixel is a Google trademark. Use it at your own risk, and back up your boot image before making system changes.