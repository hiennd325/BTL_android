package com.hiennd325.btl_android.util;

import android.app.DatePickerDialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.google.android.material.snackbar.Snackbar;
import com.hiennd325.btl_android.R;
import com.hiennd325.btl_android.adapter.TaskAdapter;
import com.hiennd325.btl_android.database.DatabaseHelper;
import com.hiennd325.btl_android.model.Category;
import com.hiennd325.btl_android.model.CategoryItem;
import com.hiennd325.btl_android.model.Priority;
import com.hiennd325.btl_android.model.RepeatRule;
import com.hiennd325.btl_android.model.Task;

import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public final class UiUtils {

    public interface SwipeDeleteHandler {
        void onDelete(int position, Task task);
    }

    public interface RescheduleDateConsumer {
        void accept(String targetDate);
    }

    public interface SearchQueryConsumer {
        void onQueryChanged(String query);
    }

    public interface DatePickedConsumer {
        void onDatePicked(Date date, String dbDate);
    }

    private static final int[][] CHECKED_STATES = {
            new int[]{android.R.attr.state_checked},
            new int[]{}
    };

    // Ngăn khởi tạo trực tiếp lớp tiện ích giao diện
    private UiUtils() {
    }

    // Chuyển đổi đơn vị dp sang px
    public static float dpToPx(Context context, float dp) {
        return dp * context.getResources().getDisplayMetrics().density;
    }

    // Chuyển đổi đơn vị sp sang px
    public static float spToPx(Context context, float sp) {
        return sp * context.getResources().getDisplayMetrics().scaledDensity;
    }

    // Định dạng thời lượng theo giờ
    public static String formatDurationHours(Context context, int durationHours) {
        return context.getString(R.string.duration_hours_format, Math.max(durationHours, 1));
    }

    // Định dạng thời lượng linh hoạt theo phút hoặc giờ
    public static String formatDurationMinutes(Context context, int durationMinutes) {
        int safe = Math.max(Task.MIN_DURATION_MINUTES, durationMinutes);
        if (safe < 60) {
            return context.getString(R.string.duration_minutes_format, safe);
        }
        int hours = safe / 60;
        int mins = safe % 60;
        if (mins == 0) {
            return context.getString(R.string.duration_hours_format, hours);
        }
        return context.getString(R.string.duration_hours_minutes_format, hours, mins);
    }

    // Định dạng nhãn giờ bắt đầu và thời lượng theo giờ
    public static String formatTaskTimeBadge(Context context, int startHour, int durationHours) {
        return formatTaskTimeBadge(context, startHour, 0, Math.max(durationHours, 1) * 60);
    }

    // Định dạng nhãn giờ:phút bắt đầu và thời lượng
    public static String formatTaskTimeBadge(Context context, int startHour, int startMinute, int durationMinutes) {
        String durLabel = formatDurationMinutes(context, durationMinutes);
        return context.getString(R.string.task_time_badge_hhmm_format, startHour, Math.max(0, startMinute), durLabel);
    }

    // Lấy tên hiển thị tiếng Việt cho danh mục tích hợp
    public static String getCategoryDisplayName(Context context, Category category) {
        if (category == null) category = Category.OTHERS;
        switch (category) {
            case HEALTH: return context.getString(R.string.cat_health);
            case WORK: return context.getString(R.string.cat_work);
            case MENTAL_HEALTH: return context.getString(R.string.cat_mental);
            default: return context.getString(R.string.cat_others);
        }
    }

    // Lấy nhãn badge cho danh mục tích hợp
    public static String getCategoryBadgeText(Context context, Category category) {
        if (category == null) category = Category.OTHERS;
        switch (category) {
            case HEALTH: return context.getString(R.string.cat_health_badge);
            case WORK: return context.getString(R.string.cat_work_badge);
            case MENTAL_HEALTH: return context.getString(R.string.cat_mental_badge);
            default: return context.getString(R.string.cat_others_badge);
        }
    }

    // Tìm Category tích hợp tương ứng với mã code
    @Nullable
    private static Category resolveBuiltInForCode(@Nullable String code) {
        if (code == null || code.trim().isEmpty()) return null;
        String trimmed = code.trim();
        for (Category c : Category.values()) {
            if (c.name().equalsIgnoreCase(trimmed)) return c;
        }
        return null;
    }

    // Kiểm tra màu có đang dùng mặc định của danh mục gốc không
    private static boolean isBuiltInDefaultColor(@Nullable Category builtIn, @Nullable String colorHex) {
        if (builtIn == null) return false;
        if (colorHex == null || colorHex.trim().isEmpty()) return true;
        return CategoryItem.defaultColorFor(builtIn)
                .equalsIgnoreCase(CategoryItem.normalizeColorHex(colorHex));
    }

    // Lấy tên hiển thị danh mục của một công việc
    public static String resolveTaskCategoryDisplayName(Context ctx, @Nullable Task task) {
        if (task != null && task.getCategoryName() != null && !task.getCategoryName().trim().isEmpty()) {
            return task.getCategoryName().trim();
        }
        return getCategoryDisplayName(ctx, task != null ? task.getCategory() : Category.OTHERS);
    }

    // Lấy chữ nhãn badge danh mục của công việc
    public static String resolveTaskCategoryBadgeText(Context ctx, @Nullable Task task) {
        if (task != null && task.getCategoryName() != null && !task.getCategoryName().trim().isEmpty()) {
            return task.getCategoryName().trim().toUpperCase(Locale.getDefault());
        }
        return getCategoryBadgeText(ctx, task != null ? task.getCategory() : Category.OTHERS);
    }

    // Lấy màu nhấn danh mục của công việc
    public static int resolveTaskCategoryAccentColor(Context ctx, @Nullable Task task) {
        Category builtIn = task != null ? resolveBuiltInForCode(task.getCategoryCode()) : Category.OTHERS;
        String colorHex = task != null ? task.getCategoryColorHex() : null;
        if (isBuiltInDefaultColor(builtIn, colorHex)) {
            return ContextCompat.getColor(ctx, builtIn.getAccentColorRes());
        }
        if (colorHex != null && !colorHex.trim().isEmpty()) {
            try {
                return Color.parseColor(CategoryItem.normalizeColorHex(colorHex));
            } catch (IllegalArgumentException ignored) {
            }
        }
        Category fallback = task != null ? task.getCategory() : Category.OTHERS;
        return ContextCompat.getColor(ctx, fallback.getAccentColorRes());
    }

    // Lấy màu nền nhạt danh mục của công việc
    public static int resolveTaskCategorySoftBgColor(Context ctx, @Nullable Task task) {
        Category builtIn = task != null ? resolveBuiltInForCode(task.getCategoryCode()) : Category.OTHERS;
        String colorHex = task != null ? task.getCategoryColorHex() : null;
        if (isBuiltInDefaultColor(builtIn, colorHex)) {
            return ContextCompat.getColor(ctx, builtIn.getCardBgColorRes());
        }
        int accent = resolveTaskCategoryAccentColor(ctx, task);
        return Color.argb(36, Color.red(accent), Color.green(accent), Color.blue(accent));
    }

    // Lấy màu nền badge danh mục của công việc
    public static int resolveTaskCategoryBadgeBgColor(Context ctx, @Nullable Task task) {
        Category builtIn = task != null ? resolveBuiltInForCode(task.getCategoryCode()) : Category.OTHERS;
        String colorHex = task != null ? task.getCategoryColorHex() : null;
        if (isBuiltInDefaultColor(builtIn, colorHex)) {
            return ContextCompat.getColor(ctx, builtIn.getBadgeBgRes());
        }
        int accent = resolveTaskCategoryAccentColor(ctx, task);
        return Color.argb(36, Color.red(accent), Color.green(accent), Color.blue(accent));
    }

    // Lấy màu chữ badge danh mục của công việc
    public static int resolveTaskCategoryBadgeTextColor(Context ctx, @Nullable Task task) {
        Category builtIn = task != null ? resolveBuiltInForCode(task.getCategoryCode()) : Category.OTHERS;
        String colorHex = task != null ? task.getCategoryColorHex() : null;
        if (isBuiltInDefaultColor(builtIn, colorHex)) {
            return ContextCompat.getColor(ctx, builtIn.getBadgeTextColorRes());
        }
        return resolveTaskCategoryAccentColor(ctx, task);
    }

    // Lấy màu nhấn của một CategoryItem
    public static int resolveCategoryItemAccentColor(Context ctx, @Nullable CategoryItem item) {
        if (item == null) return ContextCompat.getColor(ctx, R.color.cat_others_accent);
        Category builtIn = item.toBuiltInCategoryOrNull();
        if (isBuiltInDefaultColor(builtIn, item.getColorHex())) {
            return ContextCompat.getColor(ctx, builtIn.getAccentColorRes());
        }
        return item.parseAccentColor(ContextCompat.getColor(ctx, R.color.cat_others_accent));
    }

    // Lấy màu nền nhạt của một CategoryItem
    public static int resolveCategoryItemSoftBgColor(Context ctx, @Nullable CategoryItem item) {
        if (item == null) return ContextCompat.getColor(ctx, R.color.cat_others_bg);
        Category builtIn = item.toBuiltInCategoryOrNull();
        if (isBuiltInDefaultColor(builtIn, item.getColorHex())) {
            return ContextCompat.getColor(ctx, builtIn.getCardBgColorRes());
        }
        int fallback = ContextCompat.getColor(ctx, R.color.cat_others_accent);
        return item.parseSoftBgColor(fallback, 36);
    }

    // Áp dụng màu động cho chip danh mục
    public static void applyDynamicCategoryChipColors(Chip chip, @Nullable CategoryItem item) {
        Context ctx = chip.getContext();
        Category builtIn = item != null ? item.toBuiltInCategoryOrNull() : null;
        if (builtIn != null && isBuiltInDefaultColor(builtIn, item.getColorHex())) {
            applyChoiceChipColors(chip, builtIn.getCardBgColorRes(), builtIn.getAccentColorRes(), builtIn.getBadgeTextColorRes());
            return;
        }
        int fallback = ContextCompat.getColor(ctx, R.color.cat_others_accent);
        int checkedAccent = item != null ? item.parseAccentColor(fallback) : fallback;
        int checkedBg = item != null
                ? item.parseSoftBgColor(fallback, 36)
                : Color.argb(36, Color.red(fallback), Color.green(fallback), Color.blue(fallback));
        int uncheckedBg = ContextCompat.getColor(ctx, R.color.background_light);
        int uncheckedStroke = ContextCompat.getColor(ctx, R.color.input_border);
        int uncheckedText = ContextCompat.getColor(ctx, R.color.text_gray);

        chip.setChipBackgroundColor(new ColorStateList(CHECKED_STATES, new int[]{checkedBg, uncheckedBg}));
        chip.setChipStrokeColor(new ColorStateList(CHECKED_STATES, new int[]{checkedAccent, uncheckedStroke}));
        chip.setTextColor(new ColorStateList(CHECKED_STATES, new int[]{checkedAccent, uncheckedText}));
        chip.setCheckedIconTint(ColorStateList.valueOf(checkedAccent));
    }

    // Lấy nhãn hiển thị cho mức ưu tiên
    public static String getPriorityLabel(Context context, Priority priority) {
        if (priority == null) priority = Priority.NONE;
        switch (priority) {
            case HIGH: return context.getString(R.string.priority_high);
            case MEDIUM: return context.getString(R.string.priority_medium);
            case LOW: return context.getString(R.string.priority_low);
            default: return context.getString(R.string.priority_none);
        }
    }

    // Lấy nhãn hiển thị cho quy tắc lặp
    public static String getRepeatLabel(Context context, RepeatRule repeatRule) {
        if (repeatRule == null) repeatRule = RepeatRule.NONE;
        switch (repeatRule) {
            case DAILY: return context.getString(R.string.repeat_daily);
            case WEEKDAYS: return context.getString(R.string.repeat_weekdays);
            case WEEKLY: return context.getString(R.string.repeat_weekly);
            case MONTHLY: return context.getString(R.string.repeat_monthly);
            default: return context.getString(R.string.repeat_none);
        }
    }

    // Tạo nền bo góc 4dp cho các badge
    public static void applyBadgePillBackground(View view, int bgColor) {
        GradientDrawable badgeBg = new GradientDrawable();
        badgeBg.setShape(GradientDrawable.RECTANGLE);
        badgeBg.setCornerRadius(dpToPx(view.getContext(), 4));
        badgeBg.setColor(bgColor);
        view.setBackground(badgeBg);
    }

    // Áp dụng bảng màu chọn/không chọn cho Chip
    public static void applyChoiceChipColors(
            Chip chip,
            @ColorRes int checkedBgRes,
            @ColorRes int checkedStrokeRes,
            @ColorRes int checkedTextRes
    ) {
        Context ctx = chip.getContext();
        int checkedBg = ContextCompat.getColor(ctx, checkedBgRes);
        int uncheckedBg = ContextCompat.getColor(ctx, R.color.background_light);
        int checkedStroke = ContextCompat.getColor(ctx, checkedStrokeRes);
        int uncheckedStroke = ContextCompat.getColor(ctx, R.color.input_border);
        int checkedText = ContextCompat.getColor(ctx, checkedTextRes);
        int uncheckedText = ContextCompat.getColor(ctx, R.color.text_gray);

        chip.setChipBackgroundColor(new ColorStateList(CHECKED_STATES, new int[]{checkedBg, uncheckedBg}));
        chip.setChipStrokeColor(new ColorStateList(CHECKED_STATES, new int[]{checkedStroke, uncheckedStroke}));
        chip.setTextColor(new ColorStateList(CHECKED_STATES, new int[]{checkedText, uncheckedText}));
        chip.setCheckedIconTint(ColorStateList.valueOf(checkedText));
    }

    // Áp dụng màu cho nhóm 4 chip danh mục cố định
    public static void applyCategoryChipColors(Chip health, Chip work, Chip mental, Chip others) {
        applyChoiceChipColors(health, R.color.cat_health_bg, R.color.cat_health_accent, R.color.cat_health_badge_text);
        applyChoiceChipColors(work, R.color.cat_work_bg, R.color.cat_work_accent, R.color.cat_work_badge_text);
        applyChoiceChipColors(mental, R.color.cat_mental_bg, R.color.cat_mental_accent, R.color.cat_mental_badge_text);
        applyChoiceChipColors(others, R.color.cat_others_bg, R.color.cat_others_accent, R.color.cat_others_badge_text);
    }

    // Áp dụng màu cho nhóm 3 chip mức ưu tiên
    public static void applyPriorityChipColors(Chip low, Chip medium, Chip high) {
        applyChoiceChipColors(low, R.color.priority_low_bg, R.color.priority_low_text, R.color.priority_low_text);
        applyChoiceChipColors(medium, R.color.priority_medium_bg, R.color.priority_medium_text, R.color.priority_medium_text);
        applyChoiceChipColors(high, R.color.priority_high_bg, R.color.priority_high_text, R.color.priority_high_text);
    }

    // Tạo Snackbar từ chuỗi resource
    public static Snackbar makeSnackbar(View view, @StringRes int resId, int duration) {
        return makeSnackbar(view, view.getContext().getString(resId), duration);
    }

    // Tạo Snackbar neo trên thanh điều hướng dưới nếu có
    public static Snackbar makeSnackbar(View view, CharSequence text, int duration) {
        View root = view.getRootView();
        View coordinator = root != null ? root.findViewById(R.id.main_coordinator) : null;
        View target = coordinator != null ? coordinator : view;
        Snackbar snackbar = Snackbar.make(target, text, duration);
        snackbar.setActionTextColor(ContextCompat.getColor(view.getContext(), R.color.snackbar_action_text));
        if (root != null) {
            View bottomNav = root.findViewById(R.id.bottom_navigation);
            if (bottomNav != null && bottomNav.getVisibility() == View.VISIBLE) {
                snackbar.setAnchorView(bottomNav);
            }
        }
        return snackbar;
    }

    // Hiển thị bàn phím ảo cho view chỉ định
    public static void showKeyboard(@NonNull View view) {
        view.requestFocus();
        view.postDelayed(() -> {
            InputMethodManager imm = (InputMethodManager) view.getContext()
                    .getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.showSoftInput(view, InputMethodManager.SHOW_IMPLICIT);
            }
        }, 120);
    }

    // Ẩn bàn phím ảo khỏi view hiện tại
    public static void hideKeyboard(@NonNull View view) {
        InputMethodManager imm = (InputMethodManager) view.getContext()
                .getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
        }
    }

    // Gắn thao tác vuốt trái để xóa công việc trên RecyclerView
    public static void attachSwipeToDelete(RecyclerView rv, TaskAdapter adapter, SwipeDeleteHandler onSwiped) {
        Context ctx = rv.getContext();
        int red = ContextCompat.getColor(ctx, R.color.delete_red);
        int white = ContextCompat.getColor(ctx, R.color.white);
        float minSwipePx = dpToPx(ctx, 48);
        float textSizePx = spToPx(ctx, 15);
        String deleteLabel = ctx.getString(R.string.delete);

        new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT) {
            private final Paint paint = new Paint();

            // Chỉ cho phép vuốt đối với item công việc
            @Override
            public int getSwipeDirs(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder vh) {
                return vh instanceof TaskAdapter.TaskViewHolder ? super.getSwipeDirs(recyclerView, vh) : 0;
            }

            // Không hỗ trợ kéo thả sắp xếp lại
            @Override
            public boolean onMove(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder vh,
                                  @NonNull RecyclerView.ViewHolder target) {
                return false;
            }

            // Gọi callback xóa khi vuốt xong item
            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder vh, int direction) {
                int pos = vh.getAdapterPosition();
                Task deleted = adapter.getTaskAt(pos);
                if (deleted != null) onSwiped.onDelete(pos, deleted);
            }

            // Vẽ nền đỏ và chữ Xóa khi vuốt sang trái
            @Override
            public void onChildDraw(@NonNull Canvas c, @NonNull RecyclerView recyclerView,
                                    @NonNull RecyclerView.ViewHolder vh, float dX, float dY,
                                    int actionState, boolean isCurrentlyActive) {
                if (actionState == ItemTouchHelper.ACTION_STATE_SWIPE && dX < 0) {
                    View item = vh.itemView;
                    paint.setColor(red);
                    c.drawRect(new RectF(item.getRight() + dX, item.getTop(), item.getRight(), item.getBottom()), paint);
                    if (Math.abs(dX) > minSwipePx) {
                        paint.setColor(white);
                        paint.setTextSize(textSizePx);
                        paint.setAntiAlias(true);
                        paint.setTypeface(Typeface.DEFAULT_BOLD);
                        paint.setTextAlign(Paint.Align.CENTER);
                        float textX = item.getRight() - Math.abs(dX) / 2f;
                        float textY = item.getTop() + (item.getBottom() - item.getTop()) / 2f + textSizePx / 3f;
                        c.drawText(deleteLabel, textX, textY, paint);
                    }
                }
                super.onChildDraw(c, recyclerView, vh, dX, dY, actionState, isCurrentlyActive);
            }
        }).attachToRecyclerView(rv);
    }

    // Đổi trạng thái xong của công việc, nhắc nhở và lặp lại
    public static void toggleTaskCompletion(
            Context context,
            DatabaseHelper db,
            Task task,
            boolean completed,
            @Nullable View snackbarAnchor,
            @Nullable Runnable onCompleteMain
    ) {
        Context appCtx = context.getApplicationContext();
        if (completed) ReminderScheduler.cancelReminder(appCtx, task.getId());
        else ReminderScheduler.scheduleReminder(appCtx, task);

        AppExecutors.getInstance().diskIO().execute(() -> {
            db.updateTaskCompleted(task.getId(), completed);
            Task next = null;
            if (completed) {
                next = db.createNextOccurrenceIfRecurring(task);
                if (next != null) ReminderScheduler.scheduleReminder(appCtx, next);
            } else if (task.getRepeatRule() != RepeatRule.NONE) {
                long revertedId = db.revertNextOccurrenceIfUncompleted(task.getId());
                if (revertedId > 0) ReminderScheduler.cancelReminder(appCtx, revertedId);
            }
            Task finalNext = next;
            AppExecutors.getInstance().mainThread().execute(() -> {
                if (finalNext != null && snackbarAnchor != null && snackbarAnchor.isAttachedToWindow()) {
                    Date parsed = DateUtils.parseDbDate(finalNext.getDate());
                    String label = parsed != null ? DateUtils.formatHeaderDate(parsed) : finalNext.getDate();
                    makeSnackbar(snackbarAnchor,
                            snackbarAnchor.getContext().getString(R.string.recurring_next_scheduled_format, label),
                            Snackbar.LENGTH_SHORT).show();
                }
                if (onCompleteMain != null) onCompleteMain.run();
            });
        });
    }

    // Hiện hộp thoại chọn dời công việc sang hôm nay hoặc ngày khác
    public static void showRescheduleDialog(
            Context context,
            String defaultDate,
            Task task,
            RescheduleDateConsumer onDateChosen
    ) {
        String[] opts = {context.getString(R.string.move_to_today), context.getString(R.string.pick_date)};
        new AlertDialog.Builder(context)
                .setTitle(R.string.reschedule_task_title)
                .setItems(opts, (d, which) -> {
                    if (which == 0) {
                        onDateChosen.accept(defaultDate);
                    } else {
                        String initial = task.getDate() != null ? task.getDate() : defaultDate;
                        pickDate(context, initial, (date, dbDate) -> onDateChosen.accept(dbDate));
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    // Mở DatePickerDialog chọn ngày
    public static DatePickerDialog pickDate(
            Context context,
            @Nullable String currentDbDate,
            DatePickedConsumer onPicked
    ) {
        Calendar cal = Calendar.getInstance();
        Date existing = DateUtils.parseDbDate(currentDbDate);
        if (existing != null) cal.setTime(existing);
        DatePickerDialog dialog = new DatePickerDialog(context, (v, y, m, d) -> {
            Calendar picked = Calendar.getInstance();
            picked.set(y, m, d, 0, 0, 0);
            picked.set(Calendar.MILLISECOND, 0);
            Date date = picked.getTime();
            onPicked.onDatePicked(date, DateUtils.formatDbDate(date));
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));
        dialog.show();
        return dialog;
    }

    // Thiết lập thanh tìm kiếm kèm debounce và nút xóa nhanh
    public static void setupSearchBar(
            EditText etSearch,
            View btnClear,
            String initialQuery,
            SearchQueryConsumer onQueryChanged
    ) {
        if (initialQuery != null && !initialQuery.isEmpty()) {
            etSearch.setText(initialQuery);
        }
        btnClear.setVisibility(initialQuery == null || initialQuery.isEmpty() ? View.GONE : View.VISIBLE);

        Handler handler = new Handler(Looper.getMainLooper());
        final Runnable[] pending = new Runnable[1];

        etSearch.addTextChangedListener(new TextWatcher() {
            // Bỏ qua sự kiện trước khi chữ thay đổi
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            // Bỏ qua sự kiện trong khi chữ đang thay đổi
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            // Trì hoãn gọi tìm kiếm sau khi ngừng gõ 250ms
            @Override
            public void afterTextChanged(Editable s) {
                String q = s != null ? s.toString().trim() : "";
                btnClear.setVisibility(q.isEmpty() ? View.GONE : View.VISIBLE);
                if (pending[0] != null) handler.removeCallbacks(pending[0]);
                if (q.isEmpty()) {
                    onQueryChanged.onQueryChanged("");
                } else {
                    pending[0] = () -> onQueryChanged.onQueryChanged(q);
                    handler.postDelayed(pending[0], 250);
                }
            }
        });
        etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                if (pending[0] != null) handler.removeCallbacks(pending[0]);
                String q = etSearch.getText() != null ? etSearch.getText().toString().trim() : "";
                onQueryChanged.onQueryChanged(q);
                hideKeyboard(etSearch);
                return true;
            }
            return false;
        });
        btnClear.setOnClickListener(v -> {
            if (pending[0] != null) handler.removeCallbacks(pending[0]);
            etSearch.setText("");
        });
    }

    // Cập nhật trạng thái hoàn thành của công việc con
    public static void toggleSubtaskCompletion(
            DatabaseHelper db,
            long subtaskId,
            boolean completed,
            Runnable onCompleteMain
    ) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            db.updateSubtaskCompleted(subtaskId, completed);
            AppExecutors.getInstance().mainThread().execute(onCompleteMain);
        });
    }

    // Cập nhật công việc con và gợi ý hoàn thành công việc cha
    public static void toggleSubtaskCompletionWithParentPrompt(
            Context context,
            DatabaseHelper db,
            long taskId,
            long subtaskId,
            boolean completed,
            @Nullable View snackbarAnchor,
            Runnable onCompleteMain
    ) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            db.updateSubtaskCompleted(subtaskId, completed);
            boolean shouldPromptParent = false;
            Task parentTask = null;
            if (completed && taskId > 0) {
                parentTask = db.getTaskById(taskId);
                if (parentTask != null && !parentTask.isCompleted() && db.areAllSubtasksCompleted(taskId)) {
                    shouldPromptParent = true;
                }
            }
            boolean finalPrompt = shouldPromptParent;
            Task finalParent = parentTask;
            AppExecutors.getInstance().mainThread().execute(() -> {
                onCompleteMain.run();
                if (finalPrompt && finalParent != null && snackbarAnchor != null && snackbarAnchor.isAttachedToWindow()) {
                    makeSnackbar(snackbarAnchor, R.string.all_subtasks_done_prompt, Snackbar.LENGTH_LONG)
                            .setAction(R.string.complete_parent_task, v -> {
                                finalParent.setCompleted(true);
                                toggleTaskCompletion(context, db, finalParent, true, snackbarAnchor, onCompleteMain);
                            })
                            .show();
                }
            });
        });
    }

    // Dời ngày một công việc kèm Snackbar hoàn tác
    public static void rescheduleSingleTask(
            Context context,
            DatabaseHelper db,
            Task task,
            String targetDate,
            boolean movedToToday,
            View snackbarAnchor,
            Runnable reloadMain
    ) {
        String originalDate = task.getDate();
        Context appCtx = context.getApplicationContext();
        AppExecutors.getInstance().diskIO().execute(() -> {
            Task updated = db.rescheduleTaskToDate(task.getId(), targetDate);
            if (updated != null) ReminderScheduler.scheduleReminder(appCtx, updated);
            AppExecutors.getInstance().mainThread().execute(() -> {
                reloadMain.run();
                if (!snackbarAnchor.isAttachedToWindow()) return;
                Date parsed = DateUtils.parseDbDate(targetDate);
                String msg = movedToToday
                        ? appCtx.getString(R.string.task_rescheduled_today)
                        : appCtx.getString(R.string.task_rescheduled_format,
                                parsed != null ? DateUtils.formatHeaderDate(parsed) : targetDate);
                makeSnackbar(snackbarAnchor, msg, Snackbar.LENGTH_LONG)
                        .setAction(R.string.undo, v -> AppExecutors.getInstance().diskIO().execute(() -> {
                            Task reverted = db.rescheduleTaskToDate(task.getId(), originalDate);
                            if (reverted != null) ReminderScheduler.scheduleReminder(appCtx, reverted);
                            AppExecutors.getInstance().mainThread().execute(reloadMain);
                        })).show();
            });
        });
    }
}
