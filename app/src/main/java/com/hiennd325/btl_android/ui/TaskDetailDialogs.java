package com.hiennd325.btl_android.ui;

import android.app.TimePickerDialog;
import android.content.Context;
import android.text.InputType;
import android.text.TextUtils;
import android.text.format.DateFormat;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;

import com.hiennd325.btl_android.R;
import com.hiennd325.btl_android.model.Subtask;
import com.hiennd325.btl_android.model.Task;
import com.hiennd325.btl_android.util.UiUtils;

import java.util.List;

final class TaskDetailDialogs {

    interface TimeSelectedListener {
        void onTimeSelected(int hourOfDay, int minute);
    }

    interface SubtaskSaveListener {
        void onSubtaskSaved(@NonNull String title);
    }

    private TaskDetailDialogs() {}

    // Hiển thị hộp thoại chọn giờ có nút xóa giờ
    static void showTimePicker(@NonNull Context context, int initHour, int initMinute,
                               @NonNull TimeSelectedListener onSelected, @NonNull Runnable onCleared) {
        TimePickerDialog dialog = new TimePickerDialog(
                context,
                (view, hourOfDay, minute) -> onSelected.onTimeSelected(hourOfDay, minute),
                initHour,
                initMinute,
                DateFormat.is24HourFormat(context)
        );
        dialog.setButton(TimePickerDialog.BUTTON_NEUTRAL, context.getString(R.string.clear_time),
                (d, w) -> onCleared.run());
        dialog.show();
    }

    // Hiển thị hộp thoại thêm mới hoặc chỉnh sửa việc con
    static void showSubtaskDialog(@NonNull Context context, @Nullable Subtask existing,
                                  @NonNull SubtaskSaveListener onSave) {
        boolean isEdit = existing != null;
        EditText input = new EditText(context);
        input.setHint(R.string.subtask_title_hint);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setImeOptions(EditorInfo.IME_ACTION_DONE);
        input.setMaxLines(2);
        int padH = (int) UiUtils.dpToPx(context, 20);
        int padV = (int) UiUtils.dpToPx(context, 12);
        input.setPadding(padH, padV, padH, padV);
        if (isEdit && existing.getTitle() != null) {
            input.setText(existing.getTitle());
            input.setSelection(existing.getTitle().length());
        }
        AlertDialog dialog = new AlertDialog.Builder(context)
                .setTitle(isEdit ? R.string.edit_subtask_title : R.string.add_subtask_title)
                .setView(input)
                .setPositiveButton(isEdit ? R.string.save : R.string.add, null)
                .setNegativeButton(R.string.cancel, null)
                .create();
        Runnable submit = () -> {
            String title = input.getText().toString().trim();
            if (TextUtils.isEmpty(title)) {
                input.setError(context.getString(R.string.error_subtask_empty));
                return;
            }
            onSave.onSubtaskSaved(title);
            dialog.dismiss();
        };
        input.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                submit.run();
                return true;
            }
            return false;
        });
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> submit.run());
        UiUtils.showKeyboard(input);
    }

    // Hiển thị hộp thoại xác nhận xóa công việc
    static void showDeleteConfirm(@NonNull Context context, @NonNull Runnable onConfirm) {
        new AlertDialog.Builder(context)
                .setTitle(R.string.delete_task_title)
                .setMessage(R.string.delete_task_message)
                .setPositiveButton(R.string.delete, (d, w) -> onConfirm.run())
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    // Hiển thị hộp thoại xác nhận bỏ các thay đổi chưa lưu
    static void showDiscardConfirm(@NonNull Context context, @NonNull Runnable onDiscard) {
        new AlertDialog.Builder(context)
                .setTitle(R.string.discard_changes_title)
                .setMessage(R.string.discard_changes_message)
                .setPositiveButton(R.string.discard, (d, w) -> onDiscard.run())
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    // Hiển thị cảnh báo thay đổi chưa lưu trước khi lưu trữ
    static void showUnsavedBeforeArchiveConfirm(@NonNull Context context, boolean isArchived,
                                                @NonNull Runnable onConfirm) {
        new AlertDialog.Builder(context)
                .setTitle(R.string.unsaved_before_archive_title)
                .setMessage(R.string.unsaved_before_archive_message)
                .setPositiveButton(isArchived ? R.string.restore : R.string.archive, (d, w) -> onConfirm.run())
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    // Hiển thị cảnh báo các công việc bị trùng khung giờ
    static void showScheduleConflictDialog(@NonNull Context context, @NonNull List<Task> conflicts,
                                           @NonNull Runnable onSaveAnyway, @NonNull Runnable onChangeTime) {
        StringBuilder names = new StringBuilder();
        for (int i = 0; i < conflicts.size(); i++) {
            if (i > 0) names.append(", ");
            Task c = conflicts.get(i);
            names.append(c.getTitle())
                    .append(" (")
                    .append(context.getString(R.string.quick_add_time_hhmm_format, c.getStartHour(), c.getStartMinute()))
                    .append(")");
        }
        new AlertDialog.Builder(context)
                .setTitle(R.string.schedule_conflict_title)
                .setMessage(context.getString(R.string.schedule_conflict_message, names.toString()))
                .setPositiveButton(R.string.save_anyway, (d, w) -> onSaveAnyway.run())
                .setNegativeButton(R.string.change_time, (d, w) -> onChangeTime.run())
                .show();
    }
}
