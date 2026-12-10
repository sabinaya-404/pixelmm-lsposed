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

import android.util.Log;

import io.github.libxposed.api.XposedModule;

/**
 * Modern (libxposed API 102) entry point, listed in META-INF/xposed/java_init.list.
 * Installs the framework logger into {@link Diag} first, then delegates to
 * {@link SystemUiModule}; the entry-point guard mirrors the old legacy hook's:
 * nothing escapes into the framework.
 */
public class ModernHook extends XposedModule {

    @Override
    public void onPackageReady(PackageReadyParam param) {
        try {
            if (!"com.android.systemui".equals(param.getPackageName())) return;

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

            log(Log.INFO, "PixelMM", "loaded in " + param.getPackageName());

            SystemUiModule.install(param.getClassLoader(), this);
        } catch (Throwable t) {
            try {
                log(Log.ERROR, "PixelMM", "hook=install failed target=ModernHook.onPackageReady", t);
            } catch (Throwable ignored) {
            }
        }
    }
}
