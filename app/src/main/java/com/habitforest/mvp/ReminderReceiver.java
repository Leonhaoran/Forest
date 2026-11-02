package com.habitforest.mvp;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Build;

import java.time.LocalDate;
import java.util.List;

public final class ReminderReceiver extends BroadcastReceiver {
    private static final String CHANNEL_ID = "habit_care";

    @Override
    public void onReceive(Context context, Intent intent) {
        HabitStore store = new HabitStore(context, HabitStore.NORMAL_PREFS);
        List<Habit> habits = store.load();
        LocalDate today = LocalDate.now();
        boolean changed = false;
        for (Habit habit : habits) changed |= habit.evaluate(today);
        if (changed) store.save(habits);

        String habitId = intent.getStringExtra(ReminderScheduler.EXTRA_HABIT_ID);
        String type = intent.getStringExtra(ReminderScheduler.EXTRA_TYPE);
        Habit target = null;
        for (Habit habit : habits) if (habit.id.equals(habitId)) { target = habit; break; }
        if (target != null && target.hasActiveTree() && !target.isPaused(today)
                && !target.isWaitingForPeriodStart(today) && !target.wateredOn(today)
                && !ReminderScheduler.TYPE_RESUME.equals(type)) {
            int remaining = Math.max(0, target.targetCount - target.periodProgress(today));
            if (target.mode == Habit.Mode.DESERT) {
                if (ReminderScheduler.TYPE_DEADLINE.equals(type)) {
                    notify(context, target, "干燥周期即将完成",
                            "“" + target.name + "”今天截止，继续保持不浇水即可让植物成长。", 1);
                } else {
                    notify(context, target, "继续保持干燥",
                            "“" + target.name + "”状态良好，无需浇水。", 0);
                }
            } else if (ReminderScheduler.TYPE_DEADLINE.equals(type)) {
                notify(context, target, "周期即将结束",
                        "“" + target.name + "”今天截止，还差 " + remaining + " 次完成。", 1);
            } else {
                notify(context, target, "该照顾小树了",
                        "“" + target.name + "”本周期还差 " + remaining + " 次完成。", 0);
            }
        }
        ReminderScheduler.scheduleAll(context, habits);
    }

    private void notify(Context context, Habit habit, String title, String message, int suffix) {
        if (Build.VERSION.SDK_INT >= 33
                && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return;
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null || !manager.areNotificationsEnabled()) return;
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID, "习惯提醒", NotificationManager.IMPORTANCE_DEFAULT);
        channel.setDescription("习惯照顾与周期截止提醒");
        manager.createNotificationChannel(channel);

        Intent open = new Intent(context, MainActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        open.putExtra(ReminderScheduler.EXTRA_HABIT_ID, habit.id);
        PendingIntent content = PendingIntent.getActivity(context, habit.id.hashCode(), open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification notification = new Notification.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setColor(Color.rgb(43, 100, 70))
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(new Notification.BigTextStyle().bigText(message))
                .setContentIntent(content)
                .setAutoCancel(true)
                .build();
        manager.notify(habit.id.hashCode() * 3 + suffix, notification);
    }
}
