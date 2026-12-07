package com.sabinaya.pixelmm.util;

import android.util.Log;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

public final class Reflect {
    private static final String TAG = "PixelMM-Reflect";
    public static boolean verbose = true;   // flip to false for release builds

    private Reflect() {}

    public static Class<?> findClass(ClassLoader cl, String... names) {
        for (String n : names) {
            try {
                Class<?> c = Class.forName(n, false, cl);
                if (verbose) Log.i(TAG, "class OK: " + n);
                return c;
            } catch (Throwable t) {
                if (verbose) Log.w(TAG, "class miss: " + n + " (" + t.getClass().getSimpleName() + ")");
            }
        }
        return null;
    }

    public static Field findField(Class<?> c, String... names) {
        for (Class<?> k = c; k != null && k != Object.class; k = k.getSuperclass()) {
            for (String n : names) {
                try {
                    Field f = k.getDeclaredField(n);
                    f.setAccessible(true);
                    if (verbose) Log.i(TAG, "field OK: " + k.getSimpleName() + "#" + n);
                    return f;
                } catch (Throwable ignored) { /* try next */ }
            }
        }
        if (verbose) Log.w(TAG, "field miss on " + (c == null ? "null" : c.getSimpleName())
                + ": " + String.join(", ", names));
        return null;
    }

    public static Method findMethod(Class<?> c, String[] names, Class<?>... params) {
        for (Class<?> k = c; k != null && k != Object.class; k = k.getSuperclass()) {
            for (String n : names) {
                try {
                    Method m = k.getDeclaredMethod(n, params);
                    m.setAccessible(true);
                    if (verbose) Log.i(TAG, "method OK: " + k.getSimpleName() + "#" + n);
                    return m;
                } catch (Throwable ignored) { /* try next */ }
            }
        }
        if (verbose) Log.w(TAG, "method miss on " + (c == null ? "null" : c.getSimpleName())
                + ": " + String.join(", ", names));
        return null;
    }
}