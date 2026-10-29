package com.habitforest.mvp;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputFilter;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public final class MainActivity extends Activity {
    private static final int MAX_HABITS = 3;
    private final List<Habit> habits = new ArrayList<>();
    private HabitStore store;
    private LinearLayout content;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Window window = getWindow();
        window.setStatusBarColor(Color.rgb(245, 241, 232));
        window.setNavigationBarColor(Color.rgb(245, 241, 232));
        window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        store = new HabitStore(this);
        habits.addAll(store.load());
        render();
    }

    private void render() {
        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        scrollView.setBackgroundColor(Color.rgb(245, 241, 232));

        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(20), dp(24), dp(20), dp(40));
        scrollView.addView(content, new ScrollView.LayoutParams(-1, -2));

        TextView eyebrow = text("HABIT FOREST · MVP", 12, Color.rgb(77, 112, 89), true);
        eyebrow.setLetterSpacing(.12f);
        content.addView(eyebrow);

        TextView title = text("把坚持，种成一片森林", 29, Color.rgb(34, 59, 45), true);
        add(content, title, -1, -2, 0, 8, 0, 4);

        TextView subtitle = text("每天浇一次水，看看你的习惯慢慢长大。", 15, Color.rgb(99, 107, 94), false);
        add(content, subtitle, -1, -2, 0, 0, 0, 22);

        add(content, summaryCard(), -1, -2, 0, 0, 0, 6);

        if (habits.isEmpty()) {
            add(content, emptyState(), -1, -2, 0, 14, 0, 0);
        } else {
            for (Habit habit : habits) {
                add(content, habitCard(habit), -1, -2, 0, 14, 0, 0);
            }
        }

        Button addButton = actionButton(habits.size() >= MAX_HABITS ? "已种满 3 棵树" : "+  种下一棵新树", true);
        addButton.setEnabled(habits.size() < MAX_HABITS);
        addButton.setAlpha(habits.size() < MAX_HABITS ? 1f : .45f);
        addButton.setOnClickListener(v -> showCreateDialog());
        add(content, addButton, -1, dp(52), 0, 20, 0, 0);

        setContentView(scrollView);
    }

    private View summaryCard() {
        LinearLayout card = columnCard(Color.rgb(43, 89, 65));
        card.setPadding(dp(18), dp(18), dp(18), dp(18));

        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView count = text(habits.size() + " / " + MAX_HABITS, 26, Color.WHITE, true);
        row.addView(count, new LinearLayout.LayoutParams(0, -2, 1));
        TextView label = chip("我的习惯森林", Color.rgb(220, 239, 225), Color.rgb(43, 89, 65));
        row.addView(label);
        card.addView(row);

        long watered = habits.stream().filter(Habit::wateredToday).count();
        TextView detail = text(habits.isEmpty() ? "先从一件想坚持的小事开始" : "今天已经照顾了 " + watered + " 棵树", 14, Color.rgb(218, 231, 221), false);
        add(card, detail, -1, -2, 0, 10, 0, 0);
        return card;
    }

    private View emptyState() {
        LinearLayout empty = columnCard(Color.WHITE);
        empty.setGravity(Gravity.CENTER_HORIZONTAL);
        empty.setPadding(dp(24), dp(35), dp(24), dp(32));
        TextView icon = text("◌", 58, Color.rgb(93, 139, 106), false);
        empty.addView(icon);
        TextView title = text("这里还没有树", 20, Color.rgb(42, 62, 49), true);
        empty.addView(title);
        TextView body = text("创建一个习惯，它会从种子开始生长。", 14, Color.rgb(105, 112, 102), false);
        body.setGravity(Gravity.CENTER);
        add(empty, body, -1, -2, 0, 8, 0, 4);
        return empty;
    }

    private View habitCard(Habit habit) {
        LinearLayout card = columnCard(Color.WHITE);
        card.setPadding(dp(17), dp(16), dp(17), dp(17));
        card.setOnLongClickListener(v -> {
            confirmDelete(habit);
            return true;
        });

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout names = new LinearLayout(this);
        names.setOrientation(LinearLayout.VERTICAL);
        TextView name = text(habit.name, 20, Color.rgb(38, 57, 46), true);
        TextView stage = text("第 " + (habit.stage() + 1) + " 阶段 · " + Habit.STAGE_NAMES[habit.stage()], 13, Color.rgb(112, 118, 108), false);
        names.addView(name);
        names.addView(stage);
        header.addView(names, new LinearLayout.LayoutParams(0, -2, 1));
        int[] healthColors = healthColors(habit.health());
        header.addView(chip(habit.health().label, healthColors[0], healthColors[1]));
        card.addView(header);

        TreeView tree = new TreeView(this, habit);
        add(card, tree, -1, dp(190), 0, 4, 0, 0);

        TextView progress;
        if (habit.stage() == Habit.STAGE_THRESHOLDS.length - 1) {
            progress = text("已经成长到最高阶段 · 累计浇水 " + habit.waterCount + " 次", 13, Color.rgb(96, 104, 94), false);
        } else {
            int remaining = habit.nextStageTarget() - habit.waterCount;
            progress = text("再浇水 " + remaining + " 次进入下一阶段", 13, Color.rgb(96, 104, 94), false);
        }
        progress.setGravity(Gravity.CENTER);
        add(card, progress, -1, -2, 0, 0, 0, 12);

        Button water = actionButton(habit.wateredToday() ? "今天已经浇过水 ✓" : "浇水", false);
        water.setEnabled(!habit.wateredToday());
        water.setAlpha(habit.wateredToday() ? .55f : 1f);
        water.setOnClickListener(v -> {
            habit.water();
            store.save(habits);
            Toast.makeText(this, habit.health() == Habit.Health.RECOVERING ? "小树正在重新发芽" : "今天的水已经浇好", Toast.LENGTH_SHORT).show();
            render();
        });
        card.addView(water, new LinearLayout.LayoutParams(-1, dp(48)));

        TextView hint = text("长按卡片可以删除这个习惯", 11, Color.rgb(153, 156, 147), false);
        hint.setGravity(Gravity.CENTER);
        add(card, hint, -1, -2, 0, 9, 0, 0);
        return card;
    }

    private void showCreateDialog() {
        EditText input = new EditText(this);
        input.setHint("例如：每天阅读 20 分钟");
        input.setSingleLine(true);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(18)});
        int pad = dp(20);
        LinearLayout wrap = new LinearLayout(this);
        wrap.setPadding(pad, 0, pad, 0);
        wrap.addView(input, new LinearLayout.LayoutParams(-1, -2));

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("种下一棵新树")
                .setMessage("给你想培养的习惯起个名字")
                .setView(wrap)
                .setNegativeButton("取消", null)
                .setPositiveButton("创建", null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name = input.getText().toString().trim();
            if (name.isEmpty()) {
                input.setError("请输入习惯名称");
                return;
            }
            habits.add(new Habit(name));
            store.save(habits);
            dialog.dismiss();
            render();
        }));
        dialog.show();
        input.requestFocus();
    }

    private void confirmDelete(Habit habit) {
        new AlertDialog.Builder(this)
                .setTitle("移除“" + habit.name + "”？")
                .setMessage("这棵树和它的浇水记录会从本机删除。")
                .setNegativeButton("保留", null)
                .setPositiveButton("删除", (dialog, which) -> {
                    habits.remove(habit);
                    store.save(habits);
                    render();
                })
                .show();
    }

    private LinearLayout columnCard(int color) {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setBackground(rounded(color, 22));
        layout.setElevation(dp(2));
        return layout;
    }

    private Button actionButton(String label, boolean primary) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextSize(15);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setTextColor(primary ? Color.WHITE : Color.rgb(43, 100, 70));
        button.setAllCaps(false);
        button.setGravity(Gravity.CENTER);
        button.setBackground(rounded(primary ? Color.rgb(43, 100, 70) : Color.rgb(224, 241, 227), 15));
        button.setStateListAnimator(null);
        return button;
    }

    private TextView chip(String label, int background, int foreground) {
        TextView view = text(label, 12, foreground, true);
        view.setGravity(Gravity.CENTER);
        view.setPadding(dp(10), dp(6), dp(10), dp(6));
        view.setBackground(rounded(background, 99));
        return view;
    }

    private TextView text(String value, int sp, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(sp);
        view.setTextColor(color);
        view.setTypeface(Typeface.DEFAULT, bold ? Typeface.BOLD : Typeface.NORMAL);
        view.setLineSpacing(0, 1.18f);
        return view;
    }

    private GradientDrawable rounded(int color, int radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radiusDp));
        return drawable;
    }

    private int[] healthColors(Habit.Health health) {
        switch (health) {
            case HEALTHY: return new int[]{Color.rgb(220, 241, 225), Color.rgb(43, 108, 70)};
            case THIRSTY: return new int[]{Color.rgb(247, 232, 194), Color.rgb(140, 93, 27)};
            case DORMANT: return new int[]{Color.rgb(232, 226, 211), Color.rgb(111, 91, 62)};
            case RECOVERING: return new int[]{Color.rgb(220, 239, 231), Color.rgb(42, 119, 88)};
            case WITHERED: return new int[]{Color.rgb(231, 216, 204), Color.rgb(116, 75, 52)};
            default: return new int[]{Color.rgb(231, 237, 227), Color.rgb(82, 105, 88)};
        }
    }

    private void add(ViewGroup parent, View child, int width, int height, int left, int top, int right, int bottom) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(width, height);
        params.setMargins(dp(left), dp(top), dp(right), dp(bottom));
        parent.addView(child, params);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + .5f);
    }
}
