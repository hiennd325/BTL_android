package com.hiennd325.btl_android.ui;

import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.hiennd325.btl_android.R;
import com.hiennd325.btl_android.database.DatabaseHelper;
import com.hiennd325.btl_android.model.Task;
import com.hiennd325.btl_android.util.AppExecutors;
import com.hiennd325.btl_android.util.AppPreferences;
import com.hiennd325.btl_android.util.DateUtils;
import com.hiennd325.btl_android.util.ReminderScheduler;
import com.hiennd325.btl_android.util.TaskBackupManager;

import java.util.Date;
import java.util.List;

public class SettingsActivity extends AppCompatActivity {

    private DatabaseHelper dbHelper;
    private ProgressBar progressLoading;
    private boolean suppressChipListeners;

    private final ActivityResultLauncher<String> exportLauncher =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("application/json"), this::handleExportUri);
    private final ActivityResultLauncher<String[]> importLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), this::handleImportUri);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        dbHelper = DatabaseHelper.getInstance(this);
        progressLoading = findViewById(R.id.progress_loading);
        findViewById(R.id.btn_settings_close).setOnClickListener(v -> finish());
        setupThemeSelector();
        setupLeadTimeSelector();
        setupQuietHoursControls();
        findViewById(R.id.btn_export_backup).setOnClickListener(v ->
                exportLauncher.launch("todo_backup_" + DateUtils.formatDbDate(new Date()) + ".json"));
        findViewById(R.id.btn_import_backup).setOnClickListener(v ->
                importLauncher.launch(new String[]{"application/json", "text/plain", "*/*"}));
    }

    private void setupQuietHoursControls() {
        com.google.android.material.materialswitch.MaterialSwitch switchQuiet = findViewById(R.id.switch_quiet_hours);
        android.widget.TextView btnStart = findViewById(R.id.btn_quiet_start_time);
        android.widget.TextView btnEnd = findViewById(R.id.btn_quiet_end_time);
        View timesLayout = findViewById(R.id.layout_quiet_hours_times);

        boolean enabled = AppPreferences.isQuietHoursEnabled(this);
        int startMins = AppPreferences.getQuietStartMinutes(this);
        int endMins = AppPreferences.getQuietEndMinutes(this);

        switchQuiet.setChecked(enabled);
        updateQuietHoursViews(timesLayout, btnStart, btnEnd, enabled, startMins, endMins);

        switchQuiet.setOnCheckedChangeListener((buttonView, isChecked) -> {
            AppPreferences.setQuietHoursEnabled(this, isChecked);
            updateQuietHoursViews(timesLayout, btnStart, btnEnd, isChecked,
                    AppPreferences.getQuietStartMinutes(this), AppPreferences.getQuietEndMinutes(this));
            rescheduleAfterQuietHoursChange();
        });

        btnStart.setOnClickListener(v -> showQuietTimePicker(true, AppPreferences.getQuietStartMinutes(this), pickedMinutes -> {
            AppPreferences.setQuietStartMinutes(this, pickedMinutes);
            updateQuietHoursViews(timesLayout, btnStart, btnEnd, AppPreferences.isQuietHoursEnabled(this),
                    pickedMinutes, AppPreferences.getQuietEndMinutes(this));
            rescheduleAfterQuietHoursChange();
        }));

        btnEnd.setOnClickListener(v -> showQuietTimePicker(false, AppPreferences.getQuietEndMinutes(this), pickedMinutes -> {
            AppPreferences.setQuietEndMinutes(this, pickedMinutes);
            updateQuietHoursViews(timesLayout, btnStart, btnEnd, AppPreferences.isQuietHoursEnabled(this),
                    AppPreferences.getQuietStartMinutes(this), pickedMinutes);
            rescheduleAfterQuietHoursChange();
        }));
    }

    private void updateQuietHoursViews(
            View timesLayout,
            android.widget.TextView btnStart,
            android.widget.TextView btnEnd,
            boolean enabled,
            int startMins,
            int endMins
    ) {
        if (timesLayout != null) {
            timesLayout.setAlpha(enabled ? 1.0f : 0.5f);
        }
        if (btnStart != null) {
            btnStart.setText(getString(R.string.quiet_time_format, getString(R.string.quiet_start_label), formatMinutesOfDay(startMins)));
        }
        if (btnEnd != null) {
            btnEnd.setText(getString(R.string.quiet_time_format, getString(R.string.quiet_end_label), formatMinutesOfDay(endMins)));
        }
    }

    private interface QuietTimePickedCallback {
        void onPicked(int minutes);
    }

    private void showQuietTimePicker(boolean isStart, int currentMinutes, QuietTimePickedCallback callback) {
        int normalized = AppPreferences.normalizeQuietMinutes(currentMinutes);
        int hour = normalized / 60;
        int minute = normalized % 60;
        android.app.TimePickerDialog dialog = new android.app.TimePickerDialog(
                this,
                (view, hourOfDay, minuteOfHour) -> {
                    int totalMinutes = AppPreferences.normalizeQuietMinutes(hourOfDay * 60 + minuteOfHour);
                    callback.onPicked(totalMinutes);
                },
                hour,
                minute,
                android.text.format.DateFormat.is24HourFormat(this)
        );
        dialog.setTitle(getString(isStart ? R.string.quiet_start_label : R.string.quiet_end_label));
        dialog.show();
    }

    private String formatMinutesOfDay(int minutesOfDay) {
        int normalized = AppPreferences.normalizeQuietMinutes(minutesOfDay);
        java.util.Calendar cal = java.util.Calendar.getInstance();
        cal.set(java.util.Calendar.HOUR_OF_DAY, normalized / 60);
        cal.set(java.util.Calendar.MINUTE, normalized % 60);
        return android.text.format.DateFormat.getTimeFormat(this).format(cal.getTime());
    }

    private void rescheduleAfterQuietHoursChange() {
        Context appCtx = getApplicationContext();
        AppExecutors.getInstance().diskIO().execute(() -> {
            ReminderScheduler.rescheduleAllReminders(appCtx);
            toastOnMain(getString(R.string.quiet_hours_updated));
        });
    }

    private void setLoading(boolean loading) {
        if (progressLoading != null) {
            progressLoading.setVisibility(loading ? View.VISIBLE : View.GONE);
        }
    }

    private void toastOnMain(String msg) {
        AppExecutors.getInstance().mainThread().execute(() -> {
            if (!isFinishing() && !isDestroyed()) Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
        });
    }

    private void setupThemeSelector() {
        ChipGroup group = findViewById(R.id.chip_group_theme);
        int cur = AppPreferences.getThemeMode(this);
        suppressChipListeners = true;
        ((Chip) findViewById(cur == AppCompatDelegate.MODE_NIGHT_NO ? R.id.chip_theme_light
                : cur == AppCompatDelegate.MODE_NIGHT_YES ? R.id.chip_theme_dark : R.id.chip_theme_system)).setChecked(true);
        suppressChipListeners = false;

        group.setOnCheckedStateChangeListener((g, ids) -> {
            if (suppressChipListeners || ids.isEmpty()) return;
            int id = ids.get(0);
            int target = id == R.id.chip_theme_light ? AppCompatDelegate.MODE_NIGHT_NO
                    : id == R.id.chip_theme_dark ? AppCompatDelegate.MODE_NIGHT_YES
                    : AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
            if (target != AppPreferences.getThemeMode(this)) AppPreferences.setThemeMode(this, target);
        });
    }

    private void setupLeadTimeSelector() {
        ChipGroup group = findViewById(R.id.chip_group_lead_time);
        int cur = AppPreferences.getReminderLeadMinutes(this);
        suppressChipListeners = true;
        ((Chip) findViewById(cur == 0 ? R.id.chip_lead_0 : cur == 5 ? R.id.chip_lead_5
                : cur == 30 ? R.id.chip_lead_30 : R.id.chip_lead_15)).setChecked(true);
        suppressChipListeners = false;

        group.setOnCheckedStateChangeListener((g, ids) -> {
            if (suppressChipListeners || ids.isEmpty()) return;
            int id = ids.get(0);
            int mins = id == R.id.chip_lead_0 ? 0 : id == R.id.chip_lead_5 ? 5
                    : id == R.id.chip_lead_30 ? 30 : AppPreferences.DEFAULT_REMINDER_LEAD_MINUTES;
            if (mins != AppPreferences.getReminderLeadMinutes(this)) {
                AppPreferences.setReminderLeadMinutes(this, mins);
                Context appCtx = getApplicationContext();
                AppExecutors.getInstance().diskIO().execute(() -> {
                    ReminderScheduler.rescheduleAllReminders(appCtx);
                    toastOnMain(getString(R.string.reminder_timing_updated));
                });
            }
        });
    }

    private void handleExportUri(Uri uri) {
        if (uri == null) return;
        setLoading(true);
        AppExecutors.getInstance().diskIO().execute(() -> {
            String message;
            try {
                List<Task> all = dbHelper.getAllTasks();
                TaskBackupManager.writeStringToUri(getContentResolver(), uri, TaskBackupManager.serializeTasksToJson(all));
                message = getResources().getQuantityString(R.plurals.backup_export_success, all.size(), all.size());
            } catch (Exception e) {
                message = getString(R.string.backup_export_failed);
            }
            String finalMessage = message;
            AppExecutors.getInstance().mainThread().execute(() -> {
                if (isFinishing() || isDestroyed()) return;
                setLoading(false);
                Toast.makeText(this, finalMessage, Toast.LENGTH_SHORT).show();
            });
        });
    }

    private void handleImportUri(Uri uri) {
        if (uri == null) return;
        setLoading(true);
        AppExecutors.getInstance().diskIO().execute(() -> {
            try {
                List<Task> parsed = TaskBackupManager.parseTasksFromJson(
                        TaskBackupManager.readStringFromUri(getContentResolver(), uri));
                AppExecutors.getInstance().mainThread().execute(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    setLoading(false);
                    if (parsed.isEmpty()) {
                        Toast.makeText(this, R.string.backup_import_empty, Toast.LENGTH_SHORT).show();
                    } else {
                        String msg = getResources().getQuantityString(R.plurals.backup_import_message, parsed.size(), parsed.size());
                        new AlertDialog.Builder(this)
                                .setTitle(R.string.backup_import_title)
                                .setMessage(msg)
                                .setPositiveButton(R.string.backup_import_merge, (d, w) -> performImport(parsed, false))
                                .setNeutralButton(R.string.backup_import_replace, (d, w) ->
                                        new AlertDialog.Builder(this)
                                                .setTitle(R.string.confirm_replace_title)
                                                .setMessage(R.string.confirm_replace_message)
                                                .setPositiveButton(R.string.confirm_replace_action, (d2, w2) -> performImport(parsed, true))
                                                .setNegativeButton(android.R.string.cancel, null)
                                                .show())
                                .setNegativeButton(R.string.cancel, null)
                                .show();
                    }
                });
            } catch (Exception e) {
                AppExecutors.getInstance().mainThread().execute(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    setLoading(false);
                    Toast.makeText(this, R.string.backup_import_invalid, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void performImport(List<Task> parsedTasks, boolean replaceExisting) {
        setLoading(true);
        Context appCtx = getApplicationContext();
        AppExecutors.getInstance().diskIO().execute(() -> {
            try {
                if (replaceExisting) ReminderScheduler.cancelReminders(appCtx, dbHelper.getUnfinishedScheduledTasks(null));
                int imported = dbHelper.importTasks(parsedTasks, replaceExisting);
                AppPreferences.markInitialSeedCompleted(appCtx);
                ReminderScheduler.rescheduleAllReminders(appCtx);
                String successMsg = getResources().getQuantityString(R.plurals.backup_import_success, imported, imported);
                AppExecutors.getInstance().mainThread().execute(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    setLoading(false);
                    Toast.makeText(this, successMsg, Toast.LENGTH_SHORT).show();
                });
            } catch (Exception e) {
                AppExecutors.getInstance().mainThread().execute(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    setLoading(false);
                    Toast.makeText(this, R.string.error_import_failed, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }
}
