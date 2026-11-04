package com.habitforest.mvp;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

final class TodoStore {
    static final String NORMAL_PREFS = "habit_forest_todos";
    static final String DEVELOPER_PREFS = "habit_forest_developer_todos";
    private static final String KEY = "leaf_notes";
    private final SharedPreferences preferences;

    TodoStore(Context context, String preferencesName) {
        preferences = context.getSharedPreferences(preferencesName, Context.MODE_PRIVATE);
    }

    List<TodoItem> load() {
        List<TodoItem> items = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(preferences.getString(KEY, "[]"));
            for (int i = 0; i < array.length(); i++) {
                JSONObject object = array.optJSONObject(i);
                TodoItem item = object == null ? null : TodoItem.fromJson(object);
                if (item != null) items.add(item);
            }
        } catch (Exception ignored) { }
        return items;
    }

    void save(List<TodoItem> items) {
        JSONArray array = new JSONArray();
        for (TodoItem item : items) {
            try { array.put(item.toJson()); } catch (Exception ignored) { }
        }
        preferences.edit().putString(KEY, array.toString()).apply();
    }

    void clear() {
        preferences.edit().remove(KEY).apply();
    }
}
