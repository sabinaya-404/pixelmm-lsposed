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

    /** Last reported hook counts; -1 until the first report, shown as "not reported". */
    private static volatile int coreAttached = -1;
    private static volatile int coreTotal;
    private static volatile int panelAttached = -1;
    private static volatile int panelTotal;
    private static volatile String lastFailure;

    /** Remote-pref keys holding the last status snapshot, read back by the settings screen. */
    static final String STATUS_KEY = "diag_status";
    static final String STATUS_TIME_KEY = "diag_status_time";

    /** Runs after every status change so the entry point can persist it; may be null. */
    private static volatile Runnable statusListener;

    static void setLogger(Logger logger) {
        Diag.logger = logger;
    }

    static void setStatusListener(Runnable listener) {
        Diag.statusListener = listener;
    }

    private static void notifyStatusChanged() {
        Runnable listener = statusListener;
        if (listener == null) return;
        try {
            listener.run();
        } catch (Throwable ignored) {
        }
    }

    /** One-line status snapshot for the settings screen, or "not reported" before any hook ran. */
    static String statusLine() {
        String core = coreAttached < 0 ? "not reported" : coreAttached + "/" + coreTotal;
        String panel = panelAttached < 0 ? "not reported" : panelAttached + "/" + panelTotal;
        String failure = lastFailure == null ? "none" : lastFailure;
        return "core=" + core + " panel=" + panel + " lastFailure=" + failure;
    }

    private Diag() {
    }

    static void ok(String hook, String detail) {
        log("hook=" + hook + " ok " + detail);
    }

    static void fail(String hook, String target, Throwable t) {
        lastFailure = "hook=" + hook + " target=" + target + " exception=" + describe(t);
        notifyStatusChanged();
        log("hook=" + hook + " failed target=" + target + " exception=" + describe(t));
        log(t);
    }

    static void failureOnce(String hook, String target, Throwable t) {
        if (!markOnce(key(hook, target))) return;
        log("hook=" + hook + " runtime failure target=" + target + " exception=" + describe(t));
        log(t);
    }

    static void summary(int attached, int total) {
        coreAttached = attached;
        coreTotal = total;
        notifyStatusChanged();
        log("summary " + attached + "/" + total + " attached"
                + " version=" + BuildConfig.VERSION_NAME
                + " sdk=" + Build.VERSION.SDK_INT
                + " build=" + Build.DISPLAY
                + " incremental=" + Build.VERSION.INCREMENTAL
                + " profile=" + profile(Build.VERSION.SDK_INT));
    }

    /** The expanded Control Center hooks install later than the core ones, so they report apart. */
    static void panelSummary(int attached, int total) {
        panelAttached = attached;
        panelTotal = total;
        notifyStatusChanged();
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

    /** Test-only: clears the de-duplication and status state between tests. */
    static void resetForTest() {
        ONCE_KEYS.clear();
        coreAttached = -1;
        coreTotal = 0;
        panelAttached = -1;
        panelTotal = 0;
        lastFailure = null;
        statusListener = null;
    }

    private static String describe(Throwable t) {
        if (t == null) return "none";
        String message = t.getMessage();
        return t.getClass().getName() + (message == null ? "" : ": " + message);
    }
}
