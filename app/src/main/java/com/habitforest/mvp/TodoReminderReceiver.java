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

import java.util.List;

public final class TodoReminderReceiver extends BroadcastReceiver {
    private static final String CHANNEL_ID = "leaf_notes";

    @Override public void onReceive(Context context, Intent intent) {
        TodoStore store = new TodoStore(context, TodoStore.NORMAL_PREFS);
        List<TodoItem> items = store.load();
        String id = intent.getStringExtra(TodoReminderScheduler.EXTRA_TODO_ID);
        TodoItem target = null;
        for (TodoItem item : items) if (item.id.equals(id)) { target = item; break; }
        if (target == null || target.completed) return;
        if (Build.VERSION.SDK_INT >= 33
                && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) return;
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null || !manager.areNotificationsEnabled()) return;
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID, "叶签提醒", NotificationManager.IMPORTANCE_DEFAULT);
        channel.setDescription("一次性待办叶签提醒");
        manager.createNotificationChannel(channel);

        Intent open = new Intent(context, MainActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        open.putExtra(TodoReminderScheduler.EXTRA_TODO_ID, target.id);
        open.putExtra(TodoReminderScheduler.EXTRA_TODO_DATE, target.date.toString());
        PendingIntent content = PendingIntent.getActivity(context, target.id.hashCode(), open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        String message = "“" + target.title + "”等待你完成。";
        Notification notification = new Notification.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setColor(Color.rgb(43, 100, 70))
                .setContentTitle("一片叶签正在提醒你")
                .setContentText(message)
                .setContentIntent(content)
                .setAutoCancel(true)
                .build();
        manager.notify(target.id.hashCode(), notification);
        TodoReminderScheduler.scheduleAll(context, items);
    }
}
