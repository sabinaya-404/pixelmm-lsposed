package com.sabinaya.pixelmm;

import android.app.Application;

import io.github.libxposed.service.XposedService;
import io.github.libxposed.service.XposedServiceHelper;

/** Holds the framework service binder for the settings screen, once it arrives. */
public final class PixelMmApp extends Application implements XposedServiceHelper.OnServiceListener {

    private static volatile XposedService service;

    static XposedService service() {
        return service;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        XposedServiceHelper.registerListener(this);
    }

    @Override
    public void onServiceBind(XposedService service) {
        PixelMmApp.service = service;
    }

    @Override
    public void onServiceDied(XposedService service) {
        if (PixelMmApp.service == service) {
            PixelMmApp.service = null;
        }
    }
}
