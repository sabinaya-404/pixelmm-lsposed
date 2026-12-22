package com.sabinaya.pixelmm;

import static org.junit.Assert.assertEquals;

import com.sabinaya.pixelmm.theme.PixelThemeMode;

import org.junit.Test;

public class ThemePreferenceTest {

    @Test
    public void knownStoredValuesRoundTrip() {
        assertEquals(PixelThemeMode.SYSTEM, PixelThemeMode.fromStored("SYSTEM"));
        assertEquals(PixelThemeMode.LIGHT, PixelThemeMode.fromStored("LIGHT"));
        assertEquals(PixelThemeMode.DARK, PixelThemeMode.fromStored("DARK"));
    }

    @Test
    public void missingOrUnknownValuesDefaultToSystem() {
        assertEquals(PixelThemeMode.SYSTEM, PixelThemeMode.fromStored(null));
        assertEquals(PixelThemeMode.SYSTEM, PixelThemeMode.fromStored(""));
        assertEquals(PixelThemeMode.SYSTEM, PixelThemeMode.fromStored("unexpected"));
    }
}
