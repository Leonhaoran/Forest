package com.habitforest.mvp;

import android.app.Activity;
import android.app.Dialog;
import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.PathInterpolator;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.HorizontalScrollView;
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
import java.util.HashMap;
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
    private static final int DEVELOPER_ORANGE = Color.rgb(210, 119, 38);
    private static final long PAGE_TRANSITION_MS = 420L;
    private static final long TAB_TRANSITION_MS = 320L;
    private static final long SWIPE_SETTLE_MS = 310L;
    private static final String DEVELOPER_SETTINGS = "habit_forest_developer_settings";
    private static final String DEVELOPER_ENABLED = "enabled";
    private static final String DEVELOPER_DATE_PREFIX = "date_";
    private static final String[] SPECIES_NAMES = {"橡树", "松树", "椰子树"};
    private static final String[] SPECIES_DESCRIPTIONS = {
            "枝叶圆润，像一把温暖的绿伞",
            "四季常青，安静而坚定地向上生长",
            "舒展轻盈，为花园带来一点热带气息"
    };

    private final List<Habit> habits = new ArrayList<>();
    private HabitStore store;
    private Page page = Page.TODAY;
    private Habit activeHabit;
    private String evaluatedDate = "";
    private SharedPreferences developerPreferences;
    private boolean developerMode;
    private int developerVersionTaps;
    private Page plantReturnPage = Page.DETAIL;
    private FrameLayout screenHost;
    private FrameLayout developerBannerHost;
    private FrameLayout mainContentHost;
    private FrameLayout mainNavigationHost;
    private LinearLayout mainShell;
    private View currentMainContent;
    private View currentScreen;
    private Page renderedPage;
    private final Map<String, Integer> scrollPositions = new HashMap<>();
    private int transitionGeneration;
    private float swipeStartX;
    private float swipeStartY;
    private boolean swipeConsumed;
    private boolean swipeRejected;
    private View swipeCandidate;
    private Page swipeTargetPage;
    private int swipePageDirection;
    private VelocityTracker swipeVelocityTracker;

    private enum Page { TODAY, FOREST, HISTORY, CREATE, DETAIL, EDIT, PLANT, SETTINGS, DEVELOPER_SETUP }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Window window = getWindow();
        window.setStatusBarColor(BG);
        window.setNavigationBarColor(BG);
        window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        setupPersistentRoot();
        developerPreferences = getSharedPreferences(DEVELOPER_SETTINGS, MODE_PRIVATE);
        developerMode = isDebuggable() && developerPreferences.getBoolean(DEVELOPER_ENABLED, false);
        store = new HabitStore(this, developerMode ? HabitStore.DEVELOPER_PREFS : HabitStore.NORMAL_PREFS);
        habits.addAll(store.load());
        evaluateCompletedDays();
        render();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (store != null && !evaluationMarker().equals(evaluatedDate)) {
            evaluateCompletedDays();
            render();
        }
    }

    private void evaluateCompletedDays() {
        for (Habit habit : habits) habit.evaluate(dateFor(habit));
        // Saving here also upgrades legacy 0.2 data to the garden schema on first launch.
        store.save(habits);
        evaluatedDate = evaluationMarker();
    }

    private String evaluationMarker() {
        return developerMode ? "developer" : Habit.today();
    }

    private void setupPersistentRoot() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        developerBannerHost = new FrameLayout(this);
        root.addView(developerBannerHost, new LinearLayout.LayoutParams(-1, 0));
        screenHost = new FrameLayout(this);
        screenHost.setBackgroundColor(BG);
        root.addView(screenHost, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
    }

    @Override
    public void onBackPressed() {
        if (page == Page.DEVELOPER_SETUP) {
            go(Page.SETTINGS);
        } else if (page == Page.PLANT) {
            go(plantReturnPage);
        } else if (page == Page.CREATE || page == Page.DETAIL || page == Page.SETTINGS) {
            go(Page.TODAY);
        } else if (page == Page.EDIT) {
            go(Page.DETAIL);
        } else if (page == Page.FOREST || page == Page.HISTORY) {
            go(Page.TODAY);
        } else {
            super.onBackPressed();
        }
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        if (!isMainPage(page)) return super.dispatchTouchEvent(event);
        if (swipeVelocityTracker == null) swipeVelocityTracker = VelocityTracker.obtain();
        swipeVelocityTracker.addMovement(event);
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                swipeVelocityTracker.clear();
                swipeVelocityTracker.addMovement(event);
                swipeStartX = event.getX();
                swipeStartY = event.getY();
                swipeConsumed = false;
                swipeRejected = findHorizontalScrollAt(
                        screenHost, event.getRawX(), event.getRawY());
                if (currentMainContent != null) currentMainContent.animate().cancel();
                break;
            case MotionEvent.ACTION_MOVE:
                float moveX = event.getX() - swipeStartX;
                float moveY = event.getY() - swipeStartY;
                if (!swipeConsumed && !swipeRejected && Math.abs(moveY) > dp(12)
                        && Math.abs(moveY) > Math.abs(moveX) * 1.15f) {
                    swipeRejected = true;
                } else if (!swipeConsumed && !swipeRejected && Math.abs(moveX) > dp(12)
                        && Math.abs(moveX) > Math.abs(moveY) * 1.10f
                        && canSwitchMainPage(moveX < 0)) {
                    swipeConsumed = true;
                    MotionEvent cancel = MotionEvent.obtain(event);
                    cancel.setAction(MotionEvent.ACTION_CANCEL);
                    super.dispatchTouchEvent(cancel);
                    cancel.recycle();
                    prepareInteractiveSwipe(moveX < 0);
                }
                if (swipeConsumed) {
                    updateInteractiveSwipe(moveX);
                    return true;
                }
                break;
            case MotionEvent.ACTION_UP:
                if (swipeConsumed) {
                    float distance = event.getX() - swipeStartX;
                    swipeVelocityTracker.computeCurrentVelocity(1000);
                    float velocity = swipeVelocityTracker.getXVelocity();
                    int width = Math.max(mainContentHost.getWidth(), getResources().getDisplayMetrics().widthPixels);
                    boolean velocityMatches = Math.abs(velocity) > dp(520)
                            && (velocity < 0) == (swipePageDirection > 0);
                    boolean commit = Math.abs(distance) > width * .22f || velocityMatches;
                    finishInteractiveSwipe(commit, velocity);
                    recycleSwipeVelocityTracker();
                    return true;
                }
                recycleSwipeVelocityTracker();
                break;
            case MotionEvent.ACTION_CANCEL:
                if (swipeConsumed) finishInteractiveSwipe(false, 0f);
                recycleSwipeVelocityTracker();
                break;
            default:
                break;
        }
        return super.dispatchTouchEvent(event);
    }

    private Page adjacentMainPage(boolean swipeLeft) {
        Page[] pages = {Page.TODAY, Page.FOREST, Page.HISTORY};
        int current = page == Page.FOREST ? 1 : page == Page.HISTORY ? 2 : 0;
        int next = current + (swipeLeft ? 1 : -1);
        return next < 0 || next >= pages.length ? null : pages[next];
    }

    private boolean canSwitchMainPage(boolean swipeLeft) {
        return adjacentMainPage(swipeLeft) != null;
    }

    private void prepareInteractiveSwipe(boolean swipeLeft) {
        swipeTargetPage = adjacentMainPage(swipeLeft);
        if (swipeTargetPage == null || mainContentHost == null) return;
        swipePageDirection = swipeLeft ? 1 : -1;
        swipeCandidate = buildMainPage(swipeTargetPage);
        int width = Math.max(mainContentHost.getWidth(), getResources().getDisplayMetrics().widthPixels);
        swipeCandidate.setTranslationX(swipePageDirection > 0 ? width : -width);
        swipeCandidate.setAlpha(.96f);
        mainContentHost.addView(swipeCandidate, new FrameLayout.LayoutParams(-1, -1));
        restoreScrollPosition(swipeTargetPage, swipeCandidate);
    }

    private void updateInteractiveSwipe(float distance) {
        if (swipeCandidate == null || currentMainContent == null) return;
        int width = Math.max(mainContentHost.getWidth(), getResources().getDisplayMetrics().widthPixels);
        float limited = Math.max(-width, Math.min(width, distance));
        currentMainContent.setTranslationX(limited);
        currentMainContent.setAlpha(1f - .10f * Math.min(1f, Math.abs(limited) / width));
        swipeCandidate.setTranslationX(limited + (swipePageDirection > 0 ? width : -width));
        swipeCandidate.setAlpha(.92f + .08f * Math.min(1f, Math.abs(limited) / width));
    }

    private void finishInteractiveSwipe(boolean commit, float velocity) {
        View old = currentMainContent;
        View candidate = swipeCandidate;
        Page target = swipeTargetPage;
        int direction = swipePageDirection;
        swipeConsumed = false;
        swipeRejected = false;
        swipeCandidate = null;
        swipeTargetPage = null;
        swipePageDirection = 0;
        if (old == null || candidate == null || target == null) return;

        int width = Math.max(mainContentHost.getWidth(), getResources().getDisplayMetrics().widthPixels);
        PathInterpolator easing = new PathInterpolator(.20f, 0f, 0f, 1f);
        long duration = Math.abs(velocity) > dp(900) ? 230 : SWIPE_SETTLE_MS;
        if (commit) {
            saveScrollPosition(page, old);
            old.animate().translationX(direction > 0 ? -width : width).alpha(.88f)
                    .setDuration(duration).setInterpolator(easing).start();
            candidate.animate().translationX(0f).alpha(1f).setDuration(duration).setInterpolator(easing)
                    .setListener(new AnimatorListenerAdapter() {
                        @Override public void onAnimationEnd(Animator animation) {
                            if (old.getParent() == mainContentHost) mainContentHost.removeView(old);
                            candidate.animate().setListener(null);
                        }
                    }).start();
            currentMainContent = candidate;
            page = target;
            renderedPage = target;
            mainNavigationHost.removeAllViews();
            mainNavigationHost.addView(bottomNavigation(target), new FrameLayout.LayoutParams(-1, -1));
        } else {
            old.animate().translationX(0f).alpha(1f).setDuration(270).setInterpolator(easing).start();
            candidate.animate().translationX(direction > 0 ? width : -width).alpha(.92f)
                    .setDuration(270).setInterpolator(easing)
                    .setListener(new AnimatorListenerAdapter() {
                        @Override public void onAnimationEnd(Animator animation) {
                            if (candidate.getParent() == mainContentHost) mainContentHost.removeView(candidate);
                            candidate.animate().setListener(null);
                        }
                    }).start();
        }
    }

    private void recycleSwipeVelocityTracker() {
        if (swipeVelocityTracker != null) {
            swipeVelocityTracker.recycle();
            swipeVelocityTracker = null;
        }
    }

    private void render() {
        if ((page == Page.DETAIL || page == Page.EDIT || page == Page.PLANT)
                && (activeHabit == null || !habits.contains(activeHabit))) {
            page = Page.TODAY;
        }
        updateDeveloperBanner();
        Page target = page;
        if (isMainPage(target)) {
            View content = buildMainPage(target);
            if (isMainPage(renderedPage) && mainShell != null && mainShell.getParent() == screenHost) {
                transitionMainContent(content, renderedPage, target);
            } else {
                transitionScreen(createMainShell(content, target), renderedPage, target);
            }
        } else {
            View screen;
            switch (target) {
                case CREATE: screen = buildHabitForm(null); break;
                case DETAIL: screen = buildDetailPage(); break;
                case EDIT: screen = buildHabitForm(activeHabit); break;
                case PLANT: screen = buildPlantTreePage(); break;
                case SETTINGS: screen = buildSettingsPage(); break;
                case DEVELOPER_SETUP: screen = buildDeveloperSetupPage(); break;
                default: screen = buildTodayPage();
            }
            transitionScreen(screen, renderedPage, target);
        }
        renderedPage = target;
    }

    private void go(Page target) {
        if (target == page && renderedPage == page) return;
        page = target;
        render();
    }

    private boolean isMainPage(Page value) {
        return value == Page.TODAY || value == Page.FOREST || value == Page.HISTORY;
    }

    private View buildMainPage(Page value) {
        if (value == Page.FOREST) return buildForestPage();
        if (value == Page.HISTORY) return buildHistoryPage();
        return buildTodayPage();
    }

    private View createMainShell(View content, Page selected) {
        mainShell = new LinearLayout(this);
        mainShell.setOrientation(LinearLayout.VERTICAL);
        mainShell.setBackgroundColor(BG);
        mainContentHost = new FrameLayout(this);
        mainContentHost.addView(content, new FrameLayout.LayoutParams(-1, -1));
        currentMainContent = content;
        mainShell.addView(mainContentHost, new LinearLayout.LayoutParams(-1, 0, 1));
        mainNavigationHost = new FrameLayout(this);
        mainNavigationHost.addView(bottomNavigation(selected), new FrameLayout.LayoutParams(-1, -1));
        mainShell.addView(mainNavigationHost, new LinearLayout.LayoutParams(-1, dp(72)));
        restoreScrollPosition(selected, content);
        return mainShell;
    }

    private void transitionMainContent(View next, Page from, Page to) {
        View old = currentMainContent;
        if (old != null) saveScrollPosition(from, old);
        for (int i = mainContentHost.getChildCount() - 1; i >= 0; i--) {
            View child = mainContentHost.getChildAt(i);
            child.animate().cancel();
            if (child != old) mainContentHost.removeViewAt(i);
        }
        mainContentHost.addView(next, new FrameLayout.LayoutParams(-1, -1));
        currentMainContent = next;
        AnimatorListenerAdapter cleanup = new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) {
                if (old != null && old.getParent() == mainContentHost) mainContentHost.removeView(old);
            }
        };
        PathInterpolator easing = new PathInterpolator(.20f, 0f, 0f, 1f);
        next.setAlpha(0f);
        next.animate().alpha(1f).setDuration(TAB_TRANSITION_MS).setInterpolator(easing)
                .setListener(cleanup).start();
        if (old != null) old.animate().alpha(0f).setDuration(280).setInterpolator(easing).start();
        mainNavigationHost.removeAllViews();
        mainNavigationHost.addView(bottomNavigation(to), new FrameLayout.LayoutParams(-1, -1));
        restoreScrollPosition(to, next);
        currentScreen = mainShell;
    }

    private void transitionScreen(View next, Page from, Page to) {
        int generation = ++transitionGeneration;
        View old = currentScreen;
        if (old != null) saveScrollPosition(from, old);
        for (int i = screenHost.getChildCount() - 1; i >= 0; i--) {
            View child = screenHost.getChildAt(i);
            child.animate().cancel();
            if (child != old) screenHost.removeViewAt(i);
        }
        next.setAlpha(1f);
        next.setTranslationX(0f);
        next.setTranslationY(0f);
        screenHost.addView(next, new FrameLayout.LayoutParams(-1, -1));
        currentScreen = next;
        restoreScrollPosition(to, next);
        if (old == null || from == null) return;

        int width = Math.max(screenHost.getWidth(), getResources().getDisplayMetrics().widthPixels);
        int height = Math.max(screenHost.getHeight(), getResources().getDisplayMetrics().heightPixels);
        long duration = PAGE_TRANSITION_MS;
        PathInterpolator easing = new PathInterpolator(.20f, 0f, 0f, 1f);

        if (to == Page.PLANT) {
            next.setTranslationY(height * .08f);
            next.setAlpha(.35f);
            old.animate().alpha(.55f).scaleX(.992f).scaleY(.992f)
                    .setDuration(duration).setInterpolator(easing).start();
            next.animate().translationY(0f).alpha(1f).setDuration(duration).setInterpolator(easing)
                    .setListener(screenCleanup(old, next, generation)).start();
            return;
        }
        if (from == Page.PLANT) {
            next.setAlpha(.45f);
            old.animate().translationY(height * .10f).alpha(0f)
                    .setDuration(duration).setInterpolator(easing)
                    .setListener(screenCleanup(old, next, generation)).start();
            next.animate().alpha(1f).setDuration(duration).setInterpolator(easing).start();
            return;
        }

        boolean forward = pageDepth(to) > pageDepth(from);
        if (from == to) {
            next.setAlpha(0f);
            old.animate().alpha(0f).setDuration(180).setInterpolator(easing).start();
            next.animate().alpha(1f).setDuration(230).setInterpolator(easing)
                    .setListener(screenCleanup(old, next, generation)).start();
        } else if (pageDepth(to) == pageDepth(from)) {
            next.setAlpha(0f);
            old.animate().alpha(0f).setDuration(300).setInterpolator(easing).start();
            next.animate().alpha(1f).setDuration(360).setInterpolator(easing)
                    .setListener(screenCleanup(old, next, generation)).start();
        } else if (forward) {
            next.setTranslationX(width * .05f);
            next.setAlpha(.30f);
            old.animate().translationX(-width * .015f).alpha(.45f)
                    .setDuration(duration).setInterpolator(easing).start();
            next.animate().translationX(0f).alpha(1f).setDuration(duration).setInterpolator(easing)
                    .setListener(screenCleanup(old, next, generation)).start();
        } else {
            next.setTranslationX(-width * .035f);
            next.setAlpha(.35f);
            old.animate().translationX(width * .07f).alpha(0f)
                    .setDuration(duration).setInterpolator(easing)
                    .setListener(screenCleanup(old, next, generation)).start();
            next.animate().translationX(0f).alpha(1f).setDuration(duration).setInterpolator(easing).start();
        }
    }

    private AnimatorListenerAdapter screenCleanup(View old, View next, int generation) {
        return new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) {
                if (generation != transitionGeneration) return;
                if (old.getParent() == screenHost) screenHost.removeView(old);
                next.setAlpha(1f);
                next.setTranslationX(0f);
                next.setTranslationY(0f);
            }
        };
    }

    private int pageDepth(Page value) {
        if (value == Page.EDIT || value == Page.PLANT || value == Page.DEVELOPER_SETUP) return 2;
        if (value == Page.CREATE || value == Page.DETAIL || value == Page.SETTINGS) return 1;
        return 0;
    }

    private void updateDeveloperBanner() {
        developerBannerHost.removeAllViews();
        LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) developerBannerHost.getLayoutParams();
        params.height = developerMode ? dp(34) : 0;
        developerBannerHost.setLayoutParams(params);
        if (!developerMode) return;
        TextView label = text("⚒  开发者模式  ·  测试数据与正式花园隔离", 12, DEVELOPER_ORANGE, true);
        label.setGravity(Gravity.CENTER);
        label.setBackgroundColor(Color.rgb(253, 232, 207));
        developerBannerHost.addView(label, new FrameLayout.LayoutParams(-1, -1));
    }

    private void saveScrollPosition(Page source, View root) {
        if (source == null || root == null) return;
        ScrollView scroll = findScrollView(root);
        if (scroll != null) scrollPositions.put(scrollKey(source), scroll.getScrollY());
    }

    private void restoreScrollPosition(Page target, View root) {
        Integer position = scrollPositions.get(scrollKey(target));
        if (position == null) return;
        ScrollView scroll = findScrollView(root);
        if (scroll != null) scroll.post(() -> scroll.scrollTo(0, position));
    }

    private String scrollKey(Page value) {
        boolean habitPage = value == Page.DETAIL || value == Page.EDIT || value == Page.PLANT;
        return value.name() + (habitPage && activeHabit != null ? ":" + activeHabit.id : "");
    }

    private ScrollView findScrollView(View root) {
        if (root instanceof ScrollView) return (ScrollView) root;
        if (!(root instanceof ViewGroup)) return null;
        ViewGroup group = (ViewGroup) root;
        for (int i = 0; i < group.getChildCount(); i++) {
            ScrollView found = findScrollView(group.getChildAt(i));
            if (found != null) return found;
        }
        return null;
    }

    private boolean findHorizontalScrollAt(View root, float rawX, float rawY) {
        if (root == null || root.getVisibility() != View.VISIBLE) return false;
        int[] location = new int[2];
        root.getLocationOnScreen(location);
        if (rawX < location[0] || rawX > location[0] + root.getWidth()
                || rawY < location[1] || rawY > location[1] + root.getHeight()) return false;
        if (root instanceof HorizontalScrollView) return true;
        if (!(root instanceof ViewGroup)) return false;
        ViewGroup group = (ViewGroup) root;
        for (int i = group.getChildCount() - 1; i >= 0; i--) {
            if (findHorizontalScrollAt(group.getChildAt(i), rawX, rawY)) return true;
        }
        return false;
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
        long active = habits.stream().filter(Habit::hasActiveTree).count();
        long watered = habits.stream().filter(h -> h.hasActiveTree() && h.wateredOn(dateFor(h))).count();
        top.addView(text(watered + " / " + active, 28, Color.WHITE, true), new LinearLayout.LayoutParams(0, -2, 1));
        String state = habits.isEmpty() ? "等待播种" : active == 0 ? "等待新树" : watered == active ? "当前周期完成" : "继续加油";
        top.addView(chip(state, Color.rgb(218, 237, 222), GREEN));
        card.addView(top);
        String detail = habits.isEmpty() ? "从一件小事开始"
                : active == 0 ? "花园里没有正在培养的树"
                : "当前周期已经照顾了 " + watered + " 棵树";
        add(card, text(detail, 13, Color.rgb(219, 232, 222), false), -1, -2, 0, 8, 0, 0);
        return card;
    }

    private View compactHabitCard(Habit habit) {
        LinearLayout card = card(SURFACE);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(12), dp(9), dp(12), dp(9));
        card.setOnClickListener(v -> openHabit(habit));
        Habit.Health health = healthOf(habit);
        TreeView tree = new TreeView(this, habit.displaySpecies(), habit.stage(), health);
        card.addView(tree, new LinearLayout.LayoutParams(dp(105), dp(125)));
        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setPadding(dp(5), 0, 0, 0);
        info.addView(text(habit.name, 18, TEXT, true));
        String progress = habit.hasActiveTree()
                ? scheduleLabel(habit) + " · " + Habit.STAGE_NAMES[habit.stage()] + " · " + habit.currentTreeWaterCount() + " / 30 周期"
                : "花园已保留 " + habit.gardenTrees().size() + " 棵树";
        add(info, text(progress, 12, MUTED, false), -1, -2, 0, 4, 0, 7);
        int[] colors = healthColors(health);
        info.addView(chip(health.label, colors[0], colors[1]), new LinearLayout.LayoutParams(-2, -2));
        boolean awaitingPlant = !habit.hasActiveTree();
        boolean wateredToday = habit.wateredOn(dateFor(habit));
        String waterLabel = awaitingPlant ? "再种一棵" : wateredToday ? "本周期已完成 ✓"
                : "浇水  " + habit.periodProgress(dateFor(habit)) + " / " + habit.targetCount;
        Button water = secondaryButton(waterLabel);
        water.setEnabled(awaitingPlant || !wateredToday);
        water.setAlpha(!awaitingPlant && wateredToday ? .55f : 1f);
        water.setOnClickListener(v -> {
            if (habit.hasActiveTree()) waterHabit(habit); else openPlantPicker(habit);
        });
        add(info, water, -1, dp(42), 0, 10, 0, 0);
        card.addView(info, new LinearLayout.LayoutParams(0, -2, 1));
        return card;
    }

    private void waterHabit(Habit habit) {
        if (!habit.water(dateFor(habit))) return;
        store.save(habits);
        Habit.Health health = healthOf(habit);
        String message = health == Habit.Health.MATURE ? "这棵树已经长成，会永久留在花园里"
                : health == Habit.Health.RECOVERING ? "小树正在重新发芽"
                : habit.wateredOn(dateFor(habit)) ? "本周期目标已完成，小树获得一次成长"
                : "本周期进度 " + habit.periodProgress(dateFor(habit)) + " / " + habit.targetCount;
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
        render();
    }

    private void plantTree(Habit habit, int species) {
        if (!habit.plantNewTree(species, dateFor(habit))) return;
        store.save(habits);
        Toast.makeText(this, "一棵新的" + SPECIES_NAMES[species] + "已经种下", Toast.LENGTH_SHORT).show();
        go(plantReturnPage);
    }

    private void openPlantPicker(Habit habit) {
        if (habit.hasActiveTree()) return;
        activeHabit = habit;
        plantReturnPage = page == Page.PLANT ? Page.DETAIL : page;
        go(Page.PLANT);
    }

    private void openHabit(Habit habit) {
        activeHabit = habit;
        go(Page.DETAIL);
    }

    private View buildForestPage() {
        LinearLayout content = pageColumn();
        content.addView(simpleHeader("我的花园", "一个习惯对应一座花园，每棵树都会留下。", null));
        if (habits.isEmpty()) {
            LinearLayout scene = card(Color.rgb(225, 236, 218));
            scene.setGravity(Gravity.CENTER);
            scene.addView(emptyState("森林还很安静", "种下一棵树后，它会出现在这里。", "🌱"), new LinearLayout.LayoutParams(-1, dp(280)));
            add(content, scene, -1, -2, 0, 22, 0, 0);
        } else {
            for (Habit habit : habits) add(content, gardenCard(habit), -1, -2, 0, 16, 0, 0);
        }
        add(content, text("花园规则", 17, TEXT, true), -1, -2, 2, 24, 0, 4);
        add(content, infoRow("✓", "成年树", "完成 30 次打卡后永久留在花园里。"), -1, -2, 0, 8, 0, 0);
        add(content, infoRow("🍂", "枯萎树", "达到当前阶段的漏浇上限后不可复苏。"), -1, -2, 0, 8, 0, 0);
        add(content, infoRow("🌱", "再种一棵", "主动开始新周期时，可以重新选择树种。"), -1, -2, 0, 8, 0, 24);
        return scroll(content);
    }

    private View gardenCard(Habit habit) {
        LinearLayout garden = card(Color.rgb(225, 236, 218));
        garden.setPadding(dp(14), dp(14), dp(14), dp(14));
        garden.setOnClickListener(v -> openHabit(habit));

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.addView(text(habit.name, 19, TEXT, true), new LinearLayout.LayoutParams(0, -2, 1));
        header.addView(chip("成年 " + habit.matureTreeCount() + "  ·  枯萎 " + habit.witheredTreeCount(), SURFACE, GREEN));
        garden.addView(header);

        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout strip = new LinearLayout(this);
        strip.setGravity(Gravity.BOTTOM);
        for (GardenTree tree : habit.gardenTrees()) {
            strip.addView(gardenTreeSlot(habit, tree), new LinearLayout.LayoutParams(dp(126), dp(178)));
        }
        scroll.addView(strip, new HorizontalScrollView.LayoutParams(-2, -2));
        add(garden, scroll, -1, dp(184), 0, 10, 0, 0);

        if (!habit.hasActiveTree()) {
            Button plant = secondaryButton("＋  再种一棵");
            plant.setOnClickListener(v -> openPlantPicker(habit));
            add(garden, plant, -1, dp(42), 0, 8, 0, 0);
        }
        return garden;
    }

    private View gardenTreeSlot(Habit habit, GardenTree tree) {
        LinearLayout slot = new LinearLayout(this);
        slot.setOrientation(LinearLayout.VERTICAL);
        slot.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM);
        TreeView treeView = new TreeView(this, tree.species, tree.stage(), tree.health(dateFor(habit)));
        slot.addView(treeView, new LinearLayout.LayoutParams(dp(118), dp(142)));
        String label = tree.status == GardenTree.Status.ACTIVE
                ? "培养中 · " + Habit.STAGE_NAMES[tree.stage()]
                : tree.status == GardenTree.Status.MATURE ? "已长成" : "已枯萎";
        TextView caption = text(label, 11, tree.status == GardenTree.Status.WITHERED ? DANGER : TEXT, true);
        caption.setGravity(Gravity.CENTER);
        slot.addView(caption, new LinearLayout.LayoutParams(-1, dp(28)));
        return slot;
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
        Habit.Health health = healthOf(habit);
        TreeView tree = new TreeView(this, habit.displaySpecies(), habit.stage(), health);
        hero.addView(tree, new LinearLayout.LayoutParams(-1, dp(265)));
        int[] colors = healthColors(health);
        LinearLayout statusRow = new LinearLayout(this);
        statusRow.setGravity(Gravity.CENTER);
        statusRow.addView(chip(health.label, colors[0], colors[1]));
        add(statusRow, chip(scheduleLabel(habit), SOFT_GREEN, GREEN), -2, -2, 8, 0, 0, 0);
        hero.addView(statusRow, new LinearLayout.LayoutParams(-2, -2));
        add(hero, text("第 " + (habit.stage() + 1) + " 阶段 · " + Habit.STAGE_NAMES[habit.stage()], 20, TEXT, true), -2, -2, 0, 13, 0, 3);
        String progressLabel;
        if (!habit.hasActiveTree()) {
            progressLabel = health == Habit.Health.MATURE
                    ? "这棵树已长成，等待你主动种下一棵"
                    : "这棵树已永久枯萎，但会留在花园里";
        } else {
            progressLabel = "再完成 " + (habit.nextStageTarget() - habit.currentTreeWaterCount())
                    + " 个周期进入下一阶段 · 本周期 " + habit.periodProgress(dateFor(habit))
                    + " / " + habit.targetCount + " · 漏浇 " + habit.currentMisses() + " / " + habit.currentMissLimit();
        }
        hero.addView(text(progressLabel, 13, MUTED, false));
        add(hero, progressBar(habit), -1, dp(7), 0, 13, 0, 0);
        add(content, hero, -1, -2, 0, 18, 0, 0);
        if (developerMode) add(content, developerToolsCard(habit), -1, -2, 0, 14, 0, 0);
        boolean awaitingPlant = !habit.hasActiveTree();
        boolean wateredToday = habit.wateredOn(dateFor(habit));
        String detailWaterLabel = awaitingPlant ? "＋  再种一棵" : wateredToday ? "本周期已经完成 ✓"
                : "给小树浇水  " + habit.periodProgress(dateFor(habit)) + " / " + habit.targetCount;
        Button water = primaryButton(detailWaterLabel);
        water.setEnabled(awaitingPlant || !wateredToday);
        water.setAlpha(!awaitingPlant && wateredToday ? .55f : 1f);
        water.setOnClickListener(v -> {
            if (habit.hasActiveTree()) waterHabit(habit); else openPlantPicker(habit);
        });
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
        delete.setOnClickListener(v -> showDeleteConfirmation(habit));
        actions.addView(edit, weightedWithMargins(0, 0, 6, 0));
        actions.addView(delete, weightedWithMargins(6, 0, 0, 0));
        add(content, actions, -1, dp(48), 0, 24, 0, 28);
        return scroll(content);
    }

    private void showDeleteConfirmation(Habit habit) {
        Dialog dialog = new Dialog(this);
        dialog.setCancelable(true);
        dialog.setCanceledOnTouchOutside(true);

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(22), dp(22), dp(22), dp(20));
        panel.setBackground(rounded(SURFACE, 22));

        TextView icon = text("🍂", 34, TEXT, false);
        icon.setGravity(Gravity.CENTER);
        panel.addView(icon, new LinearLayout.LayoutParams(-1, dp(48)));
        TextView title = text("删除这个习惯？", 20, TEXT, true);
        title.setGravity(Gravity.CENTER);
        add(panel, title, -1, -2, 0, 8, 0, 0);
        TextView message = text("“" + habit.name + "”的整座花园、所有树木和浇水记录都将被删除，且无法恢复。", 13, MUTED, false);
        message.setGravity(Gravity.CENTER);
        add(panel, message, -1, -2, 0, 9, 0, 0);

        LinearLayout actions = new LinearLayout(this);
        Button cancel = secondaryButton("取消");
        cancel.setOnClickListener(v -> dialog.dismiss());
        Button confirm = dangerButton("确认删除");
        confirm.setOnClickListener(v -> {
            dialog.dismiss();
            habits.remove(habit);
            store.save(habits);
            activeHabit = null;
            go(Page.TODAY);
        });
        actions.addView(cancel, weightedWithMargins(0, 0, 6, 0));
        actions.addView(confirm, weightedWithMargins(6, 0, 0, 0));
        add(panel, actions, -1, dp(48), 0, 22, 0, 0);

        dialog.setContentView(panel);
        Window dialogWindow = dialog.getWindow();
        if (dialogWindow != null) {
            dialogWindow.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            dialogWindow.setDimAmount(.38f);
        }
        dialog.show();
        if (dialogWindow != null) {
            int maxWidth = Math.min(dp(360), getResources().getDisplayMetrics().widthPixels - dp(44));
            dialogWindow.setLayout(maxWidth, WindowManager.LayoutParams.WRAP_CONTENT);
            dialogWindow.setGravity(Gravity.CENTER);
        }
    }

    private View buildPlantTreePage() {
        if (activeHabit == null || !habits.contains(activeHabit) || activeHabit.hasActiveTree()) {
            page = Page.TODAY;
            return withBottomNavigation(buildTodayPage(), Page.TODAY);
        }
        Habit habit = activeHabit;
        LinearLayout content = pageColumn();
        content.addView(simpleHeader("选择下一棵树", "为“" + habit.name + "”的花园添一位新成员。", () -> go(plantReturnPage)));
        add(content, text("每一轮都可以自由选择树种。已经留在花园里的树不会改变。", 13, MUTED, false), -1, -2, 1, 19, 1, 14);

        final int[] selected = {habit.displaySpecies()};
        final View[] choices = new View[SPECIES_NAMES.length];
        for (int i = 0; i < SPECIES_NAMES.length; i++) {
            final int species = i;
            LinearLayout choice = new LinearLayout(this);
            choice.setOrientation(LinearLayout.HORIZONTAL);
            choice.setGravity(Gravity.CENTER_VERTICAL);
            choice.setPadding(dp(8), dp(5), dp(14), dp(5));
            TreeView preview = new TreeView(this, species, 5, Habit.Health.MATURE);
            choice.addView(preview, new LinearLayout.LayoutParams(dp(124), dp(124)));
            LinearLayout copy = new LinearLayout(this);
            copy.setOrientation(LinearLayout.VERTICAL);
            copy.addView(text(SPECIES_NAMES[species], 18, TEXT, true));
            add(copy, text(SPECIES_DESCRIPTIONS[species], 12, MUTED, false), -1, -2, 0, 5, 0, 0);
            choice.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
            TextView marker = text("✓", 18, Color.WHITE, true);
            marker.setGravity(Gravity.CENTER);
            marker.setTag("marker");
            choice.addView(marker, new LinearLayout.LayoutParams(dp(32), dp(32)));
            choices[i] = choice;
            add(content, choice, -1, dp(136), 0, i == 0 ? 0 : 10, 0, 0);
        }
        stylePlantChoices(choices, selected[0]);

        Button confirm = primaryButton("种下这棵" + SPECIES_NAMES[selected[0]]);
        confirm.setOnClickListener(v -> plantTree(habit, selected[0]));
        for (View choice : choices) {
            choice.setOnClickListener(v -> {
                for (int i = 0; i < choices.length; i++) {
                    if (choices[i] == v) {
                        selected[0] = i;
                        break;
                    }
                }
                stylePlantChoices(choices, selected[0]);
                confirm.setText("种下这棵" + SPECIES_NAMES[selected[0]]);
            });
        }
        add(content, confirm, -1, dp(54), 0, 24, 0, 28);
        return scroll(content);
    }

    private void stylePlantChoices(View[] choices, int selected) {
        for (int i = 0; i < choices.length; i++) {
            if (choices[i] == null) continue;
            boolean active = i == selected;
            choices[i].setBackground(active
                    ? outlinedRounded(SURFACE, 18, GREEN, 2)
                    : rounded(SURFACE, 18));
            View marker = choices[i].findViewWithTag("marker");
            if (marker != null) {
                marker.setBackground(active ? rounded(GREEN, 99) : rounded(Color.TRANSPARENT, 99));
                marker.setVisibility(active ? View.VISIBLE : View.INVISIBLE);
            }
        }
    }

    private View buildHabitForm(Habit existing) {
        boolean editing = existing != null;
        LinearLayout content = pageColumn();
        Runnable back = () -> go(editing ? Page.DETAIL : Page.TODAY);
        content.addView(simpleHeader(editing ? "编辑习惯" : "创建习惯", editing ? "调整习惯名称与执行周期。" : "先选一棵喜欢的树，再为习惯命名。", back));
        final int[] species = {editing ? existing.displaySpecies() : 0};

        add(content, text(editing ? "当前树种" : "选择小树", 13, MUTED, true), -1, -2, 0, 20, 0, 8);
        if (editing) {
            LinearLayout currentTree = card(SURFACE);
            currentTree.setOrientation(LinearLayout.HORIZONTAL);
            currentTree.setGravity(Gravity.CENTER_VERTICAL);
            currentTree.setPadding(dp(7), dp(5), dp(15), dp(5));
            currentTree.addView(new TreeView(this, species[0], 5, Habit.Health.MATURE), new LinearLayout.LayoutParams(dp(116), dp(116)));
            LinearLayout copy = new LinearLayout(this);
            copy.setOrientation(LinearLayout.VERTICAL);
            copy.addView(text(SPECIES_NAMES[species[0]], 17, TEXT, true));
            add(copy, text("当前这棵不可更换；下一轮可重新选择", 12, MUTED, false), -1, -2, 0, 4, 0, 0);
            currentTree.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
            content.addView(currentTree, new LinearLayout.LayoutParams(-1, dp(126)));
        } else {
            LinearLayout speciesRow = new LinearLayout(this);
            final View[] speciesChoices = new View[SPECIES_NAMES.length];
            for (int i = 0; i < SPECIES_NAMES.length; i++) {
                final int index = i;
                LinearLayout choice = new LinearLayout(this);
                choice.setOrientation(LinearLayout.VERTICAL);
                choice.setGravity(Gravity.CENTER);
                choice.setPadding(dp(2), dp(2), dp(2), dp(6));
                choice.addView(new TreeView(this, index, 5, Habit.Health.MATURE), new LinearLayout.LayoutParams(-1, dp(105)));
                TextView name = text(SPECIES_NAMES[index], 13, TEXT, true);
                name.setGravity(Gravity.CENTER);
                choice.addView(name, new LinearLayout.LayoutParams(-1, dp(26)));
                choice.setOnClickListener(v -> {
                    species[0] = index;
                    styleFormSpeciesChoices(speciesChoices, species[0]);
                });
                speciesChoices[i] = choice;
                speciesRow.addView(choice, weightedWithMargins(i == 0 ? 0 : 4, 0, i == 2 ? 0 : 4, 0));
            }
            styleFormSpeciesChoices(speciesChoices, species[0]);
            content.addView(speciesRow, new LinearLayout.LayoutParams(-1, dp(137)));
        }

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
        LinearLayout schedule = card(SURFACE);
        schedule.setOrientation(LinearLayout.HORIZONTAL);
        schedule.setGravity(Gravity.CENTER_VERTICAL);
        schedule.setPadding(dp(14), dp(9), dp(14), dp(9));
        schedule.addView(text("每", 15, TEXT, true));
        EditText daysInput = numberInput(editing ? existing.periodDays : 1, "天数");
        add(schedule, daysInput, dp(66), dp(46), 8, 0, 8, 0);
        schedule.addView(text("天完成", 15, TEXT, true));
        EditText countInput = numberInput(editing ? existing.targetCount : 1, "次数");
        add(schedule, countInput, dp(66), dp(46), 8, 0, 8, 0);
        schedule.addView(text("次", 15, TEXT, true));
        content.addView(schedule, new LinearLayout.LayoutParams(-1, dp(64)));

        LinearLayout schedulePresets = new LinearLayout(this);
        int[][] presets = {{1, 1}, {1, 8}, {7, 3}};
        String[] presetLabels = {"每天 1 次", "每天 8 次", "7 天 3 次"};
        for (int i = 0; i < presets.length; i++) {
            final int index = i;
            Button preset = smallChoice(presetLabels[i], false);
            preset.setOnClickListener(v -> {
                daysInput.setText(String.valueOf(presets[index][0]));
                countInput.setText(String.valueOf(presets[index][1]));
            });
            schedulePresets.addView(preset, weightedWithMargins(i == 0 ? 0 : 4, 0, i == presets.length - 1 ? 0 : 4, 0));
        }
        add(content, schedulePresets, -1, dp(42), 0, 8, 0, 0);
        TextView scheduleError = text("天数需为 1～365，次数需为 1～99", 12, DANGER, false);
        scheduleError.setVisibility(View.GONE);
        add(content, scheduleError, -1, -2, 3, 5, 0, 0);
        add(content, text("每点击一次记一次进度；达到目标次数后，本周期才成功并推动树成长。", 12, MUTED, false), -1, -2, 2, 8, 2, 0);
        Button save = primaryButton(editing ? "保存修改" : "种下这棵树");
        save.setOnClickListener(v -> {
            String name = input.getText().toString().trim();
            if (name.isEmpty()) { error.setVisibility(View.VISIBLE); return; }
            int periodDays = parsePositiveInt(daysInput);
            int targetCount = parsePositiveInt(countInput);
            if (periodDays < 1 || periodDays > 365 || targetCount < 1 || targetCount > 99) {
                scheduleError.setVisibility(View.VISIBLE);
                return;
            }
            error.setVisibility(View.GONE);
            scheduleError.setVisibility(View.GONE);
            if (editing) {
                existing.name = name;
                existing.changeSchedule(periodDays, targetCount, dateFor(existing));
                store.save(habits);
                go(Page.DETAIL);
            } else {
                habits.add(new Habit(name, species[0], periodDays, targetCount));
                store.save(habits);
                go(Page.TODAY);
            }
        });
        add(content, save, -1, dp(54), 0, 28, 0, 28);
        return scroll(content);
    }

    private void styleFormSpeciesChoices(View[] choices, int selected) {
        for (int i = 0; i < choices.length; i++) {
            if (choices[i] == null) continue;
            choices[i].setBackground(i == selected
                    ? outlinedRounded(SURFACE, 15, GREEN, 2)
                    : rounded(SURFACE, 15));
        }
    }

    private EditText numberInput(int value, String description) {
        EditText input = new EditText(this);
        input.setText(String.valueOf(value));
        input.setTextSize(16);
        input.setTextColor(TEXT);
        input.setGravity(Gravity.CENTER);
        input.setSingleLine(true);
        input.setSelectAllOnFocus(true);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(3)});
        input.setContentDescription(description);
        input.setPadding(dp(5), 0, dp(5), 0);
        input.setBackground(rounded(SOFT_GREEN, 12));
        return input;
    }

    private int parsePositiveInt(EditText input) {
        try {
            return Integer.parseInt(input.getText().toString().trim());
        } catch (Exception ignored) {
            return -1;
        }
    }

    private String scheduleLabel(Habit habit) {
        return "每 " + habit.periodDays + " 天 " + habit.targetCount + " 次";
    }

    private View buildSettingsPage() {
        LinearLayout content = pageColumn();
        content.addView(simpleHeader("设置", "了解树木成长与花园规则。", () -> go(Page.TODAY)));
        add(content, text("成长规则", 17, TEXT, true), -1, -2, 2, 24, 0, 5);
        add(content, infoRow("✓", "30 个成功周期长成", "1、3、5、7、14 个成功周期构成五段成长路程。"), -1, -2, 0, 8, 0, 0);
        add(content, infoRow("◷", "自定义执行周期", "可设置每 N 天完成 M 次；达到 M 次才算一个成功周期。"), -1, -2, 0, 8, 0, 0);
        add(content, infoRow("💧", "阶段容错", "每个未达标周期算一次漏浇；各阶段达到 1、1、2、3、7 次时永久枯萎。"), -1, -2, 0, 8, 0, 0);
        add(content, infoRow("🍂", "不可复苏", "枯萎树会留在花园，但不能继续浇水。"), -1, -2, 0, 8, 0, 0);
        add(content, infoRow("🌳", "成年树", "完成后永久留在花园，不会自动种新树。"), -1, -2, 0, 8, 0, 0);
        add(content, infoRow("🌱", "手动重新种植", "点击“再种一棵”并选择树种后，才开始新周期。"), -1, -2, 0, 8, 0, 0);
        add(content, text("数据与版本", 17, TEXT, true), -1, -2, 2, 26, 0, 5);
        add(content, infoRow("⌂", "本地保存", "习惯和浇水记录只保存在这台手机上。"), -1, -2, 0, 8, 0, 0);
        View versionRow = infoRow("i", "习惯森林 MVP", "版本 0.9.2");
        if (isDebuggable() && !developerMode) versionRow.setOnClickListener(v -> handleDeveloperVersionTap());
        add(content, versionRow, -1, -2, 0, 8, 0, developerMode ? 0 : 24);
        if (developerMode) {
            add(content, text("开发者模式", 17, DEVELOPER_ORANGE, true), -1, -2, 2, 26, 0, 5);
            add(content, infoRow("⚒", "测试数据已隔离", "当前所有操作都不会修改正式花园。"), -1, -2, 0, 8, 0, 0);
            Button exitDeveloper = dangerButton("退出开发者模式");
            exitDeveloper.setOnClickListener(v -> disableDeveloperMode());
            add(content, exitDeveloper, -1, dp(48), 0, 12, 0, 24);
        }
        return scroll(content);
    }

    private View buildDeveloperSetupPage() {
        LinearLayout content = pageColumn();
        content.addView(simpleHeader("开启开发者模式", "选择测试环境的起点。", () -> go(Page.SETTINGS)));
        LinearLayout notice = card(Color.rgb(253, 239, 222));
        notice.setPadding(dp(17), dp(16), dp(17), dp(16));
        notice.addView(text("正式数据不会被修改", 17, DEVELOPER_ORANGE, true));
        add(notice, text("开发者模式使用独立存储。退出后会立即回到真实日期和正式花园。", 13, MUTED, false), -1, -2, 0, 8, 0, 0);
        add(content, notice, -1, -2, 0, 24, 0, 0);

        Button copy = primaryButton("复制当前花园到测试环境");
        copy.setOnClickListener(v -> enableDeveloperMode(true));
        add(content, copy, -1, dp(54), 0, 18, 0, 0);
        Button blank = secondaryButton("创建空白测试花园");
        blank.setOnClickListener(v -> enableDeveloperMode(false));
        add(content, blank, -1, dp(54), 0, 12, 0, 0);
        add(content, text("复制只会生成测试副本；之后的模拟打卡、枯萎和重置都只发生在副本中。", 12, MUTED, false), -1, -2, 4, 14, 4, 24);
        return scroll(content);
    }

    private void handleDeveloperVersionTap() {
        developerVersionTaps += 1;
        int remaining = 7 - developerVersionTaps;
        if (remaining > 0) {
            Toast.makeText(this, "再点击 " + remaining + " 次开启开发者模式", Toast.LENGTH_SHORT).show();
        } else {
            developerVersionTaps = 0;
            go(Page.DEVELOPER_SETUP);
        }
    }

    private void enableDeveloperMode(boolean copyCurrentData) {
        HabitStore developerStore = new HabitStore(this, HabitStore.DEVELOPER_PREFS);
        if (copyCurrentData) developerStore.save(habits); else developerStore.clear();
        developerPreferences.edit().clear().putBoolean(DEVELOPER_ENABLED, true).apply();
        developerMode = true;
        store = developerStore;
        habits.clear();
        habits.addAll(store.load());
        for (Habit habit : habits) setDeveloperDate(habit, LocalDate.now());
        activeHabit = null;
        evaluatedDate = "";
        page = Page.TODAY;
        evaluateCompletedDays();
        Toast.makeText(this, "开发者模式已开启，正式数据不受影响", Toast.LENGTH_LONG).show();
        render();
    }

    private void disableDeveloperMode() {
        store.save(habits);
        developerPreferences.edit().putBoolean(DEVELOPER_ENABLED, false).apply();
        developerMode = false;
        store = new HabitStore(this, HabitStore.NORMAL_PREFS);
        habits.clear();
        habits.addAll(store.load());
        activeHabit = null;
        evaluatedDate = "";
        page = Page.TODAY;
        evaluateCompletedDays();
        Toast.makeText(this, "已返回普通模式", Toast.LENGTH_SHORT).show();
        render();
    }

    private View withDeveloperBanner(View screen) {
        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        LinearLayout banner = new LinearLayout(this);
        banner.setGravity(Gravity.CENTER);
        banner.setBackgroundColor(Color.rgb(253, 232, 207));
        TextView label = text("⚒  开发者模式  ·  测试数据与正式花园隔离", 12, DEVELOPER_ORANGE, true);
        label.setGravity(Gravity.CENTER);
        banner.addView(label, new LinearLayout.LayoutParams(-1, -1));
        shell.addView(banner, new LinearLayout.LayoutParams(-1, dp(34)));
        shell.addView(screen, new LinearLayout.LayoutParams(-1, 0, 1));
        return shell;
    }

    private boolean isDebuggable() {
        return (getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0;
    }

    private LocalDate dateFor(Habit habit) {
        if (!developerMode) return LocalDate.now();
        String raw = developerPreferences.getString(DEVELOPER_DATE_PREFIX + habit.id, Habit.today());
        try {
            return LocalDate.parse(raw);
        } catch (Exception ignored) {
            return LocalDate.now();
        }
    }

    private void setDeveloperDate(Habit habit, LocalDate date) {
        developerPreferences.edit().putString(DEVELOPER_DATE_PREFIX + habit.id, date.toString()).apply();
    }

    private Habit.Health healthOf(Habit habit) {
        return habit.health(dateFor(habit));
    }

    private View developerToolsCard(Habit habit) {
        LinearLayout panel = card(Color.rgb(253, 239, 222));
        panel.setPadding(dp(15), dp(14), dp(15), dp(14));
        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        titleRow.addView(text("开发者工具", 17, DEVELOPER_ORANGE, true), new LinearLayout.LayoutParams(0, -2, 1));
        titleRow.addView(chip("模拟日期 " + dateFor(habit), Color.WHITE, DEVELOPER_ORANGE));
        panel.addView(titleRow);

        GardenTree active = habit.activeTree();
        if (active == null) {
            add(panel, text("当前没有培养中的树。先点击“再种一棵”即可继续模拟。", 12, MUTED, false), -1, -2, 0, 10, 0, 0);
            return panel;
        }

        String state = "当前：" + Habit.STAGE_NAMES[active.stage()]
                + "  ·  打卡 " + active.waterCount + " / 30"
                + "  ·  漏浇 " + active.missedInStage + " / " + active.missLimit();
        add(panel, text(state, 12, MUTED, false), -1, -2, 0, 9, 0, 0);

        LinearLayout dayActions = new LinearLayout(this);
        Button success = secondaryButton("＋ 完成一周期");
        success.setOnClickListener(v -> simulateSuccessfulDay(habit));
        Button miss = dangerButton("＋ 漏浇一周期");
        miss.setOnClickListener(v -> simulateMissedDay(habit));
        dayActions.addView(success, weightedWithMargins(0, 0, 5, 0));
        dayActions.addView(miss, weightedWithMargins(5, 0, 0, 0));
        add(panel, dayActions, -1, dp(46), 0, 12, 0, 0);

        LinearLayout jumpActions = new LinearLayout(this);
        Button nextStage = secondaryButton("跳到下一阶段");
        nextStage.setOnClickListener(v -> simulateToNextStage(habit));
        Button mature = secondaryButton("模拟至成年");
        mature.setOnClickListener(v -> simulateToMature(habit));
        jumpActions.addView(nextStage, weightedWithMargins(0, 0, 5, 0));
        jumpActions.addView(mature, weightedWithMargins(5, 0, 0, 0));
        add(panel, jumpActions, -1, dp(46), 0, 9, 0, 0);

        Button reset = dangerButton("重置测试中的当前树");
        reset.setOnClickListener(v -> resetDeveloperTree(habit));
        add(panel, reset, -1, dp(44), 0, 9, 0, 0);
        return panel;
    }

    private void simulateSuccessfulDay(Habit habit) {
        if (!developerMode || !habit.hasActiveTree()) return;
        LocalDate next = nextSimulationPeriod(habit);
        if (!habit.simulateSuccess(next)) return;
        setDeveloperDate(habit, next);
        store.save(habits);
        Toast.makeText(this, habit.hasActiveTree() ? "已模拟完成一个周期" : "模拟完成：这棵树已长成", Toast.LENGTH_SHORT).show();
        render();
    }

    private LocalDate nextSimulationPeriod(Habit habit) {
        return nextSimulationPeriod(habit, dateFor(habit));
    }

    private LocalDate nextSimulationPeriod(Habit habit, LocalDate from) {
        if (habit.activeTree() == null) return from.plusDays(1);
        return habit.nextPeriodStart(from);
    }

    private void simulateMissedDay(Habit habit) {
        if (!developerMode || !habit.hasActiveTree()) return;
        LocalDate next = nextSimulationPeriod(habit);
        habit.simulateMiss(next);
        setDeveloperDate(habit, next);
        store.save(habits);
        Toast.makeText(this, habit.hasActiveTree() ? "已模拟漏浇一个周期" : "达到容错上限，这棵树已永久枯萎", Toast.LENGTH_SHORT).show();
        render();
    }

    private void simulateToNextStage(Habit habit) {
        GardenTree active = habit.activeTree();
        if (!developerMode || active == null) return;
        int target = active.nextStageTarget();
        LocalDate date = dateFor(habit);
        while (habit.hasActiveTree() && habit.currentTreeWaterCount() < target) {
            date = nextSimulationPeriod(habit, date);
            habit.simulateSuccess(date);
        }
        setDeveloperDate(habit, date);
        store.save(habits);
        render();
    }

    private void simulateToMature(Habit habit) {
        if (!developerMode || !habit.hasActiveTree()) return;
        LocalDate date = dateFor(habit);
        while (habit.hasActiveTree()) {
            date = nextSimulationPeriod(habit, date);
            habit.simulateSuccess(date);
        }
        setDeveloperDate(habit, date);
        store.save(habits);
        Toast.makeText(this, "模拟完成：成年树已留在花园", Toast.LENGTH_SHORT).show();
        render();
    }

    private void resetDeveloperTree(Habit habit) {
        if (!developerMode || !habit.resetActiveTree(dateFor(habit))) return;
        store.save(habits);
        Toast.makeText(this, "当前测试树已重置", Toast.LENGTH_SHORT).show();
        render();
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
        Map<LocalDate, Map<String, Integer>> events = new TreeMap<>(Comparator.reverseOrder());
        for (Habit habit : habits) {
            for (String raw : habit.wateringDates) {
                try {
                    Map<String, Integer> day = events.computeIfAbsent(
                            LocalDate.parse(raw), ignored -> new TreeMap<>());
                    day.put(habit.name, day.getOrDefault(habit.name, 0) + 1);
                }
                catch (Exception ignored) { }
            }
        }
        List<View> rows = new ArrayList<>();
        int count = 0;
        for (Map.Entry<LocalDate, Map<String, Integer>> entry : events.entrySet()) {
            List<String> summaries = new ArrayList<>();
            for (Map.Entry<String, Integer> habitEntry : entry.getValue().entrySet()) {
                summaries.add(habitEntry.getKey() + (habitEntry.getValue() > 1 ? " ×" + habitEntry.getValue() : ""));
            }
            rows.add(infoRow("✓", friendlyDate(entry.getKey()), String.join("、", summaries) + " 完成浇水"));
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
        for (Habit habit : habits) total += habit.totalWaterCount();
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
        float fraction;
        if (!habit.hasActiveTree() && healthOf(habit) == Habit.Health.MATURE) {
            fraction = 1f;
        } else {
            fraction = target == current ? 1f
                    : (habit.currentTreeWaterCount() - current) / (float) (target - current);
        }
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
            case MATURE: return new int[]{Color.rgb(225, 238, 205), Color.rgb(69, 112, 44)};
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
