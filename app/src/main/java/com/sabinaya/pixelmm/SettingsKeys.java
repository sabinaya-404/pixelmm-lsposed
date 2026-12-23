package com.sabinaya.pixelmm;

/** Single source of truth for the remote preference names and defaults. */
final class SettingsKeys {

    static final String REMOTE_PREFS = "settings";
    static final String MEDIA_CARDS = "media_cards";
    static final String CONTROL_CENTER = "controlcenter";

    static final boolean DEFAULT_MEDIA_CARDS = true;
    static final boolean DEFAULT_CONTROL_CENTER = true;

    private SettingsKeys() {
    }
}
