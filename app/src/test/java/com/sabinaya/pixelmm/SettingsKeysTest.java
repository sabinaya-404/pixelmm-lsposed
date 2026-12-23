package com.sabinaya.pixelmm;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class SettingsKeysTest {

    @Test
    public void remotePreferenceNamesAreStable() {
        assertEquals("settings", SettingsKeys.REMOTE_PREFS);
        assertEquals("media_cards", SettingsKeys.MEDIA_CARDS);
        assertEquals("controlcenter", SettingsKeys.CONTROL_CENTER);
    }

    @Test
    public void bothSurfacesDefaultOn() {
        assertTrue(SettingsKeys.DEFAULT_MEDIA_CARDS);
        assertTrue(SettingsKeys.DEFAULT_CONTROL_CENTER);
    }
}
