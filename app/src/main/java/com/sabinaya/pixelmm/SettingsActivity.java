package com.sabinaya.pixelmm;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.text.DateFormat;
import java.util.Date;

import io.github.libxposed.service.XposedService;

/** Two surface toggles backed by remote preferences, applied over hot reload. */
public final class SettingsActivity extends Activity {

    private Switch mediaCardsSwitch;
    private Switch controlCenterSwitch;
    private TextView statusView;

    private boolean currentMediaCards = true;
    private boolean currentControlCenter = true;
    private String currentStatus;
    private long currentStatusTime;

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

        mediaCardsSwitch = switchRow(root, getString(R.string.settings_media_cards), "media_cards");
        controlCenterSwitch = switchRow(root, getString(R.string.settings_control_center), "controlcenter");

        statusView = new TextView(this);
        statusView.setTextColor(Color.parseColor("#BDBDBD"));
        statusView.setTextSize(14);
        LinearLayout.LayoutParams statusParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        statusParams.topMargin = pad;
        statusView.setLayoutParams(statusParams);
        root.addView(statusView);

        Button copyReport = new Button(this);
        copyReport.setText("Copy diagnostic report");
        LinearLayout.LayoutParams copyParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        copyParams.topMargin = pad / 2;
        copyReport.setLayoutParams(copyParams);
        copyReport.setOnClickListener(v -> copyReport());
        root.addView(copyReport);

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
                service.getRemotePreferences("settings").edit().putBoolean(key, checked).apply();
                if ("media_cards".equals(key)) {
                    currentMediaCards = checked;
                } else {
                    currentControlCenter = checked;
                }
                toast("Saved. Restart SystemUI to apply.");
            } catch (Throwable t) {
                toast("Could not save: " + t.getMessage());
                refreshSwitches();
            }
        });
        root.addView(toggle);
        return toggle;
    }

    private void refreshSwitches() {
        XposedService service = PixelMmApp.service();
        boolean mediaCards = true;
        boolean controlCenter = true;
        currentStatus = null;
        currentStatusTime = 0;
        if (service != null) {
            try {
                SharedPreferences prefs = service.getRemotePreferences("settings");
                mediaCards = prefs.getBoolean("media_cards", true);
                controlCenter = prefs.getBoolean("controlcenter", true);
                currentStatus = prefs.getString(Diag.STATUS_KEY, null);
                currentStatusTime = prefs.getLong(Diag.STATUS_TIME_KEY, 0);
            } catch (Throwable ignored) {
            }
        }
        currentMediaCards = mediaCards;
        currentControlCenter = controlCenter;
        if (statusView != null) {
            String status = currentStatus == null || currentStatus.isEmpty()
                    ? DiagnosticsReport.NO_STATUS : currentStatus;
            statusView.setText("Hook status: " + status);
        }
        updatingSwitches = true;
        try {
            mediaCardsSwitch.setChecked(mediaCards);
            controlCenterSwitch.setChecked(controlCenter);
        } finally {
            updatingSwitches = false;
        }
    }

    private void copyReport() {
        String updatedAt = currentStatusTime > 0
                ? DateFormat.getDateTimeInstance().format(new Date(currentStatusTime))
                : "never";
        String report = DiagnosticsReport.build(
                BuildConfig.VERSION_NAME,
                Build.MANUFACTURER + " " + Build.MODEL,
                Build.VERSION.SDK_INT,
                Diag.profile(Build.VERSION.SDK_INT),
                Build.DISPLAY,
                Build.VERSION.INCREMENTAL,
                currentMediaCards,
                currentControlCenter,
                currentStatus,
                updatedAt);
        ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        clipboard.setPrimaryClip(ClipData.newPlainText("PixelMM diagnostics", report));
        toast("Diagnostic report copied.");
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
