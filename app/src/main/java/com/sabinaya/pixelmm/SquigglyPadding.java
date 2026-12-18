package com.sabinaya.pixelmm;

/** Turns a SquigglyProgress stroke width into the padding its round cap needs. */
final class SquigglyPadding {

    private SquigglyPadding() {
    }

    /** Returns padding in pixels, or -1 when there is no stroke to pad for. */
    static int paddingFor(float strokeWidth) {
        if (strokeWidth <= 0f) {
            return -1;
        }
        return (int) Math.ceil(strokeWidth / 2f);
    }
}