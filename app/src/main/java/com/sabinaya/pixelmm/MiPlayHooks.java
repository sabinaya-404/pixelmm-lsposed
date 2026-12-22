package com.sabinaya.pixelmm;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.widget.SeekBar;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;

import io.github.libxposed.api.XposedInterface;

/**
 * Expanded Control Center detail panel (MiPlay) hooks, kept separate from the core hooks.
 * The panel seekbar lives in the plugin classloader, so capture that loader when SystemUI
 * creates the plugin, then hook there.
 */
final class MiPlayHooks {

    private static volatile boolean seekBarHooked;
    private static volatile boolean updateButtonHooked;

    /** Test-only: clears installed-hook flags between tests. */
    static void resetForTest() {
        seekBarHooked = false;
        updateButtonHooked = false;
    }

    private MiPlayHooks() {
    }

    static void installCapture(ClassLoader cl, XposedInterface xposed) {
        try {
            Class<?> factoryCls = Reflect.findClass(
                    "com.android.systemui.shared.plugins.PluginInstance$Factory", cl);
            Method create = Reflect.findMethod(factoryCls, "create",
                    Context.class, ApplicationInfo.class, ComponentName.class, Class.class);

            installFromCache(cl, xposed);

            Reflect.hook(xposed, create, chain -> {
                Object result = chain.proceed();
                try {
                    installFromPluginInstance(result, cl, xposed);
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

    private static void installFromCache(ClassLoader cl, XposedInterface xposed) {
        try {
            Class<?> pluginInstanceCls = Reflect.findClass(
                    "com.android.systemui.shared.plugins.PluginInstance", cl);
            Field fLoaders = Reflect.findField(pluginInstanceCls, "sClassLoaders");
            Object loaders = fLoaders.get(null);
            if (loaders instanceof Map) {
                Object pluginCl = ((Map<?, ?>) loaders).get("miui.systemui.plugin");
                if (pluginCl instanceof ClassLoader) {
                    installHooks(cl, (ClassLoader) pluginCl, xposed);
                }
            }
        } catch (Throwable t) {
            Diag.fail("controlcenter", "PluginInstance.sClassLoaders cache", t);
        }
    }

    private static void installFromPluginInstance(Object instance, ClassLoader cl,
                                                  XposedInterface xposed) {
        if (instance == null || (seekBarHooked && updateButtonHooked)) return;
        try {
            Class<?> instanceCls = instance.getClass();
            ComponentName component = (ComponentName) Reflect.findField(instanceCls, "mComponentName").get(instance);
            if (component == null || !"miui.systemui.plugin".equals(component.getPackageName())) return;
            Context pluginContext = (Context) Reflect.findField(instanceCls, "mPluginContext").get(instance);
            if (pluginContext != null) {
                installHooks(cl, pluginContext.getClassLoader(), xposed);
            }
        } catch (Throwable t) {
            throw new Reflect.LookupException("plugin instance fields", t);
        }
    }

    static synchronized void installHooks(ClassLoader cl, ClassLoader pluginCl,
                                                  XposedInterface xposed) {
        if (seekBarHooked && updateButtonHooked) return;
        Class<?> squiggly = null;
        try {
            // SquigglyProgress is a SystemUI class; the plugin loader filter blocks it,
            // so resolve it through the app loader (same runtime class either way).
            squiggly = Reflect.findClass(SystemUiModule.MEDIA + "SquigglyProgress", cl);
        } catch (Throwable t) {
            Diag.fail("controlcenter",
                    "com.android.systemui.media.SquigglyProgress via app classloader", t);
        }
        if (squiggly != null) {
            try {
                installSeekbarHook(squiggly, pluginCl, xposed);
            } catch (Throwable t) {
                Diag.fail("controlcenter",
                        "com.android.systemui.MiPlaySeekBar via plugin classloader", t);
            }
            try {
                installPlayButtonHook(squiggly, pluginCl, xposed);
            } catch (Throwable t) {
                Diag.fail("controlcenter",
                        "com.android.systemui.QSControlMiPlayDetailHeader#updatePlayButton"
                                + " via plugin classloader", t);
            }
        }
        Diag.panelSummary((seekBarHooked ? 1 : 0) + (updateButtonHooked ? 1 : 0), 2);
    }

    private static void installSeekbarHook(Class<?> squiggly, ClassLoader pluginCl,
                                           XposedInterface xposed) {
        if (seekBarHooked) return;
        Constructor<?> squigglyCtor = Reflect.findConstructor(squiggly);
        Class<?> seekBarCls = Reflect.findClass("com.android.systemui.MiPlaySeekBar", pluginCl);
        Constructor<?> seekBarCtor = Reflect.findConstructor(
                seekBarCls, Context.class, AttributeSet.class, int.class);
        Method setAnimate = Reflect.findMethod(squiggly, "setAnimate", boolean.class);
        Method setWaveLength = Reflect.findMethod(squiggly, "setWaveLength", float.class);
        Method setLineAmplitude = Reflect.findMethod(squiggly, "setLineAmplitude", float.class);
        Method setPhaseSpeed = Reflect.findMethod(squiggly, "setPhaseSpeed", float.class);
        Method setStrokeWidth = Reflect.findMethod(squiggly, "setStrokeWidth", float.class);
        Method updateColors = Reflect.findMethod(squiggly, "updateColors", int.class, int.class);
        Class<?> viewModelCls = Reflect.findClass(
                "com.android.systemui.MiPlayDetailViewModel", pluginCl);
        Field fInstance = Reflect.findField(viewModelCls, "INSTANCE");
        Method isLocalPlaying = Reflect.findMethod(viewModelCls, "isLocalPlaying");

        Reflect.hook(xposed, seekBarCtor, chain -> {
            Object result = chain.proceed();
            if (!FailureGuard.isDisabled("controlcenter-seekbar")) {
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
                    SystemUiModule.onRuntimeFailure("controlcenter-seekbar",
                            "callback MiPlaySeekBar ctor, after: drawable swap", t);
                }
            }
            return result;
        });
        seekBarHooked = true;
        Diag.ok("controlcenter", "class=" + seekBarCls.getName() + " target=MiPlaySeekBar ctor");
    }

    private static void installPlayButtonHook(Class<?> squiggly, ClassLoader pluginCl,
                                              XposedInterface xposed) {
        if (updateButtonHooked) return;
        Class<?> headerCls = Reflect.findClass(
                "com.android.systemui.QSControlMiPlayDetailHeader", pluginCl);
        Method updatePlayButton = Reflect.findMethod(headerCls, "updatePlayButton");
        Field fSeekBar = Reflect.findField(headerCls, "seekBar");
        Method setAnimate = Reflect.findMethod(squiggly, "setAnimate", boolean.class);
        Class<?> viewModelCls = Reflect.findClass(
                "com.android.systemui.MiPlayDetailViewModel", pluginCl);
        Field fInstance = Reflect.findField(viewModelCls, "INSTANCE");
        Method isLocalPlaying = Reflect.findMethod(viewModelCls, "isLocalPlaying");

        Reflect.hook(xposed, updatePlayButton, chain -> {
            Object result = chain.proceed();
            if (!FailureGuard.isDisabled("controlcenter-button")) {
                try {
                    SeekBar bar = (SeekBar) fSeekBar.get(chain.getThisObject());
                    Drawable d = bar.getProgressDrawable();
                    if (squiggly.isInstance(d)) {
                        boolean playing = (Boolean) isLocalPlaying.invoke(fInstance.get(null));
                        setAnimate.invoke(d, playing);
                    }
                } catch (Throwable t) {
                    SystemUiModule.onRuntimeFailure("controlcenter-button",
                            "callback QSControlMiPlayDetailHeader#updatePlayButton, after: setAnimate", t);
                }
            }
            return result;
        });
        updateButtonHooked = true;
        Diag.ok("controlcenter", "class=" + headerCls.getName()
                + " target=QSControlMiPlayDetailHeader#updatePlayButton");
    }
}
