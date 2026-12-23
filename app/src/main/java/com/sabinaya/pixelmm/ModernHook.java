/*
 * Copyright 2026 sabinaya
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.sabinaya.pixelmm;

import android.content.SharedPreferences;
import android.util.Log;

import io.github.libxposed.api.XposedInterface;
import io.github.libxposed.api.XposedModule;

/**
 * Modern (libxposed API 102) entry point. Sets the Diag logger, then delegates to
 * {@link SystemUiModule}. Nothing escapes into the framework.
 */
public class ModernHook extends XposedModule {

    /** Last settings read successfully, so a prefs error does not force both surfaces back on. */
    private static volatile boolean[] lastSettings;

    /**
     * SystemUI classloader from the ready callback. A hot reload creates a new
     * module generation, so neither static nor instance fields carry over; the
     * loader is handed to the next generation as the saved instance state.
     */
    private volatile ClassLoader systemUiClassLoader;

    @Override
    public void onPackageReady(PackageReadyParam param) {
        try {
            if (!"com.android.systemui".equals(param.getPackageName())) return;

            systemUiClassLoader = param.getClassLoader();
            setDiagLogger();
            Diag.log("loaded in " + param.getPackageName());

            SystemUiModule.resetForGeneration();
            boolean[] settings = readSettings();
            SystemUiModule.install(param.getClassLoader(), this, settings[0], settings[1]);
        } catch (Throwable t) {
            try {
                log(Log.ERROR, "PixelMM", "hook=install failed target=ModernHook.onPackageReady", t);
            } catch (Throwable ignored) {
            }
        }
    }

    @Override
    public boolean onHotReloading(HotReloadingParam param) {
        // The new generation gets a fresh instance, so hand the SystemUI
        // classloader over as saved state instead of hidden reflection.
        if (systemUiClassLoader != null) {
            try {
                param.setSavedInstanceState(systemUiClassLoader);
            } catch (Throwable ignored) {
            }
        }
        return true;
    }

    @Override
    public void onHotReloaded(HotReloadedParam param) {
        try {
            setDiagLogger();

            // Resolve the SystemUI classloader before retiring anything. If it is
            // unavailable, the old hooks stay in place instead of leaving SystemUI
            // silently unhooked until the next restart.
            ClassLoader cl = systemUiClassLoader;
            if (cl == null && param.getSavedInstanceState() instanceof ClassLoader) {
                cl = (ClassLoader) param.getSavedInstanceState();
            }
            if (cl == null) {
                Diag.fail("install", "ModernHook.onHotReloaded",
                        new IllegalStateException("SystemUI classloader is not available"));
                return;
            }

            for (XposedInterface.HookHandle handle : param.getOldHookHandles()) {
                try {
                    handle.unhook();
                } catch (Throwable ignored) {
                }
            }
            Diag.log("hot reloaded, retired " + param.getOldHookHandles().size() + " old hooks");

            systemUiClassLoader = cl;
            SystemUiModule.resetForGeneration();
            boolean[] settings = readSettings();
            SystemUiModule.install(cl, this, settings[0], settings[1]);
        } catch (Throwable t) {
            try {
                log(Log.ERROR, "PixelMM", "hook=install failed target=ModernHook.onHotReloaded", t);
            } catch (Throwable ignored) {
            }
        }
    }

    /** Returns {mediaCards, controlCenter}, both defaulting to on when prefs are absent. */
    private boolean[] readSettings() {
        boolean mediaCards = true;
        boolean controlCenter = true;
        String source = "defaults (no prefs)";
        try {
            SharedPreferences prefs = getRemotePreferences(SettingsKeys.REMOTE_PREFS);
            if (prefs != null) {
                mediaCards = prefs.getBoolean(SettingsKeys.MEDIA_CARDS,
                        SettingsKeys.DEFAULT_MEDIA_CARDS);
                controlCenter = prefs.getBoolean(SettingsKeys.CONTROL_CENTER,
                        SettingsKeys.DEFAULT_CONTROL_CENTER);
                source = "prefs";
                lastSettings = new boolean[]{mediaCards, controlCenter};
            }
        } catch (Throwable t) {
            boolean[] cached = lastSettings;
            if (cached != null) {
                mediaCards = cached[0];
                controlCenter = cached[1];
                source = "cached (prefs error: " + t + ")";
            } else {
                source = "defaults (prefs error: " + t + ")";
            }
        }
        Diag.log("settings source=" + source + " media_cards=" + mediaCards
                + " controlcenter=" + controlCenter);
        return new boolean[]{mediaCards, controlCenter};
    }

    private void setDiagLogger() {
        Diag.setLogger(new Diag.Logger() {
            @Override
            public void log(String message) {
                ModernHook.this.log(Log.INFO, "PixelMM", message);
            }

            @Override
            public void log(Throwable t) {
                ModernHook.this.log(Log.ERROR, "PixelMM", String.valueOf(t), t);
            }
        });
    }
}
