package com.sabinaya.pixelmm;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.widget.SeekBar;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import io.github.libxposed.api.XposedInterface;

/**
 * Installs PixelMM's three SystemUI hooks, in the original order, and reports the outcome of
 * each one to {@link Diag}. A failing hook never prevents the remaining hooks from installing.
 */
final class SystemUiModule {

    private static final String MEDIA = "com.android.systemui.media.";

    /** SeekBars already padded, replacing the legacy additional-instance-field store. */
    private static final Set<SeekBar> PADDED = Collections.synchronizedSet(
            Collections.newSetFromMap(new WeakHashMap<>()));

    private static volatile boolean miPlaySeekBarHooked;
    private static volatile boolean miPlayUpdateButtonHooked;

    private SystemUiModule() {
    }

    static void install(ClassLoader cl, XposedInterface xposed) {
        int attached = 0;
        try {
            if (hookSeekBarObserver(cl, xposed)) attached++;   // install the drawable + padding
            if (hookOnChanged(cl, xposed)) attached++;         // animate while playing
            if (hookRoundCaps(cl, xposed)) attached++;         // round the right end
            hookMiPlayPluginCapture(cl, xposed);               // optional: expanded CC detail panel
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

            Reflect.hook(xposed, observerCtor, chain -> {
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
                                        int pad = (int) Math.ceil(fStrokeWidth.getFloat(d) / 2f);
                                        bar.setPadding(bar.getPaddingLeft() + pad, bar.getPaddingTop(),
                                                bar.getPaddingRight() + pad, bar.getPaddingBottom());
                                        PADDED.add(bar);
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

            Reflect.hook(xposed, onChanged, chain -> {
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

            Reflect.hook(xposed, draw, chain -> {
                Object result = chain.proceed();

                if (FailureGuard.isDisabled("roundcap")) return result;
                try {
                    Drawable d = (Drawable) chain.getThisObject();
                    Canvas c = (Canvas) chain.getArg(0);
                    Paint line = (Paint) fLine.get(d);
                    Rect b = d.getBounds();

                    float r = line.getStrokeWidth() / 2f;   // cap radius
                    float cy = b.centerY();                 // same centre line the drawable uses

                    Paint paint = cap.get();
                    paint.setColor(line.getColor());          // same translucent colour as the track
                    c.save();
                    c.clipRect(b.right, cy - r - 1f, b.right + r + 1f, cy + r + 1f);
                    c.drawCircle(b.right, cy, r, paint);
                    c.restore();
                } catch (Throwable t) {
                    onRuntimeFailure("roundcap",
                            "callback SquigglyProgress#draw, after: round cap", t);
                }
                return result;
            });
            Diag.ok("roundcap", "field=" + squiggly.getName() + "#linePaint"
                    + " target=SquigglyProgress#draw(Canvas)");
            return true;
        } catch (Throwable t) {
            Diag.fail("roundcap", MEDIA + "SquigglyProgress#draw(Canvas)", t);
            return false;
        }
    }

    // Expanded Control Center detail panel (MiPlay). Its seekbar lives in the plugin
    // classloader, so capture that loader when SystemUI creates the plugin, then hook
    // there. Kept separate from the 3/3 core summary: the tile itself has no seekbar.
    private static void hookMiPlayPluginCapture(ClassLoader cl, XposedInterface xposed) {
        try {
            Class<?> factoryCls = Reflect.findClass(
                    "com.android.systemui.shared.plugins.PluginInstance$Factory", cl);
            Method create = Reflect.findMethod(factoryCls, "create",
                    Context.class, ApplicationInfo.class, ComponentName.class, Class.class);

            installMiPlayHooksFromCache(cl, xposed);

            Reflect.hook(xposed, create, chain -> {
                Object result = chain.proceed();
                try {
                    installMiPlayHooksFromPluginInstance(result, cl, xposed);
                } catch (Throwable t) {
                    Diag.fail("controlcenter", "capture plugin classloader from PluginInstance", t);
                }
                return result;
            });
            Diag.ok("controlcenter", "capture=PluginInstance$Factory#create target=miui.systemui.plugin");
        } catch (Throwable t) {
            Diag.fail("controlcenter",
                    "com.android.systemui.shared.plugins.PluginInstance$Factory#create", t);
        }
    }

    private static void installMiPlayHooksFromCache(ClassLoader cl, XposedInterface xposed) {
        try {
            Class<?> pluginInstanceCls = Reflect.findClass(
                    "com.android.systemui.shared.plugins.PluginInstance", cl);
            Field fLoaders = Reflect.findField(pluginInstanceCls, "sClassLoaders");
            Object loaders = fLoaders.get(null);
            if (loaders instanceof Map) {
                Object pluginCl = ((Map<?, ?>) loaders).get("miui.systemui.plugin");
                if (pluginCl instanceof ClassLoader) {
                    installMiPlayHooks(cl, (ClassLoader) pluginCl, xposed);
                }
            }
        } catch (Throwable t) {
            Diag.fail("controlcenter", "PluginInstance.sClassLoaders cache", t);
        }
    }

    private static void installMiPlayHooksFromPluginInstance(Object instance, ClassLoader cl,
                                                             XposedInterface xposed) {
        if (instance == null || (miPlaySeekBarHooked && miPlayUpdateButtonHooked)) return;
        try {
            Class<?> instanceCls = instance.getClass();
            ComponentName component = (ComponentName) Reflect.findField(instanceCls, "mComponentName").get(instance);
            if (component == null || !"miui.systemui.plugin".equals(component.getPackageName())) return;
            Context pluginContext = (Context) Reflect.findField(instanceCls, "mPluginContext").get(instance);
            if (pluginContext != null) {
                installMiPlayHooks(cl, pluginContext.getClassLoader(), xposed);
            }
        } catch (Throwable t) {
            throw new Reflect.LookupException("plugin instance fields", t);
        }
    }

    private static synchronized void installMiPlayHooks(ClassLoader cl, ClassLoader pluginCl,
                                                        XposedInterface xposed) {
        if (miPlaySeekBarHooked && miPlayUpdateButtonHooked) return;
        try {
            // SquigglyProgress is a SystemUI class; the plugin loader filter blocks it,
            // so resolve it through the app loader (same runtime class either way).
            Class<?> squiggly = Reflect.findClass(MEDIA + "SquigglyProgress", cl);
            Class<?> seekBarCls = Reflect.findClass("com.android.systemui.MiPlaySeekBar", pluginCl);
            Class<?> headerCls = Reflect.findClass("com.android.systemui.QSControlMiPlayDetailHeader", pluginCl);
            Class<?> viewModelCls = Reflect.findClass("com.android.systemui.MiPlayDetailViewModel", pluginCl);

            Constructor<?> squigglyCtor = Reflect.findConstructor(squiggly);
            Constructor<?> seekBarCtor = Reflect.findConstructor(
                    seekBarCls, Context.class, AttributeSet.class, int.class);
            Method setAnimate = Reflect.findMethod(squiggly, "setAnimate", boolean.class);
            Method setWaveLength = Reflect.findMethod(squiggly, "setWaveLength", float.class);
            Method setLineAmplitude = Reflect.findMethod(squiggly, "setLineAmplitude", float.class);
            Method setPhaseSpeed = Reflect.findMethod(squiggly, "setPhaseSpeed", float.class);
            Method setStrokeWidth = Reflect.findMethod(squiggly, "setStrokeWidth", float.class);
            Method updateColors = Reflect.findMethod(squiggly, "updateColors", int.class, int.class);
            Method updatePlayButton = Reflect.findMethod(headerCls, "updatePlayButton");
            Field fSeekBar = Reflect.findField(headerCls, "seekBar");
            Field fInstance = Reflect.findField(viewModelCls, "INSTANCE");
            Method isLocalPlaying = Reflect.findMethod(viewModelCls, "isLocalPlaying");

            if (!miPlaySeekBarHooked) {
                Reflect.hook(xposed, seekBarCtor, chain -> {
                Object result = chain.proceed();
                if (!FailureGuard.isDisabled("controlcenter")) {
                    try {
                        SeekBar bar = (SeekBar) chain.getThisObject();
                        if (!squiggly.isInstance(bar.getProgressDrawable())) {
                            // No SeekBarObserver-style setup exists on this panel, so
                            // configure the squiggle the same way it does (dp values
                            // from its dimens), with an explicit white so it shows
                            // on the dark panel instead of default black.
                            Drawable d = (Drawable) squigglyCtor.newInstance();
                            float density = bar.getContext().getResources().getDisplayMetrics().density;
                            setWaveLength.invoke(d, 20f * density);
                            setLineAmplitude.invoke(d, 1.5f * density);
                            setPhaseSpeed.invoke(d, 8f * density);
                            setStrokeWidth.invoke(d, 2f * density);
                            updateColors.invoke(d, 0xFFFFFFFF, 255);
                            bar.setProgressDrawable(d);
                            boolean playing = (Boolean) isLocalPlaying.invoke(fInstance.get(null));
                            setAnimate.invoke(d, playing);
                        }
                    } catch (Throwable t) {
                        onRuntimeFailure("controlcenter",
                                "callback MiPlaySeekBar ctor, after: drawable swap", t);
                    }
                }
                return result;
                });
                miPlaySeekBarHooked = true;
            }

            if (!miPlayUpdateButtonHooked) {
                Reflect.hook(xposed, updatePlayButton, chain -> {
                Object result = chain.proceed();
                if (!FailureGuard.isDisabled("controlcenter")) {
                    try {
                        SeekBar bar = (SeekBar) fSeekBar.get(chain.getThisObject());
                        Drawable d = bar.getProgressDrawable();
                        if (squiggly.isInstance(d)) {
                            boolean playing = (Boolean) isLocalPlaying.invoke(fInstance.get(null));
                            setAnimate.invoke(d, playing);
                        }
                    } catch (Throwable t) {
                        onRuntimeFailure("controlcenter",
                                "callback QSControlMiPlayDetailHeader#updatePlayButton, after: setAnimate", t);
                    }
                }
                return result;
                });
                miPlayUpdateButtonHooked = true;
            }

            Diag.ok("controlcenter", "class=" + seekBarCls.getName()
                    + " target=MiPlaySeekBar ctor + QSControlMiPlayDetailHeader#updatePlayButton");
        } catch (Throwable t) {
            Diag.fail("controlcenter",
                    "com.android.systemui.MiPlaySeekBar via plugin classloader", t);
        }
    }
}
