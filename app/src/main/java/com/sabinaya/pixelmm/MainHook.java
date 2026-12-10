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

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/**
 * Xposed entry point. Kept at its original fully qualified name so assets/xposed_init keeps
 * working; installation itself lives in {@link SystemUiModule}.
 */
public class MainHook implements IXposedHookLoadPackage {

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        try {
            if (!"com.android.systemui".equals(lpparam.packageName)) return;

            XposedBridge.log("PixelMM: loaded in " + lpparam.packageName);

            SystemUiModule.install(lpparam.classLoader);
        } catch (Throwable t) {
            // Entry-point invariant: nothing escapes into LSPosed's package loader.
            // Diag's log methods never throw, so this cannot open a second failure path.
            Diag.fail("install", "MainHook.handleLoadPackage", t);
        }
    }
}
