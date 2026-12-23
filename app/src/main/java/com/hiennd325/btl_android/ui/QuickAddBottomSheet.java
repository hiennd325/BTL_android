package com.hiennd325.btl_android.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.hiennd325.btl_android.R;
import com.hiennd325.btl_android.database.DatabaseHelper;
import com.hiennd325.btl_android.model.Category;
import com.hiennd325.btl_android.model.CategoryItem;
import com.hiennd325.btl_android.model.Priority;
import com.hiennd325.btl_android.model.Task;
import com.hiennd325.btl_android.util.AppExecutors;
import com.hiennd325.btl_android.util.DateUtils;
import com.hiennd325.btl_android.util.ReminderScheduler;
import com.hiennd325.btl_android.util.UiUtils;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

public class QuickAddBottomSheet extends BottomSheetDialogFragment {

    public interface OnTaskSavedListener {
        void onTaskSaved();
    }

    private static final String ARG_INITIAL_DATE = "arg_initial_date";
    private static final String STATE_SELECTED_DATE = "state_selected_date";
    private static final String STATE_SELECTED_HOUR = "state_selected_hour";
    private static final String STATE_SELECTED_CATEGORY_CODE = "state_selected_category_code";

    private EditText etQuickTitle;
    private ChipGroup chipGroupCategory;
    private ChipGroup chipGroupPriority;
    private Chip chipToday, chipTomorrow, chipPickDate, chipQuickTime;
    private Button btnQuickMore, btnQuickSave;

    private String todayDate, tomorrowDate, selectedDate;
    private String selectedCategoryCode = Category.HEALTH.name();
    private final List<CategoryItem> availableCategories = new ArrayList<>();
    private int selectedStartHour = -1;
    private boolean isSaving;

    public static QuickAddBottomSheet newInstance(@Nullable String initialDate) {
        QuickAddBottomSheet sheet = new QuickAddBottomSheet();
        if (initialDate != null) {
            Bundle args = new Bundle();
            args.putString(ARG_INITIAL_DATE, initialDate);
            sheet.setArguments(args);
        }
        return sheet;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.bottom_sheet_quick_add, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        etQuickTitle = view.findViewById(R.id.et_quick_title);
        chipGroupCategory = view.findViewById(R.id.chip_group_quick_category);
        chipGroupPriority = view.findViewById(R.id.chip_group_quick_priority);
        chipToday = view.findViewById(R.id.chip_quick_today);
        chipTomorrow = view.findViewById(R.id.chip_quick_tomorrow);
        chipPickDate = view.findViewById(R.id.chip_quick_pick_date);
        chipQuickTime = view.findViewById(R.id.chip_quick_time);
        btnQuickMore = view.findViewById(R.id.btn_quick_more);
        btnQuickSave = view.findViewById(R.id.btn_quick_save);

        ViewCompat.setOnApplyWindowInsetsListener(view, (v, insets) -> {
            Insets sys = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(), sys.bottom);
            return insets;
        });

        UiUtils.applyPriorityChipColors(
                view.findViewById(R.id.chip_quick_priority_low),
                view.findViewById(R.id.chip_quick_priority_medium),
                view.findViewById(R.id.chip_quick_priority_high));

        if (savedInstanceState != null) {
            selectedStartHour = savedInstanceState.getInt(STATE_SELECTED_HOUR, -1);
            String savedCat = savedInstanceState.getString(STATE_SELECTED_CATEGORY_CODE);
            if (!TextUtils.isEmpty(savedCat)) {
                selectedCategoryCode = CategoryItem.normalizeCode(savedCat);
            }
        }
        initDates(savedInstanceState);
        updateTimeChipLabel();
        loadCategories();
        setupListeners();
        UiUtils.showKeyboard(etQuickTitle);
    }

    private void loadCategories() {
        Context ctx = getContext();
        if (ctx == null) return;
        Context appCtx = ctx.getApplicationContext();
        AppExecutors.getInstance().diskIO().execute(() -> {
            List<CategoryItem> categories = DatabaseHelper.getInstance(appCtx).getAllCategories();
            AppExecutors.getInstance().mainThread().execute(() -> {
                if (!isAdded() || chipGroupCategory == null) return;
                availableCategories.clear();
                availableCategories.addAll(categories);
                chipGroupCategory.setOnCheckedStateChangeListener(null);
                chipGroupCategory.removeAllViews();

                Chip matched = null;
                Chip first = null;
                for (CategoryItem item : availableCategories) {
                    Chip chip = new Chip(requireContext());
                    chip.setId(View.generateViewId());
                    chip.setText(item.getName());
                    chip.setTag(item.getCode());
                    chip.setCheckable(true);
                    chip.setCheckedIconVisible(true);
                    chip.setChipStrokeWidth(UiUtils.dpToPx(requireContext(), 1.5f));
                    UiUtils.applyDynamicCategoryChipColors(chip, item);
                    chipGroupCategory.addView(chip);
                    if (first == null) first = chip;
                    if (selectedCategoryCode != null && selectedCategoryCode.equalsIgnoreCase(item.getCode())) {
                        matched = chip;
                    }
                }
                Chip toCheck = matched != null ? matched : first;
                if (toCheck != null) {
                    toCheck.setChecked(true);
                    if (toCheck.getTag() instanceof String) {
                        selectedCategoryCode = (String) toCheck.getTag();
                    }
                }
                chipGroupCategory.setOnCheckedStateChangeListener((group, checkedIds) -> {
                    if (checkedIds.isEmpty()) return;
                    View v = group.findViewById(checkedIds.get(0));
                    if (v != null && v.getTag() instanceof String) {
                        selectedCategoryCode = (String) v.getTag();
                    }
                });
            });
        });
    }

    @Override
    public void onStart() {
        super.onStart();
        if (getDialog() != null && getDialog().getWindow() != null) {
            Window window = getDialog().getWindow();
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE
                    | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_SELECTED_DATE, selectedDate);
        outState.putInt(STATE_SELECTED_HOUR, selectedStartHour);
        outState.putString(STATE_SELECTED_CATEGORY_CODE, selectedCategoryCode);
    }

    private void initDates(@Nullable Bundle savedInstanceState) {
        Calendar cal = Calendar.getInstance();
        todayDate = DateUtils.formatDbDate(cal.getTime());
        cal.add(Calendar.DAY_OF_MONTH, 1);
        tomorrowDate = DateUtils.formatDbDate(cal.getTime());

        String initial = savedInstanceState != null
                ? savedInstanceState.getString(STATE_SELECTED_DATE)
                : (getArguments() != null ? getArguments().getString(ARG_INITIAL_DATE) : null);

        Date parsed = DateUtils.parseDbDate(initial);
        selectedDate = parsed != null ? DateUtils.formatDbDate(parsed) : todayDate;
        if (parsed != null && !selectedDate.equals(todayDate) && !selectedDate.equals(tomorrowDate)) {
            chipPickDate.setText(DateUtils.formatDisplayDate(parsed));
        }
        syncDateChipSelection();
    }

    private void setupListeners() {
        chipToday.setOnClickListener(v -> {
            selectedDate = todayDate;
            chipPickDate.setText(R.string.pick_date);
        });
        chipTomorrow.setOnClickListener(v -> {
            selectedDate = tomorrowDate;
            chipPickDate.setText(R.string.pick_date);
        });
        chipPickDate.setOnClickListener(v -> showDatePicker());
        chipQuickTime.setOnClickListener(v -> showHourPicker());

        etQuickTitle.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                saveTask();
                return true;
            }
            return false;
        });

        btnQuickSave.setOnClickListener(v -> saveTask());

        btnQuickMore.setOnClickListener(v -> {
            Context ctx = getContext();
            if (ctx != null) {
                Intent intent = new Intent(ctx, TaskDetailActivity.class)
                        .putExtra(TaskDetailActivity.EXTRA_INITIAL_DATE, selectedDate)
                        .putExtra(TaskDetailActivity.EXTRA_INITIAL_CATEGORY, getSelectedCategoryCode())
                        .putExtra(TaskDetailActivity.EXTRA_INITIAL_PRIORITY, getSelectedPriority().getLevel())
                        .putExtra(TaskDetailActivity.EXTRA_INITIAL_START_HOUR, selectedStartHour);
                String title = getTrimmedTitle();
                if (!TextUtils.isEmpty(title)) {
                    intent.putExtra(TaskDetailActivity.EXTRA_INITIAL_TITLE, title);
                }
                startActivity(intent);
            }
            dismissAllowingStateLoss();
        });
    }

    private void showHourPicker() {
        Context ctx = getContext();
        if (ctx == null) return;
        String[] labels = getResources().getStringArray(R.array.start_hour_labels);
        int checked = selectedStartHour >= 0 ? selectedStartHour + 1 : 0;
        new AlertDialog.Builder(ctx)
                .setTitle(R.string.label_start_hour)
                .setSingleChoiceItems(labels, checked, (d, which) -> {
                    selectedStartHour = which == 0 ? -1 : which - 1;
                    updateTimeChipLabel();
                    d.dismiss();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void updateTimeChipLabel() {
        if (chipQuickTime == null) return;
        if (selectedStartHour >= 0) {
            chipQuickTime.setText(getString(R.string.quick_add_time_format, selectedStartHour));
            chipQuickTime.setChipStrokeColorResource(R.color.primary_dark);
            chipQuickTime.setChipBackgroundColorResource(R.color.chip_neutral_checked_bg);
        } else {
            chipQuickTime.setText(R.string.quick_add_time_none);
            chipQuickTime.setChipStrokeColorResource(R.color.input_border);
            chipQuickTime.setChipBackgroundColorResource(R.color.background_light);
        }
    }

    private void showDatePicker() {
        Context ctx = getContext();
        if (ctx == null) return;
        UiUtils.pickDate(ctx, selectedDate, (date, dbDate) -> {
            selectedDate = dbDate;
            chipPickDate.setText(DateUtils.formatDisplayDate(date));
            chipPickDate.setChecked(true);
        }).setOnCancelListener(d -> syncDateChipSelection());
    }

    private void syncDateChipSelection() {
        if (selectedDate.equals(todayDate)) {
            chipToday.setChecked(true);
            chipPickDate.setText(R.string.pick_date);
        } else if (selectedDate.equals(tomorrowDate)) {
            chipTomorrow.setChecked(true);
            chipPickDate.setText(R.string.pick_date);
        } else {
            chipPickDate.setChecked(true);
        }
    }

    private String getTrimmedTitle() {
        return etQuickTitle.getText() != null ? etQuickTitle.getText().toString().trim() : "";
    }

    private void saveTask() {
        if (isSaving) return;
        String title = getTrimmedTitle();
        if (TextUtils.isEmpty(title)) {
            etQuickTitle.setError(getString(R.string.error_empty_title));
            etQuickTitle.requestFocus();
            return;
        }

        Context ctx = getContext();
        if (ctx == null) return;
        Context appCtx = ctx.getApplicationContext();

        Task task = new Task();
        task.setTitle(title);
        String catCode = getSelectedCategoryCode();
        task.setCategoryCode(catCode);
        for (CategoryItem item : availableCategories) {
            if (item.getCode().equalsIgnoreCase(catCode)) {
                task.applyCategoryItem(item);
                break;
            }
        }
        task.setDate(selectedDate);
        task.setStartHour(selectedStartHour);
        task.setDurationHours(1);
        task.setPriority(getSelectedPriority());

        isSaving = true;
        btnQuickSave.setEnabled(false);

        AppExecutors.getInstance().diskIO().execute(() -> {
            long insertedId = DatabaseHelper.getInstance(appCtx).insertTask(task);
            if (insertedId > 0) {
                task.setId(insertedId);
                ReminderScheduler.scheduleReminder(appCtx, task);
            }
            AppExecutors.getInstance().mainThread().execute(() -> {
                isSaving = false;
                if (!isAdded()) return;
                btnQuickSave.setEnabled(true);
                if (insertedId <= 0) {
                    Toast.makeText(appCtx, R.string.error_save_task_failed, Toast.LENGTH_SHORT).show();
                    return;
                }
                notifyTaskSaved();
                Toast.makeText(appCtx, R.string.task_created, Toast.LENGTH_SHORT).show();
                dismissAllowingStateLoss();
            });
        });
    }

    private void notifyTaskSaved() {
        if (getParentFragment() instanceof OnTaskSavedListener) {
            ((OnTaskSavedListener) getParentFragment()).onTaskSaved();
        } else if (getActivity() instanceof OnTaskSavedListener) {
            ((OnTaskSavedListener) getActivity()).onTaskSaved();
        }
    }

    private String getSelectedCategoryCode() {
        return !TextUtils.isEmpty(selectedCategoryCode) ? selectedCategoryCode : Category.HEALTH.name();
    }

    private Priority getSelectedPriority() {
        int id = chipGroupPriority.getCheckedChipId();
        if (id == R.id.chip_quick_priority_low) return Priority.LOW;
        if (id == R.id.chip_quick_priority_medium) return Priority.MEDIUM;
        if (id == R.id.chip_quick_priority_high) return Priority.HIGH;
        return Priority.NONE;
    }
}
