package com.habitforest.mvp;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.HashSet;
import java.util.Collections;
import java.util.List;
import java.util.Set;

final class ReminderScheduler {
    static final String ACTION_REMINDER = "com.habitforest.mvp.REMINDER";
    static final String EXTRA_HABIT_ID = "habit_id";
    static final String EXTRA_TYPE = "type";
    static final String TYPE_CUSTOM = "custom";
    static final String TYPE_DEADLINE = "deadline";
    static final String TYPE_RESUME = "resume";
    private static final String PREFS = "habit_forest_scheduled_reminders";
    private static final String KEYS = "keys";

    private ReminderScheduler() { }

    static void scheduleAll(Context context, List<Habit> habits) {
        AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarms == null) return;
        SharedPreferences preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        Set<String> previous = preferences.getStringSet(KEYS, Collections.emptySet());
        for (String key : previous) alarms.cancel(pendingIntent(context, key, "", ""));

        Set<String> scheduled = new HashSet<>();
        ZonedDateTime now = ZonedDateTime.now();
        for (Habit habit : habits) {
            if (!habit.hasActiveTree()) continue;
            LocalDate today = now.toLocalDate();
            if (habit.isPaused(today)) {
                LocalDate resumeDate = habit.pausedUntilDate().plusDays(1);
                String key = habit.id + "|" + TYPE_RESUME;
                schedule(alarms, context, key, habit.id, TYPE_RESUME,
                        at(resumeDate, LocalTime.of(0, 5)));
                scheduled.add(key);
                continue;
            }
            boolean completed = habit.wateredOn(today) || habit.isWaitingForPeriodStart(today);
            for (String raw : habit.reminderTimes) {
                try {
                    LocalTime time = LocalTime.parse(raw);
                    ZonedDateTime trigger = nextCustomTrigger(habit, now, time, completed);
                    String key = habit.id + "|" + TYPE_CUSTOM + "|" + raw;
                    schedule(alarms, context, key, habit.id, TYPE_CUSTOM, trigger);
                    scheduled.add(key);
                } catch (Exception ignored) { }
            }
            if (habit.deadlineReminder) {
                ZonedDateTime trigger = nextDeadlineTrigger(habit, now, completed);
                String key = habit.id + "|" + TYPE_DEADLINE;
                schedule(alarms, context, key, habit.id, TYPE_DEADLINE, trigger);
                scheduled.add(key);
            }
        }
        preferences.edit().putStringSet(KEYS, scheduled).apply();
    }

    private static ZonedDateTime nextCustomTrigger(Habit habit, ZonedDateTime now,
                                                    LocalTime time, boolean completed) {
        LocalDate today = now.toLocalDate();
        LocalDate candidateDate = completed ? habit.nextPeriodStart(today) : today;
        ZonedDateTime candidate = at(candidateDate, time);
        if (!candidate.isAfter(now)) candidate = at(candidateDate.plusDays(1), time);
        if (!completed && candidate.toLocalDate().isAfter(habit.currentPeriodEnd(today))) {
            candidate = at(habit.nextPeriodStart(today), time);
        }
        return candidate;
    }

    private static ZonedDateTime nextDeadlineTrigger(Habit habit, ZonedDateTime now, boolean completed) {
        LocalDate today = now.toLocalDate();
        LocalDate end = completed
                ? habit.nextPeriodStart(today).plusDays(habit.periodDays - 1L)
                : habit.currentPeriodEnd(today);
        ZonedDateTime candidate = at(end, LocalTime.of(18, 0));
        if (!completed && !candidate.isAfter(now)) return now.plusMinutes(1);
        return candidate;
    }

    private static ZonedDateTime at(LocalDate date, LocalTime time) {
        return LocalDateTime.of(date, time).atZone(ZoneId.systemDefault());
    }

    private static void schedule(AlarmManager alarms, Context context, String key,
                                 String habitId, String type, ZonedDateTime trigger) {
        PendingIntent intent = pendingIntent(context, key, habitId, type);
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger.toInstant().toEpochMilli(), intent);
    }

    private static PendingIntent pendingIntent(Context context, String key, String habitId, String type) {
        Intent intent = new Intent(context, ReminderReceiver.class);
        intent.setAction(ACTION_REMINDER);
        intent.setData(Uri.parse("habitforest://reminder/" + Integer.toUnsignedString(key.hashCode())));
        intent.putExtra(EXTRA_HABIT_ID, habitId);
        intent.putExtra(EXTRA_TYPE, type);
        return PendingIntent.getBroadcast(context, key.hashCode(), intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
