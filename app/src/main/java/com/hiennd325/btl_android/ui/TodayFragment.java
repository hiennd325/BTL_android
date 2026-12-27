package com.hiennd325.btl_android.ui;

import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Looper;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.google.android.material.snackbar.Snackbar;
import com.hiennd325.btl_android.R;
import com.hiennd325.btl_android.adapter.TaskAdapter;
import com.hiennd325.btl_android.database.DatabaseHelper;
import com.hiennd325.btl_android.model.Category;
import com.hiennd325.btl_android.model.CategoryItem;
import com.hiennd325.btl_android.model.Priority;
import com.hiennd325.btl_android.model.Subtask;
import com.hiennd325.btl_android.model.TagItem;
import com.hiennd325.btl_android.model.Task;
import com.hiennd325.btl_android.util.AppExecutors;
import com.hiennd325.btl_android.util.AppPreferences;
import com.hiennd325.btl_android.util.DateUtils;
import com.hiennd325.btl_android.util.ReminderScheduler;
import com.hiennd325.btl_android.util.UiUtils;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TodayFragment extends Fragment implements TaskAdapter.OnTaskClickListener, MainActivity.ScrollableTab {

    private static final String KEY_CATEGORY_FILTER = "KEY_CATEGORY_FILTER";
    private static final String KEY_PRIORITY_FILTER = "KEY_PRIORITY_FILTER";
    private static final String KEY_TAG_FILTER = "KEY_TAG_FILTER";
    private static final String KEY_HIDE_COMPLETED = "KEY_HIDE_COMPLETED";
    private static final String KEY_OVERDUE_ONLY = "KEY_OVERDUE_ONLY";
    private static final String KEY_OVERDUE_RANGE = "KEY_OVERDUE_RANGE";
    private static final String KEY_SORT_ORDER = "KEY_SORT_ORDER";
    private static final String KEY_SEARCH_QUERY = "KEY_SEARCH_QUERY";

    private TextView tvHeaderDate, tvDailyProgress, tvFilterStatus, tvEmptyTasks;
    private LinearLayout layoutCategoryCards;
    private View layoutEmptyTasks, btnClearFilters;
    private ProgressBar pbDailyProgress, progressLoading;
    private EditText etSearch;
    private ImageView btnClearSearch;
    private Chip chipSort, chipPriorityFilter, chipTagFilter, chipHideCompleted, chipArchived;
    private RecyclerView rvTasks;

    private TaskAdapter taskAdapter;
    private DatabaseHelper dbHelper;

    private String currentDate;
    private String selectedCategoryCode;
    private Priority selectedPriorityFilter;
    private String selectedTagFilter;
    private boolean hideCompleted;
    private boolean overdueOnlyFilter;
    private DatabaseHelper.StatsRange overdueRangeFilter;
    private boolean suppressFilterListeners;
    private boolean showingArchived;
    private boolean initialSeedDone;
    private int loadGeneration = 0;
    private DatabaseHelper.SortOrder currentSortOrder = DatabaseHelper.SortOrder.PRIORITY;
    private String currentSearchQuery = "";
    private final List<Task> currentOverdueTasks = new ArrayList<>();
    private final List<CategoryItem> availableCategories = new ArrayList<>();

    // Khởi tạo giao diện fragment Hôm nay
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_today, container, false);
    }

    // Ánh xạ view, khởi tạo dữ liệu mẫu và sự kiện
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        dbHelper = DatabaseHelper.getInstance(requireContext());
        restoreState(savedInstanceState);

        tvHeaderDate = view.findViewById(R.id.tv_header_date);
        pbDailyProgress = view.findViewById(R.id.pb_daily_progress);
        progressLoading = view.findViewById(R.id.progress_loading);
        tvDailyProgress = view.findViewById(R.id.tv_daily_progress);
        layoutCategoryCards = view.findViewById(R.id.layout_category_cards);
        tvFilterStatus = view.findViewById(R.id.tv_filter_status);
        layoutEmptyTasks = view.findViewById(R.id.layout_empty_tasks);
        tvEmptyTasks = view.findViewById(R.id.tv_empty_tasks);
        btnClearFilters = view.findViewById(R.id.btn_clear_filters);
        etSearch = view.findViewById(R.id.et_search);
        btnClearSearch = view.findViewById(R.id.btn_clear_search);
        chipSort = view.findViewById(R.id.chip_sort);
        chipPriorityFilter = view.findViewById(R.id.chip_priority_filter);
        chipTagFilter = view.findViewById(R.id.chip_tag_filter);
        chipHideCompleted = view.findViewById(R.id.chip_hide_completed);
        chipArchived = view.findViewById(R.id.chip_archived);
        rvTasks = view.findViewById(R.id.rv_tasks);

        refreshTodayDate();
        final String seedDate = currentDate;
        final Context appContext = requireContext().getApplicationContext();
        AppExecutors.getInstance().diskIO().execute(() -> {
            if (!AppPreferences.hasInitialSeedCompleted(appContext)) {
                dbHelper.seedSampleDataIfEmpty(seedDate);
                AppPreferences.markInitialSeedCompleted(appContext);
            }
            AppExecutors.getInstance().mainThread().execute(() -> {
                initialSeedDone = true;
                if (isAdded() && !isHidden()) loadData();
            });
        });

        rvTasks.setLayoutManager(new LinearLayoutManager(requireContext()));
        taskAdapter = new TaskAdapter(requireContext(), this);
        rvTasks.setAdapter(taskAdapter);

        view.findViewById(R.id.btn_settings).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), SettingsActivity.class)));

        setupSearch();
        setupFilterSortControls();
        if (btnClearFilters != null) {
            btnClearFilters.setOnClickListener(v -> clearAllFilters());
        }
        UiUtils.attachSwipeToDelete(rvTasks, taskAdapter, this::handleSwipeDelete);
    }

    // Cuộn danh sách công việc lên đầu trang
    @Override
    public void scrollToTop() {
        if (rvTasks != null) rvTasks.smoothScrollToPosition(0);
    }

    // Áp dụng bộ lọc mã danh mục từ màn hình khác
    public void applyExternalCategoryCodeFilter(@Nullable String code) {
        overdueOnlyFilter = false;
        selectedCategoryCode = (code != null && !code.trim().isEmpty())
                ? CategoryItem.normalizeCode(code) : null;
        if (isAdded()) loadData();
    }

    // Áp dụng bộ lọc danh mục từ màn hình khác
    public void applyExternalCategoryFilter(@Nullable Category category) {
        applyExternalCategoryCodeFilter(category != null ? category.name() : null);
    }

    // Bật chế độ chỉ hiển thị các công việc quá hạn
    public void applyOverdueOnlyFilter() {
        applyOverdueOnlyFilter(null);
    }

    // Lọc chỉ công việc quá hạn theo khoảng thời gian
    public void applyOverdueOnlyFilter(@Nullable DatabaseHelper.StatsRange range) {
        selectedCategoryCode = null;
        selectedPriorityFilter = null;
        selectedTagFilter = null;
        hideCompleted = false;
        overdueOnlyFilter = true;
        overdueRangeFilter = range;
        currentSearchQuery = "";
        suppressFilterListeners = true;
        try {
            if (chipHideCompleted != null) chipHideCompleted.setChecked(false);
            if (etSearch != null && etSearch.getText() != null && etSearch.getText().length() > 0) {
                etSearch.setText("");
            }
        } finally {
            suppressFilterListeners = false;
        }
        if (isAdded()) {
            updateSortAndFilterLabels();
            loadData();
        }
    }

    // Xóa toàn bộ bộ lọc và tìm kiếm hiện tại
    private void clearAllFilters() {
        selectedCategoryCode = null;
        selectedPriorityFilter = null;
        selectedTagFilter = null;
        hideCompleted = false;
        overdueOnlyFilter = false;
        overdueRangeFilter = null;
        currentSearchQuery = "";
        suppressFilterListeners = true;
        try {
            if (chipHideCompleted != null) chipHideCompleted.setChecked(false);
            if (etSearch != null && etSearch.getText() != null && etSearch.getText().length() > 0) {
                etSearch.setText("");
            }
        } finally {
            suppressFilterListeners = false;
        }
        updateSortAndFilterLabels();
        loadData();
    }

    // Khôi phục trạng thái lọc và tìm kiếm từ Bundle
    private void restoreState(@Nullable Bundle state) {
        if (state == null) return;
        String cat = state.getString(KEY_CATEGORY_FILTER);
        if (cat != null && !cat.trim().isEmpty()) selectedCategoryCode = CategoryItem.normalizeCode(cat);
        int pri = state.getInt(KEY_PRIORITY_FILTER, -1);
        if (pri >= 0) selectedPriorityFilter = Priority.fromLevel(pri);
        String tag = state.getString(KEY_TAG_FILTER);
        if (tag != null && !tag.trim().isEmpty()) selectedTagFilter = tag.trim();
        hideCompleted = state.getBoolean(KEY_HIDE_COMPLETED, false);
        overdueOnlyFilter = state.getBoolean(KEY_OVERDUE_ONLY, false);
        String rangeName = state.getString(KEY_OVERDUE_RANGE);
        if (rangeName != null) {
            try {
                overdueRangeFilter = DatabaseHelper.StatsRange.valueOf(rangeName);
            } catch (IllegalArgumentException ignored) {
                overdueRangeFilter = null;
            }
        }
        String sort = state.getString(KEY_SORT_ORDER);
        if (sort != null) {
            try {
                currentSortOrder = DatabaseHelper.SortOrder.valueOf(sort);
            } catch (IllegalArgumentException ignored) {
                currentSortOrder = DatabaseHelper.SortOrder.PRIORITY;
            }
        }
        currentSearchQuery = state.getString(KEY_SEARCH_QUERY, "");
    }

    // Lưu trạng thái bộ lọc và tìm kiếm khi xoay màn hình
    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (selectedCategoryCode != null) outState.putString(KEY_CATEGORY_FILTER, selectedCategoryCode);
        outState.putInt(KEY_PRIORITY_FILTER, selectedPriorityFilter != null ? selectedPriorityFilter.getLevel() : -1);
        if (selectedTagFilter != null) outState.putString(KEY_TAG_FILTER, selectedTagFilter);
        outState.putBoolean(KEY_HIDE_COMPLETED, hideCompleted);
        outState.putBoolean(KEY_OVERDUE_ONLY, overdueOnlyFilter);
        if (overdueRangeFilter != null) outState.putString(KEY_OVERDUE_RANGE, overdueRangeFilter.name());
        outState.putString(KEY_SORT_ORDER, currentSortOrder.name());
        outState.putString(KEY_SEARCH_QUERY, currentSearchQuery);
    }

    // Làm mới ngày hôm nay và tải lại dữ liệu khi quay lại
    @Override
    public void onResume() {
        super.onResume();
        if (!isHidden() && initialSeedDone) {
            refreshTodayDate();
            loadData();
        }
    }

    // Cập nhật ngày hiện tại và nhãn tiêu đề đầu trang
    private void refreshTodayDate() {
        Date now = new Date();
        currentDate = DateUtils.formatDbDate(now);
        if (tvHeaderDate != null) tvHeaderDate.setText(DateUtils.formatHeaderDate(now));
    }

    // Thiết lập thanh tìm kiếm công việc
    private void setupSearch() {
        UiUtils.setupSearchBar(etSearch, btnClearSearch, currentSearchQuery, q -> {
            if (suppressFilterListeners) return;
            currentSearchQuery = q;
            loadData();
        });
    }

    // Thiết lập sự kiện cho các chip sắp xếp và lọc
    private void setupFilterSortControls() {
        updateSortAndFilterLabels();

        DatabaseHelper.SortOrder[] sortOrders = {
                DatabaseHelper.SortOrder.PRIORITY, DatabaseHelper.SortOrder.TIME, DatabaseHelper.SortOrder.TITLE
        };
        chipSort.setOnClickListener(v -> {
            String[] opts = {getString(R.string.sort_option_priority), getString(R.string.sort_option_time), getString(R.string.sort_option_title)};
            new AlertDialog.Builder(requireContext())
                    .setTitle(R.string.sort_dialog_title)
                    .setSingleChoiceItems(opts, currentSortOrder.ordinal(), (d, which) -> {
                        currentSortOrder = sortOrders[which];
                        updateSortAndFilterLabels();
                        loadData();
                        d.dismiss();
                    })
                    .setNegativeButton(R.string.cancel, null)
                    .show();
        });

        Priority[] priOptions = {null, Priority.HIGH, Priority.MEDIUM, Priority.LOW, Priority.NONE};
        chipPriorityFilter.setOnClickListener(v -> {
            String[] opts = {getString(R.string.filter_all), getString(R.string.priority_high),
                    getString(R.string.priority_medium), getString(R.string.priority_low), getString(R.string.priority_none)};
            int checked = 0;
            for (int i = 1; i < priOptions.length; i++) if (priOptions[i] == selectedPriorityFilter) checked = i;
            new AlertDialog.Builder(requireContext())
                    .setTitle(R.string.filter_priority_dialog_title)
                    .setSingleChoiceItems(opts, checked, (d, which) -> {
                        selectedPriorityFilter = priOptions[which];
                        updateSortAndFilterLabels();
                        loadData();
                        d.dismiss();
                    })
                    .setNegativeButton(R.string.cancel, null)
                    .show();
        });

        if (chipTagFilter != null) {
            chipTagFilter.setOnClickListener(v -> showTagFilterDialog());
        }

        chipHideCompleted.setChecked(hideCompleted);
        chipHideCompleted.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (suppressFilterListeners) return;
            hideCompleted = isChecked;
            loadData();
        });

        if (chipArchived != null) {
            chipArchived.setOnClickListener(v -> showArchivedTasksDialog());
        }
    }

    // Hiển thị hộp thoại chọn lọc theo nhãn (tag)
    private void showTagFilterDialog() {
        AppExecutors.getInstance().diskIO().execute(() -> {
            List<TagItem> tags = dbHelper.getAllTags();
            AppExecutors.getInstance().mainThread().execute(() -> {
                if (!isAdded()) return;
                if (tags.isEmpty() && selectedTagFilter == null) {
                    Toast.makeText(requireContext(), R.string.no_tags_available, Toast.LENGTH_SHORT).show();
                    return;
                }
                String[] opts = new String[tags.size() + 1];
                opts[0] = getString(R.string.filter_all);
                int checked = 0;
                for (int i = 0; i < tags.size(); i++) {
                    TagItem tag = tags.get(i);
                    opts[i + 1] = getString(R.string.tag_item_count_format, tag.getName(), tag.getTaskCount());
                    if (selectedTagFilter != null && selectedTagFilter.equalsIgnoreCase(tag.getName())) {
                        checked = i + 1;
                    }
                }
                new AlertDialog.Builder(requireContext())
                        .setTitle(R.string.filter_tag_dialog_title)
                        .setSingleChoiceItems(opts, checked, (d, which) -> {
                            selectedTagFilter = which == 0 ? null : tags.get(which - 1).getName();
                            updateSortAndFilterLabels();
                            loadData();
                            d.dismiss();
                        })
                        .setNegativeButton(R.string.cancel, null)
                        .show();
            });
        });
    }

    // Cập nhật nhãn và màu sắc các chip sắp xếp, bộ lọc
    private void updateSortAndFilterLabels() {
        chipSort.setText(currentSortOrder == DatabaseHelper.SortOrder.TIME ? R.string.sort_time
                : currentSortOrder == DatabaseHelper.SortOrder.TITLE ? R.string.sort_title : R.string.sort_priority);

        if (selectedPriorityFilter == null) {
            chipPriorityFilter.setText(R.string.filter_priority_all);
            chipPriorityFilter.setChipStrokeColorResource(R.color.input_border);
            chipPriorityFilter.setChipBackgroundColorResource(R.color.background_light);
        } else {
            chipPriorityFilter.setText(getString(R.string.filter_priority_format,
                    UiUtils.getPriorityLabel(requireContext(), selectedPriorityFilter)));
            chipPriorityFilter.setChipStrokeColorResource(R.color.primary_dark);
            chipPriorityFilter.setChipBackgroundColorResource(R.color.chip_neutral_checked_bg);
        }

        if (chipTagFilter != null) {
            if (selectedTagFilter == null || selectedTagFilter.isEmpty()) {
                chipTagFilter.setText(R.string.filter_tag_all);
                chipTagFilter.setChipStrokeColorResource(R.color.input_border);
                chipTagFilter.setChipBackgroundColorResource(R.color.background_light);
            } else {
                chipTagFilter.setText(getString(R.string.filter_tag_format, selectedTagFilter));
                chipTagFilter.setChipStrokeColorResource(R.color.primary_dark);
                chipTagFilter.setChipBackgroundColorResource(R.color.chip_neutral_checked_bg);
            }
        }
    }

    // Tải danh sách danh mục, tiến độ và công việc trong ngày
    public void loadData() {
        if (dbHelper == null || !isAdded()) return;
        if (Looper.myLooper() == Looper.getMainLooper()) {
            refreshTodayDate();
            if (progressLoading != null && (taskAdapter == null || taskAdapter.getItemCount() == 0)) {
                progressLoading.setVisibility(View.VISIBLE);
            }
        }
        final String date = currentDate;
        final String catCodeFilter = selectedCategoryCode;
        final Priority priFilter = selectedPriorityFilter;
        final String tagFilter = selectedTagFilter;
        final boolean hideDone = hideCompleted;
        final boolean onlyOverdue = overdueOnlyFilter;
        final DatabaseHelper.StatsRange overdueRange = overdueRangeFilter;
        final String minOverdueDate;
        if (onlyOverdue && overdueRange == DatabaseHelper.StatsRange.WEEK) {
            minOverdueDate = offsetDbDate(date, -6);
        } else if (onlyOverdue && overdueRange == DatabaseHelper.StatsRange.MONTH) {
            minOverdueDate = offsetDbDate(date, -29);
        } else {
            minOverdueDate = null;
        }
        final DatabaseHelper.SortOrder sortOrder = currentSortOrder;
        final String query = currentSearchQuery;

        final int requestGen = ++loadGeneration;
        AppExecutors.getInstance().diskIO().execute(() -> {
            List<CategoryItem> categories = dbHelper.getAllCategories();
            Map<String, Integer> counts = dbHelper.getCategoryCountsByCode(date);
            int[] progress = dbHelper.getDailyProgress(date);
            List<Task> overdueTasks = dbHelper.getOverdueTasks(date, minOverdueDate, catCodeFilter, query, priFilter, tagFilter);
            List<Task> todayTasks = onlyOverdue
                    ? new ArrayList<>()
                    : dbHelper.getTasks(date, catCodeFilter, query, priFilter, tagFilter, hideDone, sortOrder);

            AppExecutors.getInstance().mainThread().execute(() -> {
                if (!isAdded() || requestGen != loadGeneration) return;
                if (progressLoading != null) progressLoading.setVisibility(View.GONE);

                availableCategories.clear();
                availableCategories.addAll(categories);
                renderCategoryCards(categories, counts);

                pbDailyProgress.setMax(Math.max(progress[1], 1));
                pbDailyProgress.setProgress(progress[0]);
                tvDailyProgress.setText(getString(R.string.daily_progress_format, progress[0], progress[1]));

                currentOverdueTasks.clear();
                currentOverdueTasks.addAll(overdueTasks);
                taskAdapter.setSections(overdueTasks, todayTasks);

                boolean isEmpty = overdueTasks.isEmpty() && todayTasks.isEmpty();
                boolean hasFilters = selectedCategoryCode != null
                        || selectedPriorityFilter != null
                        || (selectedTagFilter != null && !selectedTagFilter.isEmpty())
                        || overdueOnlyFilter
                        || (currentSearchQuery != null && !currentSearchQuery.isEmpty());
                if (layoutEmptyTasks != null) {
                    layoutEmptyTasks.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
                }
                if (isEmpty) {
                    if (hasFilters) {
                        tvEmptyTasks.setText(R.string.no_tasks_matching_filter);
                        if (btnClearFilters != null) btnClearFilters.setVisibility(View.VISIBLE);
                    } else if (hideCompleted && progress[1] > 0 && progress[0] == progress[1]) {
                        tvEmptyTasks.setText(R.string.all_tasks_completed_hidden);
                        if (btnClearFilters != null) btnClearFilters.setVisibility(View.VISIBLE);
                    } else {
                        tvEmptyTasks.setText(R.string.no_tasks_today_hint);
                        if (btnClearFilters != null) btnClearFilters.setVisibility(View.GONE);
                    }
                }

                String activeSummary = buildActiveFilterSummary();
                tvFilterStatus.setVisibility(activeSummary != null ? View.VISIBLE : View.GONE);
                if (activeSummary != null) {
                    tvFilterStatus.setText(getString(R.string.filter_active_format, activeSummary));
                }
                tvFilterStatus.setOnClickListener(v -> clearAllFilters());
            });
        });
    }

    // Render các thẻ thống kê danh mục có thể nhấn để lọc
    private void renderCategoryCards(List<CategoryItem> categories, Map<String, Integer> counts) {
        if (layoutCategoryCards == null) return;
        layoutCategoryCards.removeAllViews();
        Context ctx = requireContext();
        int cardHeight = getResources().getDimensionPixelSize(R.dimen.category_card_height);
        float cornerRadius = getResources().getDimension(R.dimen.corner_radius_md);
        int marginEnd = Math.round(UiUtils.dpToPx(ctx, 6));
        int minCardWidth = Math.round(UiUtils.dpToPx(ctx, 82));
        int iconSize = Math.round(UiUtils.dpToPx(ctx, 14));
        int padH = Math.round(UiUtils.dpToPx(ctx, 8));
        int padV = Math.round(UiUtils.dpToPx(ctx, 4));
        boolean fillRow = categories.size() <= 4;

        TypedValue rippleAttr = new TypedValue();
        ctx.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, rippleAttr, true);

        for (int i = 0; i < categories.size(); i++) {
            CategoryItem item = categories.get(i);
            int count = counts.getOrDefault(item.getCode(), 0);
            boolean isSelected = selectedCategoryCode != null && selectedCategoryCode.equalsIgnoreCase(item.getCode());

            CardView card = new CardView(ctx);
            LinearLayout.LayoutParams cardLp = fillRow
                    ? new LinearLayout.LayoutParams(0, cardHeight, 1f)
                    : new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, cardHeight);
            if (i < categories.size() - 1) cardLp.setMarginEnd(marginEnd);
            card.setLayoutParams(cardLp);
            if (!fillRow) card.setMinimumWidth(minCardWidth);
            card.setRadius(cornerRadius);
            card.setCardElevation(isSelected ? UiUtils.dpToPx(ctx, 6) : 0f);
            card.setCardBackgroundColor(UiUtils.resolveCategoryItemSoftBgColor(ctx, item));
            card.setAlpha(isSelected || selectedCategoryCode == null ? 1.0f : 0.5f);
            card.setForeground(ContextCompat.getDrawable(ctx, rippleAttr.resourceId));
            card.setClickable(true);
            card.setFocusable(true);
            card.setContentDescription(getString(R.string.cd_category_filter_format, item.getName(), count));
            card.setOnClickListener(v -> toggleCategoryCodeFilter(item.getCode()));

            LinearLayout inner = new LinearLayout(ctx);
            inner.setLayoutParams(new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            inner.setOrientation(LinearLayout.VERTICAL);
            inner.setGravity(Gravity.CENTER);
            inner.setPadding(padH, padV, padH, padV);

            LinearLayout topRow = new LinearLayout(ctx);
            topRow.setLayoutParams(new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            topRow.setOrientation(LinearLayout.HORIZONTAL);
            topRow.setGravity(Gravity.CENTER_VERTICAL);

            ImageView iv = new ImageView(ctx);
            iv.setLayoutParams(new LinearLayout.LayoutParams(iconSize, iconSize));
            iv.setImageResource(item.getIconRes());
            iv.setColorFilter(UiUtils.resolveCategoryItemAccentColor(ctx, item));
            topRow.addView(iv);

            TextView tvCount = new TextView(ctx);
            LinearLayout.LayoutParams countLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            countLp.setMarginStart(Math.round(UiUtils.dpToPx(ctx, 4)));
            tvCount.setLayoutParams(countLp);
            tvCount.setText(String.valueOf(count));
            tvCount.setTextSize(13f);
            tvCount.setTypeface(Typeface.DEFAULT_BOLD);
            tvCount.setTextColor(ContextCompat.getColor(ctx, R.color.text_black));
            topRow.addView(tvCount);

            TextView tvName = new TextView(ctx);
            tvName.setLayoutParams(new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            tvName.setText(item.getName());
            tvName.setTextSize(10f);
            tvName.setMaxLines(1);
            tvName.setEllipsize(TextUtils.TruncateAt.END);
            tvName.setTextColor(ContextCompat.getColor(ctx, R.color.text_gray));

            inner.addView(topRow);
            inner.addView(tvName);
            card.addView(inner);
            layoutCategoryCards.addView(card);
        }
    }

    // Tạo chuỗi tóm tắt các bộ lọc đang được bật
    @Nullable
    private String buildActiveFilterSummary() {
        List<String> parts = new ArrayList<>();
        if (selectedCategoryCode != null) {
            String catName = null;
            for (CategoryItem item : availableCategories) {
                if (item.getCode().equalsIgnoreCase(selectedCategoryCode)) {
                    catName = item.getName();
                    break;
                }
            }
            if (catName == null || catName.trim().isEmpty()) {
                catName = UiUtils.getCategoryDisplayName(requireContext(), Category.fromString(selectedCategoryCode));
            }
            parts.add(catName);
        }
        if (selectedPriorityFilter != null) {
            parts.add(UiUtils.getPriorityLabel(requireContext(), selectedPriorityFilter));
        }
        if (selectedTagFilter != null && !selectedTagFilter.isEmpty()) {
            parts.add("#" + selectedTagFilter);
        }
        if (hideCompleted) {
            parts.add(getString(R.string.hide_completed));
        }
        if (overdueOnlyFilter) {
            parts.add(getString(R.string.filter_overdue_only));
            if (overdueRangeFilter == DatabaseHelper.StatsRange.WEEK) {
                parts.add(getString(R.string.filter_range_last_7_days));
            } else if (overdueRangeFilter == DatabaseHelper.StatsRange.MONTH) {
                parts.add(getString(R.string.filter_range_last_30_days));
            }
        }
        if (parts.isEmpty()) return null;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(parts.get(i));
        }
        return sb.toString();
    }

    // Mở hộp thoại danh sách công việc đã lưu trữ
    private void showArchivedTasksDialog() {
        showArchivedTasksDialog("");
    }

    // Mở hộp thoại công việc đã lưu trữ có ô tìm kiếm
    private void showArchivedTasksDialog(String initialQuery) {
        if (showingArchived) return;
        showingArchived = true;
        Context appCtx = requireContext().getApplicationContext();
        AppExecutors.getInstance().diskIO().execute(() -> {
            List<Task> allArchived = dbHelper.getArchivedTasks();
            AppExecutors.getInstance().mainThread().execute(() -> {
                showingArchived = false;
                if (!isAdded()) return;
                if (allArchived.isEmpty()) {
                    new AlertDialog.Builder(requireContext())
                            .setTitle(R.string.archived_tasks_title)
                            .setMessage(R.string.no_archived_tasks)
                            .setPositiveButton(R.string.close, null)
                            .show();
                    return;
                }

                Context ctx = requireContext();
                int pad = Math.round(UiUtils.dpToPx(ctx, 16));
                LinearLayout container = new LinearLayout(ctx);
                container.setOrientation(LinearLayout.VERTICAL);
                container.setPadding(pad, Math.round(UiUtils.dpToPx(ctx, 8)), pad, 0);

                EditText etArchiveSearch = new EditText(ctx);
                etArchiveSearch.setHint(R.string.archived_search_hint);
                etArchiveSearch.setSingleLine(true);
                if (initialQuery != null && !initialQuery.isEmpty()) etArchiveSearch.setText(initialQuery);
                container.addView(etArchiveSearch);

                android.widget.ListView listView = new android.widget.ListView(ctx);
                LinearLayout.LayoutParams lvLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, Math.round(UiUtils.dpToPx(ctx, 320)));
                listView.setLayoutParams(lvLp);
                container.addView(listView);

                List<Task> filtered = new ArrayList<>();
                List<String> labels = new ArrayList<>();
                android.widget.ArrayAdapter<String> adapter = new android.widget.ArrayAdapter<>(
                        ctx, android.R.layout.simple_list_item_1, labels);
                listView.setAdapter(adapter);

                Runnable applyFilter = () -> {
                    String normQ = DateUtils.normalizeForSearch(
                            etArchiveSearch.getText() != null ? etArchiveSearch.getText().toString() : "");
                    filtered.clear();
                    labels.clear();
                    for (Task t : allArchived) {
                        if (!normQ.isEmpty()) {
                            String normTitle = DateUtils.normalizeForSearch(t.getTitle());
                            String normNotes = DateUtils.normalizeForSearch(t.getNotes());
                            if (!normTitle.contains(normQ) && !normNotes.contains(normQ)) continue;
                        }
                        filtered.add(t);
                        String dateStr = t.getDate();
                        if (dateStr != null && !dateStr.isEmpty()) {
                            Date parsed = DateUtils.parseDbDate(dateStr);
                            String displayDate = parsed != null ? DateUtils.formatHeaderDate(parsed) : dateStr;
                            labels.add(t.getTitle() + " · " + displayDate);
                        } else {
                            labels.add(t.getTitle());
                        }
                    }
                    adapter.notifyDataSetChanged();
                };
                applyFilter.run();

                etArchiveSearch.addTextChangedListener(new android.text.TextWatcher() {
                    @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                    @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
                    @Override public void afterTextChanged(android.text.Editable s) { applyFilter.run(); }
                });

                AlertDialog listDialog = new AlertDialog.Builder(ctx)
                        .setTitle(getString(R.string.archived_tasks_title) + " (" + allArchived.size() + ")")
                        .setView(container)
                        .setNegativeButton(R.string.close, null)
                        .create();

                listView.setOnItemClickListener((parent, v, pos, id) -> {
                    if (pos < 0 || pos >= filtered.size()) return;
                    Task selected = filtered.get(pos);
                    String[] actions = {
                            getString(R.string.archived_action_open),
                            getString(R.string.archived_action_restore),
                            getString(R.string.archived_action_delete)
                    };
                    new AlertDialog.Builder(ctx)
                            .setTitle(selected.getTitle())
                            .setItems(actions, (d2, which) -> {
                                if (which == 0) {
                                    listDialog.dismiss();
                                    onTaskClick(selected);
                                } else if (which == 1) {
                                    AppExecutors.getInstance().diskIO().execute(() -> {
                                        selected.setArchived(false);
                                        dbHelper.setTaskArchived(selected.getId(), false);
                                        ReminderScheduler.scheduleReminder(appCtx, selected);
                                        AppExecutors.getInstance().mainThread().execute(() -> {
                                            if (!isAdded()) return;
                                            listDialog.dismiss();
                                            Toast.makeText(requireContext(), R.string.task_restored, Toast.LENGTH_SHORT).show();
                                            loadData();
                                        });
                                    });
                                } else {
                                    new AlertDialog.Builder(ctx)
                                            .setTitle(R.string.delete_forever_title)
                                            .setMessage(getString(R.string.delete_forever_message, selected.getTitle()))
                                            .setPositiveButton(R.string.delete, (d3, w3) ->
                                                    AppExecutors.getInstance().diskIO().execute(() -> {
                                                        ReminderScheduler.cancelReminder(appCtx, selected.getId());
                                                        dbHelper.deleteTask(selected.getId());
                                                        AppExecutors.getInstance().mainThread().execute(() -> {
                                                            if (!isAdded()) return;
                                                            listDialog.dismiss();
                                                            Toast.makeText(requireContext(), R.string.task_deleted, Toast.LENGTH_SHORT).show();
                                                            loadData();
                                                        });
                                                    }))
                                            .setNegativeButton(R.string.cancel, null)
                                            .show();
                                }
                            })
                            .setNegativeButton(R.string.cancel, null)
                            .show();
                });

                listDialog.show();
            });
        });
    }

    // Cộng hoặc trừ số ngày từ một chuỗi ngày DB
    private static String offsetDbDate(String baseDate, int days) {
        java.util.Calendar cal = java.util.Calendar.getInstance();
        Date parsed = DateUtils.parseDbDate(baseDate);
        if (parsed != null) cal.setTime(parsed);
        cal.add(java.util.Calendar.DAY_OF_MONTH, days);
        return DateUtils.formatDbDate(cal.getTime());
    }

    // Bật hoặc tắt bộ lọc theo mã danh mục
    private void toggleCategoryCodeFilter(String code) {
        String norm = CategoryItem.normalizeCode(code);
        selectedCategoryCode = (selectedCategoryCode != null && selectedCategoryCode.equalsIgnoreCase(norm)) ? null : norm;
        loadData();
    }

    // Xóa công việc khi vuốt ngang kèm nút hoàn tác
    private void handleSwipeDelete(int pos, Task deleted) {
        taskAdapter.removeTaskAt(pos);
        Context appCtx = requireContext().getApplicationContext();
        ReminderScheduler.cancelReminder(appCtx, deleted.getId());
        AppExecutors.getInstance().diskIO().execute(() -> {
            dbHelper.deleteTask(deleted.getId());
            AppExecutors.getInstance().mainThread().execute(() -> {
                if (isAdded()) loadData();
            });
        });
        UiUtils.makeSnackbar(rvTasks, R.string.task_deleted, Snackbar.LENGTH_LONG)
                .setAction(R.string.undo, v -> AppExecutors.getInstance().diskIO().execute(() -> {
                    dbHelper.insertTask(deleted);
                    ReminderScheduler.scheduleReminder(appCtx, deleted);
                    AppExecutors.getInstance().mainThread().execute(() -> {
                        if (isAdded()) loadData();
                        if (getActivity() instanceof MainActivity) ((MainActivity) getActivity()).onTaskSaved();
                    });
                })).show();
    }

    // Mở màn hình chi tiết khi nhấn vào công việc
    @Override
    public void onTaskClick(Task task) {
        startActivity(new Intent(requireContext(), TaskDetailActivity.class)
                .putExtra(TaskDetailActivity.EXTRA_TASK_ID, task.getId()));
    }

    // Đổi trạng thái hoàn thành của một công việc
    @Override
    public void onTaskStatusChanged(Task task, boolean isCompleted) {
        UiUtils.toggleTaskCompletion(requireContext(), dbHelper, task, isCompleted, rvTasks, () -> {
            if (isAdded()) loadData();
        });
    }

    // Đổi trạng thái việc con và gợi ý hoàn thành việc cha
    @Override
    public void onSubtaskStatusChanged(Subtask subtask, boolean isCompleted) {
        UiUtils.toggleSubtaskCompletionWithParentPrompt(
                requireContext(), dbHelper, subtask.getTaskId(), subtask.getId(), isCompleted, rvTasks, () -> {
                    if (isAdded()) loadData();
                });
    }

    // Mở hộp thoại dời ngày cho một công việc
    @Override
    public void onRescheduleTaskClick(Task task) {
        UiUtils.showRescheduleDialog(requireContext(), currentDate, task, targetDate ->
                UiUtils.rescheduleSingleTask(requireContext(), dbHelper, task, targetDate,
                        targetDate.equals(currentDate), rvTasks, () -> {
                            if (isAdded()) loadData();
                            if (getActivity() instanceof MainActivity) ((MainActivity) getActivity()).onTaskSaved();
                        }));
    }

    // Dời toàn bộ công việc quá hạn sang hôm nay kèm hoàn tác
    @Override
    public void onRescheduleAllOverdueClick() {
        if (currentOverdueTasks.isEmpty()) return;
        List<Long> taskIds = new ArrayList<>();
        Map<Long, String> originalDates = new HashMap<>();
        for (Task t : currentOverdueTasks) {
            taskIds.add(t.getId());
            originalDates.put(t.getId(), t.getDate());
        }
        String targetDate = currentDate;
        Context appCtx = requireContext().getApplicationContext();
        AppExecutors.getInstance().diskIO().execute(() -> {
            List<Task> updated = dbHelper.rescheduleTasksToDate(taskIds, targetDate);
            for (Task t : updated) ReminderScheduler.scheduleReminder(appCtx, t);
            int count = updated.size();
            AppExecutors.getInstance().mainThread().execute(() -> {
                if (!isAdded()) return;
                loadData();
                if (count > 0) {
                    String msg = getResources().getQuantityString(R.plurals.overdue_all_rescheduled, count, count);
                    UiUtils.makeSnackbar(rvTasks, msg, Snackbar.LENGTH_LONG)
                            .setAction(R.string.undo, v -> AppExecutors.getInstance().diskIO().execute(() -> {
                                for (Task t : dbHelper.rescheduleTasksToDates(originalDates)) {
                                    ReminderScheduler.scheduleReminder(appCtx, t);
                                }
                                AppExecutors.getInstance().mainThread().execute(() -> {
                                    if (isAdded()) loadData();
                                    if (getActivity() instanceof MainActivity) ((MainActivity) getActivity()).onTaskSaved();
                                });
                            })).show();
                }
            });
        });
    }
}
