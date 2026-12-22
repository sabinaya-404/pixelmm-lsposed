package com.sabinaya.pixelmm;

import android.app.Activity;
import android.app.AlertDialog;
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

import java.io.BufferedReader;
import java.io.InputStreamReader;

import io.github.libxposed.service.XposedService;

/** Two surface toggles backed by remote preferences, applied over hot reload. */
public final class SettingsActivity extends Activity {

    private Switch mediaCardsSwitch;
    private Switch controlCenterSwitch;
    private TextView statusView;

    private boolean currentMediaCards = true;
    private boolean currentControlCenter = true;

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

        Button restartSystemUi = new Button(this);
        restartSystemUi.setText(R.string.settings_restart_systemui);
        LinearLayout.LayoutParams restartParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        restartParams.topMargin = pad / 2;
        restartSystemUi.setLayoutParams(restartParams);
        restartSystemUi.setOnClickListener(v -> confirmRestartSystemUi());
        root.addView(restartSystemUi);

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
        if (service != null) {
            try {
                SharedPreferences prefs = service.getRemotePreferences("settings");
                mediaCards = prefs.getBoolean("media_cards", true);
                controlCenter = prefs.getBoolean("controlcenter", true);
            } catch (Throwable ignored) {
            }
        }
        currentMediaCards = mediaCards;
        currentControlCenter = controlCenter;
        if (statusView != null) {
            // Remote prefs are read-only inside the hooked process, so hooks cannot
            // write their status back here; the summary lines live in LSPosed logs.
            statusView.setText("Hook status: " + DiagnosticsReport.NO_STATUS
                    + " (" + DiagnosticsReport.STATUS_HINT + ")");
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
        String report = DiagnosticsReport.build(
                BuildConfig.VERSION_NAME,
                Build.MANUFACTURER + " " + Build.MODEL,
                Build.VERSION.SDK_INT,
                Diag.profile(Build.VERSION.SDK_INT),
                Build.DISPLAY,
                Build.VERSION.INCREMENTAL,
                currentMediaCards,
                currentControlCenter,
                DiagnosticsReport.NO_STATUS,
                "n/a");
        ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        clipboard.setPrimaryClip(ClipData.newPlainText("PixelMM diagnostics", report));
        toast("Diagnostic report copied.");
    }

    private void confirmRestartSystemUi() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.settings_restart_title)
                .setMessage(R.string.settings_restart_message)
                .setPositiveButton(R.string.settings_restart_confirm,
                        (dialog, which) -> restartSystemUi())
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void restartSystemUi() {
        new Thread(() -> {
            String error = null;
            try {
                // SystemUI is a persistent system app, so the system restarts it after the kill.
                Process process = Runtime.getRuntime().exec(new String[]{
                        "su", "-c",
                        "killall com.android.systemui || pkill -f com.android.systemui"});
                process.getOutputStream().close();
                try (BufferedReader output = new BufferedReader(
                        new InputStreamReader(process.getInputStream()))) {
                    String line;
                    StringBuilder text = new StringBuilder();
                    while ((line = output.readLine()) != null) {
                        text.append(line).append(' ');
                    }
                    if (text.length() > 0) error = text.toString().trim();
                }
                int exit = process.waitFor();
                // A denied su request exits non-zero without running the command.
                if (exit != 0 && error == null) error = getString(R.string.settings_restart_denied);
            } catch (Throwable t) {
                error = t.getMessage() == null ? t.toString() : t.getMessage();
            }
            String message = error == null
                    ? getString(R.string.settings_restart_started)
                    : getString(R.string.settings_restart_failed, error);
            runOnUiThread(() -> Toast.makeText(this, message, Toast.LENGTH_LONG).show());
        }, "pixelmm-restart-systemui").start();
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
