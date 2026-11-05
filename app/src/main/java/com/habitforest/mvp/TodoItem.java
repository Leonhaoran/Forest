package com.habitforest.mvp;

import org.json.JSONObject;

import java.time.LocalDate;
import java.util.UUID;

final class TodoItem {
    final String id;
    String title;
    LocalDate date;
    boolean completed;
    String reminderTime;
    String completedAt;
    int order;

    TodoItem(String title, LocalDate date, String reminderTime) {
        this(UUID.randomUUID().toString(), title, date, false, reminderTime, "", -1);
    }

    private TodoItem(String id, String title, LocalDate date, boolean completed,
                     String reminderTime, String completedAt, int order) {
        this.id = id;
        this.title = title;
        this.date = date;
        this.completed = completed;
        this.reminderTime = reminderTime == null ? "" : reminderTime;
        this.completedAt = completedAt == null ? "" : completedAt;
        this.order = order;
    }

    JSONObject toJson() throws Exception {
        JSONObject object = new JSONObject();
        object.put("id", id);
        object.put("title", title);
        object.put("date", date.toString());
        object.put("completed", completed);
        object.put("reminderTime", reminderTime);
        object.put("completedAt", completedAt);
        object.put("order", order);
        return object;
    }

    static TodoItem fromJson(JSONObject object) {
        try {
            String title = object.optString("title", "").trim();
            if (title.isEmpty()) return null;
            return new TodoItem(
                    object.optString("id", UUID.randomUUID().toString()),
                    title,
                    LocalDate.parse(object.optString("date")),
                    object.optBoolean("completed", false),
                    object.optString("reminderTime", ""),
                    object.optString("completedAt", ""),
                    object.has("order") ? object.optInt("order", -1) : -1);
        } catch (Exception ignored) {
            return null;
        }
    }
}
