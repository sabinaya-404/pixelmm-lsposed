package com.sabinaya.pixelmm;

/**
 * Read/write access to the two surface switches installed by {@link ModernHook}.
 *
 * <p>The keys intentionally match the remote "settings" preferences that the hooks read.
 * Existing users already have {@code media_cards} and {@code controlcenter} there, so
 * loading them here is the migration; no rename or backfill is required. Keep these
 * constants in sync with {@code ModernHook#readSettings} and the legacy settings screen.</p>
 */
public final class SettingsStore {

    public static final String PREFS_NAME = "settings";
    public static final String KEY_MEDIA_CARDS = "media_cards";
    public static final String KEY_CONTROL_CENTER = "controlcenter";

    public static final boolean DEFAULT_MEDIA_CARDS = true;
    public static final boolean DEFAULT_CONTROL_CENTER = true;

    public interface Preferences {
        boolean getBoolean(String key, boolean defaultValue);

        void putBoolean(String key, boolean value);
    }

    private final Preferences preferences;

    public SettingsStore(Preferences preferences) {
        this.preferences = preferences;
    }

    public boolean areMediaCardsEnabled() {
        return preferences.getBoolean(KEY_MEDIA_CARDS, DEFAULT_MEDIA_CARDS);
    }

    public boolean isControlCenterEnabled() {
        return preferences.getBoolean(KEY_CONTROL_CENTER, DEFAULT_CONTROL_CENTER);
    }

    public void setMediaCardsEnabled(boolean enabled) {
        preferences.putBoolean(KEY_MEDIA_CARDS, enabled);
    }

    public void setControlCenterEnabled(boolean enabled) {
        preferences.putBoolean(KEY_CONTROL_CENTER, enabled);
    }
}