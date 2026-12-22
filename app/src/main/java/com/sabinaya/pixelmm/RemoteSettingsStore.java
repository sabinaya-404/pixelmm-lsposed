package com.sabinaya.pixelmm;

import io.github.libxposed.service.XposedService;

/** Adapts the live Xposed service to {@link SettingsStore.Preferences}. */
public final class RemoteSettingsStore {

    private final SettingsStore store;

    public RemoteSettingsStore(XposedService service) {
        this.store = new SettingsStore(new SettingsStore.Preferences() {
            @Override
            public boolean getBoolean(String key, boolean defaultValue) {
                return service.getRemotePreferences(SettingsStore.PREFS_NAME)
                        .getBoolean(key, defaultValue);
            }

            @Override
            public void putBoolean(String key, boolean value) {
                service.getRemotePreferences(SettingsStore.PREFS_NAME)
                        .edit().putBoolean(key, value).apply();
            }
        });
    }

    public boolean areMediaCardsEnabled() {
        return store.areMediaCardsEnabled();
    }

    public boolean isControlCenterEnabled() {
        return store.isControlCenterEnabled();
    }

    public void setMediaCardsEnabled(boolean enabled) {
        store.setMediaCardsEnabled(enabled);
    }

    public void setControlCenterEnabled(boolean enabled) {
        store.setControlCenterEnabled(enabled);
    }
}