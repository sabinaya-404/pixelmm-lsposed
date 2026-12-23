package com.sabinaya.pixelmm;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.SharedPreferences;
import android.content.res.TypedArray;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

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

        int background = themeColor(android.R.attr.windowBackground);
        int foreground = themeColor(android.R.attr.textColorPrimary);
        int secondary = themeColor(android.R.attr.textColorSecondary);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(background);
        int pad = (int) (24 * getResources().getDisplayMetrics().density);
        root.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(this);
        title.setText(R.string.settings_title);
        title.setTextColor(foreground);
        title.setTextSize(28);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText(R.string.settings_subtitle);
        subtitle.setTextColor(secondary);
        subtitle.setTextSize(16);
        LinearLayout.LayoutParams subtitleParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        subtitleParams.topMargin = pad / 2;
        subtitle.setLayoutParams(subtitleParams);
        root.addView(subtitle);

        mediaCardsSwitch = switchRow(root, getString(R.string.settings_media_cards),
                SettingsKeys.MEDIA_CARDS);
        controlCenterSwitch = switchRow(root, getString(R.string.settings_control_center),
                SettingsKeys.CONTROL_CENTER);

        statusView = new TextView(this);
        statusView.setTextColor(secondary);
        statusView.setTextSize(14);
        LinearLayout.LayoutParams statusParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        statusParams.topMargin = pad;
        statusView.setLayoutParams(statusParams);
        root.addView(statusView);

        Button copyReport = new Button(this);
        copyReport.setText(R.string.settings_copy_device_report);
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
        toggle.setTextColor(themeColor(android.R.attr.textColorPrimary));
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
                toast(getString(R.string.settings_open_from_manager));
                refreshSwitches();
                return;
            }
            try {
                service.getRemotePreferences(SettingsKeys.REMOTE_PREFS)
                        .edit().putBoolean(key, checked).apply();
                if (SettingsKeys.MEDIA_CARDS.equals(key)) {
                    currentMediaCards = checked;
                } else {
                    currentControlCenter = checked;
                }
                toast(getString(R.string.settings_saved));
            } catch (Throwable t) {
                toast(getString(R.string.settings_save_failed, String.valueOf(t.getMessage())));
                refreshSwitches();
            }
        });
        root.addView(toggle);
        return toggle;
    }

    private void refreshSwitches() {
        XposedService service = PixelMmApp.service();
        boolean mediaCards = SettingsKeys.DEFAULT_MEDIA_CARDS;
        boolean controlCenter = SettingsKeys.DEFAULT_CONTROL_CENTER;
        if (service != null) {
            try {
                SharedPreferences prefs = service.getRemotePreferences(SettingsKeys.REMOTE_PREFS);
                mediaCards = prefs.getBoolean(SettingsKeys.MEDIA_CARDS,
                        SettingsKeys.DEFAULT_MEDIA_CARDS);
                controlCenter = prefs.getBoolean(SettingsKeys.CONTROL_CENTER,
                        SettingsKeys.DEFAULT_CONTROL_CENTER);
            } catch (Throwable ignored) {
            }
        }
        currentMediaCards = mediaCards;
        currentControlCenter = controlCenter;
        if (statusView != null) {
            // Remote prefs are read-only inside the hooked process, so hooks cannot
            // write their status back here; the summary lines live in LSPosed logs.
            statusView.setText(getString(R.string.settings_hook_status_unknown,
                    DiagnosticsReport.STATUS_HINT));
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
                currentControlCenter);
        ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        clipboard.setPrimaryClip(ClipData.newPlainText(getString(R.string.settings_clip_label), report));
        toast(getString(R.string.settings_device_report_copied));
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

    private final ExecutorService restartExecutor =
            Executors.newSingleThreadExecutor(r -> {
                Thread thread = new Thread(r, "pixelmm-restart-systemui");
                thread.setDaemon(true);
                return thread;
            });

    private volatile Future<?> restartFuture;

    private void restartSystemUi() {
        Future<?> previous = restartFuture;
        if (previous != null && !previous.isDone()) {
            return; // A restart is already running; ignore repeat taps.
        }
        restartFuture = restartExecutor.submit(() -> {
            String message = runRestartCommand();
            runOnUiThread(() -> {
                if (!isDestroyed()) {
                    Toast.makeText(this, message, Toast.LENGTH_LONG).show();
                }
            });
            return null;
        });
    }

    private String runRestartCommand() {
        Process process = null;
        String error = null;
        try {
            // SystemUI is a persistent system app, so the system restarts it after the kill.
            process = new ProcessBuilder(
                    "su", "-c",
                    "killall com.android.systemui || pkill -f com.android.systemui")
                    .redirectErrorStream(true)
                    .start();
            process.getOutputStream().close();
            String output = readAll(process.getInputStream());
            boolean finished = process.waitFor(10, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                error = getString(R.string.settings_restart_timeout);
            } else if (!output.isEmpty()) {
                error = output;
            } else if (process.exitValue() != 0) {
                // A denied su request exits non-zero without running the command.
                error = getString(R.string.settings_restart_denied);
            }
        } catch (Throwable t) {
            error = t.getMessage() == null ? t.toString() : t.getMessage();
        } finally {
            if (process != null && process.isAlive()) {
                process.destroyForcibly();
            }
        }
        return error == null
                ? getString(R.string.settings_restart_started)
                : getString(R.string.settings_restart_failed, error);
    }

    private static String readAll(InputStream input) throws Exception {
        StringBuilder text = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(input, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                text.append(line).append(' ');
            }
        }
        return text.toString().trim();
    }

    @Override
    protected void onDestroy() {
        Future<?> future = restartFuture;
        if (future != null) future.cancel(true);
        restartExecutor.shutdownNow();
        super.onDestroy();
    }

    private int themeColor(int attr) {
        TypedArray array = obtainStyledAttributes(new int[]{attr});
        try {
            return array.getColor(0, 0);
        } finally {
            array.recycle();
        }
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
