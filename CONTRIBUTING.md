# Contributing to PixelMM

PixelMM is a small LSPosed module. Keep changes small, focused, and verifiable on a real device when they touch hooks.

## Before you start

- Read `README.md` for the verified scope. PixelMM is only verified on one device and ROM (Redmi Note 11 4G, spes, Xiaomi.eu HyperOS 1, Android 13). Do not claim support for other ROMs without device or decompiled evidence.
- Check `git status` before editing. Preserve unrelated work.
- Small commits, one logical change each. Use Conventional Commits prefixes (`feat:`, `fix:`, `docs:`, `build:`, `chore:`), lowercase after the prefix, under 72 characters.

## Build and test

Requires JDK 17 and the Android SDK (platform 37.0).

```bash
./gradlew testDebugUnitTest lintDebug assembleDebug
```

On Windows use `gradlew.bat` instead. Release builds need signing properties in `local.properties` (gitignored, never commit it):

```properties
RELEASE_STORE_FILE=<path to your .jks/.keystore>
RELEASE_KEY_ALIAS=<key alias>
RELEASE_STORE_PASSWORD=<store password>
RELEASE_KEY_PASSWORD=<key password>
```

`verifyReleaseSigning` fails the build with the missing property names if any are absent.

## Rules for changes

- Do not rename the remote preference keys `media_cards` or `controlcenter`, and do not change their defaults (both on), without updating every reader and the tests together.
- Do not change hook behavior, `META-INF/xposed/*`, or the module scope without a device test. Paste the `PixelMM: summary ...` log line in the PR.
- Do not fabricate hook or compatibility status. If the settings screen cannot know something, say so honestly.
- Each release gets its own GitHub release with its own APK. Never overwrite a previous version's release or APK. Bump `versionCode` and `versionName` in `app/build.gradle` before building a new release.

## Pull requests

- Keep the diff focused. No unrelated refactors, formatting sweeps, or new dependencies without a reason.
- Run the test command above and report the result honestly.
- If you changed hooks or install behavior, test on a device and include the summary log line.

## License

PixelMM is Copyright 2026 Sabinaya Khadka and is licensed under Apache-2.0 (see `LICENSE` and `NOTICE`). By submitting a contribution, you agree it is licensed under Apache-2.0 unless you state otherwise in writing.
