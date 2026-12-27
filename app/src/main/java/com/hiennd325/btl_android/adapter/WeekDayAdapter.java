package com.hiennd325.btl_android.adapter;

import android.content.Context;
import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.hiennd325.btl_android.R;
import com.hiennd325.btl_android.util.DateUtils;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class WeekDayAdapter extends RecyclerView.Adapter<WeekDayAdapter.DayViewHolder> {

    public static class DayItem {
        public String dayName;   // e.g. "THU"
        public String dayNumber; // e.g. "26"
        public String dateString;// e.g. "2026-12-26"
        public Date date;

        // Khởi tạo dữ liệu một ngày trên thanh tuần
        public DayItem(String dayName, String dayNumber, String dateString, Date date) {
            this.dayName = dayName;
            this.dayNumber = dayNumber;
            this.dateString = dateString;
            this.date = date;
        }
    }

    public interface OnDaySelectedListener {
        void onDaySelected(DayItem day);
    }

    private final Context context;
    private final List<DayItem> days = new ArrayList<>();
    private int selectedPosition = 0;
    private String todayDbDate;
    private final OnDaySelectedListener listener;

    // Khởi tạo adapter và sinh danh sách 14 ngày
    public WeekDayAdapter(Context context, OnDaySelectedListener listener) {
        this.context = context;
        this.listener = listener;
        generateWeekDays(new Date());
    }

    // Sinh 14 ngày tính từ trước ngày mốc 1 ngày
    private void generateWeekDays(Date anchorDate) {
        todayDbDate = DateUtils.formatDbDate(new Date());
        Calendar cal = Calendar.getInstance();
        if (anchorDate != null) {
            cal.setTime(anchorDate);
        }
        // Start 1 day before anchorDate
        cal.add(Calendar.DAY_OF_YEAR, -1);

        days.clear();
        for (int i = 0; i < 14; i++) {
            Date d = cal.getTime();
            days.add(new DayItem(
                    DateUtils.formatDayName(d).toUpperCase(Locale.getDefault()),
                    DateUtils.formatDayNumber(d),
                    DateUtils.formatDbDate(d),
                    d
            ));
            cal.add(Calendar.DAY_OF_YEAR, 1);
        }
        selectedPosition = 1; // Default to index 1 (anchorDate)
    }

    // Đặt lại ngày mốc và vẽ lại thanh ngày
    public void setAnchorDate(Date targetDate) {
        generateWeekDays(targetDate);
        notifyDataSetChanged();
    }

    // Chọn ngày nếu nằm trong danh sách đang hiển thị
    public int selectDateIfVisible(Date targetDate) {
        if (targetDate == null) return -1;
        String target = DateUtils.formatDbDate(targetDate);
        for (int i = 0; i < days.size(); i++) {
            if (target.equals(days.get(i).dateString)) {
                int previousPos = selectedPosition;
                selectedPosition = i;
                if (previousPos != selectedPosition) {
                    notifyItemChanged(previousPos);
                    notifyItemChanged(selectedPosition);
                }
                return i;
            }
        }
        return -1;
    }

    // Lấy ngày đang được chọn
    public DayItem getSelectedDay() {
        if (selectedPosition >= 0 && selectedPosition < days.size()) {
            return days.get(selectedPosition);
        }
        return null;
    }

    // Tạo ViewHolder cho một ô ngày
    @NonNull
    @Override
    public DayViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_week_day, parent, false);
        return new DayViewHolder(view);
    }

    // Gắn tên thứ, số ngày và xử lý nhấn chọn
    @Override
    public void onBindViewHolder(@NonNull DayViewHolder holder, int position) {
        DayItem item = days.get(position);
        boolean isSelected = (position == selectedPosition);
        boolean isToday = todayDbDate != null && DateUtils.formatDbDate(item.date).equals(todayDbDate);

        holder.tvDayName.setText(item.dayName);
        holder.tvDayNumber.setText(item.dayNumber);
        holder.itemView.setContentDescription(item.dayName + " " + item.dayNumber);

        if (isSelected) {
            holder.layoutDayBox.setBackgroundResource(R.drawable.bg_day_selected);
            holder.tvDayName.setTextColor(ContextCompat.getColor(context, R.color.text_black));
            holder.tvDayName.setTypeface(null, isToday ? Typeface.BOLD : Typeface.NORMAL);
            holder.tvDayNumber.setTextColor(ContextCompat.getColor(context, R.color.text_black));
            holder.tvDayNumber.setTypeface(null, Typeface.BOLD);
        } else {
            holder.layoutDayBox.setBackgroundResource(R.drawable.bg_day_normal);
            holder.tvDayName.setTextColor(ContextCompat.getColor(context, isToday ? R.color.action_link : R.color.text_gray));
            holder.tvDayName.setTypeface(null, isToday ? Typeface.BOLD : Typeface.NORMAL);
            holder.tvDayNumber.setTextColor(ContextCompat.getColor(context, isToday ? R.color.action_link : R.color.text_black));
            holder.tvDayNumber.setTypeface(null, Typeface.BOLD);
        }

        holder.itemView.setOnClickListener(v -> {
            int pos = holder.getAdapterPosition();
            if (pos == RecyclerView.NO_POSITION) return;
            int previousPos = selectedPosition;
            selectedPosition = pos;
            notifyItemChanged(previousPos);
            notifyItemChanged(selectedPosition);
            if (listener != null) {
                listener.onDaySelected(days.get(selectedPosition));
            }
        });
    }

    // Trả về số lượng ngày hiển thị
    @Override
    public int getItemCount() {
        return days.size();
    }

    static class DayViewHolder extends RecyclerView.ViewHolder {
        View layoutDayBox;
        TextView tvDayName;
        TextView tvDayNumber;

        // Ánh xạ view của ô ngày
        public DayViewHolder(@NonNull View itemView) {
            super(itemView);
            layoutDayBox = itemView.findViewById(R.id.layout_day_box);
            tvDayName = itemView.findViewById(R.id.tv_day_name);
            tvDayNumber = itemView.findViewById(R.id.tv_day_number);
        }
    }
}
