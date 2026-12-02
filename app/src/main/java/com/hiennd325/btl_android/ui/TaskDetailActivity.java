package com.hiennd325.btl_android.ui;

import android.Manifest;
import android.app.DatePickerDialog;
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
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.hiennd325.btl_android.R;
import com.hiennd325.btl_android.database.DatabaseHelper;
import com.hiennd325.btl_android.model.Category;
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

    private ImageView btnClose;
    private ImageView btnDeleteTask;
    private EditText etTaskTitle;
    private ChipGroup chipGroupCategory;
    private Chip chipHealth;
    private Chip chipWork;
    private Chip chipMental;
    private Chip chipOthers;

    private TextView tvTaskDate;
    private Spinner spinnerStartHour;
    private Spinner spinnerDuration;

    private LinearLayout layoutDetailSubtasks;
    private View btnAddSubtaskRow;
    private View btnSave;

    private DatabaseHelper dbHelper;
    private long taskId = -1;
    private Task currentTask;
    private final List<Subtask> currentSubtasks = new ArrayList<>();
    private String selectedDate;

    private final int[] hourValues = {
            -1,
            0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11,
            12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23
    };
    private final int[] durationValues = {1, 2, 3, 4};

    // Snapshot for unsaved changes detection
    private boolean isTaskLoaded = false;
    private String initialTitle = "";
    private Category initialCategory = Category.HEALTH;
    private String initialDate = "";
    private int initialStartHour = -1;
    private int initialDuration = 1;
    private final List<Subtask> initialSubtasks = new ArrayList<>();

    private boolean permissionPromptShown = false;
    private final ActivityResultLauncher<String> requestNotificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> performSaveTask());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_task_detail);

        dbHelper = DatabaseHelper.getInstance(this);

        initViews();
        setupSpinners();
        setupListeners();

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                handleCloseAttempt();
            }
        });

        taskId = getIntent().getLongExtra(EXTRA_TASK_ID, -1);
        if (taskId != -1) {
            loadExistingTask(taskId);
        } else {
            btnDeleteTask.setVisibility(View.GONE);
            chipHealth.setChecked(true); // default category
            captureInitialSnapshot();
        }
    }

    private void initViews() {
        btnClose = findViewById(R.id.btn_close);
        btnDeleteTask = findViewById(R.id.btn_delete_task);
        etTaskTitle = findViewById(R.id.et_task_title);
        chipGroupCategory = findViewById(R.id.chip_group_category);
        chipHealth = findViewById(R.id.chip_health);
        chipWork = findViewById(R.id.chip_work);
        chipMental = findViewById(R.id.chip_mental);
        chipOthers = findViewById(R.id.chip_others);

        tvTaskDate = findViewById(R.id.tv_task_date);
        spinnerStartHour = findViewById(R.id.spinner_start_hour);
        spinnerDuration = findViewById(R.id.spinner_duration);

        layoutDetailSubtasks = findViewById(R.id.layout_detail_subtasks);
        btnAddSubtaskRow = findViewById(R.id.btn_add_subtask_row);
        btnSave = findViewById(R.id.btn_save);

        selectedDate = getIntent().getStringExtra(EXTRA_INITIAL_DATE);
        if (selectedDate == null) {
            selectedDate = DateUtils.formatDbDate(new Date());
        }
        updateDateDisplay();
    }

    private void updateDateDisplay() {
        Date d = DateUtils.parseDbDate(selectedDate);
        if (d != null) {
            tvTaskDate.setText(DateUtils.formatDisplayDate(d));
        } else {
            tvTaskDate.setText(selectedDate);
        }
    }

    private void showDatePicker() {
        Calendar cal = Calendar.getInstance();
        Date d = DateUtils.parseDbDate(selectedDate);
        if (d != null) {
            cal.setTime(d);
        }

        DatePickerDialog dialog = new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            Calendar selected = Calendar.getInstance();
            selected.set(year, month, dayOfMonth);
            selectedDate = DateUtils.formatDbDate(selected.getTime());
            updateDateDisplay();
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));
        dialog.show();
    }

    private void setupSpinners() {
        String[] hourLabels = getResources().getStringArray(R.array.start_hour_labels);
        ArrayAdapter<String> hourAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, hourLabels);
        hourAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerStartHour.setAdapter(hourAdapter);

        String[] durationLabels = getResources().getStringArray(R.array.duration_labels);
        ArrayAdapter<String> durationAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, durationLabels);
        durationAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerDuration.setAdapter(durationAdapter);

        spinnerStartHour.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                updateDurationSpinnerState(hourValues[position] >= 0);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        updateDurationSpinnerState(false);
    }

    private void updateDurationSpinnerState(boolean hasSchedule) {
        spinnerDuration.setEnabled(hasSchedule);
        spinnerDuration.setAlpha(hasSchedule ? 1.0f : 0.4f);
    }

    private void setupListeners() {
        btnClose.setOnClickListener(v -> handleCloseAttempt());
        tvTaskDate.setOnClickListener(v -> showDatePicker());

        btnDeleteTask.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle(R.string.delete_task_title)
                .setMessage(R.string.delete_task_message)
                .setPositiveButton(R.string.delete, (dialog, which) -> {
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

        btnAddSubtaskRow.setOnClickListener(v -> showSubtaskDialog(null));

        btnSave.setOnClickListener(v -> saveTask());
    }

    private void loadExistingTask(long id) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            Task task = dbHelper.getTaskById(id);
            AppExecutors.getInstance().mainThread().execute(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                currentTask = task;
                if (currentTask != null) {
                    btnDeleteTask.setVisibility(View.VISIBLE);
                    etTaskTitle.setText(currentTask.getTitle());
                    if (currentTask.getDate() != null) {
                        selectedDate = currentTask.getDate();
                        updateDateDisplay();
                    }

                    // Select category
                    switch (currentTask.getCategory()) {
                        case HEALTH:
                            chipHealth.setChecked(true);
                            break;
                        case WORK:
                            chipWork.setChecked(true);
                            break;
                        case MENTAL_HEALTH:
                            chipMental.setChecked(true);
                            break;
                        case OTHERS:
                            chipOthers.setChecked(true);
                            break;
                    }

                    // Select hour
                    int hourIndex = 0;
                    for (int i = 0; i < hourValues.length; i++) {
                        if (hourValues[i] == currentTask.getStartHour()) {
                            hourIndex = i;
                            break;
                        }
                    }
                    spinnerStartHour.setSelection(hourIndex);
                    updateDurationSpinnerState(hourValues[hourIndex] >= 0);

                    // Select duration
                    int durationIndex = 0;
                    for (int i = 0; i < durationValues.length; i++) {
                        if (durationValues[i] == currentTask.getDurationHours()) {
                            durationIndex = i;
                            break;
                        }
                    }
                    spinnerDuration.setSelection(durationIndex);

                    // Load subtasks
                    currentSubtasks.clear();
                    if (currentTask.getSubtasks() != null) {
                        currentSubtasks.addAll(currentTask.getSubtasks());
                    }
                    renderSubtasks();
                }
                captureInitialSnapshot();
            });
        });
    }

    private void captureInitialSnapshot() {
        isTaskLoaded = true;
        initialTitle = etTaskTitle.getText().toString().trim();
        initialCategory = getSelectedCategory();
        initialDate = selectedDate;
        initialStartHour = hourValues[spinnerStartHour.getSelectedItemPosition()];
        initialDuration = durationValues[spinnerDuration.getSelectedItemPosition()];
        initialSubtasks.clear();
        for (Subtask s : currentSubtasks) {
            initialSubtasks.add(new Subtask(s.getId(), s.getTaskId(), s.getTitle(), s.isCompleted()));
        }
    }

    private boolean hasUnsavedChanges() {
        if (!isTaskLoaded) {
            return false;
        }
        String currentTitle = etTaskTitle.getText().toString().trim();
        if (!TextUtils.equals(currentTitle, initialTitle)) {
            return true;
        }
        if (getSelectedCategory() != initialCategory) {
            return true;
        }
        if (!TextUtils.equals(selectedDate, initialDate)) {
            return true;
        }
        if (hourValues[spinnerStartHour.getSelectedItemPosition()] != initialStartHour) {
            return true;
        }
        if (durationValues[spinnerDuration.getSelectedItemPosition()] != initialDuration) {
            return true;
        }
        if (currentSubtasks.size() != initialSubtasks.size()) {
            return true;
        }
        for (int i = 0; i < currentSubtasks.size(); i++) {
            Subtask cur = currentSubtasks.get(i);
            Subtask init = initialSubtasks.get(i);
            if (!TextUtils.equals(cur.getTitle(), init.getTitle()) || cur.isCompleted() != init.isCompleted()) {
                return true;
            }
        }
        return false;
    }

    private void handleCloseAttempt() {
        if (hasUnsavedChanges()) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.discard_changes_title)
                    .setMessage(R.string.discard_changes_message)
                    .setPositiveButton(R.string.discard, (dialog, which) -> finish())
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
            final int index = i;
            final Subtask subtask = currentSubtasks.get(i);

            View view = inflater.inflate(R.layout.item_subtask_row, layoutDetailSubtasks, false);
            CheckBox cb = view.findViewById(R.id.cb_subtask);
            TextView tv = view.findViewById(R.id.tv_subtask_title);
            ImageView ivDelete = view.findViewById(R.id.iv_delete_subtask);

            tv.setText(subtask.getTitle());
            cb.setChecked(subtask.isCompleted());
            ivDelete.setVisibility(View.VISIBLE);

            cb.setOnCheckedChangeListener((bv, checked) -> subtask.setCompleted(checked));
            tv.setOnClickListener(v -> showSubtaskDialog(subtask));

            ivDelete.setOnClickListener(v -> {
                currentSubtasks.remove(index);
                renderSubtasks();
            });

            layoutDetailSubtasks.addView(view);
        }
    }

    private void showSubtaskDialog(@Nullable Subtask existingSubtask) {
        boolean isEdit = existingSubtask != null;
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(isEdit ? R.string.edit_subtask_title : R.string.add_subtask_title);

        final EditText input = new EditText(this);
        input.setHint(R.string.subtask_title_hint);
        int padH = (int) UiUtils.dpToPx(this, 20);
        int padV = (int) UiUtils.dpToPx(this, 12);
        input.setPadding(padH, padV, padH, padV);
        if (isEdit && existingSubtask.getTitle() != null) {
            input.setText(existingSubtask.getTitle());
            input.setSelection(existingSubtask.getTitle().length());
        }
        builder.setView(input);

        builder.setPositiveButton(isEdit ? R.string.save : R.string.add, (dialog, which) -> {
            String title = input.getText().toString().trim();
            if (!TextUtils.isEmpty(title)) {
                if (isEdit) {
                    existingSubtask.setTitle(title);
                } else {
                    currentSubtasks.add(new Subtask(title));
                }
                renderSubtasks();
            }
        });
        builder.setNegativeButton(R.string.cancel, null);
        builder.show();
    }

    private Category getSelectedCategory() {
        int checkedChipId = chipGroupCategory.getCheckedChipId();
        if (checkedChipId == R.id.chip_health) {
            return Category.HEALTH;
        } else if (checkedChipId == R.id.chip_work) {
            return Category.WORK;
        } else if (checkedChipId == R.id.chip_mental) {
            return Category.MENTAL_HEALTH;
        }
        return Category.OTHERS;
    }

    private void saveTask() {
        String title = etTaskTitle.getText().toString().trim();
        if (TextUtils.isEmpty(title)) {
            etTaskTitle.setError(getString(R.string.error_empty_title));
            etTaskTitle.requestFocus();
            return;
        }

        int startHour = hourValues[spinnerStartHour.getSelectedItemPosition()];
        if (startHour >= 0
                && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
                && !permissionPromptShown) {
            permissionPromptShown = true;
            requestNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            return;
        }

        performSaveTask();
    }

    private void performSaveTask() {
        String title = etTaskTitle.getText().toString().trim();
        if (TextUtils.isEmpty(title)) {
            etTaskTitle.setError(getString(R.string.error_empty_title));
            etTaskTitle.requestFocus();
            return;
        }

        Category category = getSelectedCategory();
        int startHour = hourValues[spinnerStartHour.getSelectedItemPosition()];
        int duration = durationValues[spinnerDuration.getSelectedItemPosition()];
        String dateStr = selectedDate;

        final boolean isNewTask = (currentTask == null);
        final Task taskToSave;
        if (isNewTask) {
            taskToSave = new Task(-1, title, category, dateStr, startHour, duration, false);
            taskToSave.setSubtasks(new ArrayList<>(currentSubtasks));
        } else {
            currentTask.setTitle(title);
            currentTask.setCategory(category);
            currentTask.setDate(dateStr);
            currentTask.setStartHour(startHour);
            currentTask.setDurationHours(duration);
            currentTask.setSubtasks(new ArrayList<>(currentSubtasks));
            taskToSave = currentTask;
        }

        AppExecutors.getInstance().diskIO().execute(() -> {
            if (isNewTask) {
                dbHelper.insertTask(taskToSave);
            } else {
                dbHelper.updateTask(taskToSave);
            }
            ReminderScheduler.scheduleReminder(getApplicationContext(), taskToSave);
            AppExecutors.getInstance().mainThread().execute(() -> {
                if (!isFinishing() && !isDestroyed()) {
                    Toast.makeText(this, isNewTask ? R.string.task_created : R.string.task_updated, Toast.LENGTH_SHORT).show();
                    finish();
                }
            });
        });
    }
}
