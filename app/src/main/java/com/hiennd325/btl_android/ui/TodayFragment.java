package com.hiennd325.btl_android.ui;

import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;

import com.hiennd325.btl_android.R;
import com.hiennd325.btl_android.adapter.TaskAdapter;
import com.hiennd325.btl_android.database.DatabaseHelper;
import com.hiennd325.btl_android.model.Category;
import com.hiennd325.btl_android.model.Subtask;
import com.hiennd325.btl_android.model.Task;
import com.hiennd325.btl_android.util.AppExecutors;
import com.hiennd325.btl_android.util.DateUtils;
import com.hiennd325.btl_android.util.ReminderScheduler;
import com.hiennd325.btl_android.util.UiUtils;

import java.util.Date;
import java.util.List;
import java.util.Map;

public class TodayFragment extends Fragment implements TaskAdapter.OnTaskClickListener {

    private TextView tvHeaderDate;
    private TextView tvCatHealthCount;
    private TextView tvCatWorkCount;
    private TextView tvCatMentalCount;
    private TextView tvCatOthersCount;
    private TextView tvFilterStatus;
    private TextView tvEmptyTasks;

    private CardView cardHealth;
    private CardView cardWork;
    private CardView cardMental;
    private CardView cardOthers;
    private EditText etSearch;
    private ImageView btnClearSearch;

    private RecyclerView rvTasks;
    private TaskAdapter taskAdapter;
    private DatabaseHelper dbHelper;

    private String currentDate;
    private Category selectedCategoryFilter = null;
    private String currentSearchQuery = "";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_today, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        dbHelper = DatabaseHelper.getInstance(requireContext());

        // Init views
        tvHeaderDate = view.findViewById(R.id.tv_header_date);
        refreshTodayDate();

        // Pre-seed sample data if empty
        final String seedDate = currentDate;
        AppExecutors.getInstance().diskIO().execute(() -> {
            dbHelper.seedSampleDataIfEmpty(seedDate);
            loadData();
        });

        tvCatHealthCount = view.findViewById(R.id.tv_cat_health_count);
        tvCatWorkCount = view.findViewById(R.id.tv_cat_work_count);
        tvCatMentalCount = view.findViewById(R.id.tv_cat_mental_count);
        tvCatOthersCount = view.findViewById(R.id.tv_cat_others_count);
        tvFilterStatus = view.findViewById(R.id.tv_filter_status);
        tvEmptyTasks = view.findViewById(R.id.tv_empty_tasks);

        cardHealth = view.findViewById(R.id.card_health);
        cardWork = view.findViewById(R.id.card_work);
        cardMental = view.findViewById(R.id.card_mental);
        cardOthers = view.findViewById(R.id.card_others);
        etSearch = view.findViewById(R.id.et_search);
        btnClearSearch = view.findViewById(R.id.btn_clear_search);

        rvTasks = view.findViewById(R.id.rv_tasks);
        rvTasks.setLayoutManager(new LinearLayoutManager(requireContext()));
        taskAdapter = new TaskAdapter(requireContext(), this);
        rvTasks.setAdapter(taskAdapter);

        setupCategoryClickListeners();
        setupSearch();
        setupSwipeToDelete();
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshTodayDate();
        loadData();
    }

    private void refreshTodayDate() {
        Date now = new Date();
        currentDate = DateUtils.formatDbDate(now);
        if (tvHeaderDate != null) {
            tvHeaderDate.setText(DateUtils.formatHeaderDate(now));
        }
    }

    private void setupSearch() {
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                currentSearchQuery = s != null ? s.toString().trim() : "";
                btnClearSearch.setVisibility(currentSearchQuery.isEmpty() ? View.GONE : View.VISIBLE);
                loadData();
            }
        });
        btnClearSearch.setOnClickListener(v -> etSearch.setText(""));
    }

    public void loadData() {
        final String date = currentDate;
        final Category filter = selectedCategoryFilter;
        final String query = currentSearchQuery;
        AppExecutors.getInstance().diskIO().execute(() -> {
            Map<Category, Integer> counts = dbHelper.getCategoryCounts(date);
            List<Task> tasks = dbHelper.getTasks(date, filter, query);

            AppExecutors.getInstance().mainThread().execute(() -> {
                if (!isAdded()) {
                    return;
                }
                tvCatHealthCount.setText(getString(R.string.category_count_format, counts.get(Category.HEALTH), getString(R.string.cat_health)));
                tvCatWorkCount.setText(getString(R.string.category_count_format, counts.get(Category.WORK), getString(R.string.cat_work)));
                tvCatMentalCount.setText(getString(R.string.category_count_format, counts.get(Category.MENTAL_HEALTH), getString(R.string.cat_mental)));
                tvCatOthersCount.setText(getString(R.string.category_count_format, counts.get(Category.OTHERS), getString(R.string.cat_others)));

                taskAdapter.setTasks(tasks);
                tvEmptyTasks.setVisibility(tasks.isEmpty() ? View.VISIBLE : View.GONE);

                updateCategoryCardHighlights();

                if (selectedCategoryFilter != null) {
                    tvFilterStatus.setVisibility(View.VISIBLE);
                    tvFilterStatus.setText(getString(R.string.filter_status_format, selectedCategoryFilter.getDisplayName()));
                } else {
                    tvFilterStatus.setVisibility(View.GONE);
                }
            });
        });
    }

    private void updateCategoryCardHighlights() {
        highlightCard(cardHealth, selectedCategoryFilter == Category.HEALTH);
        highlightCard(cardWork, selectedCategoryFilter == Category.WORK);
        highlightCard(cardMental, selectedCategoryFilter == Category.MENTAL_HEALTH);
        highlightCard(cardOthers, selectedCategoryFilter == Category.OTHERS);
    }

    private void highlightCard(CardView card, boolean isSelected) {
        if (isSelected) {
            card.setCardElevation(UiUtils.dpToPx(requireContext(), 6));
            card.setAlpha(1.0f);
        } else if (selectedCategoryFilter != null) {
            card.setCardElevation(0f);
            card.setAlpha(0.5f);
        } else {
            card.setCardElevation(0f);
            card.setAlpha(1.0f);
        }
    }

    private void setupCategoryClickListeners() {
        cardHealth.setOnClickListener(v -> toggleCategoryFilter(Category.HEALTH));
        cardWork.setOnClickListener(v -> toggleCategoryFilter(Category.WORK));
        cardMental.setOnClickListener(v -> toggleCategoryFilter(Category.MENTAL_HEALTH));
        cardOthers.setOnClickListener(v -> toggleCategoryFilter(Category.OTHERS));
    }

    private void toggleCategoryFilter(Category category) {
        if (selectedCategoryFilter == category) {
            selectedCategoryFilter = null;
        } else {
            selectedCategoryFilter = category;
        }
        loadData();
    }

    private void setupSwipeToDelete() {
        ItemTouchHelper.SimpleCallback swipeCallback = new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT) {
            private final Paint paint = new Paint();

            @Override
            public boolean onMove(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, @NonNull RecyclerView.ViewHolder target) {
                return false;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int position = viewHolder.getAdapterPosition();
                Task deletedTask = taskAdapter.getTaskAt(position);
                if (deletedTask == null) return;

                taskAdapter.removeTaskAt(position);
                final android.content.Context appContext = requireContext().getApplicationContext();
                ReminderScheduler.cancelReminder(appContext, deletedTask.getId());
                AppExecutors.getInstance().diskIO().execute(() -> {
                    dbHelper.deleteTask(deletedTask.getId());
                    loadData();
                });

                Snackbar.make(rvTasks, R.string.task_deleted, Snackbar.LENGTH_LONG)
                        .setAction(R.string.undo, v -> AppExecutors.getInstance().diskIO().execute(() -> {
                            dbHelper.insertTask(deletedTask);
                            ReminderScheduler.scheduleReminder(appContext, deletedTask);
                            loadData();
                        }))
                        .show();
            }

            @Override
            public void onChildDraw(@NonNull Canvas c, @NonNull RecyclerView recyclerView,
                                    @NonNull RecyclerView.ViewHolder viewHolder, float dX, float dY,
                                    int actionState, boolean isCurrentlyActive) {
                if (actionState == ItemTouchHelper.ACTION_STATE_SWIPE && dX < 0) {
                    View itemView = viewHolder.itemView;

                    // Draw red background
                    paint.setColor(ContextCompat.getColor(requireContext(), R.color.delete_red));
                    RectF background = new RectF(
                            itemView.getRight() + dX,
                            itemView.getTop(),
                            itemView.getRight(),
                            itemView.getBottom()
                    );
                    c.drawRect(background, paint);

                    // Draw white "Delete" text matching mockup
                    paint.setColor(Color.WHITE);
                    paint.setTextSize(UiUtils.spToPx(requireContext(), 15));
                    paint.setAntiAlias(true);
                    paint.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
                    paint.setTextAlign(Paint.Align.CENTER);

                    float textX = itemView.getRight() - (Math.abs(dX) / 2);
                    float textY = itemView.getTop() + ((float) (itemView.getBottom() - itemView.getTop()) / 2) + (paint.getTextSize() / 3);

                    if (Math.abs(dX) > 100) {
                        c.drawText(getString(R.string.delete), textX, textY, paint);
                    }
                }
                super.onChildDraw(c, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive);
            }
        };

        ItemTouchHelper itemTouchHelper = new ItemTouchHelper(swipeCallback);
        itemTouchHelper.attachToRecyclerView(rvTasks);
    }

    @Override
    public void onTaskClick(Task task) {
        Intent intent = new Intent(requireContext(), TaskDetailActivity.class);
        intent.putExtra(TaskDetailActivity.EXTRA_TASK_ID, task.getId());
        startActivity(intent);
    }

    @Override
    public void onTaskStatusChanged(Task task, boolean isCompleted) {
        final android.content.Context appContext = requireContext().getApplicationContext();
        if (isCompleted) {
            ReminderScheduler.cancelReminder(appContext, task.getId());
        } else {
            ReminderScheduler.scheduleReminder(appContext, task);
        }
        AppExecutors.getInstance().diskIO().execute(() -> {
            dbHelper.updateTaskCompleted(task.getId(), isCompleted);
            loadData();
        });
    }

    @Override
    public void onSubtaskStatusChanged(Subtask subtask, boolean isCompleted) {
        AppExecutors.getInstance().diskIO().execute(() -> dbHelper.updateSubtaskCompleted(subtask.getId(), isCompleted));
    }
}
