package com.habitforest.mvp;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputFilter;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

public final class MainActivity extends Activity {
    private static final int MAX_HABITS = 3;
    private static final int BG = Color.rgb(245, 241, 232);
    private static final int SURFACE = Color.WHITE;
    private static final int TEXT = Color.rgb(38, 58, 46);
    private static final int MUTED = Color.rgb(110, 119, 110);
    private static final int GREEN = Color.rgb(43, 100, 70);
    private static final int SOFT_GREEN = Color.rgb(226, 239, 228);
    private static final int DANGER = Color.rgb(153, 73, 61);

    private final List<Habit> habits = new ArrayList<>();
    private HabitStore store;
    private Page page = Page.TODAY;
    private Habit activeHabit;

    private enum Page { TODAY, FOREST, HISTORY, CREATE, DETAIL, EDIT, SETTINGS }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Window window = getWindow();
        window.setStatusBarColor(BG);
        window.setNavigationBarColor(BG);
        window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        store = new HabitStore(this);
        habits.addAll(store.load());
        render();
    }

    @Override
    public void onBackPressed() {
        if (page == Page.CREATE || page == Page.DETAIL || page == Page.SETTINGS) {
            go(Page.TODAY);
        } else if (page == Page.EDIT) {
            go(Page.DETAIL);
        } else if (page == Page.FOREST || page == Page.HISTORY) {
            go(Page.TODAY);
        } else {
            super.onBackPressed();
        }
    }

    private void render() {
        View screen;
        switch (page) {
            case FOREST: screen = withBottomNavigation(buildForestPage(), Page.FOREST); break;
            case HISTORY: screen = withBottomNavigation(buildHistoryPage(), Page.HISTORY); break;
            case CREATE: screen = buildHabitForm(null); break;
            case DETAIL: screen = buildDetailPage(); break;
            case EDIT: screen = buildHabitForm(activeHabit); break;
            case SETTINGS: screen = buildSettingsPage(); break;
            default: screen = withBottomNavigation(buildTodayPage(), Page.TODAY);
        }
        setContentView(screen);
    }

    private void go(Page target) {
        page = target;
        render();
    }

    private View withBottomNavigation(View content, Page selected) {
        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setBackgroundColor(BG);
        shell.addView(content, new LinearLayout.LayoutParams(-1, 0, 1));
        shell.addView(bottomNavigation(selected), new LinearLayout.LayoutParams(-1, dp(72)));
        return shell;
    }

    private View bottomNavigation(Page selected) {
        LinearLayout nav = new LinearLayout(this);
        nav.setPadding(dp(12), dp(7), dp(12), dp(9));
        nav.setBackgroundColor(SURFACE);
        nav.setElevation(dp(10));
        nav.addView(navButton("●\n今天", Page.TODAY, selected), weighted());
        nav.addView(navButton("🌳\n森林", Page.FOREST, selected), weighted());
        nav.addView(navButton("▦\n足迹", Page.HISTORY, selected), weighted());
        return nav;
    }

    private Button navButton(String label, Page target, Page selected) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextSize(12);
        button.setAllCaps(false);
        button.setGravity(Gravity.CENTER);
        button.setStateListAnimator(null);
        boolean active = target == selected;
        button.setTextColor(active ? GREEN : MUTED);
        button.setTypeface(Typeface.DEFAULT, active ? Typeface.BOLD : Typeface.NORMAL);
        button.setBackground(active ? rounded(SOFT_GREEN, 16) : null);
        button.setOnClickListener(v -> go(target));
        return button;
    }

    private View buildTodayPage() {
        LinearLayout content = pageColumn();
        content.addView(todayHeader());
        add(content, summaryCard(), -1, -2, 0, 20, 0, 6);
        add(content, text("今天的树", 17, TEXT, true), -1, -2, 2, 20, 0, 0);
        if (habits.isEmpty()) {
            add(content, emptyState("这里还没有树", "种下第一个习惯，让坚持从一颗种子开始。", "🌰"), -1, -2, 0, 12, 0, 0);
        } else {
            for (Habit habit : habits) add(content, compactHabitCard(habit), -1, -2, 0, 12, 0, 0);
        }
        Button create = primaryButton(habits.size() >= MAX_HABITS ? "已经种满 3 棵树" : "＋  种下一棵新树");
        create.setEnabled(habits.size() < MAX_HABITS);
        create.setAlpha(habits.size() < MAX_HABITS ? 1f : .45f);
        create.setOnClickListener(v -> go(Page.CREATE));
        add(content, create, -1, dp(52), 0, 22, 0, 24);
        return scroll(content);
    }

    private View todayHeader() {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout copy = new LinearLayout(this);
        copy.setOrientation(LinearLayout.VERTICAL);
        String weekday = LocalDate.now().getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.SIMPLIFIED_CHINESE);
        copy.addView(text(LocalDate.now().getMonthValue() + "月" + LocalDate.now().getDayOfMonth() + "日 · " + weekday, 12, GREEN, true));
        add(copy, text("今天也来照顾它们", 27, TEXT, true), -1, -2, 0, 5, 0, 0);
        row.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
        Button settings = iconButton("⚙");
        settings.setContentDescription("设置");
        settings.setOnClickListener(v -> go(Page.SETTINGS));
        row.addView(settings, new LinearLayout.LayoutParams(dp(44), dp(44)));
        return row;
    }

    private View summaryCard() {
        LinearLayout card = card(GREEN);
        card.setPadding(dp(18), dp(17), dp(18), dp(17));
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        long watered = habits.stream().filter(Habit::wateredToday).count();
        top.addView(text(watered + " / " + habits.size(), 28, Color.WHITE, true), new LinearLayout.LayoutParams(0, -2, 1));
        top.addView(chip(habits.isEmpty() ? "等待播种" : watered == habits.size() ? "今日完成" : "继续加油", Color.rgb(218, 237, 222), GREEN));
        card.addView(top);
        add(card, text(habits.isEmpty() ? "从一件小事开始" : "今天已经照顾了 " + watered + " 棵树", 13, Color.rgb(219, 232, 222), false), -1, -2, 0, 8, 0, 0);
        return card;
    }

    private View compactHabitCard(Habit habit) {
        LinearLayout card = card(SURFACE);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(12), dp(9), dp(12), dp(9));
        card.setOnClickListener(v -> openHabit(habit));
        TreeView tree = new TreeView(this, habit);
        card.addView(tree, new LinearLayout.LayoutParams(dp(105), dp(125)));
        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setPadding(dp(5), 0, 0, 0);
        info.addView(text(habit.name, 18, TEXT, true));
        add(info, text(Habit.STAGE_NAMES[habit.stage()] + " · 累计浇水 " + habit.waterCount + " 次", 12, MUTED, false), -1, -2, 0, 4, 0, 7);
        int[] colors = healthColors(habit.health());
        info.addView(chip(habit.health().label, colors[0], colors[1]), new LinearLayout.LayoutParams(-2, -2));
        Button water = secondaryButton(habit.wateredToday() ? "今天已浇水 ✓" : "浇水");
        water.setEnabled(!habit.wateredToday());
        water.setAlpha(habit.wateredToday() ? .55f : 1f);
        water.setOnClickListener(v -> waterHabit(habit));
        add(info, water, -1, dp(42), 0, 10, 0, 0);
        card.addView(info, new LinearLayout.LayoutParams(0, -2, 1));
        return card;
    }

    private void waterHabit(Habit habit) {
        habit.water();
        store.save(habits);
        Toast.makeText(this, habit.health() == Habit.Health.RECOVERING ? "小树正在重新发芽" : "今天的水已经浇好", Toast.LENGTH_SHORT).show();
        render();
    }

    private void openHabit(Habit habit) {
        activeHabit = habit;
        go(Page.DETAIL);
    }

    private View buildForestPage() {
        LinearLayout content = pageColumn();
        content.addView(simpleHeader("我的森林", "每一棵树，都是一段正在发生的坚持。", null));
        LinearLayout scene = card(Color.rgb(225, 236, 218));
        scene.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        scene.setPadding(dp(8), dp(22), dp(8), dp(12));
        if (habits.isEmpty()) {
            scene.addView(emptyState("森林还很安静", "种下一棵树后，它会出现在这里。", "🌱"), new LinearLayout.LayoutParams(-1, dp(280)));
        } else {
            LinearLayout trees = new LinearLayout(this);
            trees.setGravity(Gravity.BOTTOM);
            for (Habit habit : habits) {
                LinearLayout plot = new LinearLayout(this);
                plot.setOrientation(LinearLayout.VERTICAL);
                plot.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM);
                TreeView tree = new TreeView(this, habit);
                tree.setOnClickListener(v -> openHabit(habit));
                plot.addView(tree, new LinearLayout.LayoutParams(-1, dp(225)));
                TextView name = text(habit.name, 12, TEXT, true);
                name.setGravity(Gravity.CENTER);
                plot.addView(name, new LinearLayout.LayoutParams(-1, -2));
                trees.addView(plot, new LinearLayout.LayoutParams(0, -2, 1));
            }
            scene.addView(trees, new LinearLayout.LayoutParams(-1, dp(285)));
        }
        add(content, scene, -1, -2, 0, 22, 0, 0);
        add(content, text("森林状态", 17, TEXT, true), -1, -2, 2, 22, 0, 4);
        add(content, infoRow("💧", "缺水", "一天未浇水，叶片会轻轻垂下。"), -1, -2, 0, 8, 0, 0);
        add(content, infoRow("🌙", "休眠", "两到三天未浇水，树会保存能量。"), -1, -2, 0, 8, 0, 0);
        add(content, infoRow("🌱", "复苏", "重新浇水后，小树会再次发芽。"), -1, -2, 0, 8, 0, 24);
        return scroll(content);
    }

    private View buildHistoryPage() {
        LinearLayout content = pageColumn();
        content.addView(simpleHeader("成长足迹", "回头看，每一次浇水都有意义。", null));
        LinearLayout stats = new LinearLayout(this);
        stats.addView(statCard("累计浇水", String.valueOf(totalWaters())), weightedWithMargins(0, 0, 5, 0));
        stats.addView(statCard("活跃天数", String.valueOf(activeDays())), weightedWithMargins(5, 0, 5, 0));
        stats.addView(statCard("成长树木", String.valueOf(habits.size())), weightedWithMargins(5, 0, 0, 0));
        add(content, stats, -1, -2, 0, 22, 0, 0);
        LinearLayout calendarCard = card(SURFACE);
        calendarCard.setPadding(dp(15), dp(15), dp(15), dp(16));
        YearMonth month = YearMonth.now();
        calendarCard.addView(text(month.getYear() + "年 " + month.getMonthValue() + "月", 17, TEXT, true));
        add(calendarCard, buildCalendar(month), -1, -2, 0, 13, 0, 0);
        add(content, calendarCard, -1, -2, 0, 18, 0, 0);
        add(content, text("最近记录", 17, TEXT, true), -1, -2, 2, 22, 0, 4);
        List<View> timeline = timelineRows();
        if (timeline.isEmpty()) {
            add(content, emptyState("还没有浇水记录", "完成第一次浇水后，足迹会出现在这里。", "○"), -1, -2, 0, 8, 0, 24);
        } else {
            for (View row : timeline) add(content, row, -1, -2, 0, 8, 0, 0);
            add(content, new View(this), 1, dp(20), 0, 0, 0, 0);
        }
        return scroll(content);
    }

    private View buildDetailPage() {
        if (activeHabit == null || !habits.contains(activeHabit)) {
            page = Page.TODAY;
            return withBottomNavigation(buildTodayPage(), Page.TODAY);
        }
        Habit habit = activeHabit;
        LinearLayout content = pageColumn();
        content.addView(detailHeader(habit.name));
        LinearLayout hero = card(SURFACE);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        hero.setPadding(dp(18), dp(16), dp(18), dp(20));
        TreeView tree = new TreeView(this, habit);
        hero.addView(tree, new LinearLayout.LayoutParams(-1, dp(265)));
        int[] colors = healthColors(habit.health());
        hero.addView(chip(habit.health().label, colors[0], colors[1]), new LinearLayout.LayoutParams(-2, -2));
        add(hero, text("第 " + (habit.stage() + 1) + " 阶段 · " + Habit.STAGE_NAMES[habit.stage()], 20, TEXT, true), -2, -2, 0, 13, 0, 3);
        String progressLabel = habit.stage() == Habit.STAGE_THRESHOLDS.length - 1 ? "已经成长到最高阶段" : "再浇水 " + (habit.nextStageTarget() - habit.waterCount) + " 次进入下一阶段";
        hero.addView(text(progressLabel, 13, MUTED, false));
        add(hero, progressBar(habit), -1, dp(7), 0, 13, 0, 0);
        add(content, hero, -1, -2, 0, 18, 0, 0);
        Button water = primaryButton(habit.wateredToday() ? "今天已经浇过水 ✓" : habit.health() == Habit.Health.WITHERED ? "重新唤醒" : "给小树浇水");
        water.setEnabled(!habit.wateredToday());
        water.setAlpha(habit.wateredToday() ? .55f : 1f);
        water.setOnClickListener(v -> waterHabit(habit));
        add(content, water, -1, dp(52), 0, 16, 0, 0);
        add(content, text("浇水记录", 17, TEXT, true), -1, -2, 2, 24, 0, 5);
        if (habit.wateringDates.isEmpty()) {
            content.addView(infoRow("○", "暂无记录", "完成第一次浇水后会显示日期。"));
        } else {
            List<String> dates = new ArrayList<>(habit.wateringDates);
            dates.sort(Comparator.reverseOrder());
            for (int i = 0; i < Math.min(7, dates.size()); i++) {
                LocalDate date = LocalDate.parse(dates.get(i));
                add(content, infoRow("✓", friendlyDate(date), "完成一次浇水"), -1, -2, 0, 7, 0, 0);
            }
        }
        LinearLayout actions = new LinearLayout(this);
        Button edit = secondaryButton("编辑习惯");
        edit.setOnClickListener(v -> go(Page.EDIT));
        Button delete = dangerButton("删除习惯");
        delete.setOnClickListener(new View.OnClickListener() {
            private boolean armed;
            @Override public void onClick(View v) {
                if (!armed) {
                    armed = true;
                    delete.setText("再次点击确认删除");
                    Toast.makeText(MainActivity.this, "浇水记录也会一并删除", Toast.LENGTH_SHORT).show();
                } else {
                    habits.remove(habit);
                    store.save(habits);
                    activeHabit = null;
                    go(Page.TODAY);
                }
            }
        });
        actions.addView(edit, weightedWithMargins(0, 0, 6, 0));
        actions.addView(delete, weightedWithMargins(6, 0, 0, 0));
        add(content, actions, -1, dp(48), 0, 24, 0, 28);
        return scroll(content);
    }

    private View buildHabitForm(Habit existing) {
        boolean editing = existing != null;
        LinearLayout content = pageColumn();
        Runnable back = () -> go(editing ? Page.DETAIL : Page.TODAY);
        content.addView(simpleHeader(editing ? "编辑习惯" : "创建习惯", editing ? "调整这棵树的信息。" : "给想坚持的小事一个清楚的名字。", back));
        final int[] species = {editing ? existing.species : 0};
        final String[] emoji = {"🌳", "🌲", "🌴"};
        final String[] names = {"橡树", "松树", "棕榈"};
        TextView preview = text(emoji[species[0]], 72, TEXT, false);
        preview.setGravity(Gravity.CENTER);
        preview.setBackground(rounded(SOFT_GREEN, 99));
        LinearLayout.LayoutParams previewParams = new LinearLayout.LayoutParams(dp(130), dp(130));
        previewParams.gravity = Gravity.CENTER_HORIZONTAL;
        previewParams.setMargins(0, dp(24), 0, dp(4));
        content.addView(preview, previewParams);
        add(content, text("习惯名称", 13, MUTED, true), -1, -2, 0, 20, 0, 8);
        EditText input = new EditText(this);
        input.setText(editing ? existing.name : "");
        input.setHint("例如：每天阅读 20 分钟");
        input.setTextSize(16);
        input.setSingleLine(true);
        input.setPadding(dp(15), 0, dp(15), 0);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(18)});
        input.setBackground(rounded(SURFACE, 14));
        content.addView(input, new LinearLayout.LayoutParams(-1, dp(54)));
        TextView error = text("请输入习惯名称", 12, DANGER, false);
        error.setVisibility(View.GONE);
        add(content, error, -1, -2, 3, 5, 0, 0);
        if (!editing) {
            add(content, text("快速选择", 13, MUTED, true), -1, -2, 0, 18, 0, 8);
            LinearLayout presets = new LinearLayout(this);
            presets.setOrientation(LinearLayout.VERTICAL);
            String[] presetNames = {"每天阅读", "23:30 前睡觉", "运动 30 分钟", "喝 8 杯水"};
            for (int rowIndex = 0; rowIndex < 2; rowIndex++) {
                LinearLayout presetRow = new LinearLayout(this);
                for (int column = 0; column < 2; column++) {
                    String presetName = presetNames[rowIndex * 2 + column];
                    Button preset = smallChoice(presetName, false);
                    preset.setOnClickListener(v -> input.setText(presetName));
                    presetRow.addView(preset, weightedWithMargins(column == 0 ? 0 : 4, 0, column == 0 ? 4 : 0, 7));
                }
                presets.addView(presetRow, new LinearLayout.LayoutParams(-1, dp(43)));
            }
            content.addView(presets);
        }
        add(content, text("执行频率", 13, MUTED, true), -1, -2, 0, 20, 0, 8);
        LinearLayout frequency = card(SURFACE);
        frequency.setOrientation(LinearLayout.HORIZONTAL);
        frequency.setGravity(Gravity.CENTER_VERTICAL);
        frequency.setPadding(dp(15), dp(13), dp(15), dp(13));
        frequency.addView(text("每天", 16, TEXT, true), new LinearLayout.LayoutParams(0, -2, 1));
        frequency.addView(chip("MVP 固定", SOFT_GREEN, GREEN));
        content.addView(frequency);
        add(content, text(editing ? "当前树种" : "选择小树", 13, MUTED, true), -1, -2, 0, 20, 0, 8);
        if (editing) {
            LinearLayout lockedSpecies = card(SURFACE);
            lockedSpecies.setOrientation(LinearLayout.HORIZONTAL);
            lockedSpecies.setGravity(Gravity.CENTER_VERTICAL);
            lockedSpecies.setPadding(dp(15), dp(12), dp(15), dp(12));
            lockedSpecies.addView(text(emoji[species[0]], 31, TEXT, false), new LinearLayout.LayoutParams(dp(48), dp(48)));
            LinearLayout lockedCopy = new LinearLayout(this);
            lockedCopy.setOrientation(LinearLayout.VERTICAL);
            lockedCopy.addView(text(names[species[0]], 16, TEXT, true));
            add(lockedCopy, text("树种在创建后不可更换", 12, MUTED, false), -1, -2, 0, 3, 0, 0);
            lockedSpecies.addView(lockedCopy, new LinearLayout.LayoutParams(0, -2, 1));
            lockedSpecies.addView(chip("已种下", SOFT_GREEN, GREEN));
            content.addView(lockedSpecies);
        } else {
            LinearLayout speciesRow = new LinearLayout(this);
            Button[] speciesButtons = new Button[3];
            for (int i = 0; i < 3; i++) {
                final int index = i;
                Button choice = new Button(this);
                choice.setAllCaps(false);
                choice.setText(emoji[i] + "\n" + names[i]);
                choice.setTextSize(14);
                choice.setGravity(Gravity.CENTER);
                choice.setStateListAnimator(null);
                choice.setOnClickListener(v -> {
                    species[0] = index;
                    preview.setText(emoji[index]);
                    styleSpeciesButtons(speciesButtons, species[0]);
                });
                speciesButtons[i] = choice;
                speciesRow.addView(choice, weightedWithMargins(i == 0 ? 0 : 5, 0, i == 2 ? 0 : 5, 0));
            }
            styleSpeciesButtons(speciesButtons, species[0]);
            content.addView(speciesRow, new LinearLayout.LayoutParams(-1, dp(88)));
        }
        Button save = primaryButton(editing ? "保存修改" : "种下这棵树");
        save.setOnClickListener(v -> {
            String name = input.getText().toString().trim();
            if (name.isEmpty()) { error.setVisibility(View.VISIBLE); return; }
            error.setVisibility(View.GONE);
            if (editing) {
                existing.name = name;
                store.save(habits);
                go(Page.DETAIL);
            } else {
                habits.add(new Habit(name, species[0]));
                store.save(habits);
                go(Page.TODAY);
            }
        });
        add(content, save, -1, dp(54), 0, 28, 0, 28);
        return scroll(content);
    }

    private void styleSpeciesButtons(Button[] buttons, int selected) {
        for (int i = 0; i < buttons.length; i++) {
            if (buttons[i] == null) continue;
            buttons[i].setTextColor(i == selected ? GREEN : MUTED);
            buttons[i].setTypeface(Typeface.DEFAULT, i == selected ? Typeface.BOLD : Typeface.NORMAL);
            buttons[i].setBackground(i == selected
                    ? outlinedRounded(SURFACE, 15, GREEN, 2)
                    : rounded(SURFACE, 15));
        }
    }

    private View buildSettingsPage() {
        LinearLayout content = pageColumn();
        content.addView(simpleHeader("设置", "了解小树的状态规则。", () -> go(Page.TODAY)));
        add(content, text("成长规则", 17, TEXT, true), -1, -2, 2, 24, 0, 5);
        add(content, infoRow("✓", "健康", "当天完成浇水。"), -1, -2, 0, 8, 0, 0);
        add(content, infoRow("💧", "缺水", "距离上次浇水 1 天。"), -1, -2, 0, 8, 0, 0);
        add(content, infoRow("🌙", "休眠", "距离上次浇水 2～3 天。"), -1, -2, 0, 8, 0, 0);
        add(content, infoRow("🍂", "枯萎", "距离上次浇水 4 天或以上。"), -1, -2, 0, 8, 0, 0);
        add(content, infoRow("🌱", "复苏", "休眠或枯萎后重新浇水。"), -1, -2, 0, 8, 0, 0);
        add(content, text("数据与版本", 17, TEXT, true), -1, -2, 2, 26, 0, 5);
        add(content, infoRow("⌂", "本地保存", "习惯和浇水记录只保存在这台手机上。"), -1, -2, 0, 8, 0, 0);
        add(content, infoRow("i", "习惯森林 MVP", "版本 0.2.0"), -1, -2, 0, 8, 0, 24);
        return scroll(content);
    }

    private View detailHeader(String title) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        Button back = iconButton("‹");
        back.setOnClickListener(v -> go(Page.TODAY));
        row.addView(back, new LinearLayout.LayoutParams(dp(44), dp(44)));
        TextView name = text(title, 20, TEXT, true);
        name.setGravity(Gravity.CENTER);
        row.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
        Button edit = iconButton("✎");
        edit.setOnClickListener(v -> go(Page.EDIT));
        row.addView(edit, new LinearLayout.LayoutParams(dp(44), dp(44)));
        return row;
    }

    private View simpleHeader(String title, String subtitle, Runnable backAction) {
        LinearLayout wrapper = new LinearLayout(this);
        wrapper.setOrientation(LinearLayout.VERTICAL);
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        if (backAction != null) {
            Button back = iconButton("‹");
            back.setOnClickListener(v -> backAction.run());
            row.addView(back, new LinearLayout.LayoutParams(dp(44), dp(44)));
        }
        TextView titleView = text(title, 27, TEXT, true);
        if (backAction != null) titleView.setPadding(dp(10), 0, 0, 0);
        row.addView(titleView, new LinearLayout.LayoutParams(0, -2, 1));
        wrapper.addView(row);
        TextView sub = text(subtitle, 14, MUTED, false);
        sub.setPadding(backAction == null ? 0 : dp(54), dp(5), 0, 0);
        wrapper.addView(sub);
        return wrapper;
    }

    private GridLayout buildCalendar(YearMonth month) {
        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(7);
        String[] weekdays = {"一", "二", "三", "四", "五", "六", "日"};
        for (String weekday : weekdays) grid.addView(calendarCell(weekday, false, false));
        int leading = month.atDay(1).getDayOfWeek().getValue() - 1;
        for (int i = 0; i < leading; i++) grid.addView(calendarCell("", false, false));
        for (int day = 1; day <= month.lengthOfMonth(); day++) {
            LocalDate date = month.atDay(day);
            grid.addView(calendarCell(String.valueOf(day), anyWatered(date), date.equals(LocalDate.now())));
        }
        return grid;
    }

    private View calendarCell(String value, boolean active, boolean today) {
        TextView cell = text(value, 12, active ? Color.WHITE : today ? GREEN : MUTED, active || today);
        cell.setGravity(Gravity.CENTER);
        if (active) cell.setBackground(rounded(GREEN, 99));
        GridLayout.LayoutParams params = new GridLayout.LayoutParams();
        params.width = 0;
        params.height = dp(38);
        params.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
        params.setMargins(dp(2), dp(2), dp(2), dp(2));
        cell.setLayoutParams(params);
        return cell;
    }

    private List<View> timelineRows() {
        Map<LocalDate, List<String>> events = new TreeMap<>(Comparator.reverseOrder());
        for (Habit habit : habits) {
            for (String raw : habit.wateringDates) {
                try { events.computeIfAbsent(LocalDate.parse(raw), ignored -> new ArrayList<>()).add(habit.name); }
                catch (Exception ignored) { }
            }
        }
        List<View> rows = new ArrayList<>();
        int count = 0;
        for (Map.Entry<LocalDate, List<String>> entry : events.entrySet()) {
            rows.add(infoRow("✓", friendlyDate(entry.getKey()), String.join("、", entry.getValue()) + "完成浇水"));
            if (++count >= 8) break;
        }
        return rows;
    }

    private String friendlyDate(LocalDate date) {
        if (date.equals(LocalDate.now())) return "今天";
        if (date.equals(LocalDate.now().minusDays(1))) return "昨天";
        return date.format(DateTimeFormatter.ofPattern("M月d日"));
    }

    private boolean anyWatered(LocalDate date) {
        String raw = date.toString();
        for (Habit habit : habits) if (habit.wateringDates.contains(raw)) return true;
        return false;
    }

    private int totalWaters() {
        int total = 0;
        for (Habit habit : habits) total += habit.waterCount;
        return total;
    }

    private int activeDays() {
        Set<String> days = new HashSet<>();
        for (Habit habit : habits) days.addAll(habit.wateringDates);
        return days.size();
    }

    private View progressBar(Habit habit) {
        FrameLayout track = new FrameLayout(this);
        track.setBackground(rounded(Color.rgb(232, 233, 226), 99));
        int current = Habit.STAGE_THRESHOLDS[habit.stage()];
        int target = habit.nextStageTarget();
        float fraction = target == current ? 1f : (habit.waterCount - current) / (float) (target - current);
        View fill = new View(this);
        fill.setBackground(rounded(GREEN, 99));
        track.addView(fill, new FrameLayout.LayoutParams(Math.max(dp(8), (int) (dp(280) * Math.min(1f, fraction))), -1));
        return track;
    }

    private View statCard(String label, String value) {
        LinearLayout view = card(SURFACE);
        view.setGravity(Gravity.CENTER);
        view.setPadding(dp(7), dp(13), dp(7), dp(13));
        TextView number = text(value, 22, GREEN, true);
        number.setGravity(Gravity.CENTER);
        view.addView(number);
        TextView caption = text(label, 11, MUTED, false);
        caption.setGravity(Gravity.CENTER);
        add(view, caption, -1, -2, 0, 3, 0, 0);
        return view;
    }

    private View infoRow(String icon, String title, String detail) {
        LinearLayout row = card(SURFACE);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(14), dp(13), dp(14), dp(13));
        TextView iconView = text(icon, 23, GREEN, false);
        iconView.setGravity(Gravity.CENTER);
        iconView.setBackground(rounded(SOFT_GREEN, 12));
        row.addView(iconView, new LinearLayout.LayoutParams(dp(44), dp(44)));
        LinearLayout copy = new LinearLayout(this);
        copy.setOrientation(LinearLayout.VERTICAL);
        copy.setPadding(dp(12), 0, 0, 0);
        copy.addView(text(title, 15, TEXT, true));
        add(copy, text(detail, 12, MUTED, false), -1, -2, 0, 3, 0, 0);
        row.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
        return row;
    }

    private View emptyState(String title, String detail, String icon) {
        LinearLayout empty = card(SURFACE);
        empty.setGravity(Gravity.CENTER_HORIZONTAL);
        empty.setPadding(dp(22), dp(27), dp(22), dp(26));
        empty.addView(text(icon, 46, GREEN, false));
        add(empty, text(title, 18, TEXT, true), -2, -2, 0, 8, 0, 0);
        TextView body = text(detail, 13, MUTED, false);
        body.setGravity(Gravity.CENTER);
        add(empty, body, -1, -2, 0, 6, 0, 0);
        return empty;
    }

    private LinearLayout pageColumn() {
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(20), dp(24), dp(20), dp(8));
        return content;
    }

    private ScrollView scroll(View content) {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BG);
        scroll.addView(content, new ScrollView.LayoutParams(-1, -2));
        return scroll;
    }

    private LinearLayout card(int color) {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setBackground(rounded(color, 20));
        if (color == SURFACE) layout.setElevation(dp(1));
        return layout;
    }

    private Button smallChoice(String label, boolean selected) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextSize(12);
        button.setTextColor(selected ? Color.WHITE : GREEN);
        button.setAllCaps(false);
        button.setMinHeight(0);
        button.setMinimumHeight(0);
        button.setPadding(dp(10), dp(6), dp(10), dp(6));
        button.setBackground(rounded(selected ? GREEN : SOFT_GREEN, 99));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-2, dp(36));
        params.setMargins(0, 0, dp(7), dp(7));
        button.setLayoutParams(params);
        return button;
    }

    private Button iconButton(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextSize(21);
        button.setTextColor(TEXT);
        button.setGravity(Gravity.CENTER);
        button.setPadding(0, 0, 0, 0);
        button.setStateListAnimator(null);
        button.setBackground(rounded(SOFT_GREEN, 99));
        return button;
    }

    private Button primaryButton(String label) { return styledButton(label, Color.WHITE, GREEN); }
    private Button secondaryButton(String label) { return styledButton(label, GREEN, SOFT_GREEN); }
    private Button dangerButton(String label) { return styledButton(label, DANGER, Color.rgb(245, 229, 226)); }

    private Button styledButton(String label, int foreground, int background) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextSize(14);
        button.setTextColor(foreground);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setAllCaps(false);
        button.setGravity(Gravity.CENTER);
        button.setStateListAnimator(null);
        button.setBackground(rounded(background, 14));
        return button;
    }

    private TextView chip(String label, int background, int foreground) {
        TextView view = text(label, 11, foreground, true);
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

    private GradientDrawable outlinedRounded(int color, int radiusDp, int strokeColor, int strokeDp) {
        GradientDrawable drawable = rounded(color, radiusDp);
        drawable.setStroke(dp(strokeDp), strokeColor);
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

    private LinearLayout.LayoutParams weighted() { return new LinearLayout.LayoutParams(0, -1, 1); }

    private LinearLayout.LayoutParams weightedWithMargins(int left, int top, int right, int bottom) {
        LinearLayout.LayoutParams params = weighted();
        params.setMargins(dp(left), dp(top), dp(right), dp(bottom));
        return params;
    }

    private void add(ViewGroup parent, View child, int width, int height, int left, int top, int right, int bottom) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(width, height);
        params.setMargins(dp(left), dp(top), dp(right), dp(bottom));
        parent.addView(child, params);
    }

    private int dp(int value) { return (int) (value * getResources().getDisplayMetrics().density + .5f); }
}
