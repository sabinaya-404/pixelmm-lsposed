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

import android.content.Context;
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

    @Override
    public void onPackageReady(PackageReadyParam param) {
        try {
            if (!"com.android.systemui".equals(param.getPackageName())) return;

            setDiagLogger();
            Diag.log("loaded in " + param.getPackageName());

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
        return true;
    }

    @Override
    public void onHotReloaded(HotReloadedParam param) {
        try {
            for (XposedInterface.HookHandle handle : param.getOldHookHandles()) {
                try {
                    handle.unhook();
                } catch (Throwable ignored) {
                }
            }
            setDiagLogger();
            Diag.log("hot reloaded, retired " + param.getOldHookHandles().size() + " old hooks");
            Object app = Class.forName("android.app.ActivityThread")
                    .getMethod("currentApplication").invoke(null);
            if (app instanceof Context) {
                boolean[] settings = readSettings();
                SystemUiModule.install(((Context) app).getClassLoader(), this, settings[0], settings[1]);
            }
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
            SharedPreferences prefs = getRemotePreferences("settings");
            if (prefs != null) {
                mediaCards = prefs.getBoolean("media_cards", true);
                controlCenter = prefs.getBoolean("controlcenter", true);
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

    /** Writes the latest hook status into remote prefs so the settings screen can show it. */
    private void persistStatus() {
        try {
            SharedPreferences prefs = getRemotePreferences("settings");
            if (prefs != null) {
                prefs.edit()
                        .putString(Diag.STATUS_KEY, Diag.statusLine())
                        .putLong(Diag.STATUS_TIME_KEY, System.currentTimeMillis())
                        .apply();
            }
        } catch (Throwable ignored) {
        }
    }

    private void setDiagLogger() {
        Diag.setStatusListener(this::persistStatus);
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
