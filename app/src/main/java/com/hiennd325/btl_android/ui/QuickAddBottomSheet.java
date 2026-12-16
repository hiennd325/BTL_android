package com.hiennd325.btl_android.ui;

import android.app.DatePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.hiennd325.btl_android.R;
import com.hiennd325.btl_android.database.DatabaseHelper;
import com.hiennd325.btl_android.model.Category;
import com.hiennd325.btl_android.model.Priority;
import com.hiennd325.btl_android.model.Task;
import com.hiennd325.btl_android.util.AppExecutors;
import com.hiennd325.btl_android.util.DateUtils;
import com.hiennd325.btl_android.util.UiUtils;

import java.util.Calendar;
import java.util.Date;

public class QuickAddBottomSheet extends BottomSheetDialogFragment {

    public interface OnTaskSavedListener {
        void onTaskSaved();
    }

    private static final String ARG_INITIAL_DATE = "arg_initial_date";
    private static final String STATE_SELECTED_DATE = "state_selected_date";

    private EditText etQuickTitle;
    private ChipGroup chipGroupCategory;
    private ChipGroup chipGroupPriority;
    private Chip chipToday;
    private Chip chipTomorrow;
    private Chip chipPickDate;
    private Button btnQuickMore;
    private Button btnQuickSave;

    private String todayDate;
    private String tomorrowDate;
    private String selectedDate;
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
        btnQuickMore = view.findViewById(R.id.btn_quick_more);
        btnQuickSave = view.findViewById(R.id.btn_quick_save);

        UiUtils.applyChoiceChipColors(view.findViewById(R.id.chip_quick_health),
                R.color.cat_health_bg, R.color.cat_health_accent, R.color.cat_health_badge_text);
        UiUtils.applyChoiceChipColors(view.findViewById(R.id.chip_quick_work),
                R.color.cat_work_bg, R.color.cat_work_accent, R.color.cat_work_badge_text);
        UiUtils.applyChoiceChipColors(view.findViewById(R.id.chip_quick_mental),
                R.color.cat_mental_bg, R.color.cat_mental_accent, R.color.cat_mental_badge_text);
        UiUtils.applyChoiceChipColors(view.findViewById(R.id.chip_quick_others),
                R.color.cat_others_bg, R.color.cat_others_accent, R.color.cat_others_badge_text);
        UiUtils.applyChoiceChipColors(view.findViewById(R.id.chip_quick_priority_low),
                R.color.priority_low_bg, R.color.priority_low_text, R.color.priority_low_text);
        UiUtils.applyChoiceChipColors(view.findViewById(R.id.chip_quick_priority_medium),
                R.color.priority_medium_bg, R.color.priority_medium_text, R.color.priority_medium_text);
        UiUtils.applyChoiceChipColors(view.findViewById(R.id.chip_quick_priority_high),
                R.color.priority_high_bg, R.color.priority_high_text, R.color.priority_high_text);

        initDates(savedInstanceState);
        setupListeners();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_SELECTED_DATE, selectedDate);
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
        if (parsed == null) {
            selectedDate = todayDate;
            chipToday.setChecked(true);
            return;
        }

        selectedDate = DateUtils.formatDbDate(parsed);
        if (selectedDate.equals(todayDate)) {
            chipToday.setChecked(true);
        } else if (selectedDate.equals(tomorrowDate)) {
            chipTomorrow.setChecked(true);
        } else {
            chipPickDate.setChecked(true);
            chipPickDate.setText(DateUtils.formatDisplayDate(parsed));
        }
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
                Intent intent = new Intent(ctx, TaskDetailActivity.class);
                intent.putExtra(TaskDetailActivity.EXTRA_INITIAL_DATE, selectedDate);
                String title = etQuickTitle.getText() != null
                        ? etQuickTitle.getText().toString().trim()
                        : "";
                if (!TextUtils.isEmpty(title)) {
                    intent.putExtra(TaskDetailActivity.EXTRA_INITIAL_TITLE, title);
                }
                intent.putExtra(TaskDetailActivity.EXTRA_INITIAL_CATEGORY, getSelectedCategory().name());
                intent.putExtra(TaskDetailActivity.EXTRA_INITIAL_PRIORITY, getSelectedPriority().getLevel());
                startActivity(intent);
            }
            dismissAllowingStateLoss();
        });
    }

    private void showDatePicker() {
        Context ctx = getContext();
        if (ctx == null) {
            return;
        }
        Calendar cal = Calendar.getInstance();
        Date current = DateUtils.parseDbDate(selectedDate);
        if (current != null) {
            cal.setTime(current);
        }

        DatePickerDialog dialog = new DatePickerDialog(
                ctx,
                (picker, year, month, dayOfMonth) -> {
                    Calendar picked = Calendar.getInstance();
                    picked.set(year, month, dayOfMonth, 0, 0, 0);
                    picked.set(Calendar.MILLISECOND, 0);
                    selectedDate = DateUtils.formatDbDate(picked.getTime());
                    chipPickDate.setText(DateUtils.formatDisplayDate(picked.getTime()));
                    chipPickDate.setChecked(true);
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
        );

        dialog.setOnCancelListener(d -> syncDateChipSelection());
        dialog.show();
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

    private void saveTask() {
        if (isSaving) {
            return;
        }
        String title = etQuickTitle.getText() != null
                ? etQuickTitle.getText().toString().trim()
                : "";
        if (TextUtils.isEmpty(title)) {
            etQuickTitle.setError(getString(R.string.error_empty_title));
            etQuickTitle.requestFocus();
            return;
        }

        Context ctx = getContext();
        if (ctx == null) {
            return;
        }
        Context appCtx = ctx.getApplicationContext();

        Task task = new Task();
        task.setTitle(title);
        task.setCategory(getSelectedCategory());
        task.setDate(selectedDate);
        task.setPriority(getSelectedPriority());

        isSaving = true;
        btnQuickSave.setEnabled(false);

        AppExecutors.getInstance().diskIO().execute(() -> {
            long insertedId = DatabaseHelper.getInstance(appCtx).insertTask(task);
            AppExecutors.getInstance().mainThread().execute(() -> {
                isSaving = false;
                if (!isAdded()) {
                    return;
                }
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

    private Category getSelectedCategory() {
        int checkedId = chipGroupCategory.getCheckedChipId();
        if (checkedId == R.id.chip_quick_work) {
            return Category.WORK;
        } else if (checkedId == R.id.chip_quick_mental) {
            return Category.MENTAL_HEALTH;
        } else if (checkedId == R.id.chip_quick_others) {
            return Category.OTHERS;
        }
        return Category.HEALTH;
    }

    private Priority getSelectedPriority() {
        int checkedId = chipGroupPriority.getCheckedChipId();
        if (checkedId == R.id.chip_quick_priority_low) {
            return Priority.LOW;
        } else if (checkedId == R.id.chip_quick_priority_medium) {
            return Priority.MEDIUM;
        } else if (checkedId == R.id.chip_quick_priority_high) {
            return Priority.HIGH;
        }
        return Priority.NONE;
    }
}
