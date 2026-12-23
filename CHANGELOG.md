# Changelog

All notable changes to PixelMM are documented here, newest first.
Versions follow SemVer; release builds are published under
[GitHub Releases](https://github.com/sabinaya-404/pixelmm-lsposed/releases).

## [0.4.0] - 2026-12-23

- Settings screen with switches for the media cards (lock screen and shade)
  and the expanded Control Center panel, backed by the module's remote
  preferences.
- Hot reload support: after a module update, old hooks are retired and
  reinstalled without rebooting.
- The settings screen shows hook status and can copy a diagnostic report
  (version, device, SDK, profile, build, settings) to the clipboard.
- Restart SystemUI button in settings, behind a confirmation dialog. It needs
  root access.
- Breaking change: requires an LSPosed host with API 102. The old 101 minimum
  was untested, and hot reload is a 102 feature.
- Build against SDK 37 and libxposed service 102.
- Skip seekbar padding when the SquigglyProgress stroke width is zero, so a
  bar is not marked padded and never retried.
- Reset the runtime breaker after a successful frame of the per-frame
  round-cap hook, so only consecutive failures disable it.
- Give each expanded Control Center hook its own breaker bucket.
- Keep the last settings when remote preferences fail to read.
- Log the settings source and values at load.
- Reset per-generation hook state and hand the SystemUI classloader across hot
  reloads, so a failed reload can no longer leave SystemUI silently unhooked.
- Report the expanded Control Center hook summary separately and derive the
  core hook total.
- Internal: enable R8 shrinking for release builds, and have CI verify the
  shrunk APK keeps the Xposed entry and metadata.

## [0.3.2] - 2026-12-16

- Squiggle support for the expanded Control Center detail panel. The
  collapsed tile has no progress bar on HyperOS 1, so it is unchanged.
- Internal: prevent duplicate MiPlay hook installs on retry, per-thread
  round-cap paint, padded seekbars tracked as a locked set, and reflection
  failures now report their real cause.

## [0.3.1] - 2026-12-13

Small follow-up release. No visual or behavior changes beyond the icon.

- Added the module icon (squiggle), shown in LSPosed Manager.
- The load announcement line now goes through the same logger as every
  other PixelMM line, so all log lines share the `PixelMM:` prefix.
- Internal: round-cap paint is now per-thread, a seekbar is marked as
  padded only after padding was applied, build toolchain updated
  (Gradle 9.9.4, AGP 9.5.3, compileSdk 36), tests reset shared state.

## [0.3.0] - 2026-12-10

Modern libxposed API rewrite. No visual changes.

- Breaking change: requires an LSPosed host with modern API support
  (API 101+); legacy-only hosts can no longer load the module.
- Module now shows an "API 102" badge in LSPosed Manager instead of "legacy".
- Entry point rewritten on `io.github.libxposed.api.XposedModule`
  (`java_init.list`, `module.prop`, `scope.list`); legacy entry removed.
- Hooks use the modern interceptor model; all reflection is plain Java
  reflection, with no legacy `XposedHelpers`/`XposedBridge` dependency.
- Diagnostics go through the framework logger.
- Internal optimizations: drawable-hook fields and constructor are resolved
  once at install instead of per callback.

## [0.2.1] - 2026-12-09

Hardening and diagnostics release. No visual changes (legacy API build).

- Per-hook runtime circuit breaker: a hook whose callback keeps failing
  disables itself after 20 failures instead of failing forever.
- Installation-level guards: an unexpected install failure can no longer
  escape into LSPosed, abort the remaining hooks, or suppress the summary
  line; a failing log bridge degrades silently instead of breaking install.
- Padding fix: the seek bar is marked "padded" only after its stroke width
  was read successfully, so one failed read no longer blocks padding forever.
- The summary log line now also reports the ROM incremental build and a
  profile (`baseline` = the verified Android 13 configuration, otherwise
  `unknown`).

## [0.2.0] - 2026-12-05

Diagnostics release. No visual or feature changes (legacy API build).

- The module version is reported in the LSPosed log summary line.
- Summary wording changed from "active" to "attached" (it counts installed
  hooks, not usefulness).
- versionCode bumped to 2 / versionName to 0.2.0.

## [0.1.0] - 2026-11-23

First release.

- Installs SystemUI's existing `SquigglyProgress` drawable as the media
  seekbar's progress drawable.
- Animates the wave only while playing (`enabled && playing && !scrubbing`).
- Draws the missing rounded cap at the right end of the track.
