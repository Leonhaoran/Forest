package com.habitforest.mvp;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

final class HabitStore {
    static final String NORMAL_PREFS = "habit_forest_data";
    static final String DEVELOPER_PREFS = "habit_forest_developer_data";
    private static final String KEY = "habits";
    private final SharedPreferences preferences;

    HabitStore(Context context) {
        this(context, NORMAL_PREFS);
    }

    HabitStore(Context context, String preferencesName) {
        preferences = context.getSharedPreferences(preferencesName, Context.MODE_PRIVATE);
    }

    List<Habit> load() {
        List<Habit> habits = new ArrayList<>();
        String raw = preferences.getString(KEY, "[]");
        try {
            JSONArray array = new JSONArray(raw);
            for (int i = 0; i < array.length(); i++) {
                JSONObject object = array.optJSONObject(i);
                if (object != null) habits.add(Habit.fromJson(object));
            }
        } catch (Exception ignored) {
            preferences.edit().remove(KEY).apply();
        }
        return habits;
    }

    void save(List<Habit> habits) {
        JSONArray array = new JSONArray();
        for (Habit habit : habits) {
            try {
                array.put(habit.toJson());
            } catch (Exception ignored) { }
        }
        preferences.edit().putString(KEY, array.toString()).apply();
    }

    void clear() {
        preferences.edit().remove(KEY).apply();
    }
}
