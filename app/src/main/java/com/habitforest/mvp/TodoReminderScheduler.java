package com.habitforest.mvp;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class TodoReminderScheduler {
    static final String EXTRA_TODO_ID = "todo_id";
    static final String EXTRA_TODO_DATE = "todo_date";
    private static final String PREFS = "habit_forest_scheduled_todos";
    private static final String KEYS = "keys";

    private TodoReminderScheduler() { }

    static void scheduleAll(Context context, List<TodoItem> items) {
        AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarms == null) return;
        SharedPreferences preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        Set<String> previous = preferences.getStringSet(KEYS, Collections.emptySet());
        for (String key : previous) alarms.cancel(pendingIntent(context, key, "", ""));

        Set<String> scheduled = new HashSet<>();
        long now = System.currentTimeMillis();
        for (TodoItem item : items) {
            if (item.completed || item.reminderTime.isEmpty()) continue;
            try {
                long trigger = LocalDateTime.of(item.date, LocalTime.parse(item.reminderTime))
                        .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
                if (trigger <= now) continue;
                String key = item.id + "|" + item.date + "|" + item.reminderTime;
                alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger,
                        pendingIntent(context, key, item.id, item.date.toString()));
                scheduled.add(key);
            } catch (Exception ignored) { }
        }
        preferences.edit().putStringSet(KEYS, scheduled).apply();
    }

    private static PendingIntent pendingIntent(Context context, String key, String id, String date) {
        Intent intent = new Intent(context, TodoReminderReceiver.class);
        intent.setData(Uri.parse("habitforest://todo/" + Integer.toUnsignedString(key.hashCode())));
        intent.putExtra(EXTRA_TODO_ID, id);
        intent.putExtra(EXTRA_TODO_DATE, date);
        return PendingIntent.getBroadcast(context, key.hashCode(), intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
