package com.hiennd325.btl_android.ui;

import android.app.TimePickerDialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.text.format.DateFormat;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.content.ContextCompat;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.hiennd325.btl_android.R;
import com.hiennd325.btl_android.database.DatabaseHelper;
import com.hiennd325.btl_android.model.CategoryItem;
import com.hiennd325.btl_android.model.TagItem;
import com.hiennd325.btl_android.model.Task;
import com.hiennd325.btl_android.util.AppExecutors;
import com.hiennd325.btl_android.util.AppPreferences;
import com.hiennd325.btl_android.util.DateUtils;
import com.hiennd325.btl_android.util.ReminderScheduler;
import com.hiennd325.btl_android.util.TaskBackupManager;
import com.hiennd325.btl_android.util.UiUtils;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.function.IntConsumer;

public class SettingsActivity extends AppCompatActivity {

    private static final String[] CATEGORY_COLOR_PALETTE = {
            "#5686F5", "#5DB075", "#9B51E0", "#8C8C8C",
            "#EF5350", "#FB8C00", "#00ACC1", "#EC407A"
    };
    private static final String[] CATEGORY_ICON_KEYS = {
            CategoryItem.ICON_HEART, CategoryItem.ICON_WORK, CategoryItem.ICON_MENTAL, CategoryItem.ICON_FOLDER
    };
    private static final int[] CATEGORY_ICON_RES = {
            R.drawable.ic_heart, R.drawable.ic_work, R.drawable.ic_mental_health, R.drawable.ic_folder
    };

    private DatabaseHelper dbHelper;
    private ProgressBar progressLoading;
    private boolean suppressChipListeners;

    private final ActivityResultLauncher<String> exportLauncher =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("application/json"), this::handleExportUri);
    private final ActivityResultLauncher<String[]> importLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), this::handleImportUri);

    // Khởi tạo màn hình cài đặt và các mục tùy chọn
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
        findViewById(R.id.btn_manage_categories).setOnClickListener(v -> showManageCategoriesDialog());
        findViewById(R.id.btn_manage_tags).setOnClickListener(v -> showManageTagsDialog());
        findViewById(R.id.btn_export_backup).setOnClickListener(v ->
                exportLauncher.launch("todo_backup_" + DateUtils.formatDbDate(new Date()) + ".json"));
        findViewById(R.id.btn_import_backup).setOnClickListener(v ->
                importLauncher.launch(new String[]{"application/json", "text/plain", "*/*"}));
    }

    // Hiển thị danh sách danh mục để quản lý
    private void showManageCategoriesDialog() {
        AppExecutors.getInstance().diskIO().execute(() -> {
            List<CategoryItem> categories = dbHelper.getAllCategories();
            Map<String, Integer> counts = dbHelper.getCategoryTotalTaskCounts();
            AppExecutors.getInstance().mainThread().execute(() -> {
                if (isFinishing() || isDestroyed()) return;
                String[] labels = new String[categories.size()];
                for (int i = 0; i < categories.size(); i++) {
                    CategoryItem item = categories.get(i);
                    int count = counts.getOrDefault(item.getCode(), 0);
                    labels[i] = item.isDefault()
                            ? getString(R.string.category_list_item_default_format, item.getName(), count)
                            : getString(R.string.category_list_item_format, item.getName(), count);
                }
                new AlertDialog.Builder(this)
                        .setTitle(R.string.manage_categories)
                        .setItems(labels, (d, which) -> showCategoryEditorDialog(categories.get(which)))
                        .setPositiveButton(R.string.add_category, (d, w) -> showCategoryEditorDialog(null))
                        .setNegativeButton(R.string.close, null)
                        .show();
            });
        });
    }

    // Mở hộp thoại thêm mới hoặc chỉnh sửa danh mục
    private void showCategoryEditorDialog(@Nullable CategoryItem existing) {
        boolean isEdit = existing != null;
        final String[] chosenColor = {isEdit ? existing.getColorHex() : CATEGORY_COLOR_PALETTE[0]};
        final String[] chosenIcon = {isEdit ? existing.getIconKey() : CategoryItem.ICON_FOLDER};

        int pad = Math.round(UiUtils.dpToPx(this, 20));
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, Math.round(UiUtils.dpToPx(this, 12)), pad, Math.round(UiUtils.dpToPx(this, 8)));
        scroll.addView(root);

        EditText etName = new EditText(this);
        etName.setHint(R.string.category_name_hint);
        etName.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        etName.setImeOptions(EditorInfo.IME_ACTION_DONE);
        etName.setMaxLines(1);
        if (isEdit) {
            etName.setText(existing.getName());
            etName.setSelection(existing.getName().length());
        }
        root.addView(etName);

        TextView tvColorLabel = new TextView(this);
        tvColorLabel.setText(R.string.category_color_label);
        tvColorLabel.setTextSize(12f);
        tvColorLabel.setTextColor(ContextCompat.getColor(this, R.color.text_gray));
        LinearLayout.LayoutParams lblLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lblLp.topMargin = Math.round(UiUtils.dpToPx(this, 14));
        lblLp.bottomMargin = Math.round(UiUtils.dpToPx(this, 8));
        tvColorLabel.setLayoutParams(lblLp);
        root.addView(tvColorLabel);

        LinearLayout colorRow = new LinearLayout(this);
        colorRow.setOrientation(LinearLayout.HORIZONTAL);
        colorRow.setGravity(Gravity.CENTER_VERTICAL);
        View[] colorViews = new View[CATEGORY_COLOR_PALETTE.length];
        int swatchSize = Math.round(UiUtils.dpToPx(this, 30));
        int swatchMargin = Math.round(UiUtils.dpToPx(this, 6));
        int borderColor = ContextCompat.getColor(this, R.color.text_black);
        int borderStroke = Math.round(UiUtils.dpToPx(this, 3));

        Runnable refreshColorSelection = () -> {
            for (int i = 0; i < CATEGORY_COLOR_PALETTE.length; i++) {
                boolean selected = CATEGORY_COLOR_PALETTE[i].equalsIgnoreCase(chosenColor[0]);
                GradientDrawable bg = new GradientDrawable();
                bg.setShape(GradientDrawable.OVAL);
                bg.setColor(Color.parseColor(CATEGORY_COLOR_PALETTE[i]));
                if (selected) bg.setStroke(borderStroke, borderColor);
                colorViews[i].setBackground(bg);
            }
        };

        for (int i = 0; i < CATEGORY_COLOR_PALETTE.length; i++) {
            final String hex = CATEGORY_COLOR_PALETTE[i];
            View v = new View(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(swatchSize, swatchSize);
            if (i < CATEGORY_COLOR_PALETTE.length - 1) lp.setMarginEnd(swatchMargin);
            v.setLayoutParams(lp);
            v.setClickable(true);
            v.setFocusable(true);
            v.setOnClickListener(click -> {
                chosenColor[0] = hex;
                refreshColorSelection.run();
            });
            colorViews[i] = v;
            colorRow.addView(v);
        }
        refreshColorSelection.run();
        root.addView(colorRow);

        TextView tvIconLabel = new TextView(this);
        tvIconLabel.setText(R.string.category_icon_label);
        tvIconLabel.setTextSize(12f);
        tvIconLabel.setTextColor(ContextCompat.getColor(this, R.color.text_gray));
        LinearLayout.LayoutParams iconLblLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        iconLblLp.topMargin = Math.round(UiUtils.dpToPx(this, 14));
        iconLblLp.bottomMargin = Math.round(UiUtils.dpToPx(this, 8));
        tvIconLabel.setLayoutParams(iconLblLp);
        root.addView(tvIconLabel);

        LinearLayout iconRow = new LinearLayout(this);
        iconRow.setOrientation(LinearLayout.HORIZONTAL);
        iconRow.setGravity(Gravity.CENTER_VERTICAL);
        ImageView[] iconViews = new ImageView[CATEGORY_ICON_KEYS.length];
        int iconBoxSize = Math.round(UiUtils.dpToPx(this, 44));
        int iconPad = Math.round(UiUtils.dpToPx(this, 10));
        int iconMargin = Math.round(UiUtils.dpToPx(this, 10));
        int bgUnselected = ContextCompat.getColor(this, R.color.background_light);
        int strokeUnselected = ContextCompat.getColor(this, R.color.input_border);
        int bgSelected = ContextCompat.getColor(this, R.color.chip_neutral_checked_bg);
        int iconTint = ContextCompat.getColor(this, R.color.text_black);
        float iconCorner = UiUtils.dpToPx(this, 10);

        Runnable refreshIconSelection = () -> {
            for (int i = 0; i < CATEGORY_ICON_KEYS.length; i++) {
                boolean selected = CATEGORY_ICON_KEYS[i].equalsIgnoreCase(chosenIcon[0]);
                GradientDrawable bg = new GradientDrawable();
                bg.setShape(GradientDrawable.RECTANGLE);
                bg.setCornerRadius(iconCorner);
                bg.setColor(selected ? bgSelected : bgUnselected);
                bg.setStroke(Math.round(UiUtils.dpToPx(this, selected ? 2 : 1)),
                        selected ? borderColor : strokeUnselected);
                iconViews[i].setBackground(bg);
            }
        };

        for (int i = 0; i < CATEGORY_ICON_KEYS.length; i++) {
            final String key = CATEGORY_ICON_KEYS[i];
            ImageView iv = new ImageView(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(iconBoxSize, iconBoxSize);
            if (i < CATEGORY_ICON_KEYS.length - 1) lp.setMarginEnd(iconMargin);
            iv.setLayoutParams(lp);
            iv.setPadding(iconPad, iconPad, iconPad, iconPad);
            iv.setImageResource(CATEGORY_ICON_RES[i]);
            iv.setColorFilter(iconTint);
            iv.setClickable(true);
            iv.setFocusable(true);
            iv.setOnClickListener(click -> {
                chosenIcon[0] = key;
                refreshIconSelection.run();
            });
            iconViews[i] = iv;
            iconRow.addView(iv);
        }
        refreshIconSelection.run();
        root.addView(iconRow);

        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle(isEdit ? R.string.edit_category_title : R.string.create_category_title)
                .setView(scroll)
                .setPositiveButton(isEdit ? R.string.save : R.string.add, null)
                .setNegativeButton(R.string.cancel, null);

        if (isEdit && !existing.isDefault()) {
            builder.setNeutralButton(R.string.delete, (d, w) -> confirmDeleteCategory(existing));
        }

        AlertDialog dialog = builder.create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            if (TextUtils.isEmpty(name)) {
                etName.setError(getString(R.string.error_category_name_empty));
                return;
            }
            AppExecutors.getInstance().diskIO().execute(() -> {
                if (isEdit) {
                    existing.setName(name);
                    existing.setColorHex(chosenColor[0]);
                    existing.setIconKey(chosenIcon[0]);
                    dbHelper.updateCategory(existing);
                } else {
                    CategoryItem created = new CategoryItem(0, "", name, chosenColor[0], chosenIcon[0], false, 0);
                    dbHelper.insertCategory(created);
                }
                AppExecutors.getInstance().mainThread().execute(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    dialog.dismiss();
                    Toast.makeText(this, isEdit ? R.string.category_updated : R.string.category_created, Toast.LENGTH_SHORT).show();
                    showManageCategoriesDialog();
                });
            });
        });
    }

    // Xác nhận xóa danh mục và chọn danh mục chuyển tiếp
    private void confirmDeleteCategory(CategoryItem category) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            int affectedCount = dbHelper.getTaskCountForCategory(category.getId());
            List<CategoryItem> allCats = dbHelper.getAllCategories();
            List<CategoryItem> targets = new ArrayList<>();
            int defaultIdx = 0;
            for (CategoryItem c : allCats) {
                if (c.getId() == category.getId()) continue;
                if (com.hiennd325.btl_android.model.Category.OTHERS.name().equalsIgnoreCase(c.getCode())) {
                    defaultIdx = targets.size();
                }
                targets.add(c);
            }
            int finalDefaultIdx = defaultIdx;
            AppExecutors.getInstance().mainThread().execute(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (affectedCount <= 0 || targets.isEmpty()) {
                    new AlertDialog.Builder(this)
                            .setTitle(R.string.delete_category_title)
                            .setMessage(getString(R.string.delete_category_empty_message, category.getName()))
                            .setPositiveButton(R.string.delete, (d, w) -> performDeleteCategory(category.getId(), -1L))
                            .setNegativeButton(R.string.cancel, null)
                            .show();
                    return;
                }
                String[] targetNames = new String[targets.size()];
                for (int i = 0; i < targets.size(); i++) targetNames[i] = targets.get(i).getName();
                final int[] selectedIdx = {finalDefaultIdx};
                new AlertDialog.Builder(this)
                        .setTitle(getString(R.string.delete_category_affected_message, affectedCount, category.getName()))
                        .setSingleChoiceItems(targetNames, finalDefaultIdx, (d, which) -> selectedIdx[0] = which)
                        .setPositiveButton(R.string.delete, (d, w) -> {
                            long targetId = targets.get(selectedIdx[0]).getId();
                            performDeleteCategory(category.getId(), targetId);
                        })
                        .setNegativeButton(R.string.cancel, null)
                        .show();
            });
        });
    }

    // Thực hiện xóa danh mục trong database nền
    private void performDeleteCategory(long categoryId, long targetCategoryId) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            boolean deleted = dbHelper.deleteCategory(categoryId, targetCategoryId);
            AppExecutors.getInstance().mainThread().execute(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (deleted) {
                    Toast.makeText(this, R.string.category_deleted, Toast.LENGTH_SHORT).show();
                }
                showManageCategoriesDialog();
            });
        });
    }

    // Hiển thị danh sách nhãn (tag) để quản lý
    private void showManageTagsDialog() {
        AppExecutors.getInstance().diskIO().execute(() -> {
            List<TagItem> tags = dbHelper.getAllTags();
            AppExecutors.getInstance().mainThread().execute(() -> {
                if (isFinishing() || isDestroyed()) return;
                AlertDialog.Builder builder = new AlertDialog.Builder(this)
                        .setTitle(R.string.manage_tags)
                        .setPositiveButton(R.string.add_tag, (d, w) -> showTagNameDialog(null))
                        .setNegativeButton(R.string.close, null);
                if (tags.isEmpty()) {
                    builder.setMessage(R.string.no_tags_available);
                } else {
                    String[] labels = new String[tags.size()];
                    for (int i = 0; i < tags.size(); i++) {
                        TagItem t = tags.get(i);
                        labels[i] = getString(R.string.tag_item_count_format, t.getName(), t.getTaskCount());
                    }
                    builder.setItems(labels, (d, which) -> showTagOptionsDialog(tags.get(which)));
                }
                builder.show();
            });
        });
    }

    // Mở hộp thoại chọn đổi tên hoặc xóa nhãn
    private void showTagOptionsDialog(TagItem tag) {
        String[] opts = {getString(R.string.rename), getString(R.string.delete)};
        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.tag_options_title, tag.getName()))
                .setItems(opts, (d, which) -> {
                    if (which == 0) {
                        showTagNameDialog(tag);
                    } else {
                        confirmDeleteTag(tag);
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    // Mở hộp thoại tạo mới hoặc đổi tên nhãn
    private void showTagNameDialog(@Nullable TagItem existing) {
        boolean isRename = existing != null;
        EditText input = new EditText(this);
        input.setHint(R.string.tag_name_hint);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setImeOptions(EditorInfo.IME_ACTION_DONE);
        input.setMaxLines(1);
        int padH = Math.round(UiUtils.dpToPx(this, 20));
        int padV = Math.round(UiUtils.dpToPx(this, 12));
        input.setPadding(padH, padV, padH, padV);
        if (isRename) {
            input.setText(existing.getName());
            input.setSelection(existing.getName().length());
        }

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(isRename ? R.string.rename_tag_title : R.string.create_tag_title)
                .setView(input)
                .setPositiveButton(isRename ? R.string.save : R.string.add, null)
                .setNegativeButton(R.string.cancel, null)
                .create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String raw = input.getText().toString().trim();
            while (raw.startsWith("#")) raw = raw.substring(1).trim();
            if (TextUtils.isEmpty(raw)) {
                input.setError(getString(R.string.error_tag_name_empty));
                return;
            }
            String finalName = raw;
            AppExecutors.getInstance().diskIO().execute(() -> {
                if (isRename) {
                    dbHelper.renameTag(existing.getId(), finalName);
                } else {
                    dbHelper.insertOrGetTag(finalName, TagItem.DEFAULT_COLOR_HEX);
                }
                AppExecutors.getInstance().mainThread().execute(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    dialog.dismiss();
                    Toast.makeText(this, isRename ? R.string.tag_renamed : R.string.tag_created, Toast.LENGTH_SHORT).show();
                    showManageTagsDialog();
                });
            });
        });
        UiUtils.showKeyboard(input);
    }

    // Xác nhận và thực hiện xóa nhãn khỏi database
    private void confirmDeleteTag(TagItem tag) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_tag_title)
                .setMessage(getString(R.string.delete_tag_message, tag.getName()))
                .setPositiveButton(R.string.delete, (d, w) -> AppExecutors.getInstance().diskIO().execute(() -> {
                    boolean deleted = dbHelper.deleteTag(tag.getId());
                    AppExecutors.getInstance().mainThread().execute(() -> {
                        if (isFinishing() || isDestroyed()) return;
                        if (deleted) {
                            Toast.makeText(this, R.string.tag_deleted, Toast.LENGTH_SHORT).show();
                        }
                        showManageTagsDialog();
                    });
                }))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    // Thiết lập công tắc và nút chọn giờ yên lặng
    private void setupQuietHoursControls() {
        MaterialSwitch switchQuiet = findViewById(R.id.switch_quiet_hours);
        TextView btnStart = findViewById(R.id.btn_quiet_start_time);
        TextView btnEnd = findViewById(R.id.btn_quiet_end_time);
        View timesLayout = findViewById(R.id.layout_quiet_hours_times);

        switchQuiet.setChecked(AppPreferences.isQuietHoursEnabled(this));
        updateQuietHoursViews(timesLayout, btnStart, btnEnd);

        switchQuiet.setOnCheckedChangeListener((buttonView, isChecked) -> {
            AppPreferences.setQuietHoursEnabled(this, isChecked);
            updateQuietHoursViews(timesLayout, btnStart, btnEnd);
            rescheduleAfterQuietHoursChange();
        });

        btnStart.setOnClickListener(v -> showQuietTimePicker(true, AppPreferences.getQuietStartMinutes(this), picked -> {
            AppPreferences.setQuietStartMinutes(this, picked);
            updateQuietHoursViews(timesLayout, btnStart, btnEnd);
            rescheduleAfterQuietHoursChange();
        }));

        btnEnd.setOnClickListener(v -> showQuietTimePicker(false, AppPreferences.getQuietEndMinutes(this), picked -> {
            AppPreferences.setQuietEndMinutes(this, picked);
            updateQuietHoursViews(timesLayout, btnStart, btnEnd);
            rescheduleAfterQuietHoursChange();
        }));
    }

    // Cập nhật trạng thái và nhãn hiển thị giờ yên lặng
    private void updateQuietHoursViews(View timesLayout, TextView btnStart, TextView btnEnd) {
        boolean enabled = AppPreferences.isQuietHoursEnabled(this);
        if (timesLayout != null) {
            timesLayout.setAlpha(enabled ? 1.0f : 0.45f);
        }
        if (btnStart != null) {
            btnStart.setEnabled(enabled);
            btnStart.setClickable(enabled);
            btnStart.setText(getString(R.string.quiet_time_format,
                    getString(R.string.quiet_start_label), formatMinutesOfDay(AppPreferences.getQuietStartMinutes(this))));
        }
        if (btnEnd != null) {
            btnEnd.setEnabled(enabled);
            btnEnd.setClickable(enabled);
            btnEnd.setText(getString(R.string.quiet_time_format,
                    getString(R.string.quiet_end_label), formatMinutesOfDay(AppPreferences.getQuietEndMinutes(this))));
        }
    }

    // Mở hộp thoại chọn giờ bắt đầu hoặc kết thúc yên lặng
    private void showQuietTimePicker(boolean isStart, int currentMinutes, IntConsumer onPicked) {
        int normalized = AppPreferences.normalizeQuietMinutes(currentMinutes);
        TimePickerDialog dialog = new TimePickerDialog(
                this,
                (view, hourOfDay, minuteOfHour) ->
                        onPicked.accept(AppPreferences.normalizeQuietMinutes(hourOfDay * 60 + minuteOfHour)),
                normalized / 60,
                normalized % 60,
                DateFormat.is24HourFormat(this)
        );
        dialog.setTitle(getString(isStart ? R.string.quiet_start_label : R.string.quiet_end_label));
        dialog.show();
    }

    // Định dạng số phút trong ngày thành chuỗi giờ
    private String formatMinutesOfDay(int minutesOfDay) {
        int normalized = AppPreferences.normalizeQuietMinutes(minutesOfDay);
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, normalized / 60);
        cal.set(Calendar.MINUTE, normalized % 60);
        return DateFormat.getTimeFormat(this).format(cal.getTime());
    }

    // Đặt lại lịch nhắc sau khi thay đổi giờ yên lặng
    private void rescheduleAfterQuietHoursChange() {
        rescheduleAllAndToast(R.string.quiet_hours_updated);
    }

    // Đặt lại toàn bộ lịch nhắc và hiện thông báo
    private void rescheduleAllAndToast(int msgRes) {
        Context appCtx = getApplicationContext();
        AppExecutors.getInstance().diskIO().execute(() -> {
            ReminderScheduler.rescheduleAllReminders(appCtx);
            toastOnMain(getString(msgRes));
        });
    }

    // Bật hoặc tắt thanh tiến trình tải dữ liệu
    private void setLoading(boolean loading) {
        if (progressLoading != null) progressLoading.setVisibility(loading ? View.VISIBLE : View.GONE);
    }

    // Hiển thị thông báo ngắn trên luồng giao diện chính
    private void toastOnMain(String msg) {
        AppExecutors.getInstance().mainThread().execute(() -> {
            if (!isFinishing() && !isDestroyed()) Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
        });
    }

    // Thiết lập nhóm chip chọn giao diện sáng tối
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

    // Thiết lập nhóm chip chọn thời gian nhắc nhở trước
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
                rescheduleAllAndToast(R.string.reminder_timing_updated);
            }
        });
    }

    // Xuất toàn bộ dữ liệu và cài đặt ra file JSON
    private void handleExportUri(Uri uri) {
        if (uri == null) return;
        setLoading(true);
        AppExecutors.getInstance().diskIO().execute(() -> {
            String message;
            try {
                List<CategoryItem> categories = dbHelper.getAllCategories();
                List<TagItem> tags = dbHelper.getAllTags();
                List<Task> all = dbHelper.getAllTasks();
                TaskBackupManager.BackupSettings settings = new TaskBackupManager.BackupSettings(
                        AppPreferences.getThemeMode(this),
                        AppPreferences.getReminderLeadMinutes(this),
                        AppPreferences.isQuietHoursEnabled(this),
                        AppPreferences.getQuietStartMinutes(this),
                        AppPreferences.getQuietEndMinutes(this)
                );
                String json = TaskBackupManager.serializeBackupToJson(categories, tags, all, settings);
                TaskBackupManager.writeStringToUri(getContentResolver(), uri, json);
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

    // Đọc file sao lưu JSON và hỏi cách nhập dữ liệu
    private void handleImportUri(Uri uri) {
        if (uri == null) return;
        setLoading(true);
        AppExecutors.getInstance().diskIO().execute(() -> {
            try {
                TaskBackupManager.BackupPayload payload = TaskBackupManager.parseBackupFromJson(
                        TaskBackupManager.readStringFromUri(getContentResolver(), uri));
                AppExecutors.getInstance().mainThread().execute(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    setLoading(false);
                    if (payload.tasks.isEmpty() && payload.categories.isEmpty() && payload.tags.isEmpty()) {
                        Toast.makeText(this, R.string.backup_import_empty, Toast.LENGTH_SHORT).show();
                    } else {
                        String msg = getResources().getQuantityString(
                                R.plurals.backup_import_message, payload.tasks.size(), payload.tasks.size());
                        new AlertDialog.Builder(this)
                                .setTitle(R.string.backup_import_title)
                                .setMessage(msg)
                                .setPositiveButton(R.string.backup_import_merge, (d, w) -> performImport(payload, false))
                                .setNeutralButton(R.string.backup_import_replace, (d, w) ->
                                        new AlertDialog.Builder(this)
                                                .setTitle(R.string.confirm_replace_title)
                                                .setMessage(R.string.confirm_replace_message)
                                                .setPositiveButton(R.string.confirm_replace_action, (d2, w2) -> performImport(payload, true))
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

    // Thực hiện gộp hoặc thay thế dữ liệu từ file sao lưu
    private void performImport(TaskBackupManager.BackupPayload payload, boolean replaceExisting) {
        setLoading(true);
        Context appCtx = getApplicationContext();
        AppExecutors.getInstance().diskIO().execute(() -> {
            try {
                if (replaceExisting) ReminderScheduler.cancelReminders(appCtx, dbHelper.getUnfinishedScheduledTasks(null));
                int imported = dbHelper.importBackupData(payload.categories, payload.tags, payload.tasks, replaceExisting);
                if (payload.settings != null) {
                    AppPreferences.setReminderLeadMinutes(appCtx, payload.settings.reminderLeadMinutes);
                    AppPreferences.setQuietHoursEnabled(appCtx, payload.settings.quietHoursEnabled);
                    AppPreferences.setQuietStartMinutes(appCtx, payload.settings.quietStartMinutes);
                    AppPreferences.setQuietEndMinutes(appCtx, payload.settings.quietEndMinutes);
                }
                AppPreferences.markInitialSeedCompleted(appCtx);
                ReminderScheduler.rescheduleAllReminders(appCtx);
                String successMsg = getResources().getQuantityString(R.plurals.backup_import_success, imported, imported);
                AppExecutors.getInstance().mainThread().execute(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    if (payload.settings != null && payload.settings.themeMode != AppPreferences.getThemeMode(this)) {
                        AppPreferences.setThemeMode(this, payload.settings.themeMode);
                    } else if (payload.settings != null) {
                        setupLeadTimeSelector();
                        setupQuietHoursControls();
                    }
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
