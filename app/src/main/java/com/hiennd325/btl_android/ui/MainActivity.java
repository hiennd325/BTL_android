package com.hiennd325.btl_android.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.hiennd325.btl_android.R;

public class MainActivity extends AppCompatActivity {

    private static final String TAG_TODAY = "TODAY";
    private static final String TAG_CALENDAR = "CALENDAR";
    private static final String KEY_ACTIVE_TAG = "ACTIVE_TAG";

    private BottomNavigationView bottomNavigation;
    private View fabAddTask;

    private TodayFragment todayFragment;
    private CalendarFragment calendarFragment;
    private Fragment activeFragment;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        bottomNavigation = findViewById(R.id.bottom_navigation);
        fabAddTask = findViewById(R.id.fab_add_task);

        String activeTag = TAG_TODAY;
        if (savedInstanceState != null) {
            activeTag = savedInstanceState.getString(KEY_ACTIVE_TAG, TAG_TODAY);
            todayFragment = (TodayFragment) getSupportFragmentManager().findFragmentByTag(TAG_TODAY);
            calendarFragment = (CalendarFragment) getSupportFragmentManager().findFragmentByTag(TAG_CALENDAR);
        }

        if (todayFragment == null && calendarFragment == null) {
            todayFragment = new TodayFragment();
            calendarFragment = new CalendarFragment();
            activeFragment = todayFragment;

            // Add both fragments and hide calendar initially
            getSupportFragmentManager().beginTransaction()
                    .add(R.id.fragment_container, calendarFragment, TAG_CALENDAR)
                    .hide(calendarFragment)
                    .add(R.id.fragment_container, todayFragment, TAG_TODAY)
                    .commit();
        } else {
            if (todayFragment == null) {
                todayFragment = new TodayFragment();
                getSupportFragmentManager().beginTransaction()
                        .add(R.id.fragment_container, todayFragment, TAG_TODAY)
                        .commit();
            }
            if (calendarFragment == null) {
                calendarFragment = new CalendarFragment();
                getSupportFragmentManager().beginTransaction()
                        .add(R.id.fragment_container, calendarFragment, TAG_CALENDAR)
                        .commit();
            }
            activeFragment = TAG_CALENDAR.equals(activeTag) ? calendarFragment : todayFragment;
            Fragment inactiveFragment = (activeFragment == calendarFragment) ? todayFragment : calendarFragment;
            getSupportFragmentManager().beginTransaction()
                    .hide(inactiveFragment)
                    .show(activeFragment)
                    .commit();
            bottomNavigation.setSelectedItemId(activeFragment == calendarFragment ? R.id.nav_calendar : R.id.nav_today);
        }

        bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_today) {
                if (activeFragment != todayFragment) {
                    getSupportFragmentManager().beginTransaction()
                            .hide(activeFragment)
                            .show(todayFragment)
                            .commit();
                    activeFragment = todayFragment;
                    todayFragment.loadData();
                }
                return true;
            } else if (itemId == R.id.nav_calendar) {
                if (activeFragment != calendarFragment) {
                    getSupportFragmentManager().beginTransaction()
                            .hide(activeFragment)
                            .show(calendarFragment)
                            .commit();
                    activeFragment = calendarFragment;
                    calendarFragment.loadTimeline();
                }
                return true;
            }
            return false;
        });

        // FAB (+) opens Add Task
        fabAddTask.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, TaskDetailActivity.class);
            if (activeFragment == calendarFragment && calendarFragment != null) {
                String selectedDate = calendarFragment.getSelectedDate();
                if (selectedDate != null) {
                    intent.putExtra(TaskDetailActivity.EXTRA_INITIAL_DATE, selectedDate);
                }
            }
            startActivity(intent);
        });
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(KEY_ACTIVE_TAG, activeFragment == calendarFragment ? TAG_CALENDAR : TAG_TODAY);
    }
}
