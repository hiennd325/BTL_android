package com.hiennd325.btl_android.util;

import android.content.ContentResolver;
import android.net.Uri;

import com.hiennd325.btl_android.database.DatabaseHelper;

import com.hiennd325.btl_android.model.Category;
import com.hiennd325.btl_android.model.Priority;
import com.hiennd325.btl_android.model.RepeatRule;
import com.hiennd325.btl_android.model.Subtask;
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

    public static final int BACKUP_VERSION = 1;
    private static final int MAX_BACKUP_BYTES = 5 * 1024 * 1024;

    private TaskBackupManager() {}

    public static String serializeTasksToJson(List<Task> tasks) throws JSONException {
        JSONObject root = new JSONObject()
                .put("version", BACKUP_VERSION)
                .put("exportedAt", DateUtils.formatDbDate(new Date()));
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
                String dateStr = (t.getDate() != null && !t.getDate().trim().isEmpty())
                        ? t.getDate().trim()
                        : DateUtils.formatDbDate(new Date());
                arr.put(new JSONObject()
                        .put("title", t.getTitle().trim())
                        .put("category", t.getCategory().name())
                        .put("date", dateStr)
                        .put("startHour", t.getStartHour())
                        .put("durationHours", t.getDurationHours())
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

    public static List<Task> parseTasksFromJson(String json) throws JSONException {
        if (json == null || json.trim().isEmpty()) throw new JSONException("Backup content is empty");
        JSONObject root = new JSONObject(json);
        int version = root.optInt("version", BACKUP_VERSION);
        if (version < 1 || version > BACKUP_VERSION) throw new JSONException("Unsupported backup version: " + version);
        Object rawTasks = root.opt("tasks");
        if (!(rawTasks instanceof JSONArray)) throw new JSONException("Missing tasks array in backup");

        JSONArray arr = (JSONArray) rawTasks;
        String fallbackDate = DateUtils.formatDbDate(new Date());
        List<Task> result = new ArrayList<>();

        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            String title = optStr(o, "title", "").trim();
            if (title.isEmpty()) continue;

            Date parsedDate = DateUtils.parseDbDate(optStr(o, "date", fallbackDate).trim());
            String dateStr = parsedDate != null ? DateUtils.formatDbDate(parsedDate) : fallbackDate;
            int startHour = o.optInt("startHour", -1);
            if (startHour < 0 || startHour > 23) startHour = -1;
            int duration = Math.max(1, Math.min(4, o.optInt("durationHours", 1)));

            Object rawPri = o.opt("priority");
            Priority pri = rawPri instanceof Number ? Priority.fromLevel(((Number) rawPri).intValue())
                    : rawPri instanceof String ? Priority.fromString((String) rawPri) : Priority.NONE;

            Task task = new Task(-1, title, Category.fromString(optStr(o, "category", Category.OTHERS.name())),
                    dateStr, startHour, duration, o.optBoolean("isCompleted", false));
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
        return result;
    }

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

    private static String optStr(JSONObject o, String key, String fallback) {
        if (o == null || o.isNull(key)) return fallback;
        Object v = o.opt(key);
        return v instanceof String ? (String) v : fallback;
    }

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
