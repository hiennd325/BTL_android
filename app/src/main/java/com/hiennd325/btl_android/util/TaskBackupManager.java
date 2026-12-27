package com.hiennd325.btl_android.util;

import android.content.ContentResolver;
import android.net.Uri;

import com.hiennd325.btl_android.database.DatabaseHelper;
import com.hiennd325.btl_android.model.Category;
import com.hiennd325.btl_android.model.CategoryItem;
import com.hiennd325.btl_android.model.Priority;
import com.hiennd325.btl_android.model.RepeatRule;
import com.hiennd325.btl_android.model.Subtask;
import com.hiennd325.btl_android.model.TagItem;
import com.hiennd325.btl_android.model.Task;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public final class TaskBackupManager {

    public static final int BACKUP_VERSION = 3;
    private static final int MAX_BACKUP_BYTES = 5 * 1024 * 1024;

    public static class BackupSettings {
        public final int themeMode;
        public final int reminderLeadMinutes;
        public final boolean quietHoursEnabled;
        public final int quietStartMinutes;
        public final int quietEndMinutes;

        // Khởi tạo dữ liệu cài đặt đưa vào bản sao lưu
        public BackupSettings(int themeMode, int reminderLeadMinutes,
                              boolean quietHoursEnabled, int quietStartMinutes, int quietEndMinutes) {
            this.themeMode = themeMode;
            this.reminderLeadMinutes = reminderLeadMinutes;
            this.quietHoursEnabled = quietHoursEnabled;
            this.quietStartMinutes = quietStartMinutes;
            this.quietEndMinutes = quietEndMinutes;
        }
    }

    public static class BackupPayload {
        public final List<CategoryItem> categories;
        public final List<TagItem> tags;
        public final List<Task> tasks;
        public final BackupSettings settings;

        // Khởi tạo dữ liệu sao lưu không kèm cài đặt
        public BackupPayload(List<CategoryItem> categories, List<TagItem> tags, List<Task> tasks) {
            this(categories, tags, tasks, null);
        }

        // Khởi tạo dữ liệu sao lưu đầy đủ
        public BackupPayload(List<CategoryItem> categories, List<TagItem> tags,
                             List<Task> tasks, BackupSettings settings) {
            this.categories = categories != null ? categories : new ArrayList<>();
            this.tags = tags != null ? tags : new ArrayList<>();
            this.tasks = tasks != null ? tasks : new ArrayList<>();
            this.settings = settings;
        }
    }

    // Ngăn khởi tạo trực tiếp lớp quản lý sao lưu
    private TaskBackupManager() {}

    // Chuyển danh sách công việc thành chuỗi JSON
    public static String serializeTasksToJson(List<Task> tasks) throws JSONException {
        return serializeBackupToJson(null, null, tasks, null);
    }

    // Xuất danh mục, thẻ và công việc ra JSON
    public static String serializeBackupToJson(List<CategoryItem> categories, List<TagItem> tags,
                                               List<Task> tasks) throws JSONException {
        return serializeBackupToJson(categories, tags, tasks, null);
    }

    // Xuất toàn bộ dữ liệu và cài đặt ra JSON
    public static String serializeBackupToJson(List<CategoryItem> categories, List<TagItem> tags,
                                               List<Task> tasks, BackupSettings settings) throws JSONException {
        JSONObject root = new JSONObject()
                .put("version", BACKUP_VERSION)
                .put("exportedAt", DateUtils.formatDbDate(new Date()));

        if (settings != null) {
            root.put("settings", new JSONObject()
                    .put("themeMode", settings.themeMode)
                    .put("reminderLeadMinutes", settings.reminderLeadMinutes)
                    .put("quietHoursEnabled", settings.quietHoursEnabled)
                    .put("quietStartMinutes", settings.quietStartMinutes)
                    .put("quietEndMinutes", settings.quietEndMinutes));
        }

        if (categories != null && !categories.isEmpty()) {
            JSONArray catArr = new JSONArray();
            for (CategoryItem c : categories) {
                if (c == null || c.getName().trim().isEmpty()) continue;
                catArr.put(new JSONObject()
                        .put("code", c.getCode())
                        .put("name", c.getName())
                        .put("colorHex", c.getColorHex())
                        .put("iconKey", c.getIconKey())
                        .put("isDefault", c.isDefault())
                        .put("sortOrder", c.getSortOrder()));
            }
            root.put("categories", catArr);
        }

        if (tags != null && !tags.isEmpty()) {
            JSONArray tagArr = new JSONArray();
            for (TagItem tg : tags) {
                if (tg == null || tg.getName().trim().isEmpty()) continue;
                tagArr.put(new JSONObject()
                        .put("name", tg.getName())
                        .put("colorHex", tg.getColorHex()));
            }
            root.put("tags", tagArr);
        }

        JSONArray arr = new JSONArray();
        if (tasks != null) {
            for (Task t : tasks) {
                if (t == null || t.getTitle() == null || t.getTitle().trim().isEmpty()) continue;
                JSONArray subs = new JSONArray();
                if (t.getSubtasks() != null) {
                    for (Subtask s : t.getSubtasks()) {
                        if (s != null && s.getTitle() != null && !s.getTitle().trim().isEmpty()) {
                            subs.put(new JSONObject().put("title", s.getTitle().trim()).put("isCompleted", s.isCompleted()));
                        }
                    }
                }
                String dateStr = t.hasDate() ? t.getDate().trim() : "";
                arr.put(new JSONObject()
                        .put("title", t.getTitle().trim())
                        .put("category", t.getCategoryCode())
                        .put("date", dateStr)
                        .put("startHour", t.getStartHour())
                        .put("startMinute", t.getStartMinute())
                        .put("durationHours", t.getDurationHours())
                        .put("durationMinutes", t.getDurationMinutes())
                        .put("reminderLeadMinutes", t.getReminderLeadMinutes())
                        .put("isCompleted", t.isCompleted())
                        .put("priority", t.getPriority().getLevel())
                        .put("notes", t.getNotes())
                        .put("repeatRule", t.getRepeatRule().name())
                        .put("tags", new JSONArray(t.getTags()))
                        .put("isArchived", t.isArchived())
                        .put("subtasks", subs));
            }
        }
        return root.put("tasks", arr).toString(2);
    }

    // Đọc danh sách công việc từ chuỗi JSON sao lưu
    public static List<Task> parseTasksFromJson(String json) throws JSONException {
        return parseBackupFromJson(json).tasks;
    }

    // Phân tích toàn bộ dữ liệu sao lưu từ chuỗi JSON
    public static BackupPayload parseBackupFromJson(String json) throws JSONException {
        if (json == null || json.trim().isEmpty()) throw new JSONException("Backup content is empty");
        JSONObject root = new JSONObject(json);
        int version = root.optInt("version", 1);
        if (version < 1 || version > BACKUP_VERSION) throw new JSONException("Unsupported backup version: " + version);
        Object rawTasks = root.opt("tasks");
        if (!(rawTasks instanceof JSONArray)) throw new JSONException("Missing tasks array in backup");

        List<CategoryItem> categories = new ArrayList<>();
        JSONArray catArr = root.optJSONArray("categories");
        if (catArr != null) {
            for (int i = 0; i < catArr.length(); i++) {
                JSONObject co = catArr.optJSONObject(i);
                if (co == null) continue;
                String name = optStr(co, "name", "").trim();
                String code = optStr(co, "code", "").trim();
                if (name.isEmpty() || code.isEmpty()) continue;
                categories.add(new CategoryItem(
                        -1, code, name,
                        optStr(co, "colorHex", CategoryItem.DEFAULT_COLOR_OTHERS),
                        optStr(co, "iconKey", CategoryItem.ICON_FOLDER),
                        co.optBoolean("isDefault", false),
                        co.optInt("sortOrder", i)
                ));
            }
        }

        List<TagItem> tags = new ArrayList<>();
        JSONArray tagArr = root.optJSONArray("tags");
        if (tagArr != null) {
            for (int i = 0; i < tagArr.length(); i++) {
                JSONObject to = tagArr.optJSONObject(i);
                if (to == null) continue;
                String name = optStr(to, "name", "").trim();
                if (name.isEmpty()) continue;
                tags.add(new TagItem(-1, name, optStr(to, "colorHex", TagItem.DEFAULT_COLOR_HEX)));
            }
        }

        BackupSettings settings = null;
        JSONObject settingsObj = root.optJSONObject("settings");
        if (settingsObj != null) {
            settings = new BackupSettings(
                    settingsObj.optInt("themeMode", androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM),
                    AppPreferences.normalizeLeadMinutes(settingsObj.optInt("reminderLeadMinutes", AppPreferences.DEFAULT_REMINDER_LEAD_MINUTES)),
                    settingsObj.optBoolean("quietHoursEnabled", AppPreferences.DEFAULT_QUIET_HOURS_ENABLED),
                    AppPreferences.normalizeQuietMinutes(settingsObj.optInt("quietStartMinutes", AppPreferences.DEFAULT_QUIET_START_MINUTES)),
                    AppPreferences.normalizeQuietMinutes(settingsObj.optInt("quietEndMinutes", AppPreferences.DEFAULT_QUIET_END_MINUTES))
            );
        }

        JSONArray arr = (JSONArray) rawTasks;
        String fallbackDate = DateUtils.formatDbDate(new Date());
        List<Task> result = new ArrayList<>();

        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            String title = optStr(o, "title", "").trim();
            if (title.isEmpty()) continue;

            String rawDate = optStr(o, "date", version >= 3 ? "" : fallbackDate).trim();
            String dateStr;
            if (rawDate.isEmpty() && version >= 3) {
                dateStr = null;
            } else {
                Date parsedDate = DateUtils.parseDbDate(rawDate);
                dateStr = parsedDate != null ? DateUtils.formatDbDate(parsedDate) : fallbackDate;
            }
            int startHour = o.optInt("startHour", -1);
            if (startHour < 0 || startHour > 23) startHour = -1;
            int startMinute = Math.max(0, Math.min(59, o.optInt("startMinute", 0)));
            int legacyDurationHours = Math.max(1, Math.min(12, o.optInt("durationHours", 1)));
            int durationMinutes = o.has("durationMinutes")
                    ? Math.max(Task.MIN_DURATION_MINUTES, Math.min(Task.MAX_DURATION_MINUTES, o.optInt("durationMinutes", legacyDurationHours * 60)))
                    : legacyDurationHours * 60;
            int reminderLead = o.optInt("reminderLeadMinutes", Task.REMINDER_USE_DEFAULT);

            Object rawPri = o.opt("priority");
            Priority pri = rawPri instanceof Number ? Priority.fromLevel(((Number) rawPri).intValue())
                    : rawPri instanceof String ? Priority.fromString((String) rawPri) : Priority.NONE;

            String catCode = optStr(o, "category", Category.OTHERS.name());
            Task task = new Task(-1, title, Category.fromString(catCode),
                    dateStr, startHour, legacyDurationHours, o.optBoolean("isCompleted", false));
            task.setStartMinute(startMinute);
            task.setDurationMinutes(durationMinutes);
            task.setReminderLeadMinutes(reminderLead);
            task.setCategoryCode(catCode);
            task.setPriority(pri);
            task.setNotes(optStr(o, "notes", ""));
            task.setRepeatRule(RepeatRule.fromString(optStr(o, "repeatRule", RepeatRule.NONE.name())));
            task.setTags(parseBackupTags(o.opt("tags")));
            task.setArchived(o.optBoolean("isArchived", false));

            List<Subtask> subs = new ArrayList<>();
            JSONArray subArr = o.optJSONArray("subtasks");
            if (subArr != null) {
                for (int j = 0; j < subArr.length(); j++) {
                    JSONObject so = subArr.optJSONObject(j);
                    String subTitle = so != null ? optStr(so, "title", "").trim() : "";
                    if (!subTitle.isEmpty()) subs.add(new Subtask(-1, -1, subTitle, so.optBoolean("isCompleted", false)));
                }
            }
            task.setSubtasks(subs);
            result.add(task);
        }
        return new BackupPayload(categories, tags, result, settings);
    }

    // Chuyển dữ liệu thẻ từ JSON thành danh sách chuỗi
    private static List<String> parseBackupTags(Object rawTags) {
        List<String> out = new ArrayList<>();
        if (rawTags instanceof JSONArray) {
            JSONArray arr = (JSONArray) rawTags;
            for (int i = 0; i < arr.length(); i++) {
                Object item = arr.opt(i);
                if (item instanceof String) out.add((String) item);
            }
        } else if (rawTags instanceof String) {
            for (String part : ((String) rawTags).split(",")) {
                if (part != null) out.add(part);
            }
        }
        return DatabaseHelper.parseTags(DatabaseHelper.serializeTags(out));
    }

    // Đọc chuỗi từ JSONObject với giá trị mặc định an toàn
    private static String optStr(JSONObject o, String key, String fallback) {
        if (o == null || o.isNull(key)) return fallback;
        Object v = o.opt(key);
        return v instanceof String ? (String) v : fallback;
    }

    // Ghi chuỗi UTF-8 vào Uri thông qua ContentResolver
    public static void writeStringToUri(ContentResolver resolver, Uri uri, String content) throws IOException {
        if (resolver == null || uri == null) throw new IOException("Invalid output destination");
        if (content == null) content = "";
        byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
        try (OutputStream os = resolver.openOutputStream(uri, "wt")) {
            if (os == null) throw new IOException("Unable to open output stream");
            os.write(bytes);
            os.flush();
            return;
        } catch (IllegalArgumentException | UnsupportedOperationException ignored) {}
        try (OutputStream os = resolver.openOutputStream(uri)) {
            if (os == null) throw new IOException("Unable to open output stream");
            os.write(bytes);
            os.flush();
        }
    }

    // Đọc nội dung tệp văn bản từ Uri có giới hạn dung lượng
    public static String readStringFromUri(ContentResolver resolver, Uri uri) throws IOException {
        if (resolver == null || uri == null) throw new IOException("Invalid input source");
        try (InputStream is = resolver.openInputStream(uri)) {
            if (is == null) throw new IOException("Unable to open input stream");
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int total = 0, read;
            while ((read = is.read(buf)) != -1) {
                if ((total += read) > MAX_BACKUP_BYTES) throw new IOException("Backup file exceeds maximum allowed size");
                out.write(buf, 0, read);
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }
}
