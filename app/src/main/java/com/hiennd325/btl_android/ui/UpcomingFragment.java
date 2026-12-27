package com.hiennd325.btl_android.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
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
import com.hiennd325.btl_android.util.DateUtils;
import com.hiennd325.btl_android.util.ReminderScheduler;
import com.hiennd325.btl_android.util.UiUtils;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class UpcomingFragment extends Fragment implements TaskAdapter.OnTaskClickListener, MainActivity.ScrollableTab {

    private static final String KEY_FILTER_MODE = "KEY_FILTER_MODE";
    private static final String KEY_SEARCH_QUERY = "KEY_SEARCH_QUERY";
    private static final String KEY_CATEGORY_FILTER = "KEY_CATEGORY_FILTER";
    private static final String KEY_PRIORITY_FILTER = "KEY_PRIORITY_FILTER";
    private static final String KEY_TAG_FILTER = "KEY_TAG_FILTER";
    private static final String KEY_HIDE_COMPLETED = "KEY_HIDE_COMPLETED";
    private static final String KEY_INCLUDE_PAST = "KEY_INCLUDE_PAST";
    private static final String KEY_COMPLETED_ONLY = "KEY_COMPLETED_ONLY";
    private static final String KEY_STATS_RANGE = "KEY_STATS_RANGE";
    private static final String KEY_SORT_ORDER = "KEY_SORT_ORDER";

    private static final int FILTER_ALL = 0;
    private static final int FILTER_7_DAYS = 1;
    private static final int FILTER_NO_DATE = 2;
    private static final int FILTER_UNSCHEDULED = 3;

    private TextView tvUpcomingCount, tvEmptyUpcoming, tvFilterStatus;
    private EditText etSearch;
    private ImageView btnClearSearch;
    private ChipGroup cgFilter;
    private Chip chipSort, chipCategoryFilter, chipPriorityFilter, chipTagFilter, chipHideCompleted;
    private ProgressBar progressLoading;
    private RecyclerView rvTasks;

    private TaskAdapter taskAdapter;
    private DatabaseHelper dbHelper;

    private String todayDate;
    private int filterMode = FILTER_ALL;
    private String searchQuery = "";
    private String selectedCategoryCode;
    private Priority selectedPriorityFilter;
    private String selectedTagFilter;
    private boolean hideCompleted;
    private boolean includePastTasks;
    private boolean completedOnly;
    private DatabaseHelper.StatsRange statsRangeFilter;
    private boolean suppressFilterListeners;
    private DatabaseHelper.SortOrder currentSortOrder = DatabaseHelper.SortOrder.TIME;
    private int loadGeneration = 0;
    private final List<Task> currentOverdueTasks = new ArrayList<>();
    private final List<CategoryItem> availableCategories = new ArrayList<>();

    // Khởi tạo giao diện fragment Sắp tới
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_upcoming, container, false);
    }

    // Ánh xạ view, khôi phục bộ lọc và gắn sự kiện
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        dbHelper = DatabaseHelper.getInstance(requireContext());
        if (savedInstanceState != null) {
            filterMode = savedInstanceState.getInt(KEY_FILTER_MODE, FILTER_ALL);
            searchQuery = savedInstanceState.getString(KEY_SEARCH_QUERY, "");
            String cat = savedInstanceState.getString(KEY_CATEGORY_FILTER);
            if (cat != null && !cat.trim().isEmpty()) selectedCategoryCode = CategoryItem.normalizeCode(cat);
            int pri = savedInstanceState.getInt(KEY_PRIORITY_FILTER, -1);
            if (pri >= 0) selectedPriorityFilter = Priority.fromLevel(pri);
            String tag = savedInstanceState.getString(KEY_TAG_FILTER);
            if (tag != null && !tag.trim().isEmpty()) selectedTagFilter = tag.trim();
            hideCompleted = savedInstanceState.getBoolean(KEY_HIDE_COMPLETED, false);
            includePastTasks = savedInstanceState.getBoolean(KEY_INCLUDE_PAST, false);
            completedOnly = savedInstanceState.getBoolean(KEY_COMPLETED_ONLY, false);
            String rangeName = savedInstanceState.getString(KEY_STATS_RANGE);
            if (rangeName != null) {
                try {
                    statsRangeFilter = DatabaseHelper.StatsRange.valueOf(rangeName);
                } catch (IllegalArgumentException ignored) {
                    statsRangeFilter = null;
                }
            }
            String sort = savedInstanceState.getString(KEY_SORT_ORDER);
            if (sort != null) {
                try {
                    currentSortOrder = DatabaseHelper.SortOrder.valueOf(sort);
                } catch (IllegalArgumentException ignored) {
                    currentSortOrder = DatabaseHelper.SortOrder.TIME;
                }
            }
        }

        tvUpcomingCount = view.findViewById(R.id.tv_upcoming_count);
        tvEmptyUpcoming = view.findViewById(R.id.tv_empty_upcoming);
        tvFilterStatus = view.findViewById(R.id.tv_upcoming_filter_status);
        etSearch = view.findViewById(R.id.et_upcoming_search);
        btnClearSearch = view.findViewById(R.id.btn_clear_upcoming_search);
        cgFilter = view.findViewById(R.id.cg_upcoming_filter);
        chipSort = view.findViewById(R.id.chip_upcoming_sort);
        chipCategoryFilter = view.findViewById(R.id.chip_upcoming_category);
        chipPriorityFilter = view.findViewById(R.id.chip_upcoming_priority);
        chipTagFilter = view.findViewById(R.id.chip_upcoming_tag);
        chipHideCompleted = view.findViewById(R.id.chip_upcoming_hide_completed);
        progressLoading = view.findViewById(R.id.progress_loading);
        rvTasks = view.findViewById(R.id.rv_upcoming_tasks);

        view.findViewById(R.id.btn_upcoming_settings).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), SettingsActivity.class)));

        rvTasks.setLayoutManager(new LinearLayoutManager(requireContext()));
        taskAdapter = new TaskAdapter(requireContext(), this);
        taskAdapter.setShowDateBadge(true);
        rvTasks.setAdapter(taskAdapter);

        todayDate = DateUtils.formatDbDate(new Date());
        setupSearch();
        setupFilterChips();
        setupSecondaryFilters();
        UiUtils.attachSwipeToDelete(rvTasks, taskAdapter, this::handleSwipeDelete);
    }

    // Cuộn danh sách công việc lên đầu trang
    @Override
    public void scrollToTop() {
        if (rvTasks != null) rvTasks.smoothScrollToPosition(0);
    }

    // Áp dụng bộ lọc từ màn hình khác sang tab Sắp tới
    public void applyExternalFilter(@Nullable String categoryCode, boolean hideCompletedOnly) {
        applyStatsFilter(categoryCode, hideCompletedOnly, false, DatabaseHelper.StatsRange.ALL);
    }

    // Áp dụng bộ lọc chi tiết được chuyển từ tab thống kê
    public void applyStatsFilter(@Nullable String categoryCode, boolean hideCompletedOnly,
                                 boolean onlyCompleted, @Nullable DatabaseHelper.StatsRange range) {
        filterMode = FILTER_ALL;
        selectedCategoryCode = (categoryCode != null && !categoryCode.trim().isEmpty())
                ? CategoryItem.normalizeCode(categoryCode) : null;
        selectedPriorityFilter = null;
        selectedTagFilter = null;
        completedOnly = onlyCompleted;
        hideCompleted = !onlyCompleted && hideCompletedOnly;
        includePastTasks = true;
        statsRangeFilter = range;
        searchQuery = "";
        suppressFilterListeners = true;
        try {
            if (cgFilter != null) cgFilter.check(R.id.chip_upcoming_all);
            if (chipHideCompleted != null) chipHideCompleted.setChecked(hideCompleted);
            if (etSearch != null && etSearch.getText() != null && etSearch.getText().length() > 0) {
                etSearch.setText("");
            }
        } finally {
            suppressFilterListeners = false;
        }
        if (isAdded()) {
            updateSecondaryFilterLabels();
            loadData();
        }
    }

    // Đặt lại toàn bộ bộ lọc phụ về mặc định
    private void clearSecondaryFilters() {
        selectedCategoryCode = null;
        selectedPriorityFilter = null;
        selectedTagFilter = null;
        hideCompleted = false;
        includePastTasks = false;
        completedOnly = false;
        statsRangeFilter = null;
        suppressFilterListeners = true;
        try {
            if (chipHideCompleted != null) chipHideCompleted.setChecked(false);
        } finally {
            suppressFilterListeners = false;
        }
        updateSecondaryFilterLabels();
        loadData();
    }

    // Lưu trạng thái chế độ lọc và tìm kiếm khi xoay màn hình
    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(KEY_FILTER_MODE, filterMode);
        outState.putString(KEY_SEARCH_QUERY, searchQuery);
        if (selectedCategoryCode != null) outState.putString(KEY_CATEGORY_FILTER, selectedCategoryCode);
        outState.putInt(KEY_PRIORITY_FILTER, selectedPriorityFilter != null ? selectedPriorityFilter.getLevel() : -1);
        if (selectedTagFilter != null) outState.putString(KEY_TAG_FILTER, selectedTagFilter);
        outState.putBoolean(KEY_HIDE_COMPLETED, hideCompleted);
        outState.putBoolean(KEY_INCLUDE_PAST, includePastTasks);
        outState.putBoolean(KEY_COMPLETED_ONLY, completedOnly);
        if (statsRangeFilter != null) outState.putString(KEY_STATS_RANGE, statsRangeFilter.name());
        outState.putString(KEY_SORT_ORDER, currentSortOrder.name());
    }

    // Làm mới ngày và tải lại dữ liệu khi fragment hiển thị
    @Override
    public void onResume() {
        super.onResume();
        if (!isHidden()) {
            todayDate = DateUtils.formatDbDate(new Date());
            loadData();
        }
    }

    // Thiết lập thanh tìm kiếm công việc
    private void setupSearch() {
        UiUtils.setupSearchBar(etSearch, btnClearSearch, searchQuery, q -> {
            if (suppressFilterListeners) return;
            searchQuery = q;
            loadData();
        });
    }

    // Thiết lập nhóm chip chọn chế độ xem chính
    private void setupFilterChips() {
        cgFilter.check(filterMode == FILTER_7_DAYS ? R.id.chip_upcoming_7days
                : filterMode == FILTER_NO_DATE ? R.id.chip_upcoming_no_date
                : filterMode == FILTER_UNSCHEDULED ? R.id.chip_upcoming_unscheduled
                : R.id.chip_upcoming_all);

        cgFilter.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (suppressFilterListeners || checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            filterMode = id == R.id.chip_upcoming_7days ? FILTER_7_DAYS
                    : id == R.id.chip_upcoming_no_date ? FILTER_NO_DATE
                    : id == R.id.chip_upcoming_unscheduled ? FILTER_UNSCHEDULED
                    : FILTER_ALL;
            if (filterMode != FILTER_ALL) {
                includePastTasks = false;
                statsRangeFilter = null;
            }
            loadData();
        });
    }

    // Thiết lập sự kiện cho các chip sắp xếp và lọc phụ
    private void setupSecondaryFilters() {
        updateSecondaryFilterLabels();

        DatabaseHelper.SortOrder[] sortOrders = {
                DatabaseHelper.SortOrder.PRIORITY, DatabaseHelper.SortOrder.TIME, DatabaseHelper.SortOrder.TITLE
        };
        if (chipSort != null) {
            chipSort.setOnClickListener(v -> {
                String[] opts = {getString(R.string.sort_option_priority), getString(R.string.sort_option_time), getString(R.string.sort_option_title)};
                new AlertDialog.Builder(requireContext())
                        .setTitle(R.string.sort_dialog_title)
                        .setSingleChoiceItems(opts, currentSortOrder.ordinal(), (d, which) -> {
                            currentSortOrder = sortOrders[which];
                            updateSecondaryFilterLabels();
                            loadData();
                            d.dismiss();
                        })
                        .setNegativeButton(R.string.cancel, null)
                        .show();
            });
        }

        if (chipCategoryFilter != null) {
            chipCategoryFilter.setOnClickListener(v -> showCategoryFilterDialog());
        }

        Priority[] priOptions = {null, Priority.HIGH, Priority.MEDIUM, Priority.LOW, Priority.NONE};
        if (chipPriorityFilter != null) {
            chipPriorityFilter.setOnClickListener(v -> {
                String[] opts = {getString(R.string.filter_all), getString(R.string.priority_high),
                        getString(R.string.priority_medium), getString(R.string.priority_low), getString(R.string.priority_none)};
                int checked = 0;
                for (int i = 1; i < priOptions.length; i++) if (priOptions[i] == selectedPriorityFilter) checked = i;
                new AlertDialog.Builder(requireContext())
                        .setTitle(R.string.filter_priority_dialog_title)
                        .setSingleChoiceItems(opts, checked, (d, which) -> {
                            selectedPriorityFilter = priOptions[which];
                            updateSecondaryFilterLabels();
                            loadData();
                            d.dismiss();
                        })
                        .setNegativeButton(R.string.cancel, null)
                        .show();
            });
        }

        if (chipTagFilter != null) {
            chipTagFilter.setOnClickListener(v -> showTagFilterDialog());
        }

        if (chipHideCompleted != null) {
            chipHideCompleted.setChecked(hideCompleted);
            chipHideCompleted.setOnCheckedChangeListener((btn, isChecked) -> {
                if (suppressFilterListeners) return;
                hideCompleted = isChecked;
                if (isChecked) completedOnly = false;
                updateSecondaryFilterLabels();
                loadData();
            });
        }

        if (tvFilterStatus != null) {
            tvFilterStatus.setOnClickListener(v -> clearSecondaryFilters());
        }
    }

    // Hiển thị hộp thoại chọn lọc theo danh mục
    private void showCategoryFilterDialog() {
        AppExecutors.getInstance().diskIO().execute(() -> {
            List<CategoryItem> cats = dbHelper.getAllCategories();
            AppExecutors.getInstance().mainThread().execute(() -> {
                if (!isAdded()) return;
                availableCategories.clear();
                availableCategories.addAll(cats);
                String[] opts = new String[cats.size() + 1];
                opts[0] = getString(R.string.filter_all);
                int checked = 0;
                for (int i = 0; i < cats.size(); i++) {
                    opts[i + 1] = cats.get(i).getName();
                    if (selectedCategoryCode != null && selectedCategoryCode.equalsIgnoreCase(cats.get(i).getCode())) {
                        checked = i + 1;
                    }
                }
                new AlertDialog.Builder(requireContext())
                        .setTitle(R.string.filter_category_dialog_title)
                        .setSingleChoiceItems(opts, checked, (d, which) -> {
                            selectedCategoryCode = which == 0 ? null : cats.get(which - 1).getCode();
                            updateSecondaryFilterLabels();
                            loadData();
                            d.dismiss();
                        })
                        .setNegativeButton(R.string.cancel, null)
                        .show();
            });
        });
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
                            updateSecondaryFilterLabels();
                            loadData();
                            d.dismiss();
                        })
                        .setNegativeButton(R.string.cancel, null)
                        .show();
            });
        });
    }

    // Cập nhật nhãn và màu sắc các chip bộ lọc phụ
    private void updateSecondaryFilterLabels() {
        if (!isAdded()) return;
        if (chipSort != null) {
            chipSort.setText(currentSortOrder == DatabaseHelper.SortOrder.TIME ? R.string.sort_time
                    : currentSortOrder == DatabaseHelper.SortOrder.TITLE ? R.string.sort_title : R.string.sort_priority);
        }
        if (chipCategoryFilter != null) {
            if (selectedCategoryCode == null) {
                chipCategoryFilter.setText(R.string.filter_category_all);
                chipCategoryFilter.setChipStrokeColorResource(R.color.input_border);
                chipCategoryFilter.setChipBackgroundColorResource(R.color.background_light);
            } else {
                chipCategoryFilter.setText(getString(R.string.filter_category_format, resolveCategoryName(selectedCategoryCode)));
                chipCategoryFilter.setChipStrokeColorResource(R.color.primary_dark);
                chipCategoryFilter.setChipBackgroundColorResource(R.color.chip_neutral_checked_bg);
            }
        }
        if (chipPriorityFilter != null) {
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

    // Tìm tên hiển thị của danh mục theo mã
    private String resolveCategoryName(String code) {
        for (CategoryItem item : availableCategories) {
            if (item.getCode().equalsIgnoreCase(code)) return item.getName();
        }
        return UiUtils.getCategoryDisplayName(requireContext(), Category.fromString(code));
    }

    // Tạo chuỗi tóm tắt các bộ lọc đang hoạt động
    @Nullable
    private String buildActiveFilterSummary() {
        List<String> parts = new ArrayList<>();
        if (statsRangeFilter == DatabaseHelper.StatsRange.WEEK) {
            parts.add(getString(R.string.filter_range_last_7_days));
        } else if (statsRangeFilter == DatabaseHelper.StatsRange.MONTH) {
            parts.add(getString(R.string.filter_range_last_30_days));
        } else if (includePastTasks) {
            parts.add(getString(R.string.filter_include_past));
        }
        if (selectedCategoryCode != null) parts.add(resolveCategoryName(selectedCategoryCode));
        if (selectedPriorityFilter != null) parts.add(UiUtils.getPriorityLabel(requireContext(), selectedPriorityFilter));
        if (selectedTagFilter != null && !selectedTagFilter.isEmpty()) parts.add("#" + selectedTagFilter);
        if (completedOnly) parts.add(getString(R.string.filter_completed_only));
        else if (hideCompleted) parts.add(getString(R.string.hide_completed));
        if (parts.isEmpty()) return null;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(parts.get(i));
        }
        return sb.toString();
    }

    // Cộng hoặc trừ số ngày từ một chuỗi ngày DB
    private static String offsetDbDate(String baseDate, int days) {
        Calendar cal = Calendar.getInstance();
        Date parsed = DateUtils.parseDbDate(baseDate);
        if (parsed != null) cal.setTime(parsed);
        cal.add(Calendar.DAY_OF_MONTH, days);
        return DateUtils.formatDbDate(cal.getTime());
    }

    // Tải danh sách công việc sắp tới hoặc kết quả tìm kiếm
    public void loadData() {
        if (dbHelper == null || !isAdded()) return;
        if (Looper.myLooper() == Looper.getMainLooper()) {
            todayDate = DateUtils.formatDbDate(new Date());
            if (progressLoading != null && (taskAdapter == null || taskAdapter.getItemCount() == 0)) {
                progressLoading.setVisibility(View.VISIBLE);
            }
        }

        final String date = todayDate != null ? todayDate : DateUtils.formatDbDate(new Date());
        final boolean includePast = includePastTasks && filterMode == FILTER_ALL;
        final boolean onlyCompleted = completedOnly;
        final String minDate;
        final String maxDate;
        if (includePast) {
            if (statsRangeFilter == DatabaseHelper.StatsRange.WEEK) {
                minDate = offsetDbDate(date, -6);
                maxDate = date;
            } else if (statsRangeFilter == DatabaseHelper.StatsRange.MONTH) {
                minDate = offsetDbDate(date, -29);
                maxDate = date;
            } else {
                minDate = null;
                maxDate = null;
            }
        } else if (filterMode == FILTER_7_DAYS) {
            minDate = null;
            maxDate = offsetDbDate(date, 7);
        } else {
            minDate = null;
            maxDate = null;
        }
        final DatabaseHelper.UpcomingMode mode = filterMode == FILTER_7_DAYS ? DatabaseHelper.UpcomingMode.NEXT_7_DAYS
                : filterMode == FILTER_NO_DATE ? DatabaseHelper.UpcomingMode.NO_DATE
                : filterMode == FILTER_UNSCHEDULED ? DatabaseHelper.UpcomingMode.UNSCHEDULED
                : DatabaseHelper.UpcomingMode.ALL;
        final String query = searchQuery;
        final String catFilter = selectedCategoryCode;
        final Priority priFilter = selectedPriorityFilter;
        final String tagFilter = selectedTagFilter;
        final boolean hideDone = hideCompleted;
        final DatabaseHelper.SortOrder sortOrder = currentSortOrder;

        final int requestGen = ++loadGeneration;
        AppExecutors.getInstance().diskIO().execute(() -> {
            List<CategoryItem> cats = dbHelper.getAllCategories();
            List<Task> tasks = dbHelper.getUpcomingOrSearchTasks(
                    date, maxDate, mode, query, catFilter, priFilter, tagFilter,
                    hideDone, onlyCompleted, includePast, minDate, sortOrder);
            List<Task> overdue = new ArrayList<>();
            List<Task> upcoming = new ArrayList<>();
            for (Task t : tasks) {
                if (!t.isCompleted() && t.hasDate() && t.getDate().compareTo(date) < 0) {
                    overdue.add(t);
                } else {
                    upcoming.add(t);
                }
            }
            boolean hasQuery = query != null && !query.trim().isEmpty();
            AppExecutors.getInstance().mainThread().execute(() -> {
                if (!isAdded() || requestGen != loadGeneration) return;
                if (progressLoading != null) progressLoading.setVisibility(View.GONE);
                availableCategories.clear();
                availableCategories.addAll(cats);
                updateSecondaryFilterLabels();

                currentOverdueTasks.clear();
                currentOverdueTasks.addAll(overdue);
                int sectionRes = hasQuery ? R.string.section_search_results_format
                        : onlyCompleted ? R.string.section_completed_format
                        : includePast ? R.string.section_all_tasks_format
                        : R.string.section_upcoming_format;
                taskAdapter.setSections(overdue, upcoming, sectionRes);
                int countRes = hasQuery ? R.string.search_results_count_format
                        : onlyCompleted ? R.string.completed_tasks_count_format
                        : includePast ? R.string.all_tasks_count_format
                        : R.string.upcoming_count_format;
                tvUpcomingCount.setText(getString(countRes, tasks.size()));
                tvEmptyUpcoming.setText(hasQuery ? R.string.no_search_results
                        : onlyCompleted ? R.string.no_completed_tasks
                        : (filterMode == FILTER_NO_DATE ? R.string.no_inbox_tasks
                        : (filterMode == FILTER_UNSCHEDULED ? R.string.no_unscheduled_tasks : R.string.no_upcoming_tasks)));
                tvEmptyUpcoming.setVisibility(tasks.isEmpty() ? View.VISIBLE : View.GONE);

                if (tvFilterStatus != null) {
                    String summary = buildActiveFilterSummary();
                    tvFilterStatus.setVisibility(summary != null ? View.VISIBLE : View.GONE);
                    if (summary != null) {
                        tvFilterStatus.setText(getString(R.string.filter_active_format, summary));
                    }
                }
            });
        });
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
        UiUtils.showRescheduleDialog(requireContext(), todayDate, task, targetDate ->
                UiUtils.rescheduleSingleTask(requireContext(), dbHelper, task, targetDate,
                        targetDate.equals(todayDate), rvTasks, () -> {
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
        String targetDate = todayDate != null ? todayDate : DateUtils.formatDbDate(new Date());
        Context appCtx = requireContext().getApplicationContext();
        AppExecutors.getInstance().diskIO().execute(() -> {
            List<Task> updated = dbHelper.rescheduleTasksToDate(taskIds, targetDate);
            for (Task t : updated) ReminderScheduler.scheduleReminder(appCtx, t);
            int count = updated.size();
            AppExecutors.getInstance().mainThread().execute(() -> {
                if (!isAdded()) return;
                loadData();
                if (getActivity() instanceof MainActivity) ((MainActivity) getActivity()).onTaskSaved();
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
