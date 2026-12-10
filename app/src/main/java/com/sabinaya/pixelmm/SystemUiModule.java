package com.sabinaya.pixelmm;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.widget.SeekBar;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/**
 * Installs PixelMM's three SystemUI hooks, in the original order, and reports the outcome of
 * each one to {@link Diag}. A failing hook never prevents the remaining hooks from installing.
 */
final class SystemUiModule {

    private static final String MEDIA = "com.android.systemui.media.";

    private SystemUiModule() {
    }

    static void install(XC_LoadPackage.LoadPackageParam lpparam) {
        int attached = 0;
        try {
            ClassLoader cl = lpparam.classLoader;

            if (hookSeekBarObserver(cl)) attached++;   // install the drawable + padding
            if (hookOnChanged(cl)) attached++;         // animate while playing
            if (hookRoundCaps(cl)) attached++;         // round the right end
        } catch (Throwable t) {
            // Each hook already isolates its own failures; this guards the rest of install.
            Diag.fail("install", "SystemUiModule.install", t);
        }

        Diag.summary(attached, 3);
    }

    /** Routes a runtime callback failure to the circuit breaker and the deduped log. */
    private static void onRuntimeFailure(String hook, String target, Throwable t) {
        boolean tripped = FailureGuard.recordFailure(hook);
        Diag.failureOnce(hook, target, t);
        if (tripped) {
            Diag.log("hook=" + hook + " auto-disabled after "
                    + FailureGuard.MAX_RUNTIME_FAILURES_PER_HOOK + " runtime failures");
        }
    }

    private static boolean hookSeekBarObserver(ClassLoader cl) {
        final String constructor = MEDIA + "SeekBarObserver";
        try {
            final Class<?> squiggly = Reflect.findClass(MEDIA + "SquigglyProgress", cl);
            final Field fSeekBar = Reflect.findField(
                    Reflect.findClass(MEDIA + "MediaViewHolder", cl), "seekBar");
            final Field fStrokeWidth = Reflect.findField(squiggly, "strokeWidth");
            final Constructor<?> squigglyCtor = squiggly.getDeclaredConstructor();
            squigglyCtor.setAccessible(true);

            Reflect.hookConstructor(constructor, cl,
                    MEDIA + "MediaViewHolder",
                    new XC_MethodHook() {
                        private SeekBar seekBarOf(MethodHookParam param) {
                            try {
                                return (SeekBar) fSeekBar.get(param.args[0]);
                            } catch (Throwable t) {
                                onRuntimeFailure("drawable", "field MediaViewHolder#seekBar", t);
                                return null;
                            }
                        }

                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) {
                            if (FailureGuard.isDisabled("drawable")) return;
                            SeekBar bar = seekBarOf(param);
                            if (bar == null) return;

                            try {
                                if (!squiggly.isInstance(bar.getProgressDrawable())) {
                                    bar.setProgressDrawable((Drawable) squigglyCtor.newInstance());
                                }
                            } catch (Throwable t) {
                                onRuntimeFailure("drawable",
                                        "callback SeekBarObserver ctor, before: drawable swap", t);
                            }
                        }

                        @Override
                        protected void afterHookedMethod(MethodHookParam param) {
                            if (FailureGuard.isDisabled("drawable")) return;
                            SeekBar bar = seekBarOf(param);
                            if (bar == null) return;

                            try {
                                Drawable d = bar.getProgressDrawable();
                                if (!squiggly.isInstance(d)) return;

                                if (XposedHelpers.getAdditionalInstanceField(bar, "pixelmm_padded") != null) return;

                                int pad = (int) Math.ceil(fStrokeWidth.getFloat(d) / 2f);
                                XposedHelpers.setAdditionalInstanceField(bar, "pixelmm_padded", Boolean.TRUE);
                                bar.setPadding(bar.getPaddingLeft() + pad, bar.getPaddingTop(),
                                        bar.getPaddingRight() + pad, bar.getPaddingBottom());
                            } catch (Throwable t) {
                                onRuntimeFailure("drawable",
                                        "callback SeekBarObserver ctor, after: pad drawable", t);
                            }
                        }
                    });
            Diag.ok("drawable", "class=" + squiggly.getName()
                    + " fields=MediaViewHolder#seekBar,"
                    + "SquigglyProgress#strokeWidth"
                    + " target=" + constructor + "(" + MEDIA + "MediaViewHolder)");
            return true;
        } catch (Throwable t) {
            Diag.fail("drawable", constructor + "(" + MEDIA + "MediaViewHolder)", t);
            return false;
        }
    }

    private static boolean hookOnChanged(ClassLoader cl) {
        final String observer = MEDIA + "SeekBarObserver";
        try {
            final Class<?> squiggly = Reflect.findClass(MEDIA + "SquigglyProgress", cl);
            final Class<?> progressCls = Reflect.findClass(MEDIA + "SeekBarViewModel$Progress", cl);

            final Method setAnimate = Reflect.findMethod(squiggly, "setAnimate", boolean.class);
            final Field fHolder = Reflect.findField(
                    Reflect.findClass(observer, cl), "holder");
            final Field fSeekBar = Reflect.findField(
                    Reflect.findClass(MEDIA + "MediaViewHolder", cl), "seekBar");
            final Field fEnabled = Reflect.findField(progressCls, "enabled");
            final Field fPlaying = Reflect.findField(progressCls, "playing");
            final Field fScrubbing = Reflect.findField(progressCls, "scrubbing");

            Reflect.hookMethod(observer, cl, "onChanged",
                    progressCls,
                    new XC_MethodHook() {
                        @Override
                        protected void afterHookedMethod(MethodHookParam param) {
                            if (FailureGuard.isDisabled("animate")) return;
                            boolean wave;
                            try {
                                Object progress = param.args[0];
                                wave = fEnabled.getBoolean(progress)
                                        && fPlaying.getBoolean(progress)
                                        && !fScrubbing.getBoolean(progress);
                            } catch (Throwable t) {
                                onRuntimeFailure("animate",
                                        "fields SeekBarViewModel$Progress#{enabled,playing,scrubbing}", t);
                                return;
                            }

                            try {
                                SeekBar bar = (SeekBar) fSeekBar.get(fHolder.get(param.thisObject));
                                Drawable d = bar.getProgressDrawable();
                                if (squiggly.isInstance(d)) {
                                    setAnimate.invoke(d, wave);
                                }
                            } catch (Throwable t) {
                                onRuntimeFailure("animate",
                                        "callback onChanged, after: resolve seekbar and setAnimate", t);
                            }
                        }
                    });
            Diag.ok("animate", "fields="
                    + "SquigglyProgress#setAnimate,"
                    + "SeekBarObserver#holder,"
                    + "MediaViewHolder#seekBar,"
                    + "SeekBarViewModel$Progress#{enabled,playing,scrubbing}"
                    + " target=" + observer + "#onChanged(" + progressCls.getSimpleName() + ")");
            return true;
        } catch (Throwable t) {
            Diag.fail("animate", observer + "#onChanged(" + MEDIA + "SeekBarViewModel$Progress)", t);
            return false;
        }
    }

    // The missing round cap at the right end of the track.
    private static boolean hookRoundCaps(ClassLoader cl) {
        try {
            final Class<?> squiggly = Reflect.findClass(
                    MEDIA + "SquigglyProgress", cl);
            final Field fLine = Reflect.findField(squiggly, "linePaint");

            final Paint cap = new Paint(Paint.ANTI_ALIAS_FLAG);
            cap.setStyle(Paint.Style.FILL);

            Reflect.hookMethod(squiggly, "draw", Canvas.class,
                    new XC_MethodHook() {
                        @Override
                        protected void afterHookedMethod(MethodHookParam param) {
                            if (FailureGuard.isDisabled("roundcap")) return;
                            try {
                                Drawable d = (Drawable) param.thisObject;
                                Canvas c = (Canvas) param.args[0];
                                Paint line = (Paint) fLine.get(d);
                                Rect b = d.getBounds();

                                float r = line.getStrokeWidth() / 2f;   // cap radius
                                float cy = b.centerY();                 // same centre line the drawable uses

                                cap.setColor(line.getColor());          // same translucent colour as the track
                                c.save();
                                c.clipRect(b.right, cy - r - 1f, b.right + r + 1f, cy + r + 1f);
                                c.drawCircle(b.right, cy, r, cap);
                                c.restore();
                            } catch (Throwable t) {
                                onRuntimeFailure("roundcap",
                                        "callback SquigglyProgress#draw, after: round cap", t);
                            }
                        }
                    });
            Diag.ok("roundcap", "field=" + squiggly.getName() + "#linePaint"
                    + " target=SquigglyProgress#draw(Canvas)");
            return true;
        } catch (Throwable t) {
            Diag.fail("roundcap", MEDIA + "SquigglyProgress#draw(Canvas)", t);
            return false;
        }
    }
}
