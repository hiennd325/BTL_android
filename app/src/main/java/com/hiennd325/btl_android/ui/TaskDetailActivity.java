package com.hiennd325.btl_android.ui;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.chip.Chip;
import com.google.android.material.snackbar.Snackbar;
import com.hiennd325.btl_android.R;
import com.hiennd325.btl_android.database.DatabaseHelper;
import com.hiennd325.btl_android.databinding.ActivityTaskDetailBinding;
import com.hiennd325.btl_android.model.Category;
import com.hiennd325.btl_android.model.CategoryItem;
import com.hiennd325.btl_android.model.Priority;
import com.hiennd325.btl_android.model.RepeatRule;
import com.hiennd325.btl_android.model.Subtask;
import com.hiennd325.btl_android.model.TagItem;
import com.hiennd325.btl_android.model.Task;
import com.hiennd325.btl_android.util.AppExecutors;
import com.hiennd325.btl_android.util.DateUtils;
import com.hiennd325.btl_android.util.ReminderScheduler;
import com.hiennd325.btl_android.util.UiUtils;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class TaskDetailActivity extends AppCompatActivity {

    public static final String EXTRA_TASK_ID = "TASK_ID";
    public static final String EXTRA_INITIAL_DATE = "INITIAL_DATE";
    public static final String EXTRA_INITIAL_NO_DATE = "INITIAL_NO_DATE";
    public static final String EXTRA_INITIAL_TITLE = "INITIAL_TITLE";
    public static final String EXTRA_INITIAL_CATEGORY = "INITIAL_CATEGORY";
    public static final String EXTRA_INITIAL_PRIORITY = "INITIAL_PRIORITY";
    public static final String EXTRA_INITIAL_START_HOUR = "INITIAL_START_HOUR";
    public static final String EXTRA_INITIAL_START_MINUTE = "INITIAL_START_MINUTE";

    private static final String STATE_SELECTED_DATE = "state_selected_date";
    private static final String STATE_NO_DATE = "state_no_date";
    private static final String STATE_START_HOUR = "state_start_hour";
    private static final String STATE_START_MINUTE = "state_start_minute";
    private static final String STATE_SELECTED_CATEGORY_CODE = "state_selected_category_code";
    private static final String STATE_INITIAL_FINGERPRINT = "state_initial_fingerprint";
    private static final String STATE_PERMISSION_PROMPT_SHOWN = "state_permission_prompt_shown";
    private static final String STATE_SUBTASK_TITLES = "state_subtask_titles";
    private static final String STATE_SUBTASK_COMPLETED = "state_subtask_completed";
    private static final String STATE_SUBTASK_IDS = "state_subtask_ids";
    private static final String STATE_TASK_COMPLETED = "state_task_completed";
    private static final String STATE_INITIAL_COMPLETED = "state_initial_completed";
    private static final String STATE_TASK_ARCHIVED = "state_task_archived";
    private static final String STATE_TASK_LOADED = "state_task_loaded";

    private static final int[] DURATION_MINUTES_VALUES = {15, 30, 45, 60, 90, 120, 180, 240, 360, 480};
    private static final int[] REMINDER_LEAD_VALUES = {
            Task.REMINDER_USE_DEFAULT, Task.REMINDER_DISABLED, 0, 5, 15, 30, 60
    };
    private static final Priority[] PRIORITIES = {Priority.NONE, Priority.LOW, Priority.MEDIUM, Priority.HIGH};
    private static final RepeatRule[] REPEAT_RULES = {
            RepeatRule.NONE, RepeatRule.DAILY, RepeatRule.WEEKDAYS, RepeatRule.WEEKLY, RepeatRule.MONTHLY
    };

    private ActivityTaskDetailBinding binding;
    private Chip[] priorityChips, repeatChips;

    private DatabaseHelper dbHelper;
    private long taskId = -1;
    private Task currentTask;
    private final List<Subtask> currentSubtasks = new ArrayList<>();
    private final List<CategoryItem> availableCategories = new ArrayList<>();
    private final List<TagItem> availableTags = new ArrayList<>();
    private String selectedCategoryCode = Category.HEALTH.name();
    private String selectedDate;
    private int selectedStartHour = -1;
    private int selectedStartMinute = 0;
    private boolean initialCompletedState;
    private String initialFingerprint;
    private boolean isSaving, permissionPromptShown, suppressTagSync;

    private final ActivityResultLauncher<String> notifPermLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), g -> checkConflictsAndSave());

    // Khởi tạo màn hình chi tiết công việc và tải dữ liệu
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityTaskDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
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
            initNewTaskFromIntent();
        }
    }

    // Khởi tạo giá trị mặc định cho công việc tạo mới
    private void initNewTaskFromIntent() {
        binding.btnDeleteTask.setVisibility(View.GONE);
        binding.chipTaskCompleted.setVisibility(View.GONE);
        String initialTitle = getIntent().getStringExtra(EXTRA_INITIAL_TITLE);
        if (!TextUtils.isEmpty(initialTitle)) {
            binding.etTaskTitle.setText(initialTitle);
            binding.etTaskTitle.setSelection(initialTitle.length());
        }
        String initialCategory = getIntent().getStringExtra(EXTRA_INITIAL_CATEGORY);
        selectedCategoryCode = !TextUtils.isEmpty(initialCategory)
                ? CategoryItem.normalizeCode(initialCategory)
                : Category.HEALTH.name();
        TaskDetailFormHelper.selectChip(
                Priority.fromLevel(getIntent().getIntExtra(EXTRA_INITIAL_PRIORITY, Priority.NONE.getLevel())),
                PRIORITIES, priorityChips, 0);
        int initialHour = getIntent().getIntExtra(EXTRA_INITIAL_START_HOUR, -1);
        int initialMinute = getIntent().getIntExtra(EXTRA_INITIAL_START_MINUTE, 0);
        if (selectedDate != null && initialHour >= 0 && initialHour <= 23) {
            selectedStartHour = initialHour;
            selectedStartMinute = Math.max(0, Math.min(59, initialMinute));
        }
        updateTimeDisplay();
        binding.spinnerDuration.setSelection(TaskDetailFormHelper.indexOf(DURATION_MINUTES_VALUES, 60));
        binding.spinnerReminderLead.setSelection(0);
        loadCategoriesAndTags(true);
    }

    // Lưu trạng thái form và danh sách việc con
    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_SELECTED_DATE, selectedDate);
        outState.putBoolean(STATE_NO_DATE, selectedDate == null);
        outState.putInt(STATE_START_HOUR, selectedStartHour);
        outState.putInt(STATE_START_MINUTE, selectedStartMinute);
        outState.putString(STATE_SELECTED_CATEGORY_CODE, selectedCategoryCode);
        outState.putString(STATE_INITIAL_FINGERPRINT, initialFingerprint);
        outState.putBoolean(STATE_PERMISSION_PROMPT_SHOWN, permissionPromptShown);
        outState.putBoolean(STATE_TASK_LOADED, currentTask != null);
        outState.putBoolean(STATE_INITIAL_COMPLETED, initialCompletedState);
        if (currentTask != null) {
            outState.putBoolean(STATE_TASK_COMPLETED, currentTask.isCompleted());
            outState.putBoolean(STATE_TASK_ARCHIVED, currentTask.isArchived());
        }
        TaskDetailFormHelper.saveSubtasksToBundle(outState, currentSubtasks,
                STATE_SUBTASK_TITLES, STATE_SUBTASK_COMPLETED, STATE_SUBTASK_IDS);
    }

    // Khôi phục trạng thái form sau khi xoay màn hình
    private void restoreInstanceState(@NonNull Bundle state) {
        selectedDate = state.getBoolean(STATE_NO_DATE, false) ? null
                : state.getString(STATE_SELECTED_DATE, selectedDate);
        selectedStartHour = state.getInt(STATE_START_HOUR, -1);
        selectedStartMinute = state.getInt(STATE_START_MINUTE, 0);
        updateDateDisplay();
        updateTimeDisplay();
        String savedCat = state.getString(STATE_SELECTED_CATEGORY_CODE);
        if (!TextUtils.isEmpty(savedCat)) selectedCategoryCode = CategoryItem.normalizeCode(savedCat);
        initialFingerprint = state.getString(STATE_INITIAL_FINGERPRINT);
        permissionPromptShown = state.getBoolean(STATE_PERMISSION_PROMPT_SHOWN, false);
        initialCompletedState = state.getBoolean(STATE_INITIAL_COMPLETED, false);

        if (taskId != -1) {
            if (!state.getBoolean(STATE_TASK_LOADED, false)) {
                loadExistingTask(taskId);
                return;
            }
            binding.btnDeleteTask.setVisibility(View.VISIBLE);
            currentTask = new Task(taskId, "", Category.fromString(selectedCategoryCode), selectedDate, -1, 1,
                    state.getBoolean(STATE_TASK_COMPLETED, false));
            currentTask.setCategoryCode(selectedCategoryCode);
            currentTask.setArchived(state.getBoolean(STATE_TASK_ARCHIVED, false));
            updateArchiveButton(currentTask.isArchived());
            updateCompletedChip(currentTask.isCompleted());
        } else {
            binding.btnDeleteTask.setVisibility(View.GONE);
            binding.chipTaskCompleted.setVisibility(View.GONE);
        }

        TaskDetailFormHelper.restoreSubtasksFromBundle(state, taskId, currentSubtasks,
                STATE_SUBTASK_TITLES, STATE_SUBTASK_COMPLETED, STATE_SUBTASK_IDS);
        renderSubtasks();
        loadCategoriesAndTags(false);
    }

    // Bật hoặc tắt thanh tiến trình tải dữ liệu
    private void setLoading(boolean loading) {
        binding.progressLoading.setVisibility(loading ? View.VISIBLE : View.GONE);
    }

    // Ánh xạ nhóm chip và thiết lập ngày giờ ban đầu
    private void initViews() {
        priorityChips = new Chip[]{
                binding.chipPriorityNone, binding.chipPriorityLow,
                binding.chipPriorityMedium, binding.chipPriorityHigh
        };
        repeatChips = new Chip[]{
                binding.chipRepeatNone, binding.chipRepeatDaily, binding.chipRepeatWeekdays,
                binding.chipRepeatWeekly, binding.chipRepeatMonthly
        };
        UiUtils.applyPriorityChipColors(priorityChips[1], priorityChips[2], priorityChips[3]);
        UiUtils.applyChoiceChipColors(binding.chipTaskCompleted, R.color.cat_work_bg,
                R.color.cat_work_accent, R.color.cat_work_badge_text);

        if (getIntent().getBooleanExtra(EXTRA_INITIAL_NO_DATE, false)) {
            selectedDate = null;
        } else {
            selectedDate = getIntent().getStringExtra(EXTRA_INITIAL_DATE);
            if (selectedDate == null) selectedDate = DateUtils.formatDbDate(new Date());
        }
        updateDateDisplay();
        updateTimeDisplay();
    }

    // Gắn dữ liệu cho spinner thời lượng và nhắc nhở
    private void setupSpinners() {
        TaskDetailFormHelper.bindSpinner(this, binding.spinnerDuration, R.array.duration_minutes_labels);
        TaskDetailFormHelper.bindSpinner(this, binding.spinnerReminderLead, R.array.reminder_lead_labels);
        binding.spinnerDuration.setSelection(TaskDetailFormHelper.indexOf(DURATION_MINUTES_VALUES, 60));
        binding.spinnerReminderLead.setSelection(0);
        TaskDetailFormHelper.updateDurationState(binding, false);
    }

    // Gắn sự kiện click và theo dõi thay đổi cho các control
    private void setupListeners() {
        binding.btnClose.setOnClickListener(v -> handleCloseAttempt());
        binding.tvTaskDate.setOnClickListener(v -> showDatePicker());
        binding.btnClearDate.setOnClickListener(v -> {
            selectedDate = null;
            selectedStartHour = -1;
            selectedStartMinute = 0;
            updateDateDisplay();
            updateTimeDisplay();
        });
        binding.tvStartTime.setOnClickListener(v -> showTimePicker());
        binding.btnClearTime.setOnClickListener(v -> {
            selectedStartHour = -1;
            selectedStartMinute = 0;
            updateTimeDisplay();
        });
        binding.btnAddSubtaskRow.setOnClickListener(v -> openSubtaskDialog(null));
        binding.btnSave.setOnClickListener(v -> saveTask());
        binding.btnArchiveTask.setOnClickListener(v -> toggleArchiveTask());
        binding.chipTaskCompleted.setOnCheckedChangeListener((btn, isChecked) -> {
            if (currentTask != null) {
                currentTask.setCompleted(isChecked);
                binding.chipTaskCompleted.setText(isChecked ? R.string.task_completed_status : R.string.mark_completed);
            }
        });
        binding.etTaskTags.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                if (!suppressTagSync) {
                    TaskDetailFormHelper.syncExistingTagChipChecks(binding.chipGroupExistingTags, binding.etTaskTags);
                }
            }
        });
        binding.btnDeleteTask.setOnClickListener(v -> TaskDetailDialogs.showDeleteConfirm(this, () -> {
            ReminderScheduler.cancelReminder(getApplicationContext(), taskId);
            AppExecutors.getInstance().diskIO().execute(() -> {
                dbHelper.deleteTask(taskId);
                showOnUi(() -> {
                    Toast.makeText(this, R.string.task_deleted, Toast.LENGTH_SHORT).show();
                    finish();
                });
            });
        }));
    }

    // Cập nhật chuỗi hiển thị ngày thực hiện
    private void updateDateDisplay() {
        TaskDetailFormHelper.updateDateDisplay(this, binding, selectedDate);
    }

    // Cập nhật chuỗi hiển thị giờ bắt đầu
    private void updateTimeDisplay() {
        TaskDetailFormHelper.updateTimeDisplay(this, binding, selectedDate, selectedStartHour, selectedStartMinute);
    }

    // Mở hộp thoại chọn ngày thực hiện
    private void showDatePicker() {
        UiUtils.pickDate(this, selectedDate != null ? selectedDate : DateUtils.formatDbDate(new Date()), (date, dbDate) -> {
            selectedDate = dbDate;
            updateDateDisplay();
            updateTimeDisplay();
        });
    }

    // Mở hộp thoại chọn giờ bắt đầu công việc
    private void showTimePicker() {
        if (selectedDate == null) {
            selectedDate = DateUtils.formatDbDate(new Date());
            updateDateDisplay();
        }
        int initH = selectedStartHour >= 0 ? selectedStartHour : 9;
        int initM = selectedStartHour >= 0 ? selectedStartMinute : 0;
        TaskDetailDialogs.showTimePicker(this, initH, initM,
                (hourOfDay, minute) -> {
                    selectedStartHour = hourOfDay;
                    selectedStartMinute = minute;
                    updateTimeDisplay();
                },
                () -> {
                    selectedStartHour = -1;
                    selectedStartMinute = 0;
                    updateTimeDisplay();
                });
    }

    // Tải danh sách danh mục và nhãn từ database
    private void loadCategoriesAndTags(boolean captureInitialFingerprint) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            List<CategoryItem> categories = dbHelper.getAllCategories();
            List<TagItem> tags = dbHelper.getAllTags();
            showOnUi(() -> {
                bindCategories(categories);
                bindExistingTags(tags);
                if (captureInitialFingerprint) initialFingerprint = formFingerprint();
            });
        });
    }

    // Tải thông tin chi tiết của công việc đang chỉnh sửa
    private void loadExistingTask(long id) {
        setLoading(true);
        AppExecutors.getInstance().diskIO().execute(() -> {
            Task task = dbHelper.getTaskById(id);
            List<CategoryItem> categories = dbHelper.getAllCategories();
            List<TagItem> tags = dbHelper.getAllTags();
            showOnUi(() -> {
                setLoading(false);
                currentTask = task;
                if (currentTask == null) {
                    Toast.makeText(this, R.string.task_not_found, Toast.LENGTH_SHORT).show();
                    finish();
                    return;
                }
                binding.btnDeleteTask.setVisibility(View.VISIBLE);
                initialCompletedState = currentTask.isCompleted();
                updateArchiveButton(currentTask.isArchived());
                updateCompletedChip(currentTask.isCompleted());
                binding.etTaskTitle.setText(currentTask.getTitle());
                binding.etTaskNotes.setText(currentTask.getNotes());
                suppressTagSync = true;
                binding.etTaskTags.setText(DatabaseHelper.serializeTags(currentTask.getTags()));
                suppressTagSync = false;
                selectedDate = currentTask.getDate();
                updateDateDisplay();

                selectedCategoryCode = currentTask.getCategoryCode();
                bindCategories(categories);
                bindExistingTags(tags);
                TaskDetailFormHelper.selectChip(currentTask.getPriority(), PRIORITIES, priorityChips, 0);
                TaskDetailFormHelper.selectChip(currentTask.getRepeatRule(), REPEAT_RULES, repeatChips, 0);

                selectedStartHour = currentTask.getStartHour();
                selectedStartMinute = currentTask.getStartMinute();
                updateTimeDisplay();
                binding.spinnerDuration.setSelection(
                        TaskDetailFormHelper.closestIndexOf(DURATION_MINUTES_VALUES, currentTask.getDurationMinutes()));
                binding.spinnerReminderLead.setSelection(
                        TaskDetailFormHelper.indexOf(REMINDER_LEAD_VALUES, currentTask.getReminderLeadMinutes()));

                currentSubtasks.clear();
                if (currentTask.getSubtasks() != null) currentSubtasks.addAll(currentTask.getSubtasks());
                renderSubtasks();
                initialFingerprint = formFingerprint();
            });
        });
    }

    // Đổ danh sách danh mục vào nhóm chip
    private void bindCategories(List<CategoryItem> categories) {
        availableCategories.clear();
        if (categories != null) availableCategories.addAll(categories);
        String effective = TaskDetailFormHelper.bindCategories(
                this, binding.chipGroupCategory, availableCategories, selectedCategoryCode,
                code -> selectedCategoryCode = code);
        if (effective != null) selectedCategoryCode = effective;
    }

    // Đổ danh sách nhãn hiện có vào nhóm chip
    private void bindExistingTags(List<TagItem> tags) {
        availableTags.clear();
        if (tags != null) availableTags.addAll(tags);
        TaskDetailFormHelper.bindExistingTags(this, binding.chipGroupExistingTags, availableTags,
                binding.etTaskTags, (tagName, checked) -> {
                    String serialized = TaskDetailFormHelper.buildToggledTagsText(
                            binding.etTaskTags.getText().toString(), tagName, checked);
                    suppressTagSync = true;
                    binding.etTaskTags.setText(serialized);
                    binding.etTaskTags.setSelection(serialized.length());
                    suppressTagSync = false;
                    TaskDetailFormHelper.syncExistingTagChipChecks(binding.chipGroupExistingTags, binding.etTaskTags);
                });
    }

    // Lấy mã danh mục đang chọn hoặc mặc định
    private String getSelectedCategoryCode() {
        return !TextUtils.isEmpty(selectedCategoryCode) ? selectedCategoryCode : Category.OTHERS.name();
    }

    // Tìm đối tượng danh mục tương ứng với mã đang chọn
    @Nullable
    private CategoryItem findSelectedCategoryItem() {
        String code = getSelectedCategoryCode();
        for (CategoryItem item : availableCategories) {
            if (item.getCode().equalsIgnoreCase(code)) return item;
        }
        return null;
    }

    // Lấy mức độ ưu tiên đang chọn trên form
    private Priority getSelectedPriority() {
        return TaskDetailFormHelper.getSelectedEnum(PRIORITIES, priorityChips, 0);
    }

    // Lấy quy tắc lặp lại đang chọn trên form
    private RepeatRule getSelectedRepeatRule() {
        return TaskDetailFormHelper.getSelectedEnum(REPEAT_RULES, repeatChips, 0);
    }

    // Lấy giờ bắt đầu hợp lệ hoặc -1 nếu chưa chọn
    private int getSelectedStartHour() {
        return (selectedDate != null && selectedStartHour >= 0 && selectedStartHour <= 23) ? selectedStartHour : -1;
    }

    // Lấy phút bắt đầu hợp lệ trong khoảng 0 đến 59
    private int getSelectedStartMinute() {
        return getSelectedStartHour() >= 0 ? Math.max(0, Math.min(59, selectedStartMinute)) : 0;
    }

    // Lấy thời lượng công việc theo phút từ spinner
    private int getSelectedDurationMinutes() {
        int pos = binding.spinnerDuration.getSelectedItemPosition();
        return (pos >= 0 && pos < DURATION_MINUTES_VALUES.length) ? DURATION_MINUTES_VALUES[pos] : 60;
    }

    // Lấy số phút nhắc trước từ spinner
    private int getSelectedReminderLeadMinutes() {
        int pos = binding.spinnerReminderLead.getSelectedItemPosition();
        return (pos >= 0 && pos < REMINDER_LEAD_VALUES.length) ? REMINDER_LEAD_VALUES[pos] : Task.REMINDER_USE_DEFAULT;
    }

    // Tạo chuỗi dấu vân tay để phát hiện thay đổi trên form
    private String formFingerprint() {
        StringBuilder sb = new StringBuilder();
        sb.append(binding.etTaskTitle.getText().toString().trim()).append('\0')
                .append(getSelectedCategoryCode()).append('\0')
                .append(getSelectedPriority()).append('\0')
                .append(getSelectedRepeatRule()).append('\0')
                .append(binding.etTaskNotes.getText().toString().trim()).append('\0')
                .append(DatabaseHelper.serializeTags(DatabaseHelper.parseTags(binding.etTaskTags.getText().toString()))).append('\0')
                .append(currentTask != null && currentTask.isArchived()).append('\0')
                .append(currentTask != null && currentTask.isCompleted()).append('\0')
                .append(selectedDate != null ? selectedDate : "").append('\0')
                .append(getSelectedStartHour()).append('\0')
                .append(getSelectedStartMinute()).append('\0')
                .append(getSelectedDurationMinutes()).append('\0')
                .append(getSelectedReminderLeadMinutes());
        for (Subtask s : currentSubtasks) {
            sb.append('\0').append(s.getTitle()).append(':').append(s.isCompleted());
        }
        return sb.toString();
    }

    // Cập nhật nhãn nút lưu trữ hoặc khôi phục công việc
    private void updateArchiveButton(boolean archived) {
        binding.btnArchiveTask.setVisibility(View.VISIBLE);
        binding.btnArchiveTask.setText(archived ? R.string.restore : R.string.archive);
    }

    // Cập nhật trạng thái chip đánh dấu hoàn thành
    private void updateCompletedChip(boolean completed) {
        binding.chipTaskCompleted.setVisibility(View.VISIBLE);
        binding.chipTaskCompleted.setChecked(completed);
        binding.chipTaskCompleted.setText(completed ? R.string.task_completed_status : R.string.mark_completed);
    }

    // Thực thi tác vụ trên luồng UI nếu activity còn sống
    private void showOnUi(Runnable action) {
        runOnUiThread(() -> {
            if (!isFinishing() && !isDestroyed()) action.run();
        });
    }

    // Kiểm tra thay đổi chưa lưu trước khi lưu trữ hoặc khôi phục
    private void toggleArchiveTask() {
        if (currentTask == null || taskId <= 0 || isSaving) return;
        if (initialFingerprint != null && !initialFingerprint.equals(formFingerprint())) {
            TaskDetailDialogs.showUnsavedBeforeArchiveConfirm(this, currentTask.isArchived(),
                    this::performToggleArchiveTask);
            return;
        }
        performToggleArchiveTask();
    }

    // Cập nhật trạng thái lưu trữ trong database và lịch nhắc
    private void performToggleArchiveTask() {
        if (currentTask == null || taskId <= 0 || isSaving) return;
        boolean targetArchived = !currentTask.isArchived();
        isSaving = true;
        binding.btnSave.setEnabled(false);
        binding.btnArchiveTask.setEnabled(false);
        setLoading(true);
        Context appCtx = getApplicationContext();
        if (targetArchived) ReminderScheduler.cancelReminder(appCtx, taskId);
        AppExecutors.getInstance().diskIO().execute(() -> {
            try {
                currentTask.setArchived(targetArchived);
                dbHelper.setTaskArchived(taskId, targetArchived);
                if (!targetArchived) ReminderScheduler.scheduleReminder(appCtx, currentTask);
                showOnUi(() -> {
                    setLoading(false);
                    Toast.makeText(this, targetArchived ? R.string.task_archived : R.string.task_restored, Toast.LENGTH_SHORT).show();
                    finish();
                });
            } catch (Exception e) {
                showOnUi(() -> {
                    setLoading(false);
                    isSaving = false;
                    binding.btnSave.setEnabled(true);
                    binding.btnArchiveTask.setEnabled(true);
                    Toast.makeText(this, R.string.error_save_task_failed, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    // Hỏi xác nhận bỏ thay đổi nếu form đã bị chỉnh sửa
    private void handleCloseAttempt() {
        if (initialFingerprint != null && !initialFingerprint.equals(formFingerprint())) {
            TaskDetailDialogs.showDiscardConfirm(this, this::finish);
        } else {
            finish();
        }
    }

    // Hiển thị lại toàn bộ danh sách công việc con
    private void renderSubtasks() {
        TaskDetailFormHelper.renderSubtasks(this, binding.layoutDetailSubtasks, currentSubtasks,
                new TaskDetailFormHelper.SubtaskRowListener() {
                    @Override
                    public void onSubtaskCheckedChanged(@NonNull Subtask subtask, boolean checked) {
                        subtask.setCompleted(checked);
                        if (checked && currentTask != null && !currentTask.isCompleted() && allSubtasksCompleted()) {
                            Snackbar.make(binding.btnSave, R.string.all_subtasks_done_prompt, Snackbar.LENGTH_LONG)
                                    .setAction(R.string.complete_parent_task, click -> {
                                        currentTask.setCompleted(true);
                                        updateCompletedChip(true);
                                    })
                                    .show();
                        }
                    }

                    @Override
                    public void onSubtaskEditClicked(@NonNull Subtask subtask) {
                        openSubtaskDialog(subtask);
                    }

                    @Override
                    public void onSubtaskDeleteClicked(int index) {
                        currentSubtasks.remove(index);
                        renderSubtasks();
                    }
                });
    }

    // Kiểm tra xem tất cả việc con đã hoàn thành chưa
    private boolean allSubtasksCompleted() {
        if (currentSubtasks.isEmpty()) return false;
        for (Subtask s : currentSubtasks) {
            if (!s.isCompleted()) return false;
        }
        return true;
    }

    // Mở hộp thoại thêm mới hoặc sửa việc con
    private void openSubtaskDialog(@Nullable Subtask existing) {
        TaskDetailDialogs.showSubtaskDialog(this, existing, title -> {
            if (existing != null) existing.setTitle(title);
            else currentSubtasks.add(new Subtask(title));
            renderSubtasks();
        });
    }

    // Kiểm tra tiêu đề và quyền thông báo trước khi lưu
    private void saveTask() {
        if (isSaving) return;
        if (TextUtils.isEmpty(binding.etTaskTitle.getText().toString().trim())) {
            binding.etTaskTitle.setError(getString(R.string.error_empty_title));
            binding.etTaskTitle.requestFocus();
            return;
        }
        if (getSelectedStartHour() >= 0 && getSelectedReminderLeadMinutes() != Task.REMINDER_DISABLED
                && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                && !permissionPromptShown) {
            permissionPromptShown = true;
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            return;
        }
        checkConflictsAndSave();
    }

    // Kiểm tra trùng lịch trước khi tiến hành lưu công việc
    private void checkConflictsAndSave() {
        if (isSaving) return;
        int startH = getSelectedStartHour();
        boolean isDone = currentTask != null && currentTask.isCompleted();
        if (selectedDate == null || startH < 0 || isDone) {
            performSaveTask();
            return;
        }
        int startM = getSelectedStartMinute();
        int durM = getSelectedDurationMinutes();
        long excludeId = currentTask != null ? currentTask.getId() : -1L;
        AppExecutors.getInstance().diskIO().execute(() -> {
            List<Task> conflicts = dbHelper.findConflictingTasks(selectedDate, startH, startM, durM, excludeId);
            showOnUi(() -> {
                if (conflicts.isEmpty()) {
                    performSaveTask();
                } else {
                    TaskDetailDialogs.showScheduleConflictDialog(this, conflicts,
                            this::performSaveTask, this::showTimePicker);
                }
            });
        });
    }

    // Lưu công việc, xử lý lặp lại và cập nhật lịch nhắc
    private void performSaveTask() {
        if (isSaving) return;
        String title = binding.etTaskTitle.getText().toString().trim();
        if (TextUtils.isEmpty(title)) {
            binding.etTaskTitle.setError(getString(R.string.error_empty_title));
            binding.etTaskTitle.requestFocus();
            return;
        }
        isSaving = true;
        binding.btnSave.setEnabled(false);
        setLoading(true);

        boolean isNew = currentTask == null;
        String catCode = getSelectedCategoryCode();
        int startH = getSelectedStartHour();
        int startM = getSelectedStartMinute();
        int durM = getSelectedDurationMinutes();
        int leadM = getSelectedReminderLeadMinutes();

        Task task = isNew ? new Task(-1, title, Category.fromString(catCode), selectedDate,
                startH, Math.max(1, (durM + 59) / 60), false) : currentTask;
        task.setTitle(title);
        task.setCategoryCode(catCode);
        CategoryItem matchedCat = findSelectedCategoryItem();
        if (matchedCat != null) task.applyCategoryItem(matchedCat);
        task.setPriority(getSelectedPriority());
        task.setRepeatRule(getSelectedRepeatRule());
        task.setNotes(binding.etTaskNotes.getText().toString().trim());
        task.setTags(DatabaseHelper.parseTags(binding.etTaskTags.getText().toString()));
        task.setDate(selectedDate);
        task.setStartHour(startH);
        task.setStartMinute(startM);
        task.setDurationMinutes(durM);
        task.setReminderLeadMinutes(leadM);
        task.setSubtasks(new ArrayList<>(currentSubtasks));

        AppExecutors.getInstance().diskIO().execute(() -> {
            try {
                Task nextOccurrence = null;
                if (isNew) {
                    dbHelper.insertTask(task);
                } else {
                    dbHelper.updateTask(task);
                    if (!initialCompletedState && task.isCompleted() && task.getRepeatRule() != RepeatRule.NONE) {
                        nextOccurrence = dbHelper.createNextOccurrenceIfRecurring(task);
                        if (nextOccurrence != null) {
                            ReminderScheduler.scheduleReminder(getApplicationContext(), nextOccurrence);
                        }
                    } else if (initialCompletedState && !task.isCompleted() && task.getRepeatRule() != RepeatRule.NONE) {
                        long revertedId = dbHelper.revertNextOccurrenceIfUncompleted(task.getId());
                        if (revertedId > 0) {
                            ReminderScheduler.cancelReminder(getApplicationContext(), revertedId);
                        }
                    }
                }
                if (task.isArchived() || task.isCompleted()) {
                    ReminderScheduler.cancelReminder(getApplicationContext(), task.getId());
                } else {
                    ReminderScheduler.scheduleReminder(getApplicationContext(), task);
                }
                Task finalNext = nextOccurrence;
                showOnUi(() -> {
                    setLoading(false);
                    if (finalNext != null) {
                        Date parsed = DateUtils.parseDbDate(finalNext.getDate());
                        String label = parsed != null ? DateUtils.formatHeaderDate(parsed) : finalNext.getDate();
                        Toast.makeText(this, getString(R.string.recurring_next_scheduled_format, label), Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, isNew ? R.string.task_created : R.string.task_updated, Toast.LENGTH_SHORT).show();
                    }
                    finish();
                });
            } catch (Exception e) {
                showOnUi(() -> {
                    setLoading(false);
                    isSaving = false;
                    binding.btnSave.setEnabled(true);
                    Toast.makeText(this, R.string.error_save_task_failed, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }
}
