# Control Center media player in MiuiSystemUIPlugin

Build: V816.0.11.0.TGKMIXM (Xiaomi.eu HyperOS 1, Android 13). Names come from the decompiled plugin APK and may differ on other builds.

## How the Control Center player is built

- The plugin lives at `/product/app/MiuiSystemUIPlugin/MiuiSystemUIPlugin.apk`. It was pulled from the device and decompiled with jadx (17 classes failed to decompile, the rest is readable).
- The tile layout is `res/layout/media_player_view.xml`, rooted at `miui.systemui.controlcenter.panel.main.media.MediaPlayerPanel`, a plain ConstraintLayout.
- The layout contains a cover image, a device icon, title, artist, an empty state text, and prev/play/next buttons. That is all of it.
- `MediaPlayerController` inflates this layout and sets cover art, texts, and button margins. It never touches a seekbar, because there is none.
- A search across the decompiled plugin sources finds no reference to `SquigglyProgress`, `SeekBarObserver`, or `MediaViewHolder`. The shade and lock screen classes simply are not in this APK.

## Why there is nothing to hook

There is no progress bar in the Control Center tile on this ROM. No seekbar means no drawable to swap and no progress to animate. Adding a bar would mean injecting new views into Xiaomi's layout and handling touch ourselves. That is new feature work with real breakage risk, and it is not what PixelMM is. I do not recommend it.

## The expanded detail panel has a seekbar, and it works

Opening the tile shows a detail panel. Screenshots from the test device confirmed this panel, and the code matches it view for view:

- `com.android.systemui.QSControlMiPlayDetailHeader` builds it from `qs_control_detail_header_metainfo_layout.xml` plus the TV controller panel and the volume row.
- It contains `com.android.systemui.MiPlaySeekBar` with id `media_progress_bar`, style `Widget.ProgressBar.Horizontal`, a custom thumb drawable, and elapsed/total time labels either side of the bar. The pill slider under it is the volume bar, a separate view.
- The header drives the seekbar with `setProgress` on a 0 to 100 scale derived from playback position and duration, and updates both time labels from the same flow. `MiPlaySeekBar` itself is a thin SeekBar subclass with a touch injector.

## Classloader: solved by capturing the plugin loader

- SystemUI loads the plugin through `PluginInstance.Factory.getClassLoader` in `com.android.systemui.shared.plugins`. It builds a `PathClassLoader` over the plugin APK paths with a filtered SystemUI classloader as parent, and caches it in a static map by package name.
- Classes that only exist in the plugin dex, including `MiPlaySeekBar`, are therefore not visible through the SystemUI app classloader. Resolving them with that loader fails.
- PixelMM hooks `PluginInstance.Factory.create` instead. When the returned instance belongs to `miui.systemui.plugin`, it reads the plugin context's classloader from the instance and installs the detail panel hooks with that loader, exactly once. A cache check at install time covers the case where the plugin was created before PixelMM loaded.
- `SquigglyProgress` itself is a SystemUI class and the filtered plugin parent refuses it, so it is resolved through the app classloader instead. That is the same runtime class either way, because the plugin loader would delegate to the parent for it if the filter allowed it.

## Configuration the panel needs

- A fresh `SquigglyProgress` starts with black paint and zero wavelength and amplitude. The shade gets its setup from `SeekBarObserver`, which sets wavelength, amplitude, phase speed, and stroke width from dimensions and lets tint supply the color.
- This panel has no such setup code. Without it the swapped drawable draws an invisible black line, and only the thumb dot shows.
- The hook therefore does the observer's job itself: same dimension values (20dp wavelength, 1.5dp amplitude, 8dp phase speed, 2dp stroke width, scaled by the bar's density), an explicit white via `updateColors`, and `setAnimate` driven by `MiPlayDetailViewModel.isLocalPlaying()` from the existing `updatePlayButton()` call.
- The thumb stays. In screenshots it sits at the current position on top of the wave and reads fine.

## What this means for PixelMM

- The collapsed tile stays out of reach on HyperOS 1, because it has no bar. The expanded detail panel is covered, and that is the panel users see as soon as they tap the tile.
- Verified on the test device (spes, HyperOS 1): the panel squiggles while playing and flattens on pause, with the stock thumb riding the wave. The collapsed tile and the shade are unchanged.

## Reproducing the research

    adb pull /product/app/MiuiSystemUIPlugin/MiuiSystemUIPlugin.apk work/MiuiSystemUIPlugin.apk
    jadx --threads-count 2 -d work/jadx_out_plugin work/MiuiSystemUIPlugin.apk

Search the output for `SquigglyProgress`, `SeekBarObserver`, `media_player_view`, and `MiPlaySeekBar` to re-check every claim above.
