package com.sabinaya.pixelmm;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.widget.SeekBar;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;

import io.github.libxposed.api.XposedInterface;

/** Installs PixelMM's hooks. A failing hook never prevents the remaining hooks from installing. */
final class SystemUiModule {

    static final String MEDIA = "com.android.systemui.media.";

    /** SeekBars already padded. */
    private static final Set<SeekBar> PADDED = Collections.synchronizedSet(
            Collections.newSetFromMap(new WeakHashMap<>()));

    /** Live hook handles, tracked so a hot reload can retire the old generation. */
    static final List<XposedInterface.HookHandle> HOOKS =
            Collections.synchronizedList(new ArrayList<>());

    static void track(XposedInterface.HookHandle handle) {
        if (handle != null) HOOKS.add(handle);
    }

    private SystemUiModule() {
    }

    static void install(ClassLoader cl, XposedInterface xposed,
                        boolean mediaCards, boolean controlCenter) {
        int attached = 0;
        int total = mediaCards ? 3 : 0;
        try {
            if (mediaCards) {
                if (hookSeekBarObserver(cl, xposed)) attached++;
                if (hookOnChanged(cl, xposed)) attached++;
                if (hookRoundCaps(cl, xposed)) attached++;
            } else {
                Diag.log("surface media_cards off, core hooks skipped");
            }
            if (controlCenter) {
                MiPlayHooks.installCapture(cl, xposed);
            } else {
                Diag.log("surface controlcenter off, panel hook skipped");
            }
        } catch (Throwable t) {
            // Each hook already isolates its own failures; this guards the rest of install.
            Diag.fail("install", "SystemUiModule.install", t);
        }

        Diag.summary(attached, total);
    }

    /** Routes a runtime callback failure to the circuit breaker and the deduped log. */
    static void onRuntimeFailure(String hook, String target, Throwable t) {
        boolean tripped = FailureGuard.recordFailure(hook);
        Diag.failureOnce(hook, target, t);
        if (tripped) {
            Diag.log("hook=" + hook + " auto-disabled after "
                    + FailureGuard.MAX_RUNTIME_FAILURES_PER_HOOK + " runtime failures");
        }
    }

    private static SeekBar seekBarOf(Object holder, Field fSeekBar) {
        try {
            return (SeekBar) fSeekBar.get(holder);
        } catch (Throwable t) {
            onRuntimeFailure("drawable", "field MediaViewHolder#seekBar", t);
            return null;
        }
    }

    private static boolean hookSeekBarObserver(ClassLoader cl, XposedInterface xposed) {
        final String constructor = MEDIA + "SeekBarObserver";
        try {
            final Class<?> squiggly = Reflect.findClass(MEDIA + "SquigglyProgress", cl);
            final Class<?> observerCls = Reflect.findClass(constructor, cl);
            final Class<?> holderCls = Reflect.findClass(MEDIA + "MediaViewHolder", cl);
            final Field fSeekBar = Reflect.findField(holderCls, "seekBar");
            final Field fStrokeWidth = Reflect.findField(squiggly, "strokeWidth");
            final Constructor<?> squigglyCtor = Reflect.findConstructor(squiggly);
            final Constructor<?> observerCtor = Reflect.findConstructor(observerCls, holderCls);

            track(Reflect.hook(xposed, observerCtor, chain -> {
                if (!FailureGuard.isDisabled("drawable")) {
                    SeekBar bar = seekBarOf(chain.getArg(0), fSeekBar);
                    if (bar != null) {
                        try {
                            if (!squiggly.isInstance(bar.getProgressDrawable())) {
                                bar.setProgressDrawable((Drawable) squigglyCtor.newInstance());
                            }
                        } catch (Throwable t) {
                            onRuntimeFailure("drawable",
                                    "callback SeekBarObserver ctor, before: drawable swap", t);
                        }
                    }
                }

                Object result = chain.proceed();

                if (!FailureGuard.isDisabled("drawable")) {
                    SeekBar bar = seekBarOf(chain.getArg(0), fSeekBar);
                    if (bar != null) {
                        try {
                            Drawable d = bar.getProgressDrawable();
                            if (squiggly.isInstance(d)) {
                                synchronized (PADDED) {
                                    if (!PADDED.contains(bar)) {
                                        int pad = SquigglyPadding.paddingFor(fStrokeWidth.getFloat(d));
                                        if (pad < 0) {
                                            Diag.failureOnce("drawable",
                                                    "callback SeekBarObserver ctor, after: pad drawable",
                                                    new IllegalArgumentException("stroke width is zero"));
                                        } else {
                                            bar.setPadding(bar.getPaddingLeft() + pad,
                                                    bar.getPaddingTop(),
                                                    bar.getPaddingRight() + pad,
                                                    bar.getPaddingBottom());
                                            PADDED.add(bar);
                                        }
                                    }
                                }
                            }
                        } catch (Throwable t) {
                            onRuntimeFailure("drawable",
                                    "callback SeekBarObserver ctor, after: pad drawable", t);
                        }
                    }
                }
                return result;
            }));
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

    private static boolean hookOnChanged(ClassLoader cl, XposedInterface xposed) {
        final String observer = MEDIA + "SeekBarObserver";
        try {
            final Class<?> squiggly = Reflect.findClass(MEDIA + "SquigglyProgress", cl);
            final Class<?> progressCls = Reflect.findClass(MEDIA + "SeekBarViewModel$Progress", cl);
            final Class<?> observerCls = Reflect.findClass(observer, cl);

            final Method setAnimate = Reflect.findMethod(squiggly, "setAnimate", boolean.class);
            final Method onChanged = Reflect.findMethod(observerCls, "onChanged", progressCls);
            final Field fHolder = Reflect.findField(observerCls, "holder");
            final Field fSeekBar = Reflect.findField(
                    Reflect.findClass(MEDIA + "MediaViewHolder", cl), "seekBar");
            final Field fEnabled = Reflect.findField(progressCls, "enabled");
            final Field fPlaying = Reflect.findField(progressCls, "playing");
            final Field fScrubbing = Reflect.findField(progressCls, "scrubbing");

            track(Reflect.hook(xposed, onChanged, chain -> {
                Object result = chain.proceed();

                if (FailureGuard.isDisabled("animate")) return result;
                boolean wave;
                try {
                    Object progress = chain.getArg(0);
                    wave = fEnabled.getBoolean(progress)
                            && fPlaying.getBoolean(progress)
                            && !fScrubbing.getBoolean(progress);
                } catch (Throwable t) {
                    onRuntimeFailure("animate",
                            "fields SeekBarViewModel$Progress#{enabled,playing,scrubbing}", t);
                    return result;
                }

                try {
                    SeekBar bar = (SeekBar) fSeekBar.get(fHolder.get(chain.getThisObject()));
                    Drawable d = bar.getProgressDrawable();
                    if (squiggly.isInstance(d)) {
                        setAnimate.invoke(d, wave);
                    }
                } catch (Throwable t) {
                    onRuntimeFailure("animate",
                            "callback onChanged, after: resolve seekbar and setAnimate", t);
                }
                return result;
            }));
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

    private static boolean hookRoundCaps(ClassLoader cl, XposedInterface xposed) {
        try {
            final Class<?> squiggly = Reflect.findClass(
                    MEDIA + "SquigglyProgress", cl);
            final Field fLine = Reflect.findField(squiggly, "linePaint");
            final Method draw = Reflect.findMethod(squiggly, "draw", Canvas.class);

            final ThreadLocal<Paint> cap = ThreadLocal.withInitial(() -> {
                Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
                paint.setStyle(Paint.Style.FILL);
                return paint;
            });

            track(Reflect.hook(xposed, draw, chain -> {
                Object result = chain.proceed();

                if (FailureGuard.isDisabled("roundcap")) return result;
                try {
                    Drawable d = (Drawable) chain.getThisObject();
                    Canvas c = (Canvas) chain.getArg(0);
                    Paint line = (Paint) fLine.get(d);
                    Rect b = d.getBounds();

                    float r = line.getStrokeWidth() / 2f;
                    float cy = b.centerY();                 // same centre line the drawable uses

                    Paint paint = cap.get();
                    paint.setColor(line.getColor());          // same translucent colour as the track
                    c.save();
                    c.clipRect(b.right, cy - r - 1f, b.right + r + 1f, cy + r + 1f);
                    c.drawCircle(b.right, cy, r, paint);
                    c.restore();
                    // Runs every frame, so only a run of consecutive failures should trip it.
                    FailureGuard.recordSuccess("roundcap");
                } catch (Throwable t) {
                    onRuntimeFailure("roundcap",
                            "callback SquigglyProgress#draw, after: round cap", t);
                }
                return result;
            }));
            Diag.ok("roundcap", "field=" + squiggly.getName() + "#linePaint"
                    + " target=SquigglyProgress#draw(Canvas)");
            return true;
        } catch (Throwable t) {
            Diag.fail("roundcap", MEDIA + "SquigglyProgress#draw(Canvas)", t);
            return false;
        }
    }
}
