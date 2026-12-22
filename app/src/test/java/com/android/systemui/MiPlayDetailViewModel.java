package com.android.systemui;

/** Test stand-in for the plugin-side MiPlay detail view model. */
public class MiPlayDetailViewModel {

    public static final MiPlayDetailViewModel INSTANCE = new MiPlayDetailViewModel();

    public boolean isLocalPlaying() {
        return true;
    }
}