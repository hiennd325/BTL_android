package com.hiennd325.btl_android.ui;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.hiennd325.btl_android.R;
import com.hiennd325.btl_android.database.DatabaseHelper;
import com.hiennd325.btl_android.databinding.ActivityTaskDetailBinding;
import com.hiennd325.btl_android.model.CategoryItem;
import com.hiennd325.btl_android.model.Subtask;
import com.hiennd325.btl_android.model.TagItem;
import com.hiennd325.btl_android.util.DateUtils;
import com.hiennd325.btl_android.util.UiUtils;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

final class TaskDetailFormHelper {

    interface CategorySelectedListener {
        void onCategorySelected(@NonNull String categoryCode);
    }

    interface TagToggleListener {
        void onTagToggled(@NonNull String tagName, boolean checked);
    }

    interface SubtaskRowListener {
        void onSubtaskCheckedChanged(@NonNull Subtask subtask, boolean checked);
        void onSubtaskEditClicked(@NonNull Subtask subtask);
        void onSubtaskDeleteClicked(int index);
    }

    private TaskDetailFormHelper() {}

    // Gắn mảng chuỗi tài nguyên vào spinner
    static void bindSpinner(@NonNull Context context, @NonNull Spinner spinner, int arrayRes) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(context, android.R.layout.simple_spinner_item,
                context.getResources().getStringArray(arrayRes));
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
    }

    // Tạo các chip danh mục và chọn mục tương ứng
    @Nullable
    static String bindCategories(@NonNull Context context, @NonNull ChipGroup chipGroup,
                                 @NonNull List<CategoryItem> categories, @Nullable String selectedCode,
                                 @NonNull CategorySelectedListener listener) {
        chipGroup.setOnCheckedStateChangeListener(null);
        chipGroup.removeAllViews();

        Chip matchedChip = null;
        Chip firstChip = null;
        for (CategoryItem item : categories) {
            Chip chip = new Chip(context);
            chip.setId(View.generateViewId());
            chip.setText(item.getName());
            chip.setTag(item.getCode());
            chip.setCheckable(true);
            chip.setCheckedIconVisible(true);
            chip.setChipStrokeWidth(UiUtils.dpToPx(context, 1.5f));
            UiUtils.applyDynamicCategoryChipColors(chip, item);
            chipGroup.addView(chip);
            if (firstChip == null) firstChip = chip;
            if (selectedCode != null && selectedCode.equalsIgnoreCase(item.getCode())) {
                matchedChip = chip;
            }
        }
        String effectiveCode = selectedCode;
        Chip toCheck = matchedChip != null ? matchedChip : firstChip;
        if (toCheck != null) {
            toCheck.setChecked(true);
            Object tag = toCheck.getTag();
            if (tag instanceof String) effectiveCode = (String) tag;
        }
        chipGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            View checked = group.findViewById(checkedIds.get(0));
            if (checked != null && checked.getTag() instanceof String) {
                listener.onCategorySelected((String) checked.getTag());
            }
        });
        return effectiveCode;
    }

    // Tạo các chip chọn nhanh cho nhãn đã tồn tại
    static void bindExistingTags(@NonNull Context context, @NonNull ChipGroup chipGroup,
                                 @NonNull List<TagItem> tags, @NonNull EditText etTaskTags,
                                 @NonNull TagToggleListener onToggle) {
        chipGroup.removeAllViews();
        if (tags.isEmpty()) {
            chipGroup.setVisibility(View.GONE);
            return;
        }
        chipGroup.setVisibility(View.VISIBLE);
        for (TagItem tagItem : tags) {
            Chip chip = new Chip(context);
            chip.setId(View.generateViewId());
            chip.setText("#" + tagItem.getName());
            chip.setTag(tagItem.getName());
            chip.setCheckable(true);
            chip.setCheckedIconVisible(true);
            chip.setChipStrokeWidth(UiUtils.dpToPx(context, 1f));
            UiUtils.applyChoiceChipColors(chip, R.color.chip_neutral_checked_bg, R.color.primary_dark, R.color.text_black);
            chip.setOnClickListener(v -> onToggle.onTagToggled(tagItem.getName(), chip.isChecked()));
            chipGroup.addView(chip);
        }
        syncExistingTagChipChecks(chipGroup, etTaskTags);
    }

    // Thêm hoặc xóa tên nhãn khỏi chuỗi nhập hiện tại
    @NonNull
    static String buildToggledTagsText(@NonNull String currentInput, @NonNull String tagName, boolean shouldInclude) {
        List<String> current = DatabaseHelper.parseTags(currentInput);
        List<String> updated = new ArrayList<>();
        boolean exists = false;
        for (String t : current) {
            if (t.equalsIgnoreCase(tagName)) {
                exists = true;
                if (shouldInclude) updated.add(t);
            } else {
                updated.add(t);
            }
        }
        if (shouldInclude && !exists) updated.add(tagName);
        return DatabaseHelper.serializeTags(updated);
    }

    // Đồng bộ trạng thái chọn của chip nhãn theo ô nhập
    static void syncExistingTagChipChecks(@NonNull ChipGroup chipGroup, @NonNull EditText etTaskTags) {
        if (chipGroup.getChildCount() == 0) return;
        List<String> activeTags = DatabaseHelper.parseTags(etTaskTags.getText().toString());
        for (int i = 0; i < chipGroup.getChildCount(); i++) {
            View child = chipGroup.getChildAt(i);
            if (!(child instanceof Chip) || !(child.getTag() instanceof String)) continue;
            String chipTag = (String) child.getTag();
            boolean active = false;
            for (String t : activeTags) {
                if (t.equalsIgnoreCase(chipTag)) {
                    active = true;
                    break;
                }
            }
            ((Chip) child).setChecked(active);
        }
    }

    // Render danh sách dòng công việc con vào container
    static void renderSubtasks(@NonNull Context context, @NonNull LinearLayout container,
                               @NonNull List<Subtask> subtasks, @NonNull SubtaskRowListener listener) {
        container.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(context);
        for (int i = 0; i < subtasks.size(); i++) {
            int idx = i;
            Subtask sub = subtasks.get(i);
            View v = inflater.inflate(R.layout.item_subtask_row, container, false);
            View flSubCb = v.findViewById(R.id.fl_subtask_checkbox);
            CheckBox cb = v.findViewById(R.id.cb_subtask);
            TextView tv = v.findViewById(R.id.tv_subtask_title);
            ImageView ivDelete = v.findViewById(R.id.iv_delete_subtask);

            tv.setText(sub.getTitle());
            cb.setChecked(sub.isCompleted());
            cb.setContentDescription(context.getString(R.string.cd_subtask_checkbox, sub.getTitle()));
            ivDelete.setVisibility(View.VISIBLE);
            cb.setOnCheckedChangeListener((bv, checked) -> listener.onSubtaskCheckedChanged(sub, checked));
            if (flSubCb != null) flSubCb.setOnClickListener(click -> cb.performClick());
            tv.setOnClickListener(view -> listener.onSubtaskEditClicked(sub));
            ivDelete.setOnClickListener(view -> listener.onSubtaskDeleteClicked(idx));
            container.addView(v);
        }
    }

    // Tìm vị trí chính xác của giá trị trong mảng số nguyên
    static int indexOf(int[] arr, int val) {
        for (int i = 0; i < arr.length; i++) if (arr[i] == val) return i;
        return 0;
    }

    // Tìm vị trí có giá trị gần nhất trong mảng số nguyên
    static int closestIndexOf(int[] arr, int val) {
        int bestIdx = 0;
        int bestDiff = Integer.MAX_VALUE;
        for (int i = 0; i < arr.length; i++) {
            int diff = Math.abs(arr[i] - val);
            if (diff < bestDiff) {
                bestDiff = diff;
                bestIdx = i;
            }
        }
        return bestIdx;
    }

    // Đánh dấu chọn chip tương ứng với giá trị enum
    static <T> void selectChip(T value, T[] values, Chip[] chips, int defaultIdx) {
        for (int i = 0; i < values.length; i++) {
            if (values[i] == value) {
                chips[i].setChecked(true);
                return;
            }
        }
        chips[defaultIdx].setChecked(true);
    }

    // Lấy giá trị enum tương ứng với chip đang được chọn
    static <T> T getSelectedEnum(T[] values, Chip[] chips, int defaultIdx) {
        for (int i = 0; i < chips.length; i++) {
            if (chips[i].isChecked()) return values[i];
        }
        return values[defaultIdx];
    }

    // Cập nhật giao diện hiển thị ngày thực hiện
    static void updateDateDisplay(@NonNull Context context, @NonNull ActivityTaskDetailBinding binding,
                                  @Nullable String selectedDate) {
        if (selectedDate == null || selectedDate.trim().isEmpty()) {
            binding.tvTaskDate.setText(R.string.no_date_inbox);
            binding.tvTaskDate.setTextColor(ContextCompat.getColor(context, R.color.text_gray));
            binding.btnClearDate.setVisibility(View.GONE);
        } else {
            Date d = DateUtils.parseDbDate(selectedDate);
            binding.tvTaskDate.setText(d != null ? DateUtils.formatDisplayDate(d) : selectedDate);
            binding.tvTaskDate.setTextColor(ContextCompat.getColor(context, R.color.text_black));
            binding.btnClearDate.setVisibility(View.VISIBLE);
        }
    }

    // Cập nhật giao diện hiển thị giờ bắt đầu
    static void updateTimeDisplay(@NonNull Context context, @NonNull ActivityTaskDetailBinding binding,
                                  @Nullable String selectedDate, int startHour, int startMinute) {
        boolean hasSchedule = selectedDate != null && startHour >= 0;
        if (hasSchedule) {
            binding.tvStartTime.setText(context.getString(R.string.quick_add_time_hhmm_format, startHour, startMinute));
            binding.tvStartTime.setTextColor(ContextCompat.getColor(context, R.color.text_black));
        } else {
            binding.tvStartTime.setText(R.string.quick_add_time_none);
            binding.tvStartTime.setTextColor(ContextCompat.getColor(context, R.color.text_gray));
        }
        binding.btnClearTime.setVisibility(hasSchedule ? View.VISIBLE : View.GONE);
        updateDurationState(binding, hasSchedule);
    }

    // Bật hoặc làm mờ chọn thời lượng và nhắc nhở
    static void updateDurationState(@NonNull ActivityTaskDetailBinding binding, boolean hasSchedule) {
        binding.spinnerDuration.setEnabled(hasSchedule);
        binding.layoutDurationContainer.setAlpha(hasSchedule ? 1.0f : 0.45f);
        binding.spinnerReminderLead.setEnabled(hasSchedule);
        binding.layoutReminderContainer.setAlpha(hasSchedule ? 1.0f : 0.45f);
    }

    // Lưu danh sách công việc con vào Bundle
    static void saveSubtasksToBundle(@NonNull Bundle outState, @NonNull List<Subtask> subtasks,
                                     @NonNull String titlesKey, @NonNull String completedKey, @NonNull String idsKey) {
        int count = subtasks.size();
        ArrayList<String> titles = new ArrayList<>(count);
        boolean[] completed = new boolean[count];
        long[] ids = new long[count];
        for (int i = 0; i < count; i++) {
            Subtask s = subtasks.get(i);
            titles.add(s.getTitle());
            completed[i] = s.isCompleted();
            ids[i] = s.getId();
        }
        outState.putStringArrayList(titlesKey, titles);
        outState.putBooleanArray(completedKey, completed);
        outState.putLongArray(idsKey, ids);
    }

    // Khôi phục danh sách công việc con từ Bundle
    static void restoreSubtasksFromBundle(@NonNull Bundle state, long taskId, @NonNull List<Subtask> outSubtasks,
                                          @NonNull String titlesKey, @NonNull String completedKey, @NonNull String idsKey) {
        outSubtasks.clear();
        ArrayList<String> titles = state.getStringArrayList(titlesKey);
        boolean[] completed = state.getBooleanArray(completedKey);
        long[] ids = state.getLongArray(idsKey);
        if (titles != null && completed != null && ids != null) {
            int count = Math.min(titles.size(), Math.min(completed.length, ids.length));
            for (int i = 0; i < count; i++) {
                outSubtasks.add(new Subtask(ids[i], taskId, titles.get(i), completed[i]));
            }
        }
    }
}
