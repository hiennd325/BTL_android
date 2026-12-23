package com.hiennd325.btl_android.ui;

import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.hiennd325.btl_android.R;
import com.hiennd325.btl_android.database.DatabaseHelper;
import com.hiennd325.btl_android.model.Category;
import com.hiennd325.btl_android.model.CategoryItem;
import com.hiennd325.btl_android.util.AppExecutors;
import com.hiennd325.btl_android.util.DateUtils;
import com.hiennd325.btl_android.util.UiUtils;

import java.util.Date;
import java.util.List;

public class StatsFragment extends Fragment implements MainActivity.ScrollableTab {

    private ScrollView scrollStats;
    private View layoutStatsEmpty;
    private TextView tvTotal, tvCompleted, tvPending, tvOverdue, tvRate;
    private CircularProgressIndicator pbRate;
    private LinearLayout ll7Days, llCategories;

    private DatabaseHelper dbHelper;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_stats, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        dbHelper = DatabaseHelper.getInstance(requireContext());

        scrollStats = view.findViewById(R.id.scroll_stats);
        layoutStatsEmpty = view.findViewById(R.id.layout_stats_empty);
        tvTotal = view.findViewById(R.id.tv_stats_total);
        tvCompleted = view.findViewById(R.id.tv_stats_completed);
        tvPending = view.findViewById(R.id.tv_stats_pending);
        tvOverdue = view.findViewById(R.id.tv_stats_overdue);
        tvRate = view.findViewById(R.id.tv_stats_rate);
        pbRate = view.findViewById(R.id.pb_stats_rate);
        ll7Days = view.findViewById(R.id.ll_stats_7days);
        llCategories = view.findViewById(R.id.ll_stats_categories);

        view.findViewById(R.id.btn_stats_settings).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), SettingsActivity.class)));

        View cardTotal = view.findViewById(R.id.card_stats_total);
        View cardPending = view.findViewById(R.id.card_stats_pending);
        View cardOverdue = view.findViewById(R.id.card_stats_overdue);
        if (cardTotal != null) {
            cardTotal.setOnClickListener(v -> {
                if (getActivity() instanceof MainActivity) ((MainActivity) getActivity()).navigateToTab(R.id.nav_upcoming);
            });
        }
        if (cardPending != null) {
            cardPending.setOnClickListener(v -> {
                if (getActivity() instanceof MainActivity) ((MainActivity) getActivity()).navigateToTab(R.id.nav_upcoming);
            });
        }
        if (cardOverdue != null) {
            cardOverdue.setOnClickListener(v -> {
                if (getActivity() instanceof MainActivity) ((MainActivity) getActivity()).openTodayWithCategory(null);
            });
        }

        if (!isHidden()) {
            loadStats();
        }
    }

    @Override
    public void scrollToTop() {
        if (scrollStats != null) scrollStats.smoothScrollTo(0, 0);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (!isHidden()) {
            loadStats();
        }
    }

    public void loadStats() {
        if (dbHelper == null || !isAdded()) return;
        final String today = DateUtils.formatDbDate(new Date());

        AppExecutors.getInstance().diskIO().execute(() -> {
            DatabaseHelper.StatsSummary summary = dbHelper.getStatsSummary(today);
            AppExecutors.getInstance().mainThread().execute(() -> {
                if (!isAdded()) return;
                bindSummary(summary);
            });
        });
    }

    private void bindSummary(DatabaseHelper.StatsSummary summary) {
        boolean isEmpty = summary.total == 0;
        if (scrollStats != null) scrollStats.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
        if (layoutStatsEmpty != null) layoutStatsEmpty.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        if (isEmpty) return;

        tvTotal.setText(String.valueOf(summary.total));
        tvCompleted.setText(String.valueOf(summary.completed));
        tvPending.setText(String.valueOf(summary.pending));
        tvOverdue.setText(String.valueOf(summary.overdue));

        int pct = Math.round((summary.completed * 100f) / summary.total);
        pbRate.setMax(100);
        pbRate.setProgress(pct);
        tvRate.setText(getString(R.string.stats_rate_format, pct, summary.completed, summary.total));

        Context ctx = requireContext();
        int primaryColor = ContextCompat.getColor(ctx, R.color.primary_dark);

        ll7Days.removeAllViews();
        for (int i = 0; i < summary.dayLabels.length; i++) {
            addProgressRow(ll7Days, summary.dayLabels[i], summary.dayDone[i], summary.dayTotal[i],
                    primaryColor, 0.24f, i < summary.dayLabels.length - 1, null);
        }

        llCategories.removeAllViews();
        List<DatabaseHelper.CategoryStat> catStats = summary.categoryStats;
        for (int i = 0; i < catStats.size(); i++) {
            DatabaseHelper.CategoryStat stat = catStats.get(i);
            int tint = resolveCategoryStatColor(ctx, stat);
            addProgressRow(llCategories, stat.name, stat.done, stat.total,
                    tint, 0.36f, i < catStats.size() - 1, v -> {
                        if (getActivity() instanceof MainActivity) {
                            ((MainActivity) getActivity()).openTodayWithCategoryCode(stat.code);
                        }
                    });
        }
    }

    private int resolveCategoryStatColor(Context ctx, DatabaseHelper.CategoryStat stat) {
        if (stat != null && stat.code != null) {
            for (Category c : Category.values()) {
                if (c.name().equalsIgnoreCase(stat.code.trim())) {
                    if (stat.colorHex == null || stat.colorHex.trim().isEmpty()
                            || CategoryItem.defaultColorFor(c).equalsIgnoreCase(CategoryItem.normalizeColorHex(stat.colorHex))) {
                        return ContextCompat.getColor(ctx, c.getAccentColorRes());
                    }
                    break;
                }
            }
            try {
                return Color.parseColor(CategoryItem.normalizeColorHex(stat.colorHex));
            } catch (IllegalArgumentException ignored) {
            }
        }
        return ContextCompat.getColor(ctx, R.color.cat_others_accent);
    }

    private void addProgressRow(LinearLayout container, String label, int done, int total,
                                int tintColor, float labelWeight, boolean addBottomMargin,
                                @Nullable View.OnClickListener clickListener) {
        Context ctx = requireContext();
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        if (addBottomMargin) {
            rowLp.bottomMargin = dp(ctx, 10);
        }
        row.setLayoutParams(rowLp);
        if (clickListener != null) {
            row.setMinimumHeight(dp(ctx, 40));
            row.setClickable(true);
            row.setFocusable(true);
            TypedValue outValue = new TypedValue();
            ctx.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, outValue, true);
            row.setBackgroundResource(outValue.resourceId);
            row.setOnClickListener(clickListener);
        }

        TextView tvLabel = new TextView(ctx);
        tvLabel.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, labelWeight));
        tvLabel.setText(label);
        tvLabel.setTextSize(13f);
        tvLabel.setMaxLines(1);
        tvLabel.setEllipsize(TextUtils.TruncateAt.END);
        tvLabel.setTextColor(ContextCompat.getColor(ctx, R.color.text_black));
        row.addView(tvLabel);

        ProgressBar pb = new ProgressBar(ctx, null, android.R.attr.progressBarStyleHorizontal);
        LinearLayout.LayoutParams pbLp = new LinearLayout.LayoutParams(0, dp(ctx, 7), 1f - labelWeight);
        pbLp.setMarginStart(dp(ctx, 8));
        pbLp.setMarginEnd(dp(ctx, 10));
        pb.setLayoutParams(pbLp);
        pb.setMax(Math.max(total, 1));
        pb.setProgress(done);
        pb.setProgressTintList(ColorStateList.valueOf(tintColor));
        pb.setProgressBackgroundTintList(ColorStateList.valueOf(
                ContextCompat.getColor(ctx, R.color.input_border)));
        row.addView(pb);

        TextView tvCount = new TextView(ctx);
        tvCount.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        tvCount.setMinimumWidth(dp(ctx, 36));
        tvCount.setGravity(Gravity.END);
        tvCount.setText(getString(R.string.stats_day_format, done, total));
        tvCount.setTextSize(12f);
        tvCount.setTextColor(ContextCompat.getColor(ctx, R.color.text_gray));
        row.addView(tvCount);

        container.addView(row);
    }

    private static int dp(Context ctx, int dp) {
        return Math.round(UiUtils.dpToPx(ctx, dp));
    }
}
