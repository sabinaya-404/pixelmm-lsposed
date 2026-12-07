package com.sabinaya.pixelmm;

import android.util.Log;

import com.sabinaya.pixelmm.util.Reflect;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

public final class Targets {
    private static final String TAG = "PixelMM-Targets";
    private static volatile Targets INSTANCE;

    public static Targets get() { return INSTANCE; }

    /** @return true if every hook-critical target resolved. */
    public static boolean resolve(ClassLoader cl) {
        Targets t = new Targets();
        t.load(cl);
        INSTANCE = t;
        return t.isComplete();
    }

    // ---- Classes ----
    public Class<?> seekBarObserver;     // e.g. com.android.systemui.media.SeekBarObserver
    public Class<?> squigglyProgress;    // e.g. com.android.systemui.media.SquigglyProgress

    // ---- Members ----
    public Field  seekBarProgressField;  // field on SeekBarObserver holding the ProgressBar
    public Field  squigglyPlayingField;  // field on SquigglyProgress, e.g. "playing"
    public Method squigglySetAnimate;    // e.g. setAnimate(boolean)

    private void load(ClassLoader cl) {
        seekBarObserver = Reflect.findClass(cl,
                "com.android.systemui.media.SeekBarObserver");

        squigglyProgress = Reflect.findClass(cl,
                "com.android.systemui.media.SquigglyProgress",
                "com.android.systemui.media.SquigglyProgressDrawable"); // example fallback

        // >>> Replace these names with what your current hooks already use <<<
        seekBarProgressField = Reflect.findField(seekBarObserver, "mProgressBar");
        squigglyPlayingField = Reflect.findField(squigglyProgress, "playing");
        squigglySetAnimate  = Reflect.findMethod(squigglyProgress,
                new String[]{"setAnimate"}, boolean.class);
    }

    public boolean isComplete() {
        return seekBarObserver != null
                && squigglyProgress != null
                && seekBarProgressField != null
                && squigglyPlayingField != null
                && squigglySetAnimate != null;
    }

    /** Human-readable line for Diag.java. */
    public String summary() {
        return "seekBarObserver=" + (seekBarObserver != null)
                + " squiggly=" + (squigglyProgress != null)
                + " playingField=" + (squigglyPlayingField != null)
                + " setAnimate=" + (squigglySetAnimate != null);
    }
}