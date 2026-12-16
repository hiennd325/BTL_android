package com.hiennd325.btl_android.ui;

import android.Manifest;
import android.app.DatePickerDialog;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.hiennd325.btl_android.R;
import com.hiennd325.btl_android.database.DatabaseHelper;
import com.hiennd325.btl_android.model.Category;
import com.hiennd325.btl_android.model.Priority;
import com.hiennd325.btl_android.model.RepeatRule;
import com.hiennd325.btl_android.model.Subtask;
import com.hiennd325.btl_android.model.Task;
import com.hiennd325.btl_android.util.AppExecutors;
import com.hiennd325.btl_android.util.DateUtils;
import com.hiennd325.btl_android.util.ReminderScheduler;
import com.hiennd325.btl_android.util.UiUtils;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

public class TaskDetailActivity extends AppCompatActivity {

    public static final String EXTRA_TASK_ID = "TASK_ID";
    public static final String EXTRA_INITIAL_DATE = "INITIAL_DATE";
    public static final String EXTRA_INITIAL_TITLE = "INITIAL_TITLE";
    public static final String EXTRA_INITIAL_CATEGORY = "INITIAL_CATEGORY";
    public static final String EXTRA_INITIAL_PRIORITY = "INITIAL_PRIORITY";

    private static final String STATE_SELECTED_DATE = "state_selected_date";
    private static final String STATE_INITIAL_FINGERPRINT = "state_initial_fingerprint";
    private static final String STATE_PERMISSION_PROMPT_SHOWN = "state_permission_prompt_shown";
    private static final String STATE_SUBTASK_TITLES = "state_subtask_titles";
    private static final String STATE_SUBTASK_COMPLETED = "state_subtask_completed";
    private static final String STATE_SUBTASK_IDS = "state_subtask_ids";
    private static final String STATE_TASK_COMPLETED = "state_task_completed";
    private static final String STATE_TASK_ARCHIVED = "state_task_archived";
    private static final String STATE_TASK_LOADED = "state_task_loaded";

    private static final int[] HOUR_VALUES = {
            -1, 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23
    };
    private static final int[] DURATION_VALUES = {1, 2, 3, 4};

    private ImageView btnDeleteTask;
    private EditText etTaskTitle, etTaskNotes, etTaskTags;
    private ChipGroup chipGroupCategory;
    private Chip chipHealth, chipWork, chipMental, chipOthers;
    private Chip chipPriorityNone, chipPriorityLow, chipPriorityMedium, chipPriorityHigh;
    private Chip chipRepeatNone, chipRepeatDaily, chipRepeatWeekly, chipRepeatMonthly;
    private TextView tvTaskDate;
    private Spinner spinnerStartHour, spinnerDuration;
    private View layoutDurationContainer, btnSave, btnArchiveTask;
    private LinearLayout layoutDetailSubtasks;
    private ProgressBar progressLoading;

    private DatabaseHelper dbHelper;
    private long taskId = -1;
    private Task currentTask;
    private final List<Subtask> currentSubtasks = new ArrayList<>();
    private String selectedDate;
    private String initialFingerprint;
    private boolean isSaving, permissionPromptShown;

    private final ActivityResultLauncher<String> notifPermLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), g -> performSaveTask());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_task_detail);
        dbHelper = DatabaseHelper.getInstance(this);

        initViews();
        setupSpinners();
        setupListeners();

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() { handleCloseAttempt(); }
        });

        taskId = getIntent().getLongExtra(EXTRA_TASK_ID, -1);
        if (savedInstanceState != null) {
            restoreInstanceState(savedInstanceState);
        } else if (taskId != -1) {
            loadExistingTask(taskId);
        } else {
            btnDeleteTask.setVisibility(View.GONE);
            String initialTitle = getIntent().getStringExtra(EXTRA_INITIAL_TITLE);
            if (!TextUtils.isEmpty(initialTitle)) {
                etTaskTitle.setText(initialTitle);
                etTaskTitle.setSelection(initialTitle.length());
            }
            String initialCategory = getIntent().getStringExtra(EXTRA_INITIAL_CATEGORY);
            selectCategoryChip(initialCategory != null ? Category.fromString(initialCategory) : Category.HEALTH);
            Priority initialPriority = Priority.fromLevel(
                    getIntent().getIntExtra(EXTRA_INITIAL_PRIORITY, Priority.NONE.getLevel()));
            selectPriorityChip(initialPriority);
            initialFingerprint = formFingerprint();
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_SELECTED_DATE, selectedDate);
        outState.putString(STATE_INITIAL_FINGERPRINT, initialFingerprint);
        outState.putBoolean(STATE_PERMISSION_PROMPT_SHOWN, permissionPromptShown);
        outState.putBoolean(STATE_TASK_LOADED, currentTask != null);
        if (currentTask != null) {
            outState.putBoolean(STATE_TASK_COMPLETED, currentTask.isCompleted());
            outState.putBoolean(STATE_TASK_ARCHIVED, currentTask.isArchived());
        }
        int count = currentSubtasks.size();
        ArrayList<String> titles = new ArrayList<>(count);
        boolean[] completed = new boolean[count];
        long[] ids = new long[count];
        for (int i = 0; i < count; i++) {
            Subtask s = currentSubtasks.get(i);
            titles.add(s.getTitle());
            completed[i] = s.isCompleted();
            ids[i] = s.getId();
        }
        outState.putStringArrayList(STATE_SUBTASK_TITLES, titles);
        outState.putBooleanArray(STATE_SUBTASK_COMPLETED, completed);
        outState.putLongArray(STATE_SUBTASK_IDS, ids);
    }

    private void restoreInstanceState(@NonNull Bundle state) {
        String savedDate = state.getString(STATE_SELECTED_DATE);
        if (savedDate != null) {
            selectedDate = savedDate;
            updateDateDisplay();
        }
        initialFingerprint = state.getString(STATE_INITIAL_FINGERPRINT);
        permissionPromptShown = state.getBoolean(STATE_PERMISSION_PROMPT_SHOWN, false);
        if (taskId != -1) {
            if (!state.getBoolean(STATE_TASK_LOADED, false)) {
                loadExistingTask(taskId);
                return;
            }
            btnDeleteTask.setVisibility(View.VISIBLE);
            currentTask = new Task(taskId, "", Category.OTHERS, selectedDate, -1, 1,
                    state.getBoolean(STATE_TASK_COMPLETED, false));
            currentTask.setArchived(state.getBoolean(STATE_TASK_ARCHIVED, false));
            updateArchiveButton(currentTask.isArchived());
        } else {
            btnDeleteTask.setVisibility(View.GONE);
        }
        updateDurationState(getSelectedStartHour() >= 0);
        currentSubtasks.clear();
        ArrayList<String> titles = state.getStringArrayList(STATE_SUBTASK_TITLES);
        boolean[] completed = state.getBooleanArray(STATE_SUBTASK_COMPLETED);
        long[] ids = state.getLongArray(STATE_SUBTASK_IDS);
        if (titles != null && completed != null && ids != null) {
            int count = Math.min(titles.size(), Math.min(completed.length, ids.length));
            for (int i = 0; i < count; i++) {
                currentSubtasks.add(new Subtask(ids[i], taskId, titles.get(i), completed[i]));
            }
        }
        renderSubtasks();
    }

    private void setLoading(boolean loading) {
        if (progressLoading != null) {
            progressLoading.setVisibility(loading ? View.VISIBLE : View.GONE);
        }
    }

    private void initViews() {
        btnDeleteTask = findViewById(R.id.btn_delete_task);
        etTaskTitle = findViewById(R.id.et_task_title);
        etTaskNotes = findViewById(R.id.et_task_notes);
        etTaskTags = findViewById(R.id.et_task_tags);
        chipGroupCategory = findViewById(R.id.chip_group_category);
        chipHealth = findViewById(R.id.chip_health);
        chipWork = findViewById(R.id.chip_work);
        chipMental = findViewById(R.id.chip_mental);
        chipOthers = findViewById(R.id.chip_others);
        chipPriorityNone = findViewById(R.id.chip_priority_none);
        chipPriorityLow = findViewById(R.id.chip_priority_low);
        chipPriorityMedium = findViewById(R.id.chip_priority_medium);
        chipPriorityHigh = findViewById(R.id.chip_priority_high);
        chipRepeatNone = findViewById(R.id.chip_repeat_none);
        chipRepeatDaily = findViewById(R.id.chip_repeat_daily);
        chipRepeatWeekly = findViewById(R.id.chip_repeat_weekly);
        chipRepeatMonthly = findViewById(R.id.chip_repeat_monthly);
        tvTaskDate = findViewById(R.id.tv_task_date);
        spinnerStartHour = findViewById(R.id.spinner_start_hour);
        spinnerDuration = findViewById(R.id.spinner_duration);
        layoutDurationContainer = findViewById(R.id.layout_duration_container);
        layoutDetailSubtasks = findViewById(R.id.layout_detail_subtasks);
        btnSave = findViewById(R.id.btn_save);
        btnArchiveTask = findViewById(R.id.btn_archive_task);
        progressLoading = findViewById(R.id.progress_loading);

        UiUtils.applyChoiceChipColors(chipHealth, R.color.cat_health_bg, R.color.cat_health_accent, R.color.cat_health_badge_text);
        UiUtils.applyChoiceChipColors(chipWork, R.color.cat_work_bg, R.color.cat_work_accent, R.color.cat_work_badge_text);
        UiUtils.applyChoiceChipColors(chipMental, R.color.cat_mental_bg, R.color.cat_mental_accent, R.color.cat_mental_badge_text);
        UiUtils.applyChoiceChipColors(chipOthers, R.color.cat_others_bg, R.color.cat_others_accent, R.color.cat_others_badge_text);
        UiUtils.applyChoiceChipColors(chipPriorityLow, R.color.priority_low_bg, R.color.priority_low_text, R.color.priority_low_text);
        UiUtils.applyChoiceChipColors(chipPriorityMedium, R.color.priority_medium_bg, R.color.priority_medium_text, R.color.priority_medium_text);
        UiUtils.applyChoiceChipColors(chipPriorityHigh, R.color.priority_high_bg, R.color.priority_high_text, R.color.priority_high_text);

        selectedDate = getIntent().getStringExtra(EXTRA_INITIAL_DATE);
        if (selectedDate == null) selectedDate = DateUtils.formatDbDate(new Date());
        updateDateDisplay();
    }

    private void updateDateDisplay() {
        Date d = DateUtils.parseDbDate(selectedDate);
        tvTaskDate.setText(d != null ? DateUtils.formatDisplayDate(d) : selectedDate);
    }

    private void showDatePicker() {
        Calendar cal = Calendar.getInstance();
        Date d = DateUtils.parseDbDate(selectedDate);
        if (d != null) cal.setTime(d);
        new DatePickerDialog(this, (v, y, m, day) -> {
            Calendar sel = Calendar.getInstance();
            sel.set(y, m, day, 0, 0, 0);
            sel.set(Calendar.MILLISECOND, 0);
            selectedDate = DateUtils.formatDbDate(sel.getTime());
            updateDateDisplay();
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void bindSpinner(Spinner spinner, int arrayRes) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item,
                getResources().getStringArray(arrayRes));
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
    }

    private void setupSpinners() {
        bindSpinner(spinnerStartHour, R.array.start_hour_labels);
        bindSpinner(spinnerDuration, R.array.duration_labels);
        spinnerStartHour.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                updateDurationState(HOUR_VALUES[pos] >= 0);
            }
            @Override public void onNothingSelected(AdapterView<?> p) {}
        });
        updateDurationState(false);
    }

    private void updateDurationState(boolean hasSchedule) {
        spinnerDuration.setEnabled(hasSchedule);
        if (layoutDurationContainer != null) layoutDurationContainer.setAlpha(hasSchedule ? 1.0f : 0.45f);
    }

    private void setupListeners() {
        findViewById(R.id.btn_close).setOnClickListener(v -> handleCloseAttempt());
        tvTaskDate.setOnClickListener(v -> showDatePicker());
        findViewById(R.id.btn_add_subtask_row).setOnClickListener(v -> showSubtaskDialog(null));
        btnSave.setOnClickListener(v -> saveTask());
        btnArchiveTask.setOnClickListener(v -> toggleArchiveTask());

        btnDeleteTask.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle(R.string.delete_task_title)
                .setMessage(R.string.delete_task_message)
                .setPositiveButton(R.string.delete, (d, w) -> {
                    ReminderScheduler.cancelReminder(getApplicationContext(), taskId);
                    AppExecutors.getInstance().diskIO().execute(() -> {
                        dbHelper.deleteTask(taskId);
                        AppExecutors.getInstance().mainThread().execute(() -> {
                            if (!isFinishing() && !isDestroyed()) {
                                Toast.makeText(this, R.string.task_deleted, Toast.LENGTH_SHORT).show();
                                finish();
                            }
                        });
                    });
                })
                .setNegativeButton(R.string.cancel, null)
                .show());
    }

    private void loadExistingTask(long id) {
        setLoading(true);
        AppExecutors.getInstance().diskIO().execute(() -> {
            Task task = dbHelper.getTaskById(id);
            AppExecutors.getInstance().mainThread().execute(() -> {
                if (isFinishing() || isDestroyed()) return;
                setLoading(false);
                currentTask = task;
                if (currentTask == null) {
                    Toast.makeText(this, R.string.task_not_found, Toast.LENGTH_SHORT).show();
                    finish();
                    return;
                }
                btnDeleteTask.setVisibility(View.VISIBLE);
                updateArchiveButton(currentTask.isArchived());
                etTaskTitle.setText(currentTask.getTitle());
                etTaskNotes.setText(currentTask.getNotes());
                etTaskTags.setText(DatabaseHelper.serializeTags(currentTask.getTags()));
                if (currentTask.getDate() != null) {
                    selectedDate = currentTask.getDate();
                    updateDateDisplay();
                }

                selectCategoryChip(currentTask.getCategory());
                selectPriorityChip(currentTask.getPriority());

                (currentTask.getRepeatRule() == RepeatRule.DAILY ? chipRepeatDaily
                        : currentTask.getRepeatRule() == RepeatRule.WEEKLY ? chipRepeatWeekly
                        : currentTask.getRepeatRule() == RepeatRule.MONTHLY ? chipRepeatMonthly : chipRepeatNone).setChecked(true);

                int hourIdx = indexOf(HOUR_VALUES, currentTask.getStartHour());
                spinnerStartHour.setSelection(hourIdx);
                updateDurationState(HOUR_VALUES[hourIdx] >= 0);
                spinnerDuration.setSelection(indexOf(DURATION_VALUES, currentTask.getDurationHours()));

                currentSubtasks.clear();
                if (currentTask.getSubtasks() != null) currentSubtasks.addAll(currentTask.getSubtasks());
                renderSubtasks();
                initialFingerprint = formFingerprint();
            });
        });
    }

    private static int indexOf(int[] arr, int val) {
        for (int i = 0; i < arr.length; i++) if (arr[i] == val) return i;
        return 0;
    }

    private int getSelectedStartHour() {
        int pos = spinnerStartHour.getSelectedItemPosition();
        return (pos >= 0 && pos < HOUR_VALUES.length) ? HOUR_VALUES[pos] : -1;
    }

    private int getSelectedDuration() {
        int pos = spinnerDuration.getSelectedItemPosition();
        return (pos >= 0 && pos < DURATION_VALUES.length) ? DURATION_VALUES[pos] : 1;
    }

    private String formFingerprint() {
        StringBuilder sb = new StringBuilder();
        sb.append(etTaskTitle.getText().toString().trim()).append('\0')
                .append(getSelectedCategory()).append('\0')
                .append(getSelectedPriority()).append('\0')
                .append(getSelectedRepeatRule()).append('\0')
                .append(etTaskNotes.getText().toString().trim()).append('\0')
                .append(DatabaseHelper.serializeTags(DatabaseHelper.parseTags(etTaskTags.getText().toString()))).append('\0')
                .append(currentTask != null && currentTask.isArchived()).append('\0')
                .append(selectedDate).append('\0')
                .append(getSelectedStartHour()).append('\0')
                .append(getSelectedDuration());
        for (Subtask s : currentSubtasks) {
            sb.append('\0').append(s.getTitle()).append(':').append(s.isCompleted());
        }
        return sb.toString();
    }

    private void updateArchiveButton(boolean archived) {
        if (btnArchiveTask == null) return;
        btnArchiveTask.setVisibility(View.VISIBLE);
        if (btnArchiveTask instanceof android.widget.TextView) {
            ((android.widget.TextView) btnArchiveTask).setText(archived ? R.string.restore : R.string.archive);
        }
    }

    private void showOnUi(Runnable action) {
        runOnUiThread(() -> {
            if (!isFinishing() && !isDestroyed()) action.run();
        });
    }

    private void toggleArchiveTask() {
        if (currentTask == null || taskId <= 0 || isSaving) return;
        boolean targetArchived = !currentTask.isArchived();
        isSaving = true;
        btnSave.setEnabled(false);
        btnArchiveTask.setEnabled(false);
        setLoading(true);
        Context appCtx = getApplicationContext();
        if (targetArchived) {
            ReminderScheduler.cancelReminder(appCtx, taskId);
        }
        AppExecutors.getInstance().diskIO().execute(() -> {
            try {
                currentTask.setArchived(targetArchived);
                dbHelper.setTaskArchived(taskId, targetArchived);
                if (!targetArchived) {
                    ReminderScheduler.scheduleReminder(appCtx, currentTask);
                }
                showOnUi(() -> {
                    setLoading(false);
                    Toast.makeText(this, targetArchived ? R.string.task_archived : R.string.task_restored, Toast.LENGTH_SHORT).show();
                    finish();
                });
            } catch (Exception e) {
                showOnUi(() -> {
                    setLoading(false);
                    isSaving = false;
                    btnSave.setEnabled(true);
                    btnArchiveTask.setEnabled(true);
                    Toast.makeText(this, R.string.error_save_task_failed, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void handleCloseAttempt() {
        if (initialFingerprint != null && !initialFingerprint.equals(formFingerprint())) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.discard_changes_title)
                    .setMessage(R.string.discard_changes_message)
                    .setPositiveButton(R.string.discard, (d, w) -> finish())
                    .setNegativeButton(R.string.cancel, null)
                    .show();
        } else {
            finish();
        }
    }

    private void renderSubtasks() {
        layoutDetailSubtasks.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);
        for (int i = 0; i < currentSubtasks.size(); i++) {
            int idx = i;
            Subtask sub = currentSubtasks.get(i);
            View v = inflater.inflate(R.layout.item_subtask_row, layoutDetailSubtasks, false);
            CheckBox cb = v.findViewById(R.id.cb_subtask);
            TextView tv = v.findViewById(R.id.tv_subtask_title);
            ImageView ivDelete = v.findViewById(R.id.iv_delete_subtask);

            tv.setText(sub.getTitle());
            cb.setChecked(sub.isCompleted());
            ivDelete.setVisibility(View.VISIBLE);
            cb.setOnCheckedChangeListener((bv, checked) -> sub.setCompleted(checked));
            tv.setOnClickListener(view -> showSubtaskDialog(sub));
            ivDelete.setOnClickListener(view -> {
                currentSubtasks.remove(idx);
                renderSubtasks();
            });
            layoutDetailSubtasks.addView(v);
        }
    }

    private void showSubtaskDialog(@Nullable Subtask existing) {
        boolean isEdit = existing != null;
        EditText input = new EditText(this);
        input.setHint(R.string.subtask_title_hint);
        int padH = (int) UiUtils.dpToPx(this, 20), padV = (int) UiUtils.dpToPx(this, 12);
        input.setPadding(padH, padV, padH, padV);
        if (isEdit && existing.getTitle() != null) {
            input.setText(existing.getTitle());
            input.setSelection(existing.getTitle().length());
        }
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(isEdit ? R.string.edit_subtask_title : R.string.add_subtask_title)
                .setView(input)
                .setPositiveButton(isEdit ? R.string.save : R.string.add, null)
                .setNegativeButton(R.string.cancel, null)
                .create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String title = input.getText().toString().trim();
            if (TextUtils.isEmpty(title)) {
                input.setError(getString(R.string.error_subtask_empty));
                return;
            }
            if (isEdit) existing.setTitle(title);
            else currentSubtasks.add(new Subtask(title));
            renderSubtasks();
            dialog.dismiss();
        });
    }

    private void selectCategoryChip(Category category) {
        (category == Category.HEALTH ? chipHealth
                : category == Category.WORK ? chipWork
                : category == Category.MENTAL_HEALTH ? chipMental : chipOthers).setChecked(true);
    }

    private void selectPriorityChip(Priority priority) {
        (priority == Priority.LOW ? chipPriorityLow
                : priority == Priority.MEDIUM ? chipPriorityMedium
                : priority == Priority.HIGH ? chipPriorityHigh : chipPriorityNone).setChecked(true);
    }

    private Category getSelectedCategory() {
        int id = chipGroupCategory.getCheckedChipId();
        if (id == R.id.chip_work) return Category.WORK;
        if (id == R.id.chip_mental) return Category.MENTAL_HEALTH;
        if (id == R.id.chip_others) return Category.OTHERS;
        return Category.HEALTH;
    }

    private Priority getSelectedPriority() {
        if (chipPriorityHigh.isChecked()) return Priority.HIGH;
        if (chipPriorityMedium.isChecked()) return Priority.MEDIUM;
        if (chipPriorityLow.isChecked()) return Priority.LOW;
        return Priority.NONE;
    }

    private RepeatRule getSelectedRepeatRule() {
        if (chipRepeatDaily.isChecked()) return RepeatRule.DAILY;
        if (chipRepeatWeekly.isChecked()) return RepeatRule.WEEKLY;
        if (chipRepeatMonthly.isChecked()) return RepeatRule.MONTHLY;
        return RepeatRule.NONE;
    }

    private void saveTask() {
        if (isSaving) return;
        if (TextUtils.isEmpty(etTaskTitle.getText().toString().trim())) {
            etTaskTitle.setError(getString(R.string.error_empty_title));
            etTaskTitle.requestFocus();
            return;
        }
        if (getSelectedStartHour() >= 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                && !permissionPromptShown) {
            permissionPromptShown = true;
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            return;
        }
        performSaveTask();
    }

    private void performSaveTask() {
        if (isSaving) return;
        String title = etTaskTitle.getText().toString().trim();
        if (TextUtils.isEmpty(title)) {
            etTaskTitle.setError(getString(R.string.error_empty_title));
            etTaskTitle.requestFocus();
            return;
        }
        isSaving = true;
        btnSave.setEnabled(false);
        setLoading(true);

        boolean isNew = currentTask == null;
        Task task = isNew ? new Task(-1, title, getSelectedCategory(), selectedDate,
                getSelectedStartHour(), getSelectedDuration(), false) : currentTask;
        task.setTitle(title);
        task.setCategory(getSelectedCategory());
        task.setPriority(getSelectedPriority());
        task.setRepeatRule(getSelectedRepeatRule());
        task.setNotes(etTaskNotes.getText().toString().trim());
        task.setTags(DatabaseHelper.parseTags(etTaskTags.getText().toString()));
        task.setDate(selectedDate);
        task.setStartHour(getSelectedStartHour());
        task.setDurationHours(getSelectedDuration());
        task.setSubtasks(new ArrayList<>(currentSubtasks));

        AppExecutors.getInstance().diskIO().execute(() -> {
            try {
                if (isNew) dbHelper.insertTask(task);
                else dbHelper.updateTask(task);
                if (task.isArchived()) ReminderScheduler.cancelReminder(getApplicationContext(), task.getId());
                else ReminderScheduler.scheduleReminder(getApplicationContext(), task);
                showOnUi(() -> {
                    setLoading(false);
                    Toast.makeText(this, isNew ? R.string.task_created : R.string.task_updated, Toast.LENGTH_SHORT).show();
                    finish();
                });
            } catch (Exception e) {
                showOnUi(() -> {
                    setLoading(false);
                    isSaving = false;
                    btnSave.setEnabled(true);
                    Toast.makeText(this, R.string.error_save_task_failed, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }
}
