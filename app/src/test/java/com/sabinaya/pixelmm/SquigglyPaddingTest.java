package com.sabinaya.pixelmm;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class SquigglyPaddingTest {

    @Test
    public void returnsMinusOneWhenStrokeWidthIsZero() {
        assertEquals(-1, SquigglyPadding.paddingFor(0f));
    }

    @Test
    public void returnsMinusOneWhenStrokeWidthIsNegative() {
        assertEquals(-1, SquigglyPadding.paddingFor(-2f));
    }

    @Test
    public void roundsHalfStrokeWidthUp() {
        assertEquals(1, SquigglyPadding.paddingFor(2f));
        assertEquals(2, SquigglyPadding.paddingFor(2.1f));
        assertEquals(1, SquigglyPadding.paddingFor(0.1f));
    }
}