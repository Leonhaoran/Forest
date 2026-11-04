package com.habitforest.mvp;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import java.util.List;

public final class ReminderBootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        HabitStore store = new HabitStore(context, HabitStore.NORMAL_PREFS);
        List<Habit> habits = store.load();
        ReminderScheduler.scheduleAll(context, habits);
        TodoStore todoStore = new TodoStore(context, TodoStore.NORMAL_PREFS);
        TodoReminderScheduler.scheduleAll(context, todoStore.load());
    }
}
