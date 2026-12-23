package com.sabinaya.pixelmm;

import android.os.Build;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Structured diagnostics for PixelMM. */
final class Diag {

    private static final String PREFIX = "PixelMM: ";

    private static final Set<String> ONCE_KEYS = ConcurrentHashMap.newKeySet();

    /** Sink for diagnostic lines; installed by the module entry point before any hook runs. */
    interface Logger {
        void log(String message);

        void log(Throwable t);
    }

    private static volatile Logger logger;

    static void setLogger(Logger logger) {
        Diag.logger = logger;
    }

    private Diag() {
    }

    static void ok(String hook, String detail) {
        log("hook=" + hook + " ok " + detail);
    }

    static void fail(String hook, String target, Throwable t) {
        log("hook=" + hook + " failed target=" + target + " exception=" + describe(t));
        log(t);
    }

    static void failureOnce(String hook, String target, Throwable t) {
        if (!markOnce(key(hook, target))) return;
        log("hook=" + hook + " runtime failure target=" + target + " exception=" + describe(t));
        log(t);
    }

    static void summary(int attached, int total) {
        log("summary " + attached + "/" + total + " attached"
                + " version=" + BuildConfig.VERSION_NAME
                + " sdk=" + Build.VERSION.SDK_INT
                + " build=" + Build.DISPLAY
                + " incremental=" + Build.VERSION.INCREMENTAL
                + " profile=" + profile(Build.VERSION.SDK_INT));
    }

    /** The expanded Control Center hooks install later than the core ones, so they report apart. */
    static void panelSummary(int attached, int total) {
        log("panel summary " + attached + "/" + total + " attached");
    }

    /** Detection only: SDK 33 is the one baseline verified on device; anything else is unclassified. */
    static String profile(int sdk) {
        return sdk == 33 ? "baseline" : "unknown";
    }

    static void log(String message) {
        Logger sink = logger;
        if (sink == null) return;
        // Logging must never break installation, so a failing sink is swallowed.
        try {
            sink.log(PREFIX + message);
        } catch (Throwable ignored) {
        }
    }

    static void log(Throwable t) {
        Logger sink = logger;
        if (sink == null) return;
        try {
            sink.log(t);
        } catch (Throwable ignored) {
        }
    }

    /** De-duplication key: one bucket per hook and target, never shared across hooks. */
    static String key(String hook, String target) {
        return hook + '/' + target;
    }

    /** Returns true only the first time this exact key is seen. */
    static boolean markOnce(String key) {
        return ONCE_KEYS.add(key);
    }

    /** Starts a fresh generation so dedupe keys do not leak across reloads. */
    static void resetForGeneration() {
        ONCE_KEYS.clear();
    }

    /** Test-only: clears the de-duplication and status state between tests. */
    static void resetForTest() {
        resetForGeneration();
    }

    private static String describe(Throwable t) {
        if (t == null) return "none";
        String message = t.getMessage();
        return t.getClass().getName() + (message == null ? "" : ": " + message);
    }
}
