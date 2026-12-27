package com.hiennd325.btl_android.ui;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.hiennd325.btl_android.R;
import com.hiennd325.btl_android.database.DatabaseHelper;
import com.hiennd325.btl_android.model.Category;

public class MainActivity extends AppCompatActivity implements QuickAddBottomSheet.OnTaskSavedListener {

    public interface ScrollableTab {
        void scrollToTop();
    }

    private static final String TAG_TODAY = "TODAY";
    private static final String TAG_UPCOMING = "UPCOMING";
    private static final String TAG_CALENDAR = "CALENDAR";
    private static final String TAG_STATS = "STATS";
    private static final String KEY_ACTIVE_TAG = "ACTIVE_TAG";
    private static final String KEY_RETURN_NAV_ID = "RETURN_NAV_ID";
    private static final String ACTION_TASK_STATE_CHANGED = "com.hiennd325.btl_android.action.TASK_STATE_CHANGED";

    private BottomNavigationView bottomNavigation;
    private FloatingActionButton fabAddTask;

    private TodayFragment todayFragment;
    private UpcomingFragment upcomingFragment;
    private CalendarFragment calendarFragment;
    private StatsFragment statsFragment;
    private Fragment activeFragment;
    private int returnNavId;
    private boolean suppressNavRefresh;
    private boolean taskStateReceiverRegistered;

    private final BroadcastReceiver taskStateReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent != null && ACTION_TASK_STATE_CHANGED.equals(intent.getAction()) && activeFragment != null) {
                refreshFragment(activeFragment);
            }
        }
    };

    // Khởi tạo activity chính, các tab và sự kiện điều hướng
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        bottomNavigation = findViewById(R.id.bottom_navigation);
        fabAddTask = findViewById(R.id.fab_add_task);

        FragmentManager fm = getSupportFragmentManager();
        String activeTag = TAG_TODAY;
        if (savedInstanceState != null) {
            activeTag = savedInstanceState.getString(KEY_ACTIVE_TAG, TAG_TODAY);
            returnNavId = savedInstanceState.getInt(KEY_RETURN_NAV_ID, 0);
            todayFragment = (TodayFragment) fm.findFragmentByTag(TAG_TODAY);
            upcomingFragment = (UpcomingFragment) fm.findFragmentByTag(TAG_UPCOMING);
            calendarFragment = (CalendarFragment) fm.findFragmentByTag(TAG_CALENDAR);
            statsFragment = (StatsFragment) fm.findFragmentByTag(TAG_STATS);
        }

        FragmentTransaction tx = fm.beginTransaction();
        if (todayFragment == null) {
            todayFragment = new TodayFragment();
            tx.add(R.id.fragment_container, todayFragment, TAG_TODAY);
        }
        if (upcomingFragment == null) {
            upcomingFragment = new UpcomingFragment();
            tx.add(R.id.fragment_container, upcomingFragment, TAG_UPCOMING);
        }
        if (calendarFragment == null) {
            calendarFragment = new CalendarFragment();
            tx.add(R.id.fragment_container, calendarFragment, TAG_CALENDAR);
        }
        if (statsFragment == null) {
            statsFragment = new StatsFragment();
            tx.add(R.id.fragment_container, statsFragment, TAG_STATS);
        }

        activeFragment = resolveFragmentByTag(activeTag);
        for (Fragment f : new Fragment[]{todayFragment, upcomingFragment, calendarFragment, statsFragment}) {
            if (f == activeFragment) tx.show(f);
            else tx.hide(f);
        }
        tx.commit();

        bottomNavigation.setSelectedItemId(resolveNavId(activeFragment));
        updateFabVisibility();

        bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            Fragment target = null;
            if (itemId == R.id.nav_today) target = todayFragment;
            else if (itemId == R.id.nav_upcoming) target = upcomingFragment;
            else if (itemId == R.id.nav_calendar) target = calendarFragment;
            else if (itemId == R.id.nav_stats) target = statsFragment;

            if (target == null) return false;
            if (!suppressNavRefresh) {
                returnNavId = 0;
            }
            if (activeFragment != target) {
                fm.beginTransaction()
                        .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
                        .hide(activeFragment)
                        .show(target)
                        .commit();
                activeFragment = target;
                if (!suppressNavRefresh) {
                    refreshFragment(target);
                }
                updateFabVisibility();
            }
            return true;
        });

        bottomNavigation.setOnItemReselectedListener(item -> {
            if (activeFragment instanceof ScrollableTab) {
                ((ScrollableTab) activeFragment).scrollToTop();
            }
        });

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (returnNavId != 0 && returnNavId != resolveNavId(activeFragment) && bottomNavigation != null) {
                    int targetNav = returnNavId;
                    returnNavId = 0;
                    bottomNavigation.setSelectedItemId(targetNav);
                } else if (activeFragment != todayFragment && bottomNavigation != null) {
                    bottomNavigation.setSelectedItemId(R.id.nav_today);
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });

        fabAddTask.setOnClickListener(v -> {
            if (getSupportFragmentManager().findFragmentByTag("QuickAddBottomSheet") != null) return;
            String initialDate = (activeFragment == calendarFragment && calendarFragment != null)
                    ? calendarFragment.getSelectedDate()
                    : null;
            QuickAddBottomSheet.newInstance(initialDate)
                    .show(getSupportFragmentManager(), "QuickAddBottomSheet");
        });
    }

    // Chuyển sang tab tương ứng với mã menu điều hướng
    public void navigateToTab(int navId) {
        if (bottomNavigation != null) {
            bottomNavigation.setSelectedItemId(navId);
        }
    }

    // Chuyển tab bằng code và lưu lại tab để quay về
    private void switchTabProgrammatically(int targetNavId) {
        int currentNavId = resolveNavId(activeFragment);
        if (currentNavId != targetNavId) {
            returnNavId = currentNavId;
        }
        if (bottomNavigation != null) {
            suppressNavRefresh = true;
            try {
                bottomNavigation.setSelectedItemId(targetNavId);
            } finally {
                suppressNavRefresh = false;
            }
        }
    }

    // Mở tab Hôm nay và lọc theo mã danh mục
    public void openTodayWithCategoryCode(@Nullable String categoryCode) {
        switchTabProgrammatically(R.id.nav_today);
        if (todayFragment != null) {
            todayFragment.applyExternalCategoryCodeFilter(categoryCode);
        }
    }

    // Mở tab Hôm nay và lọc theo danh mục
    public void openTodayWithCategory(@Nullable Category category) {
        openTodayWithCategoryCode(category != null ? category.name() : null);
    }

    // Mở tab Hôm nay và chỉ hiển thị việc quá hạn
    public void openTodayOverdueOnly() {
        openTodayOverdueOnly(null);
    }

    // Mở tab Hôm nay lọc việc quá hạn theo khoảng thời gian
    public void openTodayOverdueOnly(@Nullable DatabaseHelper.StatsRange range) {
        switchTabProgrammatically(R.id.nav_today);
        if (todayFragment != null) {
            todayFragment.applyOverdueOnlyFilter(range);
        }
    }

    // Mở tab Sắp tới với bộ lọc danh mục và hoàn thành
    public void openUpcomingWithFilter(@Nullable String categoryCode, boolean hideCompletedOnly) {
        openUpcomingFromStats(categoryCode, hideCompletedOnly, false, DatabaseHelper.StatsRange.ALL);
    }

    // Mở tab Sắp tới từ màn hình thống kê kèm bộ lọc
    public void openUpcomingFromStats(@Nullable String categoryCode, boolean hideCompletedOnly,
                                      boolean completedOnly, @Nullable DatabaseHelper.StatsRange range) {
        switchTabProgrammatically(R.id.nav_upcoming);
        if (upcomingFragment != null) {
            upcomingFragment.applyStatsFilter(categoryCode, hideCompletedOnly, completedOnly, range);
        }
    }

    // Mở tab Lịch tại ngày chỉ định
    public void openCalendarForDate(@Nullable String dbDate) {
        switchTabProgrammatically(R.id.nav_calendar);
        if (calendarFragment != null) {
            calendarFragment.selectDate(dbDate);
        }
    }

    // Đăng ký broadcast receiver theo dõi thay đổi công việc
    @Override
    protected void onStart() {
        super.onStart();
        if (!taskStateReceiverRegistered) {
            ContextCompat.registerReceiver(
                    this,
                    taskStateReceiver,
                    new IntentFilter(ACTION_TASK_STATE_CHANGED),
                    ContextCompat.RECEIVER_NOT_EXPORTED
            );
            taskStateReceiverRegistered = true;
        }
    }

    // Hủy đăng ký broadcast receiver khi dừng activity
    @Override
    protected void onStop() {
        super.onStop();
        if (taskStateReceiverRegistered) {
            unregisterReceiver(taskStateReceiver);
            taskStateReceiverRegistered = false;
        }
    }

    // Tìm fragment tương ứng theo tag
    private Fragment resolveFragmentByTag(String tag) {
        if (TAG_UPCOMING.equals(tag)) return upcomingFragment;
        if (TAG_CALENDAR.equals(tag)) return calendarFragment;
        if (TAG_STATS.equals(tag)) return statsFragment;
        return todayFragment;
    }

    // Lấy ID menu điều hướng tương ứng với fragment
    private int resolveNavId(Fragment f) {
        if (f == upcomingFragment) return R.id.nav_upcoming;
        if (f == calendarFragment) return R.id.nav_calendar;
        if (f == statsFragment) return R.id.nav_stats;
        return R.id.nav_today;
    }

    // Làm mới dữ liệu của fragment đang hiển thị
    private void refreshFragment(Fragment target) {
        if (target == todayFragment) todayFragment.loadData();
        else if (target == upcomingFragment) upcomingFragment.loadData();
        else if (target == calendarFragment) calendarFragment.loadTimeline();
        else if (target == statsFragment) statsFragment.loadStats();
    }

    // Ẩn nút thêm mới ở tab thống kê và hiện ở tab khác
    private void updateFabVisibility() {
        if (activeFragment == statsFragment) {
            fabAddTask.hide();
        } else {
            fabAddTask.show();
        }
    }

    // Làm mới tab hiện tại sau khi lưu công việc mới
    @Override
    public void onTaskSaved() {
        if (activeFragment != null) {
            refreshFragment(activeFragment);
        }
    }

    // Lưu trạng thái tab đang mở và tab quay về
    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        String tag = TAG_TODAY;
        if (activeFragment == upcomingFragment) tag = TAG_UPCOMING;
        else if (activeFragment == calendarFragment) tag = TAG_CALENDAR;
        else if (activeFragment == statsFragment) tag = TAG_STATS;
        outState.putString(KEY_ACTIVE_TAG, tag);
        outState.putInt(KEY_RETURN_NAV_ID, returnNavId);
    }
}
