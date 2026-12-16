package com.hiennd325.btl_android.ui;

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
    private Chip chipToday, chipTomorrow, chipPickDate;
    private Button btnQuickMore, btnQuickSave;

    private String todayDate, tomorrowDate, selectedDate;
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

        UiUtils.applyCategoryChipColors(
                view.findViewById(R.id.chip_quick_health),
                view.findViewById(R.id.chip_quick_work),
                view.findViewById(R.id.chip_quick_mental),
                view.findViewById(R.id.chip_quick_others));
        UiUtils.applyPriorityChipColors(
                view.findViewById(R.id.chip_quick_priority_low),
                view.findViewById(R.id.chip_quick_priority_medium),
                view.findViewById(R.id.chip_quick_priority_high));

        initDates(savedInstanceState);
        setupListeners();
        etQuickTitle.requestFocus();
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
                        .putExtra(TaskDetailActivity.EXTRA_INITIAL_CATEGORY, getSelectedCategory().name())
                        .putExtra(TaskDetailActivity.EXTRA_INITIAL_PRIORITY, getSelectedPriority().getLevel());
                String title = getTrimmedTitle();
                if (!TextUtils.isEmpty(title)) {
                    intent.putExtra(TaskDetailActivity.EXTRA_INITIAL_TITLE, title);
                }
                startActivity(intent);
            }
            dismissAllowingStateLoss();
        });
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
        task.setCategory(getSelectedCategory());
        task.setDate(selectedDate);
        task.setPriority(getSelectedPriority());

        isSaving = true;
        btnQuickSave.setEnabled(false);

        AppExecutors.getInstance().diskIO().execute(() -> {
            long insertedId = DatabaseHelper.getInstance(appCtx).insertTask(task);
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

    private Category getSelectedCategory() {
        int id = chipGroupCategory.getCheckedChipId();
        if (id == R.id.chip_quick_work) return Category.WORK;
        if (id == R.id.chip_quick_mental) return Category.MENTAL_HEALTH;
        if (id == R.id.chip_quick_others) return Category.OTHERS;
        return Category.HEALTH;
    }

    private Priority getSelectedPriority() {
        int id = chipGroupPriority.getCheckedChipId();
        if (id == R.id.chip_quick_priority_low) return Priority.LOW;
        if (id == R.id.chip_quick_priority_medium) return Priority.MEDIUM;
        if (id == R.id.chip_quick_priority_high) return Priority.HIGH;
        return Priority.NONE;
    }
}
