package com.sabinaya.pixelmm;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

public class SettingsStoreTest {

    private static final class FakePreferences implements SettingsStore.Preferences {
        final Map<String, Boolean> values = new HashMap<>();

        @Override
        public boolean getBoolean(String key, boolean defaultValue) {
            return values.getOrDefault(key, defaultValue);
        }

        @Override
        public void putBoolean(String key, boolean value) {
            values.put(key, value);
        }
    }

    @Test
    public void defaultsToEnabledWhenPreferencesAreEmpty() {
        SettingsStore store = new SettingsStore(new FakePreferences());

        assertTrue(store.areMediaCardsEnabled());
        assertTrue(store.isControlCenterEnabled());
    }

    @Test
    public void preservesExistingRemoteValuesWithoutRenamingKeys() {
        FakePreferences preferences = new FakePreferences();
        preferences.values.put(SettingsStore.KEY_MEDIA_CARDS, false);
        preferences.values.put(SettingsStore.KEY_CONTROL_CENTER, true);

        SettingsStore store = new SettingsStore(preferences);

        assertFalse(store.areMediaCardsEnabled());
        assertTrue(store.isControlCenterEnabled());
        assertEquals("media_cards", SettingsStore.KEY_MEDIA_CARDS);
        assertEquals("controlcenter", SettingsStore.KEY_CONTROL_CENTER);
    }

    @Test
    public void fallsBackPerKeyWhenOnlyOneValueExists() {
        FakePreferences preferences = new FakePreferences();
        preferences.values.put(SettingsStore.KEY_MEDIA_CARDS, false);

        SettingsStore store = new SettingsStore(preferences);

        assertFalse(store.areMediaCardsEnabled());
        assertTrue(store.isControlCenterEnabled());
    }

    @Test
    public void writesUseTheSameRemoteKeysAsTheHooks() {
        FakePreferences preferences = new FakePreferences();
        SettingsStore store = new SettingsStore(preferences);

        store.setMediaCardsEnabled(false);
        store.setControlCenterEnabled(false);

        assertEquals(Boolean.FALSE, preferences.values.get("media_cards"));
        assertEquals(Boolean.FALSE, preferences.values.get("controlcenter"));
        assertEquals(2, preferences.values.size());
    }
}