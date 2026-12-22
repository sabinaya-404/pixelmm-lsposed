package com.sabinaya.pixelmm;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import io.github.libxposed.service.XposedService;

/** Two surface toggles backed by remote preferences, applied over hot reload. */
public final class SettingsActivity extends Activity {

    private Switch mediaCardsSwitch;
    private Switch controlCenterSwitch;

    /** True while a refresh sets switch states, so the listener ignores those changes. */
    private boolean updatingSwitches;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#202124"));
        int pad = (int) (24 * getResources().getDisplayMetrics().density);
        root.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(this);
        title.setText(R.string.settings_title);
        title.setTextColor(Color.WHITE);
        title.setTextSize(28);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText(R.string.settings_subtitle);
        subtitle.setTextColor(Color.parseColor("#BDBDBD"));
        subtitle.setTextSize(16);
        LinearLayout.LayoutParams subtitleParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        subtitleParams.topMargin = pad / 2;
        subtitle.setLayoutParams(subtitleParams);
        root.addView(subtitle);

        mediaCardsSwitch = switchRow(root, getString(R.string.settings_media_cards), SettingsStore.KEY_MEDIA_CARDS);
        controlCenterSwitch = switchRow(root, getString(R.string.settings_control_center), SettingsStore.KEY_CONTROL_CENTER);
        openNewSettingsButton(root);

        setContentView(root);
        refreshSwitches();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // The service binder can arrive after onCreate, so read the prefs again here.
        refreshSwitches();
    }

    private Switch switchRow(LinearLayout root, String label, String key) {
        Switch toggle = new Switch(this);
        toggle.setText(label);
        toggle.setTextColor(Color.WHITE);
        toggle.setTextSize(18);
        toggle.setGravity(Gravity.START);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = (int) (20 * getResources().getDisplayMetrics().density);
        toggle.setLayoutParams(params);
        toggle.setOnCheckedChangeListener((button, checked) -> {
            if (updatingSwitches) return;
            XposedService service = PixelMmApp.service();
            if (service == null) {
                toast("Open these settings from LSPosed Manager so changes can sync.");
                refreshSwitches();
                return;
            }
            try {
                service.getRemotePreferences(SettingsStore.PREFS_NAME)
                        .edit().putBoolean(key, checked).apply();
                toast("Saved. Restart SystemUI to apply.");
            } catch (Throwable t) {
                toast("Could not save: " + t.getMessage());
                refreshSwitches();
            }
        });
        root.addView(toggle);
        return toggle;
    }

    private void openNewSettingsButton(LinearLayout root) {
        Button button = new Button(this);
        button.setText(R.string.settings_open_new);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = (int) (20 * getResources().getDisplayMetrics().density);
        button.setLayoutParams(params);
        button.setOnClickListener(v -> openNewSettings());
        root.addView(button);
    }

    private void openNewSettings() {
        try {
            startActivity(new Intent(this, ComposeSettingsActivity.class));
        } catch (Throwable t) {
            toast("Could not open the new settings screen.");
        }
    }

    private void refreshSwitches() {
        XposedService service = PixelMmApp.service();
        boolean mediaCards = true;
        boolean controlCenter = true;
        if (service != null) {
            try {
                SharedPreferences prefs = service.getRemotePreferences(SettingsStore.PREFS_NAME);
                mediaCards = prefs.getBoolean(SettingsStore.KEY_MEDIA_CARDS, true);
                controlCenter = prefs.getBoolean(SettingsStore.KEY_CONTROL_CENTER, true);
            } catch (Throwable ignored) {
            }
        }
        updatingSwitches = true;
        try {
            mediaCardsSwitch.setChecked(mediaCards);
            controlCenterSwitch.setChecked(controlCenter);
        } finally {
            updatingSwitches = false;
        }
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}