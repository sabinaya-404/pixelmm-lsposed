# HyperOS 3 plugin symbol check

Device: Redmi 15 5G (citrine), HyperOS 3, Android 16 (SDK 36), build `OS3.0.303.0.WOQMIXM` / `BP2A.250605.031.A3`.

Artifact: `MIUISystemUIPlugin.apk`, 30,171,979 bytes, sha256 `0a14f812bc728ad874413e115ee845b853b0189e4f13f7a61be710c991d91c5e`. The APK itself is not committed. The SystemUI APK could not be pulled from this device (no root), so only the plugin side is checked.

Method: jadx, resources skipped, output in a gitignored `work/` directory. Names come from the decompiled plugin and may differ on other builds.

## Reflected members used by PixelMM

| Member | HyperOS 3 plugin |
| --- | --- |
| `com.android.systemui.MiPlaySeekBar(Context, AttributeSet, int)` | present |
| `MiPlaySeekBar` is a `SeekBar` | yes, via `miuix.miuixbasewidget.widget.HyperProgressSeekBar extends AppCompatSeekBar` |
| `QSControlMiPlayDetailHeader#seekBar` field | present |
| `QSControlMiPlayDetailHeader#updatePlayButton()` | present |
| `MiPlayDetailViewModel#INSTANCE` field | present |
| `MiPlayDetailViewModel#isLocalPlaying()` | present |

The plugin does not contain `SquigglyProgress`; it is resolved from SystemUI's own classloader, so the plugin check does not cover it.

## Not verified

- `SquigglyProgress` itself, including `strokeWidth`, `linePaint`, `draw(Canvas)`, `setAnimate`, `setWaveLength`, `setLineAmplitude`, `setPhaseSpeed`, `setStrokeWidth`, and `updateColors`. That class lives in SystemUI, which could not be pulled from this device.
- Whether the hooks attach and draw at runtime on HyperOS 3. No device log has been collected. HyperOS 1 results do not establish this.
