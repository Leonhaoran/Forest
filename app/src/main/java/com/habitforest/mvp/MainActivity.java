package com.habitforest.mvp;

import android.Manifest;
import android.app.Activity;
import android.app.Dialog;
import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.LayoutTransition;
import android.animation.ValueAnimator;
import android.content.ComponentName;
import android.content.ClipData;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.Settings;
import android.net.Uri;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.DragEvent;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.PathInterpolator;
import android.view.animation.OvershootInterpolator;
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
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

public final class MainActivity extends Activity {
    private static final int MAX_HABITS = 5;
    private static final int REQUEST_NOTIFICATIONS = 41;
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
    private static final String ONBOARDING_SETTINGS = "habit_forest_onboarding";
    private static final String ONBOARDING_COMPLETE = "complete";
    private static final String TODAY_SECTION_ORDER = "today_section_order";
    private static final String GARDEN_SECTION_ORDER = "garden_section_order";
    private static final String[] SPECIES_NAMES = {"橡树", "松树", "椰子树"};
    private static final String[] DESERT_SPECIES_NAMES = {"仙人掌", "莲座多肉", "芦荟"};
    private static final String[] SPECIES_DESCRIPTIONS = {
            "枝叶圆润，像一把温暖的绿伞",
            "四季常青，安静而坚定地向上生长",
            "舒展轻盈，为花园带来一点热带气息"
    };
    private static final String[] DESERT_SPECIES_DESCRIPTIONS = {
            "挺拔耐旱，慢慢长出可爱的分枝",
            "叶片饱满，层层舒展成柔和莲座",
            "坚韧清新，成熟后会抽出橙色花序"
    };

    private final List<Habit> habits = new ArrayList<>();
    private final List<TodoItem> todos = new ArrayList<>();
    private HabitStore store;
    private TodoStore todoStore;
    private Page page = Page.TODAY;
    private Habit activeHabit;
    private String evaluatedDate = "";
    private SharedPreferences developerPreferences;
    private SharedPreferences onboardingPreferences;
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
    private boolean wateringAnimationRunning;
    private View undoWaterBar;
    private int undoWaterGeneration;
    private View createModeSwipeSurface;
    private Runnable selectCreateForestMode;
    private Runnable selectCreateDesertMode;
    private Habit.Mode createFormMode = Habit.Mode.FOREST;
    private boolean createModeSwipeConsumed;
    private boolean createModeSwipeRejected;
    private YearMonth historyCalendarMonth = YearMonth.now();
    private LocalDate historySelectedDate = LocalDate.now();
    private View historyCalendarSwipeArea;
    private LinearLayout historyTodoSection;
    private LinearLayout todayTodoSection;
    private TextView todayTodoCountView;
    private boolean todayForestCollapsed;
    private boolean todayDesertCollapsed;
    private boolean todayTodosCollapsed;
    private boolean gardenForestCollapsed;
    private boolean gardenDesertCollapsed;
    private boolean historyCalendarGestureActive;
    private boolean historyCalendarSwipeConsumed;
    private boolean historyCalendarSwipeRejected;
    private float lastPointerRawX = Float.NaN;
    private float lastPointerRawY = Float.NaN;
    private View activeDraggedView;
    private boolean todoToggleAnimationRunning;
    private String todoEntranceAnimationId = "";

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
        onboardingPreferences = getSharedPreferences(ONBOARDING_SETTINGS, MODE_PRIVATE);
        developerMode = isDebuggable() && developerPreferences.getBoolean(DEVELOPER_ENABLED, false);
        store = new HabitStore(this, developerMode ? HabitStore.DEVELOPER_PREFS : HabitStore.NORMAL_PREFS);
        todoStore = new TodoStore(this, developerMode ? TodoStore.DEVELOPER_PREFS : TodoStore.NORMAL_PREFS);
        habits.addAll(store.load());
        todos.addAll(todoStore.load());
        normalizeTodoOrder();
        if (!developerMode && !habits.isEmpty()
                && !onboardingPreferences.getBoolean(ONBOARDING_COMPLETE, false)) {
            // Existing installations should not be interrupted by a first-use guide after upgrading.
            onboardingPreferences.edit().putBoolean(ONBOARDING_COMPLETE, true).apply();
        }
        evaluateCompletedDays();
        if (!openHabitFromReminder(getIntent())) openTodoFromReminder(getIntent());
        render();
        if (!developerMode && habits.isEmpty()
                && !onboardingPreferences.getBoolean(ONBOARDING_COMPLETE, false)) {
            screenHost.post(() -> showOnboarding(true));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (store != null && !evaluationMarker().equals(evaluatedDate)) {
            evaluateCompletedDays();
            render();
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (openHabitFromReminder(intent) || openTodoFromReminder(intent)) render();
    }

    private boolean openHabitFromReminder(Intent intent) {
        if (intent == null || developerMode) return false;
        String habitId = intent.getStringExtra(ReminderScheduler.EXTRA_HABIT_ID);
        if (habitId == null || habitId.isEmpty()) return false;
        intent.removeExtra(ReminderScheduler.EXTRA_HABIT_ID);
        for (Habit habit : habits) {
            if (habit.id.equals(habitId)) {
                activeHabit = habit;
                page = Page.DETAIL;
                return true;
            }
        }
        return false;
    }

    private boolean openTodoFromReminder(Intent intent) {
        if (intent == null || developerMode) return false;
        String todoId = intent.getStringExtra(TodoReminderScheduler.EXTRA_TODO_ID);
        String rawDate = intent.getStringExtra(TodoReminderScheduler.EXTRA_TODO_DATE);
        if (todoId == null || rawDate == null) return false;
        intent.removeExtra(TodoReminderScheduler.EXTRA_TODO_ID);
        intent.removeExtra(TodoReminderScheduler.EXTRA_TODO_DATE);
        try {
            historySelectedDate = LocalDate.parse(rawDate);
            historyCalendarMonth = YearMonth.from(historySelectedDate);
            page = Page.HISTORY;
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    private void evaluateCompletedDays() {
        for (Habit habit : habits) habit.evaluate(dateFor(habit));
        // Saving here also upgrades legacy 0.2 data to the garden schema on first launch.
        persistHabits();
        evaluatedDate = evaluationMarker();
    }

    private void persistHabits() {
        store.save(habits);
        if (!developerMode) ReminderScheduler.scheduleAll(this, habits);
    }

    private void persistTodos() {
        todoStore.save(todos);
        if (!developerMode) TodoReminderScheduler.scheduleAll(this, todos);
    }

    private void normalizeTodoOrder() {
        Map<String, Integer> nextByGroup = new HashMap<>();
        for (TodoItem item : todos) {
            String group = item.date + "|" + item.completed;
            int next = nextByGroup.getOrDefault(group, 0);
            if (item.order < 0) item.order = next;
            nextByGroup.put(group, Math.max(next, item.order + 1));
        }
    }

    private int nextTodoOrder(LocalDate date, boolean completed, TodoItem excluded) {
        int next = 0;
        for (TodoItem item : todos) {
            if (item == excluded || !item.date.equals(date) || item.completed != completed) continue;
            next = Math.max(next, item.order + 1);
        }
        return next;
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
        if (page == Page.CREATE && createModeSwipeSurface != null) {
            return dispatchCreateModeSwipe(event);
        }
        if (page == Page.HISTORY && historyCalendarSwipeArea != null) {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                historyCalendarGestureActive = isPointInside(
                        historyCalendarSwipeArea, event.getRawX(), event.getRawY());
            }
            if (historyCalendarGestureActive) return dispatchHistoryCalendarSwipe(event);
        }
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

    private boolean dispatchHistoryCalendarSwipe(MotionEvent event) {
        if (swipeVelocityTracker == null) swipeVelocityTracker = VelocityTracker.obtain();
        swipeVelocityTracker.addMovement(event);
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                swipeVelocityTracker.clear();
                swipeVelocityTracker.addMovement(event);
                swipeStartX = event.getX();
                swipeStartY = event.getY();
                historyCalendarSwipeConsumed = false;
                historyCalendarSwipeRejected = false;
                historyCalendarSwipeArea.animate().cancel();
                break;
            case MotionEvent.ACTION_MOVE:
                float moveX = event.getX() - swipeStartX;
                float moveY = event.getY() - swipeStartY;
                if (!historyCalendarSwipeConsumed && !historyCalendarSwipeRejected
                        && Math.abs(moveY) > dp(12) && Math.abs(moveY) > Math.abs(moveX) * 1.15f) {
                    historyCalendarSwipeRejected = true;
                } else if (!historyCalendarSwipeConsumed && !historyCalendarSwipeRejected
                        && Math.abs(moveX) > dp(12) && Math.abs(moveX) > Math.abs(moveY) * 1.10f) {
                    historyCalendarSwipeConsumed = true;
                    MotionEvent cancel = MotionEvent.obtain(event);
                    cancel.setAction(MotionEvent.ACTION_CANCEL);
                    super.dispatchTouchEvent(cancel);
                    cancel.recycle();
                }
                if (historyCalendarSwipeConsumed) {
                    float limit = getResources().getDisplayMetrics().widthPixels * .22f;
                    float translation = Math.max(-limit, Math.min(limit, moveX));
                    historyCalendarSwipeArea.setTranslationX(translation);
                    historyCalendarSwipeArea.setAlpha(1f - .14f * Math.min(1f, Math.abs(translation) / limit));
                    return true;
                }
                break;
            case MotionEvent.ACTION_UP:
                if (historyCalendarSwipeConsumed) {
                    float distance = event.getX() - swipeStartX;
                    swipeVelocityTracker.computeCurrentVelocity(1000);
                    float velocity = swipeVelocityTracker.getXVelocity();
                    int width = getResources().getDisplayMetrics().widthPixels;
                    boolean velocityMatches = Math.abs(velocity) > dp(520)
                            && (velocity < 0) == (distance < 0);
                    boolean commit = Math.abs(distance) > width * .16f || velocityMatches;
                    finishHistoryCalendarSwipe(commit, distance < 0, velocity);
                    historyCalendarGestureActive = false;
                    recycleSwipeVelocityTracker();
                    return true;
                }
                historyCalendarGestureActive = false;
                recycleSwipeVelocityTracker();
                break;
            case MotionEvent.ACTION_CANCEL:
                if (historyCalendarSwipeConsumed) finishHistoryCalendarSwipe(false, false, 0f);
                historyCalendarGestureActive = false;
                recycleSwipeVelocityTracker();
                break;
            default:
                break;
        }
        return super.dispatchTouchEvent(event);
    }

    private void finishHistoryCalendarSwipe(boolean commit, boolean swipeLeft, float velocity) {
        View area = historyCalendarSwipeArea;
        historyCalendarSwipeConsumed = false;
        historyCalendarSwipeRejected = false;
        if (area == null) return;
        PathInterpolator easing = new PathInterpolator(.20f, 0f, 0f, 1f);
        if (!commit) {
            area.animate().translationX(0f).alpha(1f).setDuration(230).setInterpolator(easing).start();
            return;
        }
        float exit = (swipeLeft ? -1f : 1f) * getResources().getDisplayMetrics().widthPixels * .22f;
        long duration = Math.abs(velocity) > dp(900) ? 150L : 190L;
        area.animate().translationX(exit).alpha(.55f).setDuration(duration).setInterpolator(easing)
                .withEndAction(() -> {
                    if (area instanceof LinearLayout) changeHistoryMonth(swipeLeft ? 1 : -1, (LinearLayout) area);
                    area.setTranslationX(-exit * .65f);
                    area.setAlpha(.60f);
                    area.animate().translationX(0f).alpha(1f).setDuration(260)
                            .setInterpolator(easing).start();
                }).start();
    }

    private boolean isPointInside(View view, float rawX, float rawY) {
        if (view == null || view.getVisibility() != View.VISIBLE) return false;
        int[] location = new int[2];
        view.getLocationOnScreen(location);
        return rawX >= location[0] && rawX <= location[0] + view.getWidth()
                && rawY >= location[1] && rawY <= location[1] + view.getHeight();
    }

    private boolean dispatchCreateModeSwipe(MotionEvent event) {
        if (swipeVelocityTracker == null) swipeVelocityTracker = VelocityTracker.obtain();
        swipeVelocityTracker.addMovement(event);
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                swipeVelocityTracker.clear();
                swipeVelocityTracker.addMovement(event);
                swipeStartX = event.getX();
                swipeStartY = event.getY();
                createModeSwipeConsumed = false;
                createModeSwipeRejected = findEditTextAt(screenHost, event.getRawX(), event.getRawY());
                createModeSwipeSurface.animate().cancel();
                break;
            case MotionEvent.ACTION_MOVE:
                float moveX = event.getX() - swipeStartX;
                float moveY = event.getY() - swipeStartY;
                boolean canSwitch = moveX < 0
                        ? createFormMode == Habit.Mode.FOREST
                        : createFormMode == Habit.Mode.DESERT;
                if (!createModeSwipeConsumed && !createModeSwipeRejected && Math.abs(moveY) > dp(12)
                        && Math.abs(moveY) > Math.abs(moveX) * 1.15f) {
                    createModeSwipeRejected = true;
                } else if (!createModeSwipeConsumed && !createModeSwipeRejected && canSwitch
                        && Math.abs(moveX) > dp(12) && Math.abs(moveX) > Math.abs(moveY) * 1.10f) {
                    createModeSwipeConsumed = true;
                    MotionEvent cancel = MotionEvent.obtain(event);
                    cancel.setAction(MotionEvent.ACTION_CANCEL);
                    super.dispatchTouchEvent(cancel);
                    cancel.recycle();
                }
                if (createModeSwipeConsumed) {
                    float limit = getResources().getDisplayMetrics().widthPixels * .22f;
                    float translation = Math.max(-limit, Math.min(limit, moveX));
                    createModeSwipeSurface.setTranslationX(translation);
                    createModeSwipeSurface.setAlpha(1f - .18f * Math.min(1f, Math.abs(translation) / limit));
                    return true;
                }
                break;
            case MotionEvent.ACTION_UP:
                if (createModeSwipeConsumed) {
                    float distance = event.getX() - swipeStartX;
                    swipeVelocityTracker.computeCurrentVelocity(1000);
                    float velocity = swipeVelocityTracker.getXVelocity();
                    int width = getResources().getDisplayMetrics().widthPixels;
                    boolean commit = Math.abs(distance) > width * .16f || Math.abs(velocity) > dp(520);
                    finishCreateModeSwipe(commit, distance < 0, velocity);
                    recycleSwipeVelocityTracker();
                    return true;
                }
                recycleSwipeVelocityTracker();
                break;
            case MotionEvent.ACTION_CANCEL:
                if (createModeSwipeConsumed) finishCreateModeSwipe(false, false, 0f);
                recycleSwipeVelocityTracker();
                break;
            default:
                break;
        }
        return super.dispatchTouchEvent(event);
    }

    private void finishCreateModeSwipe(boolean commit, boolean swipeLeft, float velocity) {
        View surface = createModeSwipeSurface;
        createModeSwipeConsumed = false;
        createModeSwipeRejected = false;
        if (surface == null) return;
        PathInterpolator easing = new PathInterpolator(.20f, 0f, 0f, 1f);
        if (!commit) {
            surface.animate().translationX(0f).alpha(1f).setDuration(240).setInterpolator(easing).start();
            return;
        }
        float exit = (swipeLeft ? -1f : 1f) * getResources().getDisplayMetrics().widthPixels * .22f;
        long duration = Math.abs(velocity) > dp(900) ? 150L : 190L;
        surface.animate().translationX(exit).alpha(.55f).setDuration(duration).setInterpolator(easing)
                .withEndAction(() -> {
                    if (swipeLeft && selectCreateDesertMode != null) selectCreateDesertMode.run();
                    else if (!swipeLeft && selectCreateForestMode != null) selectCreateForestMode.run();
                    surface.setTranslationX(-exit * .65f);
                    surface.setAlpha(.60f);
                    surface.animate().translationX(0f).alpha(1f).setDuration(260)
                            .setInterpolator(easing).start();
                }).start();
    }

    private boolean findEditTextAt(View root, float rawX, float rawY) {
        if (root == null || root.getVisibility() != View.VISIBLE) return false;
        int[] location = new int[2];
        root.getLocationOnScreen(location);
        if (rawX < location[0] || rawX > location[0] + root.getWidth()
                || rawY < location[1] || rawY > location[1] + root.getHeight()) return false;
        if (root instanceof EditText) return true;
        if (!(root instanceof ViewGroup)) return false;
        ViewGroup group = (ViewGroup) root;
        for (int i = group.getChildCount() - 1; i >= 0; i--) {
            if (findEditTextAt(group.getChildAt(i), rawX, rawY)) return true;
        }
        return false;
    }

    private Page adjacentMainPage(boolean swipeLeft) {
        Page[] pages = {Page.TODAY, Page.FOREST, Page.HISTORY, Page.SETTINGS};
        int current = page == Page.FOREST ? 1 : page == Page.HISTORY ? 2 : page == Page.SETTINGS ? 3 : 0;
        int next = current + (swipeLeft ? 1 : -1);
        return next < 0 || next >= pages.length ? null : pages[next];
    }

    private boolean canSwitchMainPage(boolean swipeLeft) {
        return adjacentMainPage(swipeLeft) != null;
    }

    private void prepareInteractiveSwipe(boolean swipeLeft) {
        swipeTargetPage = adjacentMainPage(swipeLeft);
        if (swipeTargetPage == null || mainContentHost == null) return;
        if (swipeTargetPage == Page.HISTORY && page != Page.HISTORY) resetHistoryToToday();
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
        if (target == Page.HISTORY && page != Page.HISTORY) resetHistoryToToday();
        page = target;
        render();
    }

    private void resetHistoryToToday() {
        historySelectedDate = LocalDate.now();
        historyCalendarMonth = YearMonth.now();
    }

    private boolean isMainPage(Page value) {
        return value == Page.TODAY || value == Page.FOREST || value == Page.HISTORY || value == Page.SETTINGS;
    }

    private View buildMainPage(Page value) {
        if (value == Page.FOREST) return buildForestPage();
        if (value == Page.HISTORY) return buildHistoryPage();
        if (value == Page.SETTINGS) return buildSettingsPage();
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
        cancelAndRemoveChildrenExcept(mainContentHost, old);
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
        cancelAndRemoveChildrenExcept(screenHost, old);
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

    private void cancelAndRemoveChildrenExcept(ViewGroup parent, View keep) {
        List<View> snapshot = new ArrayList<>();
        for (int i = 0; i < parent.getChildCount(); i++) snapshot.add(parent.getChildAt(i));
        for (View child : snapshot) {
            child.animate().cancel();
            if (child != keep && child.getParent() == parent) parent.removeView(child);
        }
    }

    private int pageDepth(Page value) {
        if (value == Page.EDIT || value == Page.PLANT || value == Page.DEVELOPER_SETUP) return 2;
        if (value == Page.CREATE || value == Page.DETAIL) return 1;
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
        nav.addView(navButton("🌳\n花园", Page.FOREST, selected), weighted());
        nav.addView(navButton("▦\n足迹", Page.HISTORY, selected), weighted());
        nav.addView(navButton("⚙\n设置", Page.SETTINGS, selected), weighted());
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

        List<Habit> forestHabits = new ArrayList<>();
        List<Habit> desertHabits = new ArrayList<>();
        for (Habit habit : habits) {
            if (habit.mode == Habit.Mode.DESERT) desertHabits.add(habit); else forestHabits.add(habit);
        }

        SectionChevronView forestToggle = new SectionChevronView(this, todayForestCollapsed);
        LinearLayout forestHeader = todaySectionHeader(
                "森林", forestHabits.size(), forestToggle, todayForestCollapsed);
        LinearLayout forestSection = todaySectionContainer();
        forestSection.setTag("FOREST");
        forestSection.addView(forestHeader, new LinearLayout.LayoutParams(-1, dp(48)));
        LinearLayout forestBody = todayHabitSectionBody(forestHabits, Habit.Mode.FOREST);
        forestBody.setVisibility(todayForestCollapsed ? View.GONE : View.VISIBLE);
        forestSection.addView(forestBody, new LinearLayout.LayoutParams(-1, -2));
        forestHeader.setOnClickListener(v -> {
            todayForestCollapsed = !todayForestCollapsed;
            forestToggle.setCollapsed(todayForestCollapsed);
            animateTodaySectionCount(forestHeader, todayForestCollapsed);
            animateTodayCollapsibleSection(forestBody, !todayForestCollapsed);
        });

        SectionChevronView desertToggle = new SectionChevronView(this, todayDesertCollapsed);
        LinearLayout desertHeader = todaySectionHeader(
                "沙漠", desertHabits.size(), desertToggle, todayDesertCollapsed);
        LinearLayout desertSection = todaySectionContainer();
        desertSection.setTag("DESERT");
        desertSection.addView(desertHeader, new LinearLayout.LayoutParams(-1, dp(48)));
        LinearLayout desertBody = todayHabitSectionBody(desertHabits, Habit.Mode.DESERT);
        desertBody.setVisibility(todayDesertCollapsed ? View.GONE : View.VISIBLE);
        desertSection.addView(desertBody, new LinearLayout.LayoutParams(-1, -2));
        desertHeader.setOnClickListener(v -> {
            todayDesertCollapsed = !todayDesertCollapsed;
            desertToggle.setCollapsed(todayDesertCollapsed);
            animateTodaySectionCount(desertHeader, todayDesertCollapsed);
            animateTodayCollapsibleSection(desertBody, !todayDesertCollapsed);
        });

        List<TodoItem> todayItems = todosOn(LocalDate.now());
        SectionChevronView todoToggle = new SectionChevronView(this, todayTodosCollapsed);
        LinearLayout todoHeader = todaySectionHeader(
                "叶签", todayItems.size(), todoToggle, todayTodosCollapsed);
        LinearLayout todoSection = todaySectionContainer();
        todoSection.setTag("TODO");
        todoSection.addView(todoHeader, new LinearLayout.LayoutParams(-1, dp(48)));
        todayTodoSection = new LinearLayout(this);
        todayTodoSection.setOrientation(LinearLayout.VERTICAL);
        todayTodoSection.setClipChildren(false);
        todayTodoSection.setClipToPadding(false);
        renderTodayTodoSection();
        todayTodoSection.setVisibility(todayTodosCollapsed ? View.GONE : View.VISIBLE);
        todoSection.addView(todayTodoSection, new LinearLayout.LayoutParams(-1, -2));
        todoHeader.setOnClickListener(v -> {
            todayTodosCollapsed = !todayTodosCollapsed;
            todoToggle.setCollapsed(todayTodosCollapsed);
            animateTodaySectionCount(todoHeader, todayTodosCollapsed);
            animateTodayCollapsibleSection(todayTodoSection, !todayTodosCollapsed);
        });

        LinearLayout sections = new LinearLayout(this);
        sections.setOrientation(LinearLayout.VERTICAL);
        LayoutTransition reorderTransition = new LayoutTransition();
        reorderTransition.setDuration(180L);
        reorderTransition.enableTransitionType(LayoutTransition.CHANGING);
        sections.setLayoutTransition(reorderTransition);
        Map<String, View> sectionViews = new HashMap<>();
        sectionViews.put("FOREST", forestSection);
        sectionViews.put("DESERT", desertSection);
        sectionViews.put("TODO", todoSection);
        for (String key : loadTodaySectionOrder()) {
            View section = sectionViews.get(key);
            if (section != null) sections.addView(section, todaySectionLayoutParams(sections.getChildCount() == 0));
        }
        configureTodaySectionDrag(sections, forestSection, forestHeader);
        configureTodaySectionDrag(sections, desertSection, desertHeader);
        configureTodaySectionDrag(sections, todoSection, todoHeader);
        addTodayDragPressFeedback(forestHeader, forestSection);
        addTodayDragPressFeedback(desertHeader, desertSection);
        addTodayDragPressFeedback(todoHeader, todoSection);
        content.addView(sections, new LinearLayout.LayoutParams(-1, -2));
        add(content, new View(this), -1, dp(20), 0, 0, 0, 0);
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
        return row;
    }

    private LinearLayout todaySectionHeader(String title, int count, SectionChevronView toggle,
                                            boolean collapsed) {
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(14), 0, dp(8), 0);
        header.setBackgroundColor(Color.TRANSPARENT);
        header.setClickable(true);
        header.setFocusable(true);
        header.addView(text(title, 17, TEXT, true), new LinearLayout.LayoutParams(0, -2, 1));
        TextView countChip = chip(String.valueOf(count), SOFT_GREEN, GREEN);
        countChip.setTag("today_section_count");
        countChip.setVisibility(collapsed ? View.VISIBLE : View.GONE);
        if ("叶签".equals(title)) todayTodoCountView = countChip;
        LinearLayout.LayoutParams chipParams = new LinearLayout.LayoutParams(-2, -2);
        chipParams.setMargins(0, 0, dp(8), 0);
        header.addView(countChip, chipParams);
        FrameLayout toggleBackground = new FrameLayout(this);
        toggleBackground.setBackground(rounded(SOFT_GREEN, 99));
        toggleBackground.addView(toggle, new FrameLayout.LayoutParams(-1, -1));
        header.addView(toggleBackground, new LinearLayout.LayoutParams(dp(34), dp(34)));
        addPressFeedback(header);
        return header;
    }

    private void animateTodaySectionCount(View header, boolean show) {
        View count = header.findViewWithTag("today_section_count");
        if (count == null) return;
        count.animate().cancel();
        if (show) {
            count.setVisibility(View.VISIBLE);
            count.setAlpha(0f);
            count.setScaleX(.78f);
            count.setScaleY(.78f);
            count.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(190L)
                    .setInterpolator(new OvershootInterpolator(.6f)).start();
        } else {
            count.animate().alpha(0f).scaleX(.78f).scaleY(.78f).setDuration(120L)
                    .setInterpolator(new PathInterpolator(.40f, 0f, 1f, 1f))
                    .withEndAction(() -> {
                        count.setVisibility(View.GONE);
                        count.setAlpha(1f);
                        count.setScaleX(1f);
                        count.setScaleY(1f);
                    }).start();
        }
    }

    private LinearLayout todaySectionContainer() {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(dp(8), dp(5), dp(8), dp(9));
        container.setBackground(outlinedRounded(Color.rgb(249, 250, 246), 21,
                Color.rgb(196, 215, 199), 1));
        container.setElevation(dp(1));
        container.setClipChildren(false);
        container.setClipToPadding(false);
        return container;
    }

    private LinearLayout.LayoutParams todaySectionLayoutParams(boolean first) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.setMargins(0, dp(first ? 17 : 14), 0, 0);
        return params;
    }

    private List<String> loadTodaySectionOrder() {
        String raw = onboardingPreferences.getString(TODAY_SECTION_ORDER, "FOREST,DESERT,TODO");
        List<String> order = new ArrayList<>();
        Set<String> valid = Set.of("FOREST", "DESERT", "TODO");
        for (String key : raw.split(",")) {
            if (valid.contains(key) && !order.contains(key)) order.add(key);
        }
        for (String fallback : List.of("FOREST", "DESERT", "TODO")) {
            if (!order.contains(fallback)) order.add(fallback);
        }
        return order;
    }

    private void saveTodaySectionOrder(LinearLayout sections) {
        List<String> order = new ArrayList<>();
        for (int i = 0; i < sections.getChildCount(); i++) {
            Object tag = sections.getChildAt(i).getTag();
            if (tag instanceof String) order.add((String) tag);
        }
        onboardingPreferences.edit().putString(TODAY_SECTION_ORDER, String.join(",", order)).apply();
    }

    private void configureTodaySectionDrag(LinearLayout sections, View section, View header) {
        header.setOnLongClickListener(v -> {
            if (!todayForestCollapsed || !todayDesertCollapsed || !todayTodosCollapsed) {
                Toast.makeText(this, "请先折叠森林、沙漠和叶签，再长按拖动排序", Toast.LENGTH_SHORT).show();
                return true;
            }
            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            ClipData data = ClipData.newPlainText("today_section", String.valueOf(section.getTag()));
            startOffsetDrag(section, data, section);
            return true;
        });
        sections.setOnDragListener((container, event) -> {
            Object state = event.getLocalState();
            if (!(state instanceof View)) return false;
            View dragged = (View) state;
            switch (event.getAction()) {
                case DragEvent.ACTION_DRAG_STARTED:
                    return dragged.getParent() == sections;
                case DragEvent.ACTION_DRAG_LOCATION:
                    int targetIndex = 0;
                    for (int i = 0; i < sections.getChildCount(); i++) {
                        View child = sections.getChildAt(i);
                        if (child == dragged) continue;
                        if (event.getY() > child.getTop() + child.getHeight() / 2f) targetIndex++;
                    }
                    int currentIndex = sections.indexOfChild(dragged);
                    if (currentIndex >= 0 && targetIndex != currentIndex) {
                        sections.removeView(dragged);
                        sections.addView(dragged, Math.min(targetIndex, sections.getChildCount()));
                        for (int i = 0; i < sections.getChildCount(); i++) {
                            sections.getChildAt(i).setLayoutParams(todaySectionLayoutParams(i == 0));
                        }
                    }
                    return true;
                case DragEvent.ACTION_DROP:
                    saveTodaySectionOrder(sections);
                    return true;
                case DragEvent.ACTION_DRAG_ENDED:
                    finishTodayDragFeedback(dragged);
                    saveTodaySectionOrder(sections);
                    return true;
                default:
                    return true;
            }
        });
    }

    private void configureTodoListDrag(LinearLayout container) {
        LayoutTransition transition = new LayoutTransition();
        transition.setDuration(150L);
        transition.enableTransitionType(LayoutTransition.CHANGING);
        container.setLayoutTransition(transition);
        container.setOnDragListener((parent, event) -> {
            Object state = event.getLocalState();
            if (!(state instanceof TodoItem)) return false;
            TodoItem draggedItem = (TodoItem) state;
            View dragged = findTodoRow(container, draggedItem);
            if (dragged == null) return false;
            switch (event.getAction()) {
                case DragEvent.ACTION_DRAG_STARTED:
                    return true;
                case DragEvent.ACTION_DRAG_LOCATION:
                    List<View> candidates = todoRowsForState(container, draggedItem.completed, dragged);
                    int targetRank = 0;
                    for (View candidate : candidates) {
                        if (event.getY() > candidate.getTop() + candidate.getHeight() / 2f) targetRank++;
                    }
                    int currentRank = todoRank(container, draggedItem);
                    if (targetRank != currentRank) {
                        ViewGroup.LayoutParams params = dragged.getLayoutParams();
                        container.removeView(dragged);
                        List<View> remaining = todoRowsForState(container, draggedItem.completed, null);
                        int insertionIndex;
                        if (targetRank >= remaining.size()) {
                            insertionIndex = remaining.isEmpty()
                                    ? container.getChildCount()
                                    : container.indexOfChild(remaining.get(remaining.size() - 1)) + 1;
                        } else {
                            insertionIndex = container.indexOfChild(remaining.get(targetRank));
                        }
                        container.addView(dragged, Math.max(0, insertionIndex), params);
                    }
                    return true;
                case DragEvent.ACTION_DROP:
                    saveTodoOrderFromContainer(container);
                    return true;
                case DragEvent.ACTION_DRAG_ENDED:
                    finishDragFeedback(dragged);
                    saveTodoOrderFromContainer(container);
                    return true;
                default:
                    return true;
            }
        });
    }

    private View findTodoRow(LinearLayout container, TodoItem item) {
        for (int i = 0; i < container.getChildCount(); i++) {
            View child = container.getChildAt(i);
            if (child.getTag() == item) return child;
        }
        return null;
    }

    private List<View> todoRowsForState(LinearLayout container, boolean completed, View excluded) {
        List<View> rows = new ArrayList<>();
        for (int i = 0; i < container.getChildCount(); i++) {
            View child = container.getChildAt(i);
            if (child == excluded || !(child.getTag() instanceof TodoItem)) continue;
            if (((TodoItem) child.getTag()).completed == completed) rows.add(child);
        }
        return rows;
    }

    private int todoRank(LinearLayout container, TodoItem item) {
        int rank = 0;
        for (int i = 0; i < container.getChildCount(); i++) {
            Object tag = container.getChildAt(i).getTag();
            if (!(tag instanceof TodoItem)) continue;
            TodoItem candidate = (TodoItem) tag;
            if (candidate.completed != item.completed) continue;
            if (candidate == item) return rank;
            rank++;
        }
        return rank;
    }

    private void saveTodoOrderFromContainer(LinearLayout container) {
        int pendingOrder = 0;
        int completedOrder = 0;
        for (int i = 0; i < container.getChildCount(); i++) {
            Object tag = container.getChildAt(i).getTag();
            if (!(tag instanceof TodoItem)) continue;
            TodoItem item = (TodoItem) tag;
            item.order = item.completed ? completedOrder++ : pendingOrder++;
        }
        persistTodos();
    }

    private LinearLayout todayHabitSectionBody(List<Habit> modeHabits, Habit.Mode mode) {
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        if (modeHabits.isEmpty()) {
            boolean desert = mode == Habit.Mode.DESERT;
            add(body, emptyState(desert ? "还没有沙漠植物" : "还没有森林树木",
                    desert ? "创建一个少做型习惯，培养耐旱植物。" : "创建一个坚持型习惯，从一颗种子开始。",
                    desert ? "🏜" : "🌳", 66), -1, -2, 0, 10, 0, 3);
        } else {
            for (Habit habit : modeHabits) add(body, compactHabitCard(habit), -1, -2, 0, 10, 0, 3);
        }
        boolean full = habits.size() >= MAX_HABITS;
        String label = full ? "已经种满 5 棵树" : mode == Habit.Mode.DESERT
                ? "＋  种下一株新植物" : "＋  种下一棵新树";
        Button create = primaryButton(label);
        addTodayPressFeedback(create);
        create.setEnabled(!full);
        create.setAlpha(full ? .45f : 1f);
        create.setOnClickListener(v -> {
            createFormMode = mode;
            go(Page.CREATE);
        });
        add(body, create, -1, dp(52), 0, 14, 0, 4);
        return body;
    }

    private void animateCollapsibleSection(View section, boolean expand) {
        animateCollapsibleSection(section, expand, 220L, 160L);
    }

    private void animateTodayCollapsibleSection(View section, boolean expand) {
        animateCollapsibleSection(section, expand, 310L, 230L);
    }

    private void animateCollapsibleSection(View section, boolean expand,
                                            long expandDuration, long collapseDuration) {
        section.animate().cancel();
        if (expand) {
            section.setVisibility(View.VISIBLE);
            section.setAlpha(0f);
            section.setTranslationY(-dp(8));
            section.animate().alpha(1f).translationY(0f).setDuration(expandDuration)
                    .setInterpolator(new PathInterpolator(.20f, 0f, 0f, 1f)).start();
        } else {
            section.animate().alpha(0f).translationY(-dp(6)).setDuration(collapseDuration)
                    .setInterpolator(new PathInterpolator(.40f, 0f, 1f, 1f))
                    .withEndAction(() -> {
                        section.setVisibility(View.GONE);
                        section.setAlpha(1f);
                        section.setTranslationY(0f);
                    }).start();
        }
    }

    private void renderTodayTodoSection() {
        if (todayTodoSection == null) return;
        todayTodoSection.removeAllViews();
        List<TodoItem> dayTodos = todosOn(LocalDate.now());
        if (todayTodoCountView != null) todayTodoCountView.setText(String.valueOf(dayTodos.size()));
        if (dayTodos.isEmpty()) {
            LinearLayout empty = card(Color.rgb(246, 247, 241));
            empty.setPadding(dp(16), dp(15), dp(16), dp(15));
            empty.addView(text("今天还没有叶签", 14, TEXT, true));
            add(empty, text("写下一件今天想完成的小事，让它成为一片叶签。",
                    12, MUTED, false), -1, -2, 0, 5, 0, 0);
            add(todayTodoSection, empty, -1, -2, 0, 10, 0, 4);
            addTodayTodoCreateButton();
            return;
        }
        List<TodoItem> pending = new ArrayList<>();
        List<TodoItem> completed = new ArrayList<>();
        for (TodoItem item : dayTodos) {
            if (item.completed) completed.add(item); else pending.add(item);
        }
        add(todayTodoSection, todoSectionHeader("未完成", pending.size(), false),
                -1, -2, 1, 10, 1, 0);
        if (pending.isEmpty()) {
            add(todayTodoSection, text("今天的叶签都完成了", 12, MUTED, false),
                    -1, -2, 12, 8, 0, 2);
        } else {
            for (TodoItem item : pending) add(todayTodoSection, todoRow(item), -1, -2, 0, 7, 0, 3);
        }
        if (!completed.isEmpty()) {
            add(todayTodoSection, todoSectionHeader("已完成", completed.size(), true),
                    -1, -2, 1, 15, 1, 0);
            for (TodoItem item : completed) add(todayTodoSection, todoRow(item), -1, -2, 0, 7, 0, 3);
        }
        todayTodoSection.setPadding(0, 0, 0, dp(4));
        addTodayTodoCreateButton();
    }

    private void addTodayTodoCreateButton() {
        Button createTodo = primaryButton("＋  写下一片新叶签");
        addTodayPressFeedback(createTodo);
        createTodo.setOnClickListener(v -> showTodoDialog(null, LocalDate.now()));
        add(todayTodoSection, createTodo, -1, dp(52), 0, 14, 0, 3);
        configureTodoListDrag(todayTodoSection);
    }

    private View summaryCard() {
        LinearLayout card = card(GREEN);
        card.setPadding(dp(18), dp(17), dp(18), dp(17));
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(text("概览", 16, Color.WHITE, true), new LinearLayout.LayoutParams(0, -2, 1));
        int wateringCount = todayWateringCount();
        int[] todoProgress = todayTodoProgress();
        String state = todaySummaryState(wateringCount, todoProgress[0], todoProgress[1]);
        TextView stateChip = chip(state, Color.rgb(218, 237, 222), GREEN);
        stateChip.setTag("today_summary_state");
        top.addView(stateChip);
        card.addView(top);

        LinearLayout metrics = new LinearLayout(this);
        metrics.setGravity(Gravity.CENTER_VERTICAL);
        metrics.addView(summaryMetric(String.valueOf(wateringCount), "今日浇水次数", "today_summary_count"),
                new LinearLayout.LayoutParams(0, -2, 1));
        View divider = new View(this);
        divider.setBackgroundColor(Color.argb(72, 255, 255, 255));
        LinearLayout.LayoutParams dividerParams = new LinearLayout.LayoutParams(dp(1), dp(48));
        dividerParams.setMargins(dp(12), 0, dp(12), 0);
        metrics.addView(divider, dividerParams);
        metrics.addView(summaryMetric(todoProgress[0] + " / " + todoProgress[1], "今日叶签",
                        "today_summary_todo_count"),
                new LinearLayout.LayoutParams(0, -2, 1));
        add(card, metrics, -1, -2, 0, 13, 0, 0);

        String detail = todaySummaryDetail(wateringCount, todoProgress[0], todoProgress[1]);
        TextView detailText = text(detail, 13, Color.rgb(219, 232, 222), false);
        detailText.setTag("today_summary_detail");
        detailText.setGravity(Gravity.CENTER);
        add(card, detailText, -1, -2, 0, 10, 0, 0);
        return card;
    }

    private View summaryMetric(String value, String label, String tag) {
        LinearLayout metric = new LinearLayout(this);
        metric.setOrientation(LinearLayout.VERTICAL);
        metric.setGravity(Gravity.CENTER);
        TextView number = text(value, 26, Color.WHITE, true);
        number.setGravity(Gravity.CENTER);
        number.setTag(tag);
        metric.addView(number, new LinearLayout.LayoutParams(-1, -2));
        TextView caption = text(label, 12, Color.rgb(205, 224, 209), false);
        caption.setGravity(Gravity.CENTER);
        add(metric, caption, -1, -2, 0, 3, 0, 0);
        return metric;
    }

    private int[] todayTodoProgress() {
        int total = 0;
        int completed = 0;
        LocalDate today = LocalDate.now();
        for (TodoItem item : todos) {
            if (!item.date.equals(today)) continue;
            total++;
            if (item.completed) completed++;
        }
        return new int[]{completed, total};
    }

    private int todayWateringCount() {
        int count = 0;
        for (Habit habit : habits) {
            String targetDate = dateFor(habit).toString();
            for (String actionDate : habit.wateringDates) {
                if (targetDate.equals(actionDate)) count++;
            }
        }
        return count;
    }

    private String todaySummaryState(int wateringCount, int completedTodos, int totalTodos) {
        if (habits.isEmpty() && totalTodos == 0) return "等待开始";
        if (totalTodos > 0 && completedTodos == totalTodos) return "叶签已完成";
        if (wateringCount > 0 || completedTodos > 0) return "今日有进展";
        return "等待行动";
    }

    private String todaySummaryDetail(int wateringCount, int completedTodos, int totalTodos) {
        int pendingTodos = totalTodos - completedTodos;
        if (habits.isEmpty() && totalTodos == 0) return "种下一棵树，或写下今天的第一片叶签";
        if (pendingTodos > 0) return "还有 " + pendingTodos + " 片叶签等待完成";
        if (totalTodos > 0 && wateringCount > 0) return "今天已浇水 " + wateringCount + " 次，叶签全部完成";
        if (totalTodos > 0) return "今天的叶签已经全部完成";
        if (wateringCount > 0) return "今天已经记录了 " + wateringCount + " 次浇水";
        return habits.isEmpty() ? "写下今天的第一片叶签" : "今天还没有浇水记录";
    }

    private View compactHabitCard(Habit habit) {
        LinearLayout card = card(SURFACE);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(12), dp(9), dp(12), dp(9));
        card.setOnClickListener(v -> openHabit(habit));
        Habit.Health health = healthOf(habit);
        TreeView tree = new TreeView(this, habit.displaySpecies(), habit.stage(), health, habit.mode);
        tree.setTag("habit_tree_" + habit.id);
        card.addView(tree, new LinearLayout.LayoutParams(dp(105), dp(125)));
        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setPadding(dp(5), 0, 0, 0);
        info.addView(text(habit.name, 18, TEXT, true));
        String progress = habit.hasActiveTree()
                ? scheduleLabel(habit) + " · " + Habit.STAGE_NAMES[habit.stage()] + " · " + habit.currentTreeWaterCount() + " / 30 周期"
                : "花园已保留 " + habit.gardenTrees().size() + " 棵树";
        TextView progressText = text(progress, 12, MUTED, false);
        progressText.setTag("habit_compact_progress_" + habit.id);
        add(info, progressText, -1, -2, 0, 4, 0, 7);
        int[] colors = healthColors(health);
        TextView healthChip = chip(health.label, colors[0], colors[1]);
        healthChip.setTag("habit_health_" + habit.id);
        info.addView(healthChip, new LinearLayout.LayoutParams(-2, -2));
        boolean awaitingPlant = !habit.hasActiveTree();
        boolean paused = habit.isPaused(dateFor(habit));
        boolean waiting = habit.isWaitingForPeriodStart(dateFor(habit));
        boolean wateredToday = habit.wateredOn(dateFor(habit));
        String waterLabel = awaitingPlant ? "再种一棵" : paused ? "休息至 " + shortDate(habit.pausedUntilDate())
                : waiting ? "新周期明天开始"
                : habit.mode == Habit.Mode.DESERT ? desertWaterButtonLabel(habit, dateFor(habit), false)
                : wateredToday ? "本周期已完成 ✓" : "浇水  " + habit.periodProgress(dateFor(habit)) + " / " + habit.targetCount;
        Button water = secondaryButton(waterLabel);
        addTodayPressFeedback(water);
        water.setTag("habit_water_" + habit.id);
        water.setEnabled(awaitingPlant || (!paused && !waiting && !wateredToday));
        water.setAlpha(!awaitingPlant && (paused || waiting || wateredToday) ? .55f : 1f);
        water.setOnClickListener(v -> {
            if (!habit.hasActiveTree()) openPlantPicker(habit);
            else if (habit.mode == Habit.Mode.DESERT) showDesertWaterConfirmation(habit, water);
            else waterHabit(habit, water);
        });
        add(info, water, -1, dp(42), 0, 10, 0, 0);
        card.addView(info, new LinearLayout.LayoutParams(0, -2, 1));
        return card;
    }

    private void waterHabit(Habit habit, Button source) {
        if (wateringAnimationRunning) return;
        GardenTree cycle = habit.activeTree();
        if (cycle == null) return;
        LocalDate date = dateFor(habit);
        int beforeStage = cycle.stage();
        wateringAnimationRunning = true;
        source.setEnabled(false);
        boolean gentleTodayAnimation = page == Page.TODAY;
        float pressedScale = gentleTodayAnimation ? .96f : .94f;
        long pressDuration = gentleTodayAnimation ? 130L : 80L;
        long releaseDuration = gentleTodayAnimation ? 230L : 150L;
        source.animate().scaleX(pressedScale).scaleY(pressedScale).setDuration(pressDuration)
                .setInterpolator(new PathInterpolator(.20f, 0f, 0f, 1f))
                .withEndAction(() -> source.animate().scaleX(1f).scaleY(1f).setDuration(releaseDuration)
                        .setInterpolator(new OvershootInterpolator(.7f)).start()).start();

        source.postDelayed(() -> {
            if (!habit.water(date)) {
                wateringAnimationRunning = false;
                source.setEnabled(true);
                return;
            }
            persistHabits();
            int afterProgress = cycle.actionsInPeriod(date, habit.periodDays);
            int afterStage = cycle.stage();
            boolean cycleCompleted = habit.mode == Habit.Mode.FOREST && afterProgress >= habit.targetCount;
            boolean stageChanged = afterStage > beforeStage;
            TreeView visibleTree = screenHost.findViewWithTag("habit_tree_" + habit.id);

            triggerWaterHaptic();
            if (visibleTree != null) {
                animateWaterDrop(visibleTree);
                if (cycleCompleted) animateGrowthParticles(visibleTree);
                if (stageChanged) {
                    animateStageChange(visibleTree, habit.displaySpecies(), afterStage, habit.health(date));
                } else {
                    animateTreeBounce(visibleTree);
                }
            }

            long finishDelay = stageChanged ? 830L : cycleCompleted ? 610L : 500L;
            source.postDelayed(() -> {
                wateringAnimationRunning = false;
                refreshHabitViewsInPlace(habit, cycle, date);
                showUndoWaterBar(habit, date);
                Object sourceTag = source.getTag();
                if (source.getParent() != null
                        && !(sourceTag instanceof String && ((String) sourceTag).startsWith("habit_water_"))) {
                    source.setEnabled(habit.hasActiveTree() && !habit.wateredOn(date)
                            && !habit.isPaused(date) && !habit.isWaitingForPeriodStart(date));
                }
            }, finishDelay);
        }, 90L);
    }

    private void showDesertWaterConfirmation(Habit habit, Button source) {
        Dialog dialog = new Dialog(this);
        dialog.setCancelable(true);
        dialog.setCanceledOnTouchOutside(true);
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(22), dp(22), dp(22), dp(20));
        panel.setBackground(rounded(SURFACE, 22));
        TextView icon = text("💧", 34, TEXT, false);
        icon.setGravity(Gravity.CENTER);
        panel.addView(icon, new LinearLayout.LayoutParams(-1, dp(48)));
        TextView title = text("确认本周期浇过水？", 20, TEXT, true);
        title.setGravity(Gravity.CENTER);
        add(panel, title, -1, -2, 0, 8, 0, 0);
        int nextCount = habit.periodProgress(dateFor(habit)) + 1;
        boolean reachesFailure = nextCount >= habit.targetCount;
        int allowed = desertAllowedCount(habit);
        TextView message = text(reachesFailure
                ? "本周期最多允许 " + allowed + " 次；这将是第 " + nextCount + " 次，会立即判定失败。"
                : "记录后已使用 " + nextCount + " / " + allowed + " 次允许额度，当前周期仍然安全。",
                13, MUTED, false);
        message.setGravity(Gravity.CENTER);
        add(panel, message, -1, -2, 0, 9, 0, 0);
        LinearLayout actions = new LinearLayout(this);
        Button cancel = secondaryButton("取消");
        Button confirm = dangerButton("确认浇过水");
        cancel.setOnClickListener(v -> dialog.dismiss());
        confirm.setOnClickListener(v -> {
            dialog.dismiss();
            waterHabit(habit, source);
        });
        actions.addView(cancel, weightedWithMargins(0, 0, 6, 0));
        actions.addView(confirm, weightedWithMargins(6, 0, 0, 0));
        add(panel, actions, -1, dp(48), 0, 20, 0, 0);
        dialog.setContentView(panel);
        Window dialogWindow = dialog.getWindow();
        if (dialogWindow != null) {
            dialogWindow.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            dialogWindow.setDimAmount(.36f);
        }
        dialog.show();
        if (dialogWindow != null) {
            dialogWindow.setLayout(Math.min(dp(380), getResources().getDisplayMetrics().widthPixels - dp(44)),
                    WindowManager.LayoutParams.WRAP_CONTENT);
            dialogWindow.setGravity(Gravity.CENTER);
        }
    }

    private void refreshHabitViewsInPlace(Habit habit, GardenTree cycle, LocalDate date) {
        Habit.Health health = habit.health(date);
        TreeView tree = screenHost.findViewWithTag("habit_tree_" + habit.id);
        if (tree != null) tree.setTree(cycle.species, cycle.stage(), health, habit.mode);

        Button water = screenHost.findViewWithTag("habit_water_" + habit.id);
        if (water != null) {
            boolean awaitingPlant = !habit.hasActiveTree();
            boolean paused = habit.isPaused(date);
            boolean waiting = habit.isWaitingForPeriodStart(date);
            boolean completed = habit.mode == Habit.Mode.DESERT
                    ? cycle.actionsInPeriod(date, habit.periodDays) >= habit.targetCount
                    : cycle.completedPeriod(date, habit.periodDays, habit.targetCount);
            String label;
            if (awaitingPlant) {
                label = page == Page.DETAIL ? "＋  再种一棵" : "再种一棵";
            } else if (paused) {
                label = "休息至 " + shortDate(habit.pausedUntilDate());
            } else if (waiting) {
                label = page == Page.DETAIL ? "新周期明天开始" : "明天开始新周期";
            } else if (habit.mode == Habit.Mode.DESERT) {
                label = desertWaterButtonLabel(habit, date, page == Page.DETAIL);
            } else if (completed) {
                label = page == Page.DETAIL ? "本周期已经完成 ✓" : "本周期已完成 ✓";
            } else {
                String progress = cycle.actionsInPeriod(date, habit.periodDays) + " / " + habit.targetCount;
                label = page == Page.DETAIL ? "给小树浇水  " + progress : "浇水  " + progress;
            }
            water.setText(label);
            water.setEnabled(awaitingPlant || (!paused && !waiting && !completed));
            water.setAlpha(!awaitingPlant && (paused || waiting || completed) ? .55f : 1f);
            water.setScaleX(1f);
            water.setScaleY(1f);
        }

        TextView compactProgress = screenHost.findViewWithTag("habit_compact_progress_" + habit.id);
        if (compactProgress != null) compactProgress.setText(compactProgressLabel(habit));

        TextView healthChip = screenHost.findViewWithTag("habit_health_" + habit.id);
        if (healthChip != null) {
            int[] colors = healthColors(health);
            healthChip.setText(health.label);
            healthChip.setTextColor(colors[1]);
            healthChip.setBackground(rounded(colors[0], 99));
        }

        TextView stageLabel = screenHost.findViewWithTag("habit_stage_" + habit.id);
        if (stageLabel != null) {
            stageLabel.setText("第 " + (cycle.stage() + 1) + " 阶段 · " + Habit.STAGE_NAMES[cycle.stage()]);
        }

        TextView detailProgress = screenHost.findViewWithTag("habit_detail_progress_" + habit.id);
        if (detailProgress != null) detailProgress.setText(detailProgressLabel(habit, cycle, date));

        View progress = screenHost.findViewWithTag("habit_stage_progress_" + habit.id);
        if (progress instanceof FrameLayout) updateProgressBar((FrameLayout) progress, habit);

        updateCycleProgressInPlace(habit, cycle, date);

        View advancePeriod = screenHost.findViewWithTag("habit_advance_period_" + habit.id);
        if (advancePeriod != null) {
            advancePeriod.setVisibility(habit.canAdvanceCompletedPeriod(date) ? View.VISIBLE : View.GONE);
        }

        View records = screenHost.findViewWithTag("habit_records_" + habit.id);
        if (records instanceof LinearLayout) populateWateringRecords((LinearLayout) records, habit);

        TextView developerState = screenHost.findViewWithTag("developer_state_" + habit.id);
        if (developerState != null) developerState.setText(developerStateLabel(habit));
        TextView developerDate = screenHost.findViewWithTag("developer_date_" + habit.id);
        if (developerDate != null) developerDate.setText("模拟日期 " + dateFor(habit));

        updateTodaySummaryInPlace();
    }

    private void showUndoWaterBar(Habit habit, LocalDate date) {
        if (!habit.canUndoLatestAction(date)) return;
        removeUndoWaterBar();
        int generation = ++undoWaterGeneration;
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(16), 0, dp(8), 0);
        bar.setBackground(rounded(Color.rgb(47, 68, 55), 16));
        bar.setElevation(dp(10));
        GardenTree undoTree = habit.activeTree() != null ? habit.activeTree() : habit.latestTree();
        int desertProgress = undoTree == null ? 0 : undoTree.actionsInPeriod(date, habit.periodDays);
        boolean desertWithered = habit.mode == Habit.Mode.DESERT && undoTree != null
                && undoTree.status == GardenTree.Status.WITHERED;
        String undoMessage = habit.mode != Habit.Mode.DESERT ? "已完成一次浇水"
                : desertWithered ? "已超过允许次数，植物已经枯萎"
                : desertProgress >= habit.targetCount ? "已超过允许次数，本周期失败"
                : "已记录浇水 " + desertProgress + " 次 · 最多允许 " + desertAllowedCount(habit) + " 次";
        bar.addView(text(undoMessage,
                13, Color.WHITE, true), new LinearLayout.LayoutParams(0, -2, 1));
        Button undo = new Button(this);
        undo.setText("撤销");
        undo.setTextSize(13);
        undo.setTextColor(Color.rgb(205, 236, 211));
        undo.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        undo.setAllCaps(false);
        undo.setStateListAnimator(null);
        undo.setBackgroundColor(Color.TRANSPARENT);
        undo.setOnClickListener(v -> {
            if (habit.undoLatestAction(date)) {
                persistHabits();
                removeUndoWaterBar();
                render();
                Toast.makeText(this, habit.mode == Habit.Mode.DESERT
                        ? (desertWithered ? "已撤销浇水，植物恢复" : "已撤销最近一次浇水记录")
                        : "已撤销本周期最近一次浇水", Toast.LENGTH_SHORT).show();
            }
        });
        bar.addView(undo, new LinearLayout.LayoutParams(dp(72), dp(46)));
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(-1, dp(54), Gravity.BOTTOM);
        params.setMargins(dp(16), 0, dp(16), dp(isMainPage(page) ? 86 : 18));
        screenHost.addView(bar, params);
        undoWaterBar = bar;
        bar.postDelayed(() -> {
            if (generation == undoWaterGeneration) removeUndoWaterBar();
        }, 5000L);
    }

    private void removeUndoWaterBar() {
        undoWaterGeneration += 1;
        if (undoWaterBar != null && undoWaterBar.getParent() == screenHost) {
            screenHost.removeView(undoWaterBar);
        }
        undoWaterBar = null;
    }

    private String shortDate(LocalDate date) {
        return date == null ? "未设置" : date.format(DateTimeFormatter.ofPattern("M月d日", Locale.CHINA));
    }

    private String compactProgressLabel(Habit habit) {
        if (habit.isPaused(dateFor(habit))) {
            return "暂停至 " + shortDate(habit.pausedUntilDate()) + " · 恢复后开启新周期";
        }
        return habit.hasActiveTree()
                ? scheduleLabel(habit) + " · " + Habit.STAGE_NAMES[habit.stage()] + " · "
                + habit.currentTreeWaterCount() + " / 30 周期"
                : "花园已保留 " + habit.gardenTrees().size() + " 棵树";
    }

    private String detailProgressLabel(Habit habit, GardenTree cycle, LocalDate date) {
        if (!habit.hasActiveTree()) {
            return cycle.status == GardenTree.Status.MATURE
                    ? "这棵树已长成，等待你主动种下一棵"
                    : "这棵树已永久枯萎，但会留在花园里";
        }
        if (habit.isPaused(date)) {
            return "暂停至 " + formatTreeDate(habit.pausedUntil) + "（含当天）· 恢复后开启新周期";
        }
        return "再完成 " + (habit.nextStageTarget() - habit.currentTreeWaterCount())
                + " 个周期进入下一阶段 · 总成长 " + habit.currentTreeWaterCount() + " / 30"
                + (habit.currentMisses() > 0
                ? " · 本阶段已错过 " + habit.currentMisses() + " / " + habit.currentMissLimit() + " 个周期"
                : "");
    }

    private String desertWaterButtonLabel(Habit habit, LocalDate date, boolean detail) {
        int current = habit.periodProgress(date);
        if (current >= habit.targetCount) return "已超过允许次数 · 本周期失败";
        return "浇水  " + current + " / " + desertAllowedCount(habit);
    }

    private void updateCycleProgressInPlace(Habit habit, GardenTree cycle, LocalDate date) {
        int current = cycle.actionsInPeriod(date, habit.periodDays);
        if (habit.mode == Habit.Mode.DESERT) {
            updateDesertCycleProgressInPlace(habit, date, current);
            return;
        }
        boolean waiting = habit.isWaitingForPeriodStart(date);
        boolean completed = current >= habit.targetCount;
        boolean warning = !waiting && isPeriodDeadlineNear(habit, date) && !completed;
        View ring = screenHost.findViewWithTag("habit_cycle_ring_" + habit.id);
        if (ring instanceof CycleProgressView) {
            ((CycleProgressView) ring).setProgress(current, habit.targetCount, warning, true);
        }
        TextView title = screenHost.findViewWithTag("habit_cycle_title_" + habit.id);
        if (title != null) {
            title.setText(waiting ? "新周期明天开始" : completed ? "本周期已完成 ✓"
                    : "本周期：" + current + " / " + habit.targetCount + " 次");
            title.setTextColor(waiting || completed ? GREEN : TEXT);
        }
        TextView gap = screenHost.findViewWithTag("habit_cycle_gap_" + habit.id);
        if (gap != null) {
            gap.setText(waiting ? "今天保持已完成，明天可以继续" : completed
                    ? "目标已达成，小树获得一次成长" : "还差 " + (habit.targetCount - current) + " 次完成");
        }
        TextView remaining = screenHost.findViewWithTag("habit_cycle_remaining_" + habit.id);
        if (remaining != null) styleCycleRemaining(remaining, habit, date, completed, warning);
        TextView dates = screenHost.findViewWithTag("habit_cycle_dates_" + habit.id);
        if (dates != null) dates.setText(periodDateRange(habit, date));
    }

    private void updateDesertCycleProgressInPlace(Habit habit, LocalDate date, int current) {
        boolean waiting = habit.isWaitingForPeriodStart(date);
        boolean flooded = current >= habit.targetCount;
        View ring = screenHost.findViewWithTag("habit_cycle_ring_" + habit.id);
        if (ring instanceof CycleProgressView) {
            ((CycleProgressView) ring).setProgress(current, habit.targetCount, flooded, true);
            ((CycleProgressView) ring).setCenterLabel(current + " / " + desertAllowedCount(habit), "允许次数");
        }
        TextView title = screenHost.findViewWithTag("habit_cycle_title_" + habit.id);
        if (title != null) {
            title.setText(waiting ? "新周期明天开始" : flooded
                    ? "本周期已超过允许次数" : "已记录 " + current + " 次 · 最多允许 "
                    + desertAllowedCount(habit) + " 次");
            title.setTextColor(flooded && !waiting ? DANGER : GREEN);
        }
        TextView gap = screenHost.findViewWithTag("habit_cycle_gap_" + habit.id);
        if (gap != null) gap.setText(waiting ? "今天保留失败结果，明天才能记录新周期" : flooded ? "本周期已立即判定失败，可在下方撤销"
                : current == 0 ? "无需操作；不超过允许次数即可完成周期" : "仍在允许范围内，当前周期安全");
        TextView remaining = screenHost.findViewWithTag("habit_cycle_remaining_" + habit.id);
        if (remaining != null) {
            if (waiting) styleCycleRemaining(remaining, habit, date, false, false);
            else styleDesertRemaining(remaining, habit, current, flooded);
        }
        TextView dates = screenHost.findViewWithTag("habit_cycle_dates_" + habit.id);
        if (dates != null) dates.setText(periodDateRange(habit, date));
    }

    private void updateTodaySummaryInPlace() {
        TextView count = screenHost.findViewWithTag("today_summary_count");
        TextView todoCount = screenHost.findViewWithTag("today_summary_todo_count");
        TextView state = screenHost.findViewWithTag("today_summary_state");
        TextView detail = screenHost.findViewWithTag("today_summary_detail");
        if (count == null && todoCount == null && state == null && detail == null) return;
        int wateringCount = todayWateringCount();
        int[] todoProgress = todayTodoProgress();
        if (count != null) count.setText(String.valueOf(wateringCount));
        if (todoCount != null) todoCount.setText(todoProgress[0] + " / " + todoProgress[1]);
        if (state != null) state.setText(todaySummaryState(
                wateringCount, todoProgress[0], todoProgress[1]));
        if (detail != null) detail.setText(todaySummaryDetail(
                wateringCount, todoProgress[0], todoProgress[1]));
    }

    private void populateWateringRecords(LinearLayout records, Habit habit) {
        records.removeAllViews();
        if (habit.wateringDates.isEmpty()) {
            records.addView(infoRow("○", "暂无记录", habit.mode == Habit.Mode.DESERT
                    ? "保持干燥很好；只有浇过水时才会在这里留下记录。" : "完成第一次浇水后会显示日期。"));
            return;
        }
        Map<LocalDate, Integer> grouped = new TreeMap<>(Comparator.reverseOrder());
        for (String raw : habit.wateringDates) {
            try {
                LocalDate date = LocalDate.parse(raw);
                grouped.put(date, grouped.getOrDefault(date, 0) + 1);
            } catch (Exception ignored) { }
        }
        int shown = 0;
        for (Map.Entry<LocalDate, Integer> entry : grouped.entrySet()) {
            int count = entry.getValue();
            String action = habit.mode == Habit.Mode.DESERT ? "本周期浇过水" : "完成浇水";
            if (count > 1) action += " ×" + count;
            add(records, infoRow(habit.mode == Habit.Mode.DESERT ? "💧" : "✓",
                    friendlyDate(entry.getKey(), dateFor(habit)), action), -1, -2, 0, 7, 0, 0);
            if (++shown >= 7) break;
        }
    }

    private String developerStateLabel(Habit habit) {
        GardenTree active = habit.activeTree();
        if (active == null) return "当前没有培养中的树";
        return "当前：" + Habit.STAGE_NAMES[active.stage()]
                + "  ·  打卡 " + active.waterCount + " / 30"
                + (habit.mode == Habit.Mode.DESERT ? "  ·  已记录 " + habit.periodProgress(dateFor(habit))
                        + " 次 · 最多允许 " + desertAllowedCount(habit) + " 次"
                : "  ·  周期 " + habit.periodProgress(dateFor(habit)) + " / " + habit.targetCount)
                + "  ·  失败 " + active.missedInStage + " / " + active.missLimit();
    }

    private void animateWaterDrop(TreeView tree) {
        int[] treeLocation = new int[2];
        int[] hostLocation = new int[2];
        tree.getLocationOnScreen(treeLocation);
        screenHost.getLocationOnScreen(hostLocation);
        TextView drop = text("💧", 27, Color.rgb(56, 139, 201), false);
        drop.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(dp(48), dp(48));
        params.leftMargin = treeLocation[0] - hostLocation[0] + (int) (tree.getWidth() * .60f) - dp(24);
        params.topMargin = treeLocation[1] - hostLocation[1] - dp(18);
        screenHost.addView(drop, params);
        drop.setAlpha(0f);
        drop.setScaleX(.72f);
        drop.setScaleY(.72f);
        drop.animate().alpha(1f).scaleX(1f).scaleY(1f)
                .translationY(tree.getHeight() * .62f)
                .setDuration(350)
                .setInterpolator(new PathInterpolator(.25f, 0f, .35f, 1f))
                .setListener(new AnimatorListenerAdapter() {
                    @Override public void onAnimationEnd(Animator animation) {
                        if (drop.getParent() == screenHost) screenHost.removeView(drop);
                    }
                }).start();
    }

    private void animateTreeBounce(TreeView tree) {
        tree.setPivotX(tree.getWidth() / 2f);
        tree.setPivotY(tree.getHeight() * .82f);
        tree.postDelayed(() -> tree.animate().scaleX(1.045f).scaleY(.975f).rotation(1.4f)
                .setDuration(120).setInterpolator(new PathInterpolator(.20f, 0f, 0f, 1f))
                .withEndAction(() -> tree.animate().scaleX(1f).scaleY(1f).rotation(0f)
                        .setDuration(210).setInterpolator(new OvershootInterpolator(1.1f)).start())
                .start(), 190L);
    }

    private void animateGrowthParticles(TreeView tree) {
        int[] treeLocation = new int[2];
        int[] hostLocation = new int[2];
        tree.getLocationOnScreen(treeLocation);
        screenHost.getLocationOnScreen(hostLocation);
        int centerX = treeLocation[0] - hostLocation[0] + tree.getWidth() / 2;
        int centerY = treeLocation[1] - hostLocation[1] + (int) (tree.getHeight() * .42f);
        int[] colors = {GREEN, Color.rgb(112, 166, 84), Color.rgb(176, 199, 92)};
        for (int i = 0; i < 9; i++) {
            View particle = new View(this);
            int size = dp(6 + i % 3);
            particle.setBackground(rounded(colors[i % colors.length], 99));
            FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(size, size);
            params.leftMargin = centerX - size / 2;
            params.topMargin = centerY - size / 2;
            screenHost.addView(particle, params);
            double angle = Math.toRadians(205 + i * 17);
            float distance = dp(38 + (i % 4) * 9);
            float dx = (float) Math.cos(angle) * distance;
            float dy = (float) Math.sin(angle) * distance - dp(22);
            particle.setScaleX(.35f);
            particle.setScaleY(.35f);
            particle.animate().translationX(dx).translationY(dy).alpha(0f).scaleX(1.15f).scaleY(1.15f)
                    .setStartDelay(220L + i * 18L).setDuration(480)
                    .setInterpolator(new PathInterpolator(.20f, 0f, 0f, 1f))
                    .setListener(new AnimatorListenerAdapter() {
                        @Override public void onAnimationEnd(Animator animation) {
                            if (particle.getParent() == screenHost) screenHost.removeView(particle);
                        }
                    }).start();
        }
    }

    private void animateStageChange(TreeView tree, int species, int stage, Habit.Health health) {
        tree.setPivotX(tree.getWidth() / 2f);
        tree.setPivotY(tree.getHeight() * .82f);
        tree.postDelayed(() -> tree.animate().scaleX(1.035f).scaleY(.98f)
                .setDuration(110).setInterpolator(new PathInterpolator(.20f, 0f, 0f, 1f))
                .withEndAction(() -> tree.animate().alpha(0f).scaleX(.96f).scaleY(.96f)
                        .setDuration(200).setInterpolator(new PathInterpolator(.40f, 0f, 1f, 1f))
                        .withEndAction(() -> {
                            tree.setTree(species, stage, health);
                            tree.setAlpha(0f);
                            tree.setScaleX(.93f);
                            tree.setScaleY(.93f);
                            tree.animate().alpha(1f).scaleX(1f).scaleY(1f)
                                    .setDuration(360).setInterpolator(new OvershootInterpolator(.65f)).start();
                        }).start()).start(), 150L);
    }

    private void triggerWaterHaptic() {
        Vibrator vibrator = (Vibrator) getSystemService(VIBRATOR_SERVICE);
        if (vibrator == null || !vibrator.hasVibrator()) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(18, 42));
        } else {
            vibrator.vibrate(18);
        }
    }

    private void plantTree(Habit habit, int species) {
        LocalDate date = dateFor(habit);
        if (!habit.plantNewTree(species, date)) return;
        persistHabits();
        String message = "一棵新的" + speciesName(habit.mode, species) + "已经种下";
        if (habit.isWaitingForPeriodStart(date)) message += "，明天开始首个周期";
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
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
        List<Habit> forestHabits = new ArrayList<>();
        List<Habit> desertHabits = new ArrayList<>();
        for (Habit habit : habits) {
            if (habit.mode == Habit.Mode.DESERT) desertHabits.add(habit);
            else forestHabits.add(habit);
        }

        SectionChevronView forestToggle = new SectionChevronView(this, gardenForestCollapsed);
        LinearLayout forestHeader = gardenModeHeader(
                "森林花园", forestHabits.size(), false, forestToggle, gardenForestCollapsed);
        LinearLayout forestList = gardenModeContent(forestHabits, Habit.Mode.FOREST);
        forestList.setVisibility(gardenForestCollapsed ? View.GONE : View.VISIBLE);
        LinearLayout forestSection = gardenModeSectionContainer(false);
        forestSection.setTag("FOREST");
        forestSection.addView(forestHeader, new LinearLayout.LayoutParams(-1, dp(48)));
        forestSection.addView(forestList, new LinearLayout.LayoutParams(-1, -2));
        forestHeader.setOnClickListener(v -> {
            gardenForestCollapsed = !gardenForestCollapsed;
            forestToggle.setCollapsed(gardenForestCollapsed);
            animateGardenSectionCount(forestHeader, gardenForestCollapsed);
            animateTodayCollapsibleSection(forestList, !gardenForestCollapsed);
        });

        SectionChevronView desertToggle = new SectionChevronView(this, gardenDesertCollapsed);
        LinearLayout desertHeader = gardenModeHeader(
                "沙漠花园", desertHabits.size(), true, desertToggle, gardenDesertCollapsed);
        LinearLayout desertList = gardenModeContent(desertHabits, Habit.Mode.DESERT);
        desertList.setVisibility(gardenDesertCollapsed ? View.GONE : View.VISIBLE);
        LinearLayout desertSection = gardenModeSectionContainer(true);
        desertSection.setTag("DESERT");
        desertSection.addView(desertHeader, new LinearLayout.LayoutParams(-1, dp(48)));
        desertSection.addView(desertList, new LinearLayout.LayoutParams(-1, -2));
        desertHeader.setOnClickListener(v -> {
            gardenDesertCollapsed = !gardenDesertCollapsed;
            desertToggle.setCollapsed(gardenDesertCollapsed);
            animateGardenSectionCount(desertHeader, gardenDesertCollapsed);
            animateTodayCollapsibleSection(desertList, !gardenDesertCollapsed);
        });
        LinearLayout modeSections = new LinearLayout(this);
        modeSections.setOrientation(LinearLayout.VERTICAL);
        LayoutTransition reorderTransition = new LayoutTransition();
        reorderTransition.setDuration(190L);
        reorderTransition.enableTransitionType(LayoutTransition.CHANGING);
        modeSections.setLayoutTransition(reorderTransition);
        Map<String, View> sectionViews = new HashMap<>();
        sectionViews.put("FOREST", forestSection);
        sectionViews.put("DESERT", desertSection);
        for (String key : loadGardenSectionOrder()) {
            View section = sectionViews.get(key);
            if (section != null) modeSections.addView(section,
                    gardenModeSectionLayoutParams(modeSections.getChildCount() == 0));
        }
        content.addView(modeSections, new LinearLayout.LayoutParams(-1, -2));
        add(content, new View(this), -1, dp(20), 0, 0, 0, 0);

        ScrollView pageScroll = scroll(content);
        configureGardenModeSectionDrag(modeSections, forestSection, forestHeader, pageScroll);
        configureGardenModeSectionDrag(modeSections, desertSection, desertHeader, pageScroll);
        addTodayDragPressFeedback(forestHeader, forestSection);
        addTodayDragPressFeedback(desertHeader, desertSection);
        if (!forestHabits.isEmpty()) configureGardenListDrag(forestList, pageScroll, Habit.Mode.FOREST);
        if (!desertHabits.isEmpty()) configureGardenListDrag(desertList, pageScroll, Habit.Mode.DESERT);
        return pageScroll;
    }

    private LinearLayout gardenModeHeader(String title, int count, boolean desert,
                                          SectionChevronView toggle, boolean collapsed) {
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(6), 0, 0, 0);
        header.setClickable(true);
        header.setFocusable(true);
        TextView marker = text(desert ? "🌵" : "🌳", 23, TEXT, false);
        marker.setGravity(Gravity.CENTER);
        marker.setBackground(rounded(desert ? Color.rgb(246, 232, 201) : SOFT_GREEN, 12));
        header.addView(marker, new LinearLayout.LayoutParams(dp(40), dp(40)));
        TextView label = text(title, 18, TEXT, true);
        LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(0, -2, 1);
        labelParams.setMargins(dp(11), 0, 0, 0);
        header.addView(label, labelParams);
        TextView countChip = chip(String.valueOf(count),
                desert ? Color.rgb(246, 232, 201) : SOFT_GREEN,
                desert ? Color.rgb(137, 93, 42) : GREEN);
        countChip.setTag("garden_section_count");
        countChip.setVisibility(collapsed ? View.VISIBLE : View.GONE);
        LinearLayout.LayoutParams countParams = new LinearLayout.LayoutParams(-2, -2);
        countParams.setMargins(0, 0, dp(8), 0);
        header.addView(countChip, countParams);
        FrameLayout toggleBackground = new FrameLayout(this);
        toggleBackground.setBackground(rounded(
                desert ? Color.rgb(246, 232, 201) : SOFT_GREEN, 99));
        toggleBackground.addView(toggle, new FrameLayout.LayoutParams(-1, -1));
        header.addView(toggleBackground, new LinearLayout.LayoutParams(dp(34), dp(34)));
        addPressFeedback(header);
        return header;
    }

    private LinearLayout gardenModeSectionContainer(boolean desert) {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(dp(8), dp(5), dp(8), dp(9));
        container.setBackground(outlinedRounded(
                desert ? Color.rgb(252, 248, 239) : Color.rgb(249, 250, 246),
                21,
                desert ? Color.rgb(225, 204, 163) : Color.rgb(196, 215, 199),
                1));
        container.setElevation(dp(1));
        container.setClipChildren(false);
        container.setClipToPadding(false);
        return container;
    }

    private LinearLayout.LayoutParams gardenModeSectionLayoutParams(boolean first) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.setMargins(0, dp(first ? 22 : 14), 0, 0);
        return params;
    }

    private List<String> loadGardenSectionOrder() {
        String raw = onboardingPreferences.getString(GARDEN_SECTION_ORDER, "FOREST,DESERT");
        List<String> order = new ArrayList<>();
        Set<String> valid = Set.of("FOREST", "DESERT");
        for (String key : raw.split(",")) {
            if (valid.contains(key) && !order.contains(key)) order.add(key);
        }
        for (String fallback : List.of("FOREST", "DESERT")) {
            if (!order.contains(fallback)) order.add(fallback);
        }
        return order;
    }

    private void saveGardenSectionOrder(LinearLayout sections) {
        List<String> order = new ArrayList<>();
        for (int i = 0; i < sections.getChildCount(); i++) {
            Object tag = sections.getChildAt(i).getTag();
            if (tag instanceof String) order.add((String) tag);
        }
        onboardingPreferences.edit().putString(
                GARDEN_SECTION_ORDER, String.join(",", order)).apply();
    }

    private void configureGardenModeSectionDrag(LinearLayout sections, View section,
                                                View header, ScrollView pageScroll) {
        header.setOnLongClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            ClipData data = ClipData.newPlainText(
                    "garden_mode_section", String.valueOf(section.getTag()));
            startOffsetDrag(section, data, section);
            return true;
        });
        sections.setOnDragListener((container, event) -> {
            Object state = event.getLocalState();
            if (!(state instanceof View)) return false;
            View dragged = (View) state;
            switch (event.getAction()) {
                case DragEvent.ACTION_DRAG_STARTED:
                    return dragged.getParent() == sections
                            && dragged.getTag() instanceof String;
                case DragEvent.ACTION_DRAG_LOCATION:
                    int[] location = new int[2];
                    sections.getLocationOnScreen(location);
                    float screenY = location[1] + event.getY();
                    int screenHeight = getResources().getDisplayMetrics().heightPixels;
                    if (screenY < dp(118)) pageScroll.smoothScrollBy(0, -dp(28));
                    else if (screenY > screenHeight - dp(150)) pageScroll.smoothScrollBy(0, dp(28));

                    int targetIndex = 0;
                    for (int i = 0; i < sections.getChildCount(); i++) {
                        View child = sections.getChildAt(i);
                        if (child == dragged) continue;
                        if (event.getY() > child.getTop() + child.getHeight() / 2f) targetIndex++;
                    }
                    int currentIndex = sections.indexOfChild(dragged);
                    if (currentIndex >= 0 && targetIndex != currentIndex) {
                        sections.removeView(dragged);
                        sections.addView(dragged, Math.min(targetIndex, sections.getChildCount()));
                        for (int i = 0; i < sections.getChildCount(); i++) {
                            sections.getChildAt(i).setLayoutParams(
                                    gardenModeSectionLayoutParams(i == 0));
                        }
                    }
                    return true;
                case DragEvent.ACTION_DROP:
                    saveGardenSectionOrder(sections);
                    return true;
                case DragEvent.ACTION_DRAG_ENDED:
                    finishTodayDragFeedback(dragged);
                    saveGardenSectionOrder(sections);
                    return true;
                default:
                    return true;
            }
        });
    }

    private void animateGardenSectionCount(View header, boolean show) {
        View count = header.findViewWithTag("garden_section_count");
        if (count == null) return;
        count.animate().cancel();
        if (show) {
            count.setVisibility(View.VISIBLE);
            count.setAlpha(0f);
            count.setScaleX(.78f);
            count.setScaleY(.78f);
            count.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(190L)
                    .setInterpolator(new OvershootInterpolator(.6f)).start();
        } else {
            count.animate().alpha(0f).scaleX(.78f).scaleY(.78f).setDuration(120L)
                    .setInterpolator(new PathInterpolator(.40f, 0f, 1f, 1f))
                    .withEndAction(() -> {
                        count.setVisibility(View.GONE);
                        count.setAlpha(1f);
                        count.setScaleX(1f);
                        count.setScaleY(1f);
                    }).start();
        }
    }

    private LinearLayout gardenModeContent(List<Habit> modeHabits, Habit.Mode mode) {
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        if (!modeHabits.isEmpty()) {
            for (int i = 0; i < modeHabits.size(); i++) {
                list.addView(gardenCard(modeHabits.get(i)), gardenListParams(i == 0));
            }
            return list;
        }

        boolean desert = mode == Habit.Mode.DESERT;
        LinearLayout empty = card(desert ? Color.rgb(246, 235, 214) : Color.rgb(225, 236, 218));
        empty.setPadding(dp(10), dp(8), dp(10), dp(10));
        empty.addView(emptyState(desert ? "沙漠花园还很安静" : "森林花园还很安静",
                desert ? "种下一株耐旱植物，开始管理想少做的习惯。"
                        : "种下一棵树，让想坚持的习惯在这里生长。",
                desert ? "🌵" : "🌳", 62), new LinearLayout.LayoutParams(-1, dp(220)));
        boolean full = habits.size() >= MAX_HABITS;
        Button create = primaryButton(full ? "已经种满 5 棵植物"
                : desert ? "＋  种下一株新植物" : "＋  种下一棵新树");
        addTodayPressFeedback(create);
        create.setEnabled(!full);
        create.setAlpha(full ? .45f : 1f);
        create.setOnClickListener(v -> {
            createFormMode = mode;
            go(Page.CREATE);
        });
        add(empty, create, -1, dp(52), 0, 10, 0, 0);
        add(list, empty, -1, -2, 0, 10, 0, 0);
        return list;
    }

    private View gardenCard(Habit habit) {
        LinearLayout garden = card(habit.mode == Habit.Mode.DESERT
                ? Color.rgb(246, 235, 214) : Color.rgb(225, 236, 218));
        garden.setTag(habit);
        garden.setPadding(dp(14), dp(14), dp(14), dp(14));

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setClickable(true);
        header.setFocusable(true);
        header.addView(text(habit.name, 19, TEXT, true), new LinearLayout.LayoutParams(0, -2, 1));
        header.addView(chip("成年 " + habit.matureTreeCount() + "  ·  枯萎 " + habit.witheredTreeCount(), SURFACE, GREEN));
        SectionChevronView gardenToggle = new SectionChevronView(this, false);
        FrameLayout toggleBackground = new FrameLayout(this);
        toggleBackground.setBackground(rounded(Color.argb(180, 255, 255, 255), 99));
        toggleBackground.addView(gardenToggle, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout.LayoutParams toggleParams = new LinearLayout.LayoutParams(dp(34), dp(34));
        toggleParams.setMargins(dp(8), 0, 0, 0);
        header.addView(toggleBackground, toggleParams);
        View.OnLongClickListener startDrag = v -> {
            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            ClipData data = ClipData.newPlainText("garden", habit.id);
            startOffsetDrag(garden, data, garden);
            return true;
        };
        addDragPressFeedback(garden, garden);
        addDragPressFeedback(header, garden);
        header.setOnLongClickListener(startDrag);
        garden.setOnLongClickListener(startDrag);
        garden.addView(header);

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setVisibility(View.VISIBLE);
        add(body, gardenCanvas(habit), -1, dp(310), 0, 10, 0, 0);

        if (!habit.hasActiveTree()) {
            Button plant = secondaryButton("＋  再种一棵");
            plant.setOnClickListener(v -> openPlantPicker(habit));
            add(body, plant, -1, dp(42), 0, 8, 0, 0);
        }
        garden.addView(body, new LinearLayout.LayoutParams(-1, -2));
        final boolean[] collapsed = {false};
        header.setOnClickListener(v -> {
            collapsed[0] = !collapsed[0];
            gardenToggle.setCollapsed(collapsed[0]);
            animateCollapsibleSection(body, !collapsed[0]);
        });
        return garden;
    }

    private LinearLayout.LayoutParams gardenListParams(boolean first) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.setMargins(0, dp(first ? 10 : 16), 0, 0);
        return params;
    }

    private void configureGardenListDrag(LinearLayout container, ScrollView pageScroll, Habit.Mode mode) {
        LayoutTransition transition = new LayoutTransition();
        transition.setDuration(170L);
        transition.enableTransitionType(LayoutTransition.CHANGING);
        container.setLayoutTransition(transition);
        container.setOnDragListener((parent, event) -> {
            Object state = event.getLocalState();
            if (!(state instanceof View)) return false;
            View dragged = (View) state;
            switch (event.getAction()) {
                case DragEvent.ACTION_DRAG_STARTED:
                    return dragged.getParent() == container && dragged.getTag() instanceof Habit
                            && ((Habit) dragged.getTag()).mode == mode;
                case DragEvent.ACTION_DRAG_LOCATION:
                    int[] location = new int[2];
                    container.getLocationOnScreen(location);
                    float screenY = location[1] + event.getY();
                    int screenHeight = getResources().getDisplayMetrics().heightPixels;
                    if (screenY < dp(118)) pageScroll.smoothScrollBy(0, -dp(28));
                    else if (screenY > screenHeight - dp(150)) pageScroll.smoothScrollBy(0, dp(28));

                    int targetIndex = 0;
                    for (int i = 0; i < container.getChildCount(); i++) {
                        View child = container.getChildAt(i);
                        if (child == dragged) continue;
                        if (event.getY() > child.getTop() + child.getHeight() / 2f) targetIndex++;
                    }
                    int currentIndex = container.indexOfChild(dragged);
                    if (currentIndex >= 0 && targetIndex != currentIndex) {
                        container.removeView(dragged);
                        container.addView(dragged, Math.min(targetIndex, container.getChildCount()));
                        for (int i = 0; i < container.getChildCount(); i++) {
                            container.getChildAt(i).setLayoutParams(gardenListParams(i == 0));
                        }
                    }
                    return true;
                case DragEvent.ACTION_DROP:
                    saveGardenOrder(container, mode);
                    return true;
                case DragEvent.ACTION_DRAG_ENDED:
                    finishDragFeedback(dragged);
                    saveGardenOrder(container, mode);
                    return true;
                default:
                    return true;
            }
        });
    }

    private void saveGardenOrder(LinearLayout container, Habit.Mode mode) {
        List<Habit> ordered = new ArrayList<>();
        for (int i = 0; i < container.getChildCount(); i++) {
            Object tag = container.getChildAt(i).getTag();
            if (tag instanceof Habit) ordered.add((Habit) tag);
        }
        int expected = 0;
        for (Habit habit : habits) if (habit.mode == mode) expected++;
        if (ordered.size() != expected) return;
        int cursor = 0;
        for (int i = 0; i < habits.size(); i++) {
            if (habits.get(i).mode == mode) habits.set(i, ordered.get(cursor++));
        }
        persistHabits();
    }

    private View gardenCanvas(Habit habit) {
        List<GardenTree> trees = habit.gardenTrees();
        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setFillViewport(true);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        int canvasWidth = Math.max(dp(320), dp(178 + Math.max(0, trees.size() - 1) * 92));
        GardenCanvasView canvas = new GardenCanvasView(this);
        scroll.addView(canvas, new HorizontalScrollView.LayoutParams(canvasWidth, dp(310)));

        // Back-row trees are added first so the younger front row naturally overlaps them.
        for (int i = 0; i < trees.size(); i++) {
            GardenTree tree = trees.get(i);
            if (belongsInBackRow(tree)) addTreeToGardenCanvas(canvas, habit, tree, i, true);
        }
        for (int i = 0; i < trees.size(); i++) {
            GardenTree tree = trees.get(i);
            if (!belongsInBackRow(tree)) addTreeToGardenCanvas(canvas, habit, tree, i, false);
        }
        return scroll;
    }

    private boolean belongsInBackRow(GardenTree tree) {
        return tree.status == GardenTree.Status.MATURE || tree.stage() >= 3;
    }

    private void addTreeToGardenCanvas(GardenCanvasView canvas, Habit habit, GardenTree tree,
                                       int plantedOrder, boolean backRow) {
        View slot = gardenTreeSlot(habit, tree, backRow);
        int width = dp(backRow ? 140 : 116);
        int height = dp(backRow ? 190 : 142);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(width, height);
        params.leftMargin = dp(14 + plantedOrder * 92);
        params.topMargin = dp(backRow
                ? 3 + (plantedOrder % 2) * 7
                : 148 + (plantedOrder % 2) * 8 - Math.min(2, tree.stage()) * 4);
        canvas.addView(slot, params);
    }

    private View gardenTreeSlot(Habit habit, GardenTree tree, boolean backRow) {
        LinearLayout slot = new LinearLayout(this);
        slot.setOrientation(LinearLayout.VERTICAL);
        slot.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM);
        boolean paused = tree == habit.activeTree() && habit.isPaused(dateFor(habit));
        TreeView treeView = new TreeView(this, tree.species, tree.stage(),
                paused ? Habit.Health.PAUSED : tree == habit.activeTree() ? habit.health(dateFor(habit)) : tree.health(dateFor(habit)), habit.mode);
        int treeHeight = tree.status == GardenTree.Status.MATURE
                ? 162 : backRow ? 126 + Math.min(5, tree.stage()) * 7 : 74 + Math.min(3, tree.stage()) * 10;
        slot.addView(treeView, new LinearLayout.LayoutParams(-1, dp(treeHeight)));
        String label = paused ? "休息中" : tree.status == GardenTree.Status.ACTIVE
                ? "培养中 · " + Habit.STAGE_NAMES[tree.stage()]
                : tree.status == GardenTree.Status.MATURE ? "已长成" : "已枯萎";
        TextView caption = text(label, 11, tree.status == GardenTree.Status.WITHERED ? DANGER : TEXT, true);
        caption.setGravity(Gravity.CENTER);
        caption.setPadding(dp(7), dp(3), dp(7), dp(3));
        caption.setBackground(rounded(Color.argb(218, 255, 255, 255), 99));
        slot.addView(caption, new LinearLayout.LayoutParams(-2, dp(26)));
        slot.setContentDescription(speciesName(habit.mode, tree.species) + "，" + label + "，点击查看详情");
        slot.setOnClickListener(v -> showGardenTreeDetails(habit, tree));
        return slot;
    }

    private void showGardenTreeDetails(Habit habit, GardenTree tree) {
        Dialog dialog = new Dialog(this);
        dialog.setCancelable(true);
        dialog.setCanceledOnTouchOutside(true);

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(22), dp(18), dp(22), dp(20));
        panel.setBackground(rounded(SURFACE, 22));

        boolean paused = tree == habit.activeTree() && habit.isPaused(dateFor(habit));
        TreeView preview = new TreeView(this, tree.species, tree.stage(),
                paused ? Habit.Health.PAUSED : tree == habit.activeTree() ? habit.health(dateFor(habit)) : tree.health(dateFor(habit)), habit.mode);
        panel.addView(preview, new LinearLayout.LayoutParams(-1, dp(155)));
        TextView title = text(speciesName(habit.mode, tree.species), 21, TEXT, true);
        title.setGravity(Gravity.CENTER);
        panel.addView(title);
        String status = paused ? "休息至 " + shortDate(habit.pausedUntilDate()) : tree.status == GardenTree.Status.ACTIVE
                ? "培养中 · " + Habit.STAGE_NAMES[tree.stage()]
                : tree.status == GardenTree.Status.MATURE ? "已经长成" : "已经枯萎";
        TextView statusChip = chip(status,
                tree.status == GardenTree.Status.WITHERED ? Color.rgb(238, 226, 216) : SOFT_GREEN,
                tree.status == GardenTree.Status.WITHERED ? DANGER : GREEN);
        LinearLayout statusHolder = new LinearLayout(this);
        statusHolder.setGravity(Gravity.CENTER);
        statusHolder.addView(statusChip);
        add(panel, statusHolder, -1, -2, 0, 8, 0, 8);

        panel.addView(treeDetailRow("所属花园", habit.name));
        panel.addView(treeDetailRow("种植日期", formatTreeDate(tree.plantedOn)));
        if (tree.status == GardenTree.Status.MATURE) {
            panel.addView(treeDetailRow("成年日期", formatTreeDate(tree.finishedOn)));
        } else if (tree.status == GardenTree.Status.WITHERED) {
            panel.addView(treeDetailRow("枯萎日期", formatTreeDate(tree.finishedOn)));
        } else {
            panel.addView(treeDetailRow("成长阶段", "第 " + (tree.stage() + 1) + " 阶段"));
        }

        Button close = secondaryButton("知道了");
        close.setOnClickListener(v -> dialog.dismiss());
        add(panel, close, -1, dp(48), 0, 18, 0, 0);
        dialog.setContentView(panel);
        Window dialogWindow = dialog.getWindow();
        if (dialogWindow != null) {
            dialogWindow.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            dialogWindow.setDimAmount(.34f);
        }
        dialog.show();
        if (dialogWindow != null) {
            int maxWidth = Math.min(dp(360), getResources().getDisplayMetrics().widthPixels - dp(44));
            dialogWindow.setLayout(maxWidth, WindowManager.LayoutParams.WRAP_CONTENT);
            dialogWindow.setGravity(Gravity.CENTER);
        }
    }

    private View treeDetailRow(String label, String value) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(2), dp(8), dp(2), dp(8));
        row.addView(text(label, 13, MUTED, false), new LinearLayout.LayoutParams(0, -2, 1));
        row.addView(text(value, 13, TEXT, true));
        return row;
    }

    private String formatTreeDate(String raw) {
        try {
            return LocalDate.parse(raw).format(DateTimeFormatter.ofPattern("yyyy年M月d日", Locale.CHINA));
        } catch (Exception ignored) {
            return "未记录";
        }
    }

    private View buildHistoryPage() {
        LinearLayout content = pageColumn();
        content.addView(simpleHeader("成长足迹", "回头看，每一次坚持都有意义。", null));
        LinearLayout stats = new LinearLayout(this);
        stats.addView(statCard("操作记录", String.valueOf(totalActions())), weightedWithMargins(0, 0, 5, 0));
        stats.addView(statCard("活跃天数", String.valueOf(activeDays())), weightedWithMargins(5, 0, 5, 0));
        stats.addView(statCard("成熟植物", String.valueOf(habits.size())), weightedWithMargins(5, 0, 0, 0));
        add(content, stats, -1, -2, 0, 22, 0, 0);
        LinearLayout calendarCard = card(SURFACE);
        calendarCard.setPadding(dp(15), dp(15), dp(15), dp(16));
        historyCalendarSwipeArea = calendarCard;
        renderHistoryCalendar(calendarCard);
        add(content, calendarCard, -1, -2, 0, 18, 0, 0);
        historyTodoSection = new LinearLayout(this);
        historyTodoSection.setOrientation(LinearLayout.VERTICAL);
        historyTodoSection.setClipChildren(false);
        historyTodoSection.setClipToPadding(false);
        historyTodoSection.setPadding(0, 0, 0, dp(5));
        renderHistoryTodoSection();
        content.addView(historyTodoSection, new LinearLayout.LayoutParams(-1, -2));
        add(content, text("最近记录", 17, TEXT, true), -1, -2, 2, 22, 0, 4);
        List<View> timeline = timelineRows();
        if (timeline.isEmpty()) {
            add(content, emptyState("还没有操作记录", "完成森林浇水或记录沙漠浇水后，足迹会出现在这里。", "○"), -1, -2, 0, 8, 0, 24);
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
        LocalDate detailDate = dateFor(habit);
        boolean paused = habit.isPaused(detailDate);
        LinearLayout content = pageColumn();
        content.addView(detailHeader(habit.name));
        LinearLayout hero = card(SURFACE);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        hero.setPadding(dp(18), dp(16), dp(18), dp(20));
        Habit.Health health = healthOf(habit);
        TreeView tree = new TreeView(this, habit.displaySpecies(), habit.stage(), health, habit.mode);
        tree.setTag("habit_tree_" + habit.id);
        hero.addView(tree, new LinearLayout.LayoutParams(-1, dp(265)));
        int[] colors = healthColors(health);
        LinearLayout statusRow = new LinearLayout(this);
        statusRow.setGravity(Gravity.CENTER);
        TextView healthChip = chip(health.label, colors[0], colors[1]);
        healthChip.setTag("habit_health_" + habit.id);
        statusRow.addView(healthChip);
        add(statusRow, chip(scheduleLabel(habit), SOFT_GREEN, GREEN), -2, -2, 8, 0, 0, 0);
        hero.addView(statusRow, new LinearLayout.LayoutParams(-2, -2));
        TextView stageLabel = text("第 " + (habit.stage() + 1) + " 阶段 · " + Habit.STAGE_NAMES[habit.stage()], 20, TEXT, true);
        stageLabel.setTag("habit_stage_" + habit.id);
        add(hero, stageLabel, -2, -2, 0, 13, 0, 3);
        String progressLabel;
        if (!habit.hasActiveTree()) {
            progressLabel = health == Habit.Health.MATURE
                    ? "这棵树已长成，等待你主动种下一棵"
                    : "这棵树已永久枯萎，但会留在花园里";
        } else if (paused) {
            progressLabel = "暂停至 " + formatTreeDate(habit.pausedUntil) + "（含当天）· 恢复后开启新周期";
        } else {
            progressLabel = "再完成 " + (habit.nextStageTarget() - habit.currentTreeWaterCount())
                    + " 个周期进入下一阶段 · 总成长 " + habit.currentTreeWaterCount() + " / 30"
                    + (habit.currentMisses() > 0
                    ? " · 本阶段已错过 " + habit.currentMisses() + " / " + habit.currentMissLimit() + " 个周期"
                    : "");
        }
        TextView detailProgress = text(progressLabel, 13, MUTED, false);
        detailProgress.setTag("habit_detail_progress_" + habit.id);
        hero.addView(detailProgress);
        View progress = progressBar(habit);
        progress.setTag("habit_stage_progress_" + habit.id);
        add(hero, progress, -1, dp(7), 0, 13, 0, 0);
        add(content, hero, -1, -2, 0, 18, 0, 0);
        if (habit.hasActiveTree() && !paused) {
            add(content, cycleProgressCard(habit), -1, -2, 0, 14, 0, 0);
        } else if (paused) {
            add(content, pausedHabitCard(habit), -1, -2, 0, 14, 0, 0);
        }
        if (developerMode) add(content, developerToolsCard(habit), -1, -2, 0, 14, 0, 0);
        boolean awaitingPlant = !habit.hasActiveTree();
        boolean waiting = habit.isWaitingForPeriodStart(detailDate);
        boolean wateredToday = habit.wateredOn(detailDate);
        String detailWaterLabel = awaitingPlant ? "＋  再种一棵" : paused ? "习惯休息中"
                : waiting ? "新周期明天开始"
                : habit.mode == Habit.Mode.DESERT ? desertWaterButtonLabel(habit, detailDate, true)
                : wateredToday ? "本周期已经完成 ✓"
                    : "给小树浇水  " + habit.periodProgress(detailDate) + " / " + habit.targetCount;
        Button water = primaryButton(detailWaterLabel);
        addPressFeedback(water);
        water.setTag("habit_water_" + habit.id);
        water.setEnabled(awaitingPlant || (!paused && !waiting && !wateredToday));
        water.setAlpha(!awaitingPlant && (paused || waiting || wateredToday) ? .55f : 1f);
        water.setOnClickListener(v -> {
            if (!habit.hasActiveTree()) openPlantPicker(habit);
            else if (habit.mode == Habit.Mode.DESERT) showDesertWaterConfirmation(habit, water);
            else waterHabit(habit, water);
        });
        add(content, water, -1, dp(52), 0, 16, 0, 0);
        Button advancePeriod = secondaryButton("提前开始下一周期");
        advancePeriod.setTag("habit_advance_period_" + habit.id);
        advancePeriod.setVisibility(habit.canAdvanceCompletedPeriod(detailDate) ? View.VISIBLE : View.GONE);
        advancePeriod.setOnClickListener(v -> showAdvancePeriodConfirmation(habit));
        add(content, advancePeriod, -1, dp(46), 0, 9, 0, 0);
        if (habit.canUndoLatestAction(detailDate)) {
            Button undoLatest = secondaryButton(habit.mode == Habit.Mode.DESERT ? "撤销本周期浇水" : "撤销本周期最近一次浇水");
            undoLatest.setOnClickListener(v -> {
                if (!habit.undoLatestAction(detailDate)) return;
                persistHabits();
                Toast.makeText(this, "已撤销最近一次浇水", Toast.LENGTH_SHORT).show();
                render();
            });
            add(content, undoLatest, -1, dp(46), 0, 9, 0, 0);
        }
        add(content, text(habit.mode == Habit.Mode.DESERT ? "意外浇水记录" : "浇水记录", 17, TEXT, true), -1, -2, 2, 24, 0, 5);
        LinearLayout records = new LinearLayout(this);
        records.setOrientation(LinearLayout.VERTICAL);
        records.setTag("habit_records_" + habit.id);
        populateWateringRecords(records, habit);
        content.addView(records, new LinearLayout.LayoutParams(-1, -2));
        if (habit.hasActiveTree()) {
            Button pause = secondaryButton(paused ? "提前恢复习惯" : "暂停习惯");
            pause.setOnClickListener(v -> {
                if (habit.isPaused(dateFor(habit))) {
                    if (habit.resume(dateFor(habit))) {
                        persistHabits();
                        Toast.makeText(this, "习惯已恢复，并开启新的执行周期", Toast.LENGTH_SHORT).show();
                        render();
                    }
                } else {
                    showPauseHabitDialog(habit);
                }
            });
            add(content, pause, -1, dp(48), 0, 20, 0, 0);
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

    private View pausedHabitCard(Habit habit) {
        LinearLayout card = card(Color.rgb(232, 239, 234));
        card.setPadding(dp(17), dp(15), dp(17), dp(15));
        card.addView(text("💤  习惯正在休息", 17, TEXT, true));
        add(card, text("暂停至 " + formatTreeDate(habit.pausedUntil) + "（含当天）。暂停期间不累计漏浇，也不会发送提醒。",
                13, MUTED, false), -1, -2, 0, 8, 0, 0);
        add(card, text("到期或提前恢复后，将从一个全新的执行周期开始。", 12, GREEN, true), -1, -2, 0, 7, 0, 0);
        return card;
    }

    private void showPauseHabitDialog(Habit habit) {
        Dialog dialog = new Dialog(this);
        dialog.setCancelable(true);
        dialog.setCanceledOnTouchOutside(true);
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(22), dp(20), dp(22), dp(20));
        panel.setBackground(rounded(SURFACE, 22));
        TextView title = text("暂停这个习惯", 20, TEXT, true);
        title.setGravity(Gravity.CENTER);
        panel.addView(title);
        TextView message = text("选择暂停截止日期。截止当天仍处于休息状态，第二天自动恢复并开启新周期。", 13, MUTED, false);
        message.setGravity(Gravity.CENTER);
        add(panel, message, -1, -2, 0, 9, 0, 0);

        LocalDate suggested = dateFor(habit).plusDays(7);
        LinearLayout dateInputs = new LinearLayout(this);
        dateInputs.setGravity(Gravity.CENTER);
        EditText year = numberInput(suggested.getYear(), "年份");
        year.setFilters(new InputFilter[]{new InputFilter.LengthFilter(4)});
        EditText month = numberInput(suggested.getMonthValue(), "月份");
        month.setFilters(new InputFilter[]{new InputFilter.LengthFilter(2)});
        EditText day = numberInput(suggested.getDayOfMonth(), "日期");
        day.setFilters(new InputFilter[]{new InputFilter.LengthFilter(2)});
        dateInputs.addView(year, new LinearLayout.LayoutParams(dp(82), dp(48)));
        dateInputs.addView(text(" 年 ", 14, TEXT, true));
        dateInputs.addView(month, new LinearLayout.LayoutParams(dp(60), dp(48)));
        dateInputs.addView(text(" 月 ", 14, TEXT, true));
        dateInputs.addView(day, new LinearLayout.LayoutParams(dp(60), dp(48)));
        dateInputs.addView(text(" 日", 14, TEXT, true));
        add(panel, dateInputs, -1, dp(48), 0, 18, 0, 0);
        TextView error = text("请输入今天或之后的有效日期", 12, DANGER, false);
        error.setGravity(Gravity.CENTER);
        error.setVisibility(View.GONE);
        add(panel, error, -1, -2, 0, 7, 0, 0);

        LinearLayout actions = new LinearLayout(this);
        Button cancel = secondaryButton("取消");
        Button confirm = primaryButton("确认暂停");
        cancel.setOnClickListener(v -> dialog.dismiss());
        confirm.setOnClickListener(v -> {
            try {
                LocalDate until = LocalDate.of(parsePositiveInt(year), parsePositiveInt(month), parsePositiveInt(day));
                if (!habit.pauseUntil(until, dateFor(habit))) {
                    error.setVisibility(View.VISIBLE);
                    return;
                }
                persistHabits();
                dialog.dismiss();
                Toast.makeText(this, "已暂停至 " + shortDate(until), Toast.LENGTH_SHORT).show();
                render();
            } catch (Exception invalidDate) {
                error.setVisibility(View.VISIBLE);
            }
        });
        actions.addView(cancel, weightedWithMargins(0, 0, 6, 0));
        actions.addView(confirm, weightedWithMargins(6, 0, 0, 0));
        add(panel, actions, -1, dp(48), 0, 18, 0, 0);
        dialog.setContentView(panel);
        Window dialogWindow = dialog.getWindow();
        if (dialogWindow != null) {
            dialogWindow.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            dialogWindow.setDimAmount(.36f);
        }
        dialog.show();
        if (dialogWindow != null) {
            int maxWidth = Math.min(dp(380), getResources().getDisplayMetrics().widthPixels - dp(30));
            dialogWindow.setLayout(maxWidth, WindowManager.LayoutParams.WRAP_CONTENT);
            dialogWindow.setGravity(Gravity.CENTER);
        }
    }

    private View cycleProgressCard(Habit habit) {
        LocalDate date = dateFor(habit);
        GardenTree cycle = habit.activeTree();
        int current = cycle == null ? 0 : cycle.actionsInPeriod(date, habit.periodDays);
        boolean waiting = habit.isWaitingForPeriodStart(date);
        if (habit.mode == Habit.Mode.DESERT) return desertCycleProgressCard(habit, date, current);
        boolean completed = current >= habit.targetCount;
        boolean warning = !waiting && isPeriodDeadlineNear(habit, date) && !completed;

        LinearLayout card = card(SURFACE);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(17), dp(16), dp(17), dp(15));

        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        CycleProgressView ring = new CycleProgressView(this, current, habit.targetCount, warning);
        ring.setTag("habit_cycle_ring_" + habit.id);
        row.addView(ring, new LinearLayout.LayoutParams(dp(96), dp(96)));

        LinearLayout copy = new LinearLayout(this);
        copy.setOrientation(LinearLayout.VERTICAL);
        TextView title = text(waiting ? "新周期明天开始" : completed ? "本周期已完成 ✓"
                        : "本周期：" + current + " / " + habit.targetCount + " 次",
                18, waiting || completed ? GREEN : TEXT, true);
        title.setTag("habit_cycle_title_" + habit.id);
        copy.addView(title);
        TextView gap = text(waiting ? "今天保持已完成，明天可以继续" : completed
                        ? "目标已达成，小树获得一次成长" : "还差 " + (habit.targetCount - current) + " 次完成",
                13, MUTED, false);
        gap.setTag("habit_cycle_gap_" + habit.id);
        add(copy, gap, -1, -2, 0, 5, 0, 0);
        TextView remaining = chip("", SOFT_GREEN, GREEN);
        remaining.setTag("habit_cycle_remaining_" + habit.id);
        styleCycleRemaining(remaining, habit, date, completed, warning);
        add(copy, remaining, -2, -2, 0, 9, 0, 0);
        row.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
        ((LinearLayout.LayoutParams) copy.getLayoutParams()).setMargins(dp(17), 0, 0, 0);
        card.addView(row);

        TextView dates = text(periodDateRange(habit, date), 12, MUTED, false);
        dates.setTag("habit_cycle_dates_" + habit.id);
        dates.setGravity(Gravity.CENTER);
        add(card, dates, -1, -2, 0, 12, 0, 0);
        return card;
    }

    private View desertCycleProgressCard(Habit habit, LocalDate date, int current) {
        boolean waiting = habit.isWaitingForPeriodStart(date);
        boolean flooded = current >= habit.targetCount;
        LinearLayout card = card(SURFACE);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(17), dp(16), dp(17), dp(15));
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        CycleProgressView ring = new CycleProgressView(this, current, habit.targetCount, flooded);
        ring.setCenterLabel(current + " / " + desertAllowedCount(habit), "允许次数");
        ring.setTag("habit_cycle_ring_" + habit.id);
        row.addView(ring, new LinearLayout.LayoutParams(dp(96), dp(96)));
        LinearLayout copy = new LinearLayout(this);
        copy.setOrientation(LinearLayout.VERTICAL);
        TextView title = text(waiting ? "新周期明天开始" : flooded
                ? "本周期已超过允许次数" : "已记录 " + current + " 次 · 最多允许 "
                + desertAllowedCount(habit) + " 次",
                18, flooded && !waiting ? DANGER : GREEN, true);
        title.setTag("habit_cycle_title_" + habit.id);
        copy.addView(title);
        TextView gap = text(waiting ? "今天保留失败结果，明天才能记录新周期" : flooded ? "本周期已立即判定失败，可在下方撤销"
                : current == 0 ? "无需操作；不超过允许次数即可完成周期" : "仍在允许范围内，当前周期安全", 13, MUTED, false);
        gap.setTag("habit_cycle_gap_" + habit.id);
        add(copy, gap, -1, -2, 0, 5, 0, 0);
        TextView remaining = chip("", SOFT_GREEN, GREEN);
        remaining.setTag("habit_cycle_remaining_" + habit.id);
        if (waiting) styleCycleRemaining(remaining, habit, date, false, false);
        else styleDesertRemaining(remaining, habit, current, flooded);
        add(copy, remaining, -2, -2, 0, 9, 0, 0);
        row.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
        ((LinearLayout.LayoutParams) copy.getLayoutParams()).setMargins(dp(17), 0, 0, 0);
        card.addView(row);
        TextView dates = text(periodDateRange(habit, date), 12, MUTED, false);
        dates.setTag("habit_cycle_dates_" + habit.id);
        dates.setGravity(Gravity.CENTER);
        add(card, dates, -1, -2, 0, 12, 0, 0);
        return card;
    }

    private void styleDesertRemaining(TextView view, Habit habit, int current, boolean flooded) {
        if (flooded) {
            view.setText("本周期已失败");
            view.setTextColor(DANGER);
            view.setBackground(rounded(Color.rgb(244, 225, 219), 99));
        } else {
            int safeRemaining = Math.max(0, habit.targetCount - current - 1);
            view.setText(safeRemaining == 0 ? "下一次浇水将失败" : "还可浇水 " + safeRemaining + " 次");
            view.setTextColor(GREEN);
            view.setBackground(rounded(SOFT_GREEN, 99));
        }
    }

    private void styleCycleRemaining(TextView view, Habit habit, LocalDate date,
                                     boolean completed, boolean warning) {
        if (habit.isWaitingForPeriodStart(date)) {
            view.setText("等待明天开始");
            view.setTextColor(GREEN);
            view.setBackground(rounded(SOFT_GREEN, 99));
            return;
        }
        long days = Math.max(0, java.time.temporal.ChronoUnit.DAYS.between(date, habit.currentPeriodEnd(date)));
        String remaining = days == 0 ? "周期剩余：今天" : "周期剩余：" + days + " 天";
        if (completed) {
            view.setText("本周期已完成");
            view.setTextColor(GREEN);
            view.setBackground(rounded(SOFT_GREEN, 99));
        } else if (warning) {
            view.setText(remaining + " · 即将截止");
            view.setTextColor(Color.rgb(140, 89, 24));
            view.setBackground(rounded(Color.rgb(250, 235, 199), 99));
        } else {
            view.setText(remaining);
            view.setTextColor(GREEN);
            view.setBackground(rounded(SOFT_GREEN, 99));
        }
    }

    private boolean isPeriodDeadlineNear(Habit habit, LocalDate date) {
        long days = Math.max(0, java.time.temporal.ChronoUnit.DAYS.between(date, habit.currentPeriodEnd(date)));
        int warningWindow = Math.max(0, Math.min(2, (habit.periodDays - 1) / 3));
        return days <= warningWindow;
    }

    private String periodDateRange(Habit habit, LocalDate date) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("M月d日", Locale.CHINA);
        return "周期：" + habit.currentPeriodStart(date).format(formatter)
                + " — " + habit.currentPeriodEnd(date).format(formatter);
    }

    private void showAdvancePeriodConfirmation(Habit habit) {
        LocalDate date = dateFor(habit);
        if (!habit.canAdvanceCompletedPeriod(date)) return;

        Dialog dialog = new Dialog(this);
        dialog.setCancelable(true);
        dialog.setCanceledOnTouchOutside(true);

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(22), dp(22), dp(22), dp(20));
        panel.setBackground(rounded(SURFACE, 22));

        boolean desertFailure = habit.mode == Habit.Mode.DESERT;
        TextView icon = text(desertFailure ? "🏜" : "🌱", 34, TEXT, false);
        icon.setGravity(Gravity.CENTER);
        panel.addView(icon, new LinearLayout.LayoutParams(-1, dp(48)));
        TextView title = text(desertFailure ? "提前结束失败周期？" : "提前开始下一周期？", 20, TEXT, true);
        title.setGravity(Gravity.CENTER);
        add(panel, title, -1, -2, 0, 8, 0, 0);

        String oldEnd = shortDate(habit.currentPeriodEnd(date));
        String newStart = shortDate(date.plusDays(1));
        String newEnd = shortDate(date.plusDays(habit.periodDays));
        String messageText = desertFailure
                ? "本周期已经失败，但植物尚未涝死。确认后将放弃剩余时间，新周期于 " + newStart
                    + " 开始，并在 " + newEnd + " 截止。原周期截止日为 " + oldEnd + "，本次失败记录会保留。"
                : "本周期已经达标。确认后将放弃剩余时间，新周期于 " + newStart
                    + " 开始，并在 " + newEnd + " 截止。原周期截止日为 " + oldEnd
                    + "，已获得的成长和历史记录都会保留。";
        TextView message = text(messageText, 13, MUTED, false);
        message.setGravity(Gravity.CENTER);
        add(panel, message, -1, -2, 0, 9, 0, 0);
        TextView hint = text(desertFailure
                ? "今天仍保持失败状态，明天才能记录新周期浇水。"
                : "今天仍保持完成状态，明天才能记录新周期进度。", 12, GREEN, true);
        hint.setGravity(Gravity.CENTER);
        add(panel, hint, -1, -2, 0, 9, 0, 0);

        LinearLayout actions = new LinearLayout(this);
        Button cancel = secondaryButton("取消");
        cancel.setOnClickListener(v -> dialog.dismiss());
        Button confirm = primaryButton("开始下一周期");
        confirm.setOnClickListener(v -> {
            if (!habit.advanceCompletedPeriod(dateFor(habit))) return;
            dialog.dismiss();
            persistHabits();
            Toast.makeText(this, "下一周期将于明天开始", Toast.LENGTH_SHORT).show();
            render();
        });
        actions.addView(cancel, weightedWithMargins(0, 0, 6, 0));
        actions.addView(confirm, weightedWithMargins(6, 0, 0, 0));
        add(panel, actions, -1, dp(48), 0, 22, 0, 0);

        dialog.setContentView(panel);
        Window dialogWindow = dialog.getWindow();
        if (dialogWindow != null) {
            dialogWindow.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            dialogWindow.setDimAmount(.36f);
        }
        dialog.show();
        if (dialogWindow != null) {
            int maxWidth = Math.min(dp(380), getResources().getDisplayMetrics().widthPixels - dp(44));
            dialogWindow.setLayout(maxWidth, WindowManager.LayoutParams.WRAP_CONTENT);
            dialogWindow.setGravity(Gravity.CENTER);
        }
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
            persistHabits();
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
            TreeView preview = new TreeView(this, species, 5, Habit.Health.MATURE, habit.mode);
            choice.addView(preview, new LinearLayout.LayoutParams(dp(124), dp(124)));
            LinearLayout copy = new LinearLayout(this);
            copy.setOrientation(LinearLayout.VERTICAL);
            copy.addView(text(speciesName(habit.mode, species), 18, TEXT, true));
            add(copy, text(speciesDescription(habit.mode, species), 12, MUTED, false), -1, -2, 0, 5, 0, 0);
            choice.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
            TextView marker = text("✓", 18, Color.WHITE, true);
            marker.setGravity(Gravity.CENTER);
            marker.setTag("marker");
            choice.addView(marker, new LinearLayout.LayoutParams(dp(32), dp(32)));
            addTodayPressFeedback(choice);
            choices[i] = choice;
            add(content, choice, -1, dp(136), 0, i == 0 ? 0 : 10, 0, 0);
        }
        stylePlantChoices(choices, selected[0]);

        Button confirm = primaryButton("种下这棵" + speciesName(habit.mode, selected[0]));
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
                confirm.setText("种下这棵" + speciesName(habit.mode, selected[0]));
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
        createModeSwipeSurface = null;
        selectCreateForestMode = null;
        selectCreateDesertMode = null;
        LinearLayout content = pageColumn();
        Runnable back = () -> go(editing ? Page.DETAIL : Page.TODAY);
        content.addView(simpleHeader(editing ? "编辑习惯" : "创建习惯", editing ? "调整习惯名称与执行周期。" : "先选一棵喜欢的树，再为习惯命名。", back));
        final Habit.Mode[] selectedMode = {editing ? existing.mode : createFormMode};
        final int[] species = {editing ? existing.displaySpecies() : 0};
        final TreeView[] formSpeciesPreviews = new TreeView[SPECIES_NAMES.length];
        final TextView[] formSpeciesLabels = new TextView[SPECIES_NAMES.length];
        final Button[] templateButtons = new Button[4];
        final String[][] templateNames = {{"喝水", "运动", "阅读", "整理房间"}, {"少吃甜食", "不熬夜", "少喝奶茶", "少点外卖"}};
        final String[][] templateLabels = {{"喝水 · 1天8次", "运动 · 7天3次", "阅读 · 1天1次", "整理房间 · 7天1次"},
                {"甜食 · 1天最多2次", "熬夜 · 1天最多0次", "奶茶 · 7天最多1次", "外卖 · 7天最多2次"}};
        final int[][][] templateSchedules = {{{1, 8}, {7, 3}, {1, 1}, {7, 1}}, {{1, 3}, {1, 1}, {7, 2}, {7, 3}}};
        EditText input = new EditText(this);
        input.setText(editing ? existing.name : "");
        input.setHint("例如：每天阅读 20 分钟");
        input.setTextSize(16);
        input.setSingleLine(true);
        input.setPadding(dp(15), 0, dp(15), 0);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(18)});
        input.setBackground(rounded(SURFACE, 14));
        WheelPickerView daysPicker = wheelPicker(1, 365,
                editing ? existing.periodDays : 1, false);
        WheelPickerView countPicker = wheelPicker(
                selectedMode[0] == Habit.Mode.DESERT ? 0 : 1, 99,
                editing
                        ? existing.mode == Habit.Mode.DESERT
                                ? Math.max(0, existing.targetCount - 1) : existing.targetCount
                        : createFormMode == Habit.Mode.DESERT ? 2 : 1,
                false);
        daysPicker.setContentDescription("执行周期天数");
        countPicker.setContentDescription(selectedMode[0] == Habit.Mode.DESERT ? "最多允许次数" : "目标次数");
        daysPicker.setFormatter(value -> value + "天");
        List<String> reminderTimes = new ArrayList<>(editing ? existing.reminderTimes : List.of());
        final boolean[] deadlineReminder = {editing ? existing.deadlineReminder : true};

        add(content, text("生长模式", 13, MUTED, true), -1, -2, 0, 20, 0, 8);
        LinearLayout modeRow = new LinearLayout(this);
        Button forestMode = secondaryButton("🌳  森林 · 按时浇水");
        Button desertMode = secondaryButton("🏜  沙漠 · 控制浇水");
        Button[] modeChoices = {forestMode, desertMode};
        modeRow.addView(forestMode, weightedWithMargins(0, 0, 5, 0));
        modeRow.addView(desertMode, weightedWithMargins(5, 0, 0, 0));
        content.addView(modeRow, new LinearLayout.LayoutParams(-1, dp(50)));
        if (editing) {
            forestMode.setEnabled(false);
            desertMode.setEnabled(false);
            add(content, text("花园创建后不能切换模式，以免改变已有成长记录的含义。", 12, MUTED, false), -1, -2, 2, 7, 2, 0);
        }

        add(content, text(editing ? "当前树种" : "选择小树", 13, MUTED, true), -1, -2, 0, 20, 0, 8);
        if (editing) {
            LinearLayout currentTree = card(SURFACE);
            currentTree.setOrientation(LinearLayout.HORIZONTAL);
            currentTree.setGravity(Gravity.CENTER_VERTICAL);
            currentTree.setPadding(dp(7), dp(5), dp(15), dp(5));
            currentTree.addView(new TreeView(this, species[0], 5, Habit.Health.MATURE, existing.mode), new LinearLayout.LayoutParams(dp(116), dp(116)));
            LinearLayout copy = new LinearLayout(this);
            copy.setOrientation(LinearLayout.VERTICAL);
            copy.addView(text(speciesName(existing.mode, species[0]), 17, TEXT, true));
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
                addTodayPressFeedback(choice);
                TreeView preview = new TreeView(this, index, 5, Habit.Health.MATURE, selectedMode[0]);
                formSpeciesPreviews[index] = preview;
                choice.addView(preview, new LinearLayout.LayoutParams(-1, dp(105)));
                TextView name = text(speciesName(selectedMode[0], index), 13, TEXT, true);
                formSpeciesLabels[index] = name;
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

        if (!editing) {
            add(content, text("从模板开始", 13, MUTED, true), -1, -2, 0, 18, 0, 8);
            LinearLayout templates = new LinearLayout(this);
            templates.setOrientation(LinearLayout.VERTICAL);
            for (int rowIndex = 0; rowIndex < 2; rowIndex++) {
                LinearLayout row = new LinearLayout(this);
                for (int column = 0; column < 2; column++) {
                    final int index = rowIndex * 2 + column;
                    Button template = smallChoice(templateLabels[0][index], false);
                    templateButtons[index] = template;
                    template.setOnClickListener(v -> {
                        int modeIndex = selectedMode[0] == Habit.Mode.DESERT ? 1 : 0;
                        input.setText(templateNames[modeIndex][index]);
                        input.setSelection(input.length());
                        daysPicker.setValue(templateSchedules[modeIndex][index][0]);
                        int templateCount = templateSchedules[modeIndex][index][1];
                        countPicker.setValue(modeIndex == 1 ? Math.max(0, templateCount - 1) : templateCount);
                    });
                    row.addView(template, weightedWithMargins(column == 0 ? 0 : 4, 0, column == 0 ? 4 : 0, 7));
                }
                templates.addView(row, new LinearLayout.LayoutParams(-1, dp(43)));
            }
            content.addView(templates);
        }

        add(content, text("习惯名称", 13, MUTED, true), -1, -2, 0, 20, 0, 8);
        content.addView(input, new LinearLayout.LayoutParams(-1, dp(54)));
        TextView error = text("请输入习惯名称", 12, DANGER, false);
        error.setVisibility(View.GONE);
        add(content, error, -1, -2, 3, 5, 0, 0);
        add(content, text("执行频率", 13, MUTED, true), -1, -2, 0, 20, 0, 8);
        LinearLayout schedule = card(SURFACE);
        schedule.setOrientation(LinearLayout.VERTICAL);
        schedule.setPadding(dp(12), dp(10), dp(12), dp(10));
        LinearLayout scheduleHeadings = new LinearLayout(this);
        TextView daysHeading = text("周期长度", 12, MUTED, true);
        daysHeading.setGravity(Gravity.CENTER);
        TextView countHeading = text(selectedMode[0] == Habit.Mode.DESERT ? "最多允许" : "目标次数",
                12, MUTED, true);
        countHeading.setGravity(Gravity.CENTER);
        scheduleHeadings.addView(daysHeading, new LinearLayout.LayoutParams(0, dp(28), 1));
        scheduleHeadings.addView(countHeading, new LinearLayout.LayoutParams(0, dp(28), 1));
        schedule.addView(scheduleHeadings);
        LinearLayout scheduleWheels = new LinearLayout(this);
        scheduleWheels.setGravity(Gravity.CENTER);
        scheduleWheels.addView(daysPicker, new LinearLayout.LayoutParams(0, dp(126), 1));
        scheduleWheels.addView(countPicker, new LinearLayout.LayoutParams(0, dp(126), 1));
        schedule.addView(scheduleWheels, new LinearLayout.LayoutParams(-1, dp(126)));
        content.addView(schedule, new LinearLayout.LayoutParams(-1, dp(174)));

        TextView scheduleHint = text("", 12, MUTED, false);
        scheduleHint.setGravity(Gravity.CENTER);
        add(content, scheduleHint, -1, -2, 2, 8, 2, 0);
        Runnable updateScheduleHint = () -> {
            if (selectedMode[0] == Habit.Mode.DESERT) {
                int allowed = countPicker.getValue();
                scheduleHint.setText("每 " + daysPicker.getValue() + " 天最多允许 " + allowed
                        + " 次；第 " + (allowed + 1) + " 次将立即判定失败。");
            } else {
                scheduleHint.setText("每 " + daysPicker.getValue() + " 天完成 " + countPicker.getValue()
                        + " 次，本周期成功并推动树成长。");
            }
        };
        Runnable updateModeUi = () -> {
            boolean desert = selectedMode[0] == Habit.Mode.DESERT;
            styleHabitModeChoices(modeChoices, selectedMode[0]);
            int currentCount = countPicker.getValue();
            countPicker.configure(desert ? 0 : 1, 99,
                    desert ? currentCount : Math.max(1, currentCount), false);
            countPicker.setFormatter(value -> value + "次");
            countPicker.setContentDescription(desert ? "最多允许次数" : "目标次数");
            countHeading.setText(desert ? "最多允许" : "目标次数");
            updateScheduleHint.run();
            for (int i = 0; i < formSpeciesPreviews.length; i++) {
                if (formSpeciesPreviews[i] != null) formSpeciesPreviews[i].setTree(i, 5, Habit.Health.MATURE, selectedMode[0]);
                if (formSpeciesLabels[i] != null) formSpeciesLabels[i].setText(speciesName(selectedMode[0], i));
            }
            for (int i = 0; i < templateButtons.length; i++) {
                if (templateButtons[i] != null) templateButtons[i].setText(templateLabels[desert ? 1 : 0][i]);
            }
        };
        Runnable selectForest = () -> {
            if (editing || selectedMode[0] == Habit.Mode.FOREST) return;
            selectedMode[0] = Habit.Mode.FOREST;
            createFormMode = Habit.Mode.FOREST;
            updateModeUi.run();
        };
        Runnable selectDesert = () -> {
            if (editing || selectedMode[0] == Habit.Mode.DESERT) return;
            selectedMode[0] = Habit.Mode.DESERT;
            createFormMode = Habit.Mode.DESERT;
            countPicker.configure(0, 99, 2, false);
            updateModeUi.run();
        };
        WheelPickerView.OnValueChangeListener updateSchedule = (picker, oldValue, newValue) ->
                updateScheduleHint.run();
        daysPicker.setOnValueChangedListener(updateSchedule);
        countPicker.setOnValueChangedListener(updateSchedule);
        forestMode.setOnClickListener(v -> selectForest.run());
        desertMode.setOnClickListener(v -> selectDesert.run());
        if (!editing) {
            createFormMode = selectedMode[0];
            selectCreateForestMode = selectForest;
            selectCreateDesertMode = selectDesert;
            createModeSwipeSurface = content;
        }
        updateModeUi.run();

        add(content, text("提醒", 13, MUTED, true), -1, -2, 0, 22, 0, 8);
        LinearLayout reminderList = new LinearLayout(this);
        reminderList.setOrientation(LinearLayout.VERTICAL);
        renderReminderTimes(reminderList, reminderTimes);
        content.addView(reminderList, new LinearLayout.LayoutParams(-1, -2));
        Button addReminder = secondaryButton("＋ 添加提醒时间");
        addReminder.setOnClickListener(v -> showReminderTimeDialog(reminderTimes,
                () -> renderReminderTimes(reminderList, reminderTimes)));
        add(content, addReminder, -1, dp(46), 0, 8, 0, 0);
        Button deadlineToggle = secondaryButton("");
        styleDeadlineReminderButton(deadlineToggle, deadlineReminder[0]);
        deadlineToggle.setOnClickListener(v -> {
            deadlineReminder[0] = !deadlineReminder[0];
            styleDeadlineReminderButton(deadlineToggle, deadlineReminder[0]);
        });
        add(content, deadlineToggle, -1, dp(46), 0, 9, 0, 0);
        add(content, text("截止提醒会在周期最后一天 18:00 左右出现；如果已经达标，则不会发送。", 12, MUTED, false), -1, -2, 2, 7, 2, 0);

        Button save = primaryButton(editing ? "保存修改" : "种下这棵树");
        save.setOnClickListener(v -> {
            String name = input.getText().toString().trim();
            if (name.isEmpty()) { error.setVisibility(View.VISIBLE); return; }
            int periodDays = daysPicker.getValue();
            int displayedCount = countPicker.getValue();
            boolean desert = selectedMode[0] == Habit.Mode.DESERT;
            int targetCount = desert ? displayedCount + 1 : displayedCount;
            error.setVisibility(View.GONE);
            if (editing) {
                existing.name = name;
                existing.changeSchedule(periodDays, targetCount, dateFor(existing));
                existing.setReminders(reminderTimes, deadlineReminder[0]);
                persistHabits();
                if (!reminderTimes.isEmpty() || deadlineReminder[0]) requestNotificationPermissionIfNeeded();
                go(Page.DETAIL);
            } else {
                Habit habit = new Habit(name, species[0], periodDays, targetCount, selectedMode[0]);
                habit.setReminders(reminderTimes, deadlineReminder[0]);
                habits.add(habit);
                persistHabits();
                if (!reminderTimes.isEmpty() || deadlineReminder[0]) requestNotificationPermissionIfNeeded();
                go(Page.TODAY);
            }
        });
        add(content, save, -1, dp(54), 0, 28, 0, 28);
        return scroll(content);
    }

    private void renderReminderTimes(LinearLayout container, List<String> times) {
        container.removeAllViews();
        if (times.isEmpty()) {
            LinearLayout empty = card(SURFACE);
            empty.setPadding(dp(14), dp(12), dp(14), dp(12));
            empty.addView(text("尚未设置固定提醒时间", 13, MUTED, false));
            container.addView(empty, new LinearLayout.LayoutParams(-1, -2));
            return;
        }
        times.sort(String::compareTo);
        for (String time : new ArrayList<>(times)) {
            LinearLayout row = card(SURFACE);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(14), dp(7), dp(8), dp(7));
            row.addView(text(time, 15, TEXT, true), new LinearLayout.LayoutParams(0, -2, 1));
            Button remove = smallChoice("移除", false);
            remove.setOnClickListener(v -> {
                times.remove(time);
                renderReminderTimes(container, times);
            });
            row.addView(remove, new LinearLayout.LayoutParams(dp(72), dp(36)));
            add(container, row, -1, dp(52), 0, container.getChildCount() == 0 ? 0 : 7, 0, 0);
        }
    }

    private void showReminderTimeDialog(List<String> times, Runnable onChanged) {
        Dialog dialog = new Dialog(this);
        dialog.setCancelable(true);
        dialog.setCanceledOnTouchOutside(true);
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(22), dp(20), dp(22), dp(20));
        panel.setBackground(rounded(SURFACE, 22));
        TextView title = text("添加提醒时间", 20, TEXT, true);
        title.setGravity(Gravity.CENTER);
        panel.addView(title);
        add(panel, text("可以为同一个习惯添加多个提醒点", 13, MUTED, false), -1, -2, 0, 7, 0, 0);

        LocalTime suggested = LocalTime.now().plusHours(1).withMinute(0);
        LinearLayout inputs = new LinearLayout(this);
        inputs.setGravity(Gravity.CENTER);
        EditText hour = numberInput(suggested.getHour(), "小时");
        EditText minute = numberInput(suggested.getMinute(), "分钟");
        inputs.addView(hour, new LinearLayout.LayoutParams(dp(72), dp(48)));
        TextView colon = text(" : ", 22, TEXT, true);
        colon.setGravity(Gravity.CENTER);
        inputs.addView(colon, new LinearLayout.LayoutParams(dp(34), dp(48)));
        inputs.addView(minute, new LinearLayout.LayoutParams(dp(72), dp(48)));
        add(panel, inputs, -1, dp(48), 0, 18, 0, 0);
        TextView error = text("请输入 00:00～23:59 之间的时间", 12, DANGER, false);
        error.setGravity(Gravity.CENTER);
        error.setVisibility(View.GONE);
        add(panel, error, -1, -2, 0, 7, 0, 0);

        LinearLayout actions = new LinearLayout(this);
        Button cancel = secondaryButton("取消");
        Button confirm = primaryButton("添加");
        cancel.setOnClickListener(v -> dialog.dismiss());
        confirm.setOnClickListener(v -> {
            int selectedHour = parsePositiveInt(hour);
            int selectedMinute = parsePositiveInt(minute);
            if (selectedHour < 0 || selectedHour > 23 || selectedMinute < 0 || selectedMinute > 59) {
                error.setVisibility(View.VISIBLE);
                return;
            }
            String value = String.format(Locale.CHINA, "%02d:%02d", selectedHour, selectedMinute);
            if (!times.contains(value)) times.add(value);
            times.sort(String::compareTo);
            onChanged.run();
            dialog.dismiss();
        });
        actions.addView(cancel, weightedWithMargins(0, 0, 6, 0));
        actions.addView(confirm, weightedWithMargins(6, 0, 0, 0));
        add(panel, actions, -1, dp(48), 0, 18, 0, 0);
        dialog.setContentView(panel);
        Window dialogWindow = dialog.getWindow();
        if (dialogWindow != null) {
            dialogWindow.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            dialogWindow.setDimAmount(.36f);
        }
        dialog.show();
        if (dialogWindow != null) {
            int maxWidth = Math.min(dp(350), getResources().getDisplayMetrics().widthPixels - dp(44));
            dialogWindow.setLayout(maxWidth, WindowManager.LayoutParams.WRAP_CONTENT);
            dialogWindow.setGravity(Gravity.CENTER);
        }
    }

    private void styleDeadlineReminderButton(Button button, boolean enabled) {
        button.setText(enabled ? "周期截止提醒：已开启 ✓" : "周期截止提醒：已关闭");
        button.setTextColor(enabled ? GREEN : MUTED);
        button.setBackground(rounded(enabled ? SOFT_GREEN : Color.rgb(234, 233, 226), 14));
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQUEST_NOTIFICATIONS);
            return;
        }
        android.app.NotificationManager manager =
                (android.app.NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (manager != null && !manager.areNotificationsEnabled()) openNotificationSettings();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQUEST_NOTIFICATIONS) return;
        boolean granted = grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED;
        Toast.makeText(this, granted ? "通知提醒已开启" : "未开启通知权限，可稍后在设置中调整",
                Toast.LENGTH_LONG).show();
        if (granted && !developerMode) ReminderScheduler.scheduleAll(this, habits);
    }

    private String notificationPermissionLabel() {
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            return "尚未授权，点击开启";
        }
        android.app.NotificationManager manager =
                (android.app.NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        return manager != null && manager.areNotificationsEnabled()
                ? "通知权限已开启" : "系统通知已关闭，点击前往设置";
    }

    private void openNotificationSettings() {
        Intent intent = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
        intent.putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
        try {
            startActivity(intent);
        } catch (Exception ignored) {
            openAppSettings();
        }
    }

    private void openAppSettings() {
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:" + getPackageName()));
        startActivity(intent);
    }

    private void showXiaomiReminderGuide() {
        Dialog dialog = new Dialog(this);
        dialog.setCancelable(true);
        dialog.setCanceledOnTouchOutside(true);
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(22), dp(20), dp(22), dp(20));
        panel.setBackground(rounded(SURFACE, 22));
        TextView title = text("小米 / Redmi 提醒设置", 20, TEXT, true);
        title.setGravity(Gravity.CENTER);
        panel.addView(title);
        add(panel, text("为了让提醒在锁屏和省电状态下正常出现，请检查：\n\n"
                + "1. 允许习惯森林发送通知。\n"
                + "2. 在自启动管理中允许自启动。\n"
                + "3. 将省电策略设为“无限制”。\n"
                + "4. 如仍收不到提醒，可在最近任务中锁定应用。",
                13, MUTED, false), -1, -2, 0, 14, 0, 0);
        Button miui = primaryButton("打开小米自启动管理");
        miui.setOnClickListener(v -> {
            try {
                Intent intent = new Intent();
                intent.setComponent(new ComponentName("com.miui.securitycenter",
                        "com.miui.permcenter.autostart.AutoStartManagementActivity"));
                startActivity(intent);
            } catch (Exception ignored) {
                openAppSettings();
            }
        });
        add(panel, miui, -1, dp(48), 0, 18, 0, 0);
        Button appSettings = secondaryButton("打开应用系统设置");
        appSettings.setOnClickListener(v -> openAppSettings());
        add(panel, appSettings, -1, dp(48), 0, 9, 0, 0);
        Button close = secondaryButton("知道了");
        close.setOnClickListener(v -> dialog.dismiss());
        add(panel, close, -1, dp(48), 0, 9, 0, 0);
        dialog.setContentView(panel);
        Window dialogWindow = dialog.getWindow();
        if (dialogWindow != null) {
            dialogWindow.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            dialogWindow.setDimAmount(.36f);
        }
        dialog.show();
        if (dialogWindow != null) {
            int maxWidth = Math.min(dp(370), getResources().getDisplayMetrics().widthPixels - dp(38));
            dialogWindow.setLayout(maxWidth, WindowManager.LayoutParams.WRAP_CONTENT);
            dialogWindow.setGravity(Gravity.CENTER);
        }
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

    private WheelPickerView wheelPicker(int min, int max, int value, boolean wrap) {
        WheelPickerView picker = new WheelPickerView(this);
        picker.configure(min, max, value, wrap);
        return picker;
    }

    private int parsePositiveInt(EditText input) {
        try {
            return Integer.parseInt(input.getText().toString().trim());
        } catch (Exception ignored) {
            return -1;
        }
    }

    private String scheduleLabel(Habit habit) {
        return habit.mode == Habit.Mode.DESERT
                ? "每 " + habit.periodDays + " 天最多允许 " + desertAllowedCount(habit) + " 次"
                : "每 " + habit.periodDays + " 天 " + habit.targetCount + " 次";
    }

    private int desertAllowedCount(Habit habit) {
        return Math.max(0, habit.targetCount - 1);
    }

    private String speciesName(Habit.Mode mode, int species) {
        int safe = Math.max(0, Math.min(SPECIES_NAMES.length - 1, species));
        return mode == Habit.Mode.DESERT ? DESERT_SPECIES_NAMES[safe] : SPECIES_NAMES[safe];
    }

    private String speciesDescription(Habit.Mode mode, int species) {
        int safe = Math.max(0, Math.min(SPECIES_DESCRIPTIONS.length - 1, species));
        return mode == Habit.Mode.DESERT ? DESERT_SPECIES_DESCRIPTIONS[safe] : SPECIES_DESCRIPTIONS[safe];
    }

    private void styleHabitModeChoices(Button[] choices, Habit.Mode selected) {
        for (int i = 0; i < choices.length; i++) {
            boolean active = (i == 0) == (selected == Habit.Mode.FOREST);
            choices[i].setTextColor(active ? Color.WHITE : GREEN);
            choices[i].setBackground(active ? rounded(GREEN, 14) : outlinedRounded(SURFACE, 14, Color.rgb(203, 218, 205), 1));
            choices[i].setAlpha(choices[i].isEnabled() ? 1f : (active ? .8f : .45f));
        }
    }

    private void showOnboarding(boolean firstUse) {
        Dialog dialog = new Dialog(this);
        dialog.setCancelable(true);
        dialog.setCanceledOnTouchOutside(false);

        String[] icons = {"🌳  🏜", "💧  🌵", "🍃  🌱"};
        String[] titles = {"两种模式，两种坚持", "完成每个周期，见证植物成长", "叶签与花园，记录每一步"};
        String[] messages = {
                "森林适合培养“多做一点”的习惯：每完成一次目标，就为植物浇一次水。\n沙漠适合管理“少做一点”的习惯：控制浇水次数，守住自己设定的上限。",
                "在森林中，周期内达到目标次数即为成功；在沙漠中，不超过允许次数即为成功。\n每完成一个成功周期，植物都会向下一个成长阶段迈进。",
                "叶签用来记录一次性待办，不影响植物成长。\n成年或枯萎的植物会留在花园，每次浇水和完成的叶签也会沉淀为足迹。"
        };
        int[] step = {0};
        boolean[] transitioning = {false};

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(24), dp(22), dp(24), dp(20));
        panel.setBackground(rounded(SURFACE, 24));

        TextView icon = text(icons[0], 42, TEXT, false);
        icon.setGravity(Gravity.CENTER);
        panel.addView(icon, new LinearLayout.LayoutParams(-1, dp(66)));
        TextView title = text(titles[0], 21, TEXT, true);
        title.setGravity(Gravity.CENTER);
        panel.addView(title);
        TextView message = text(messages[0], 14, MUTED, false);
        message.setGravity(Gravity.CENTER);
        message.setMinHeight(dp(62));
        add(panel, message, -1, -2, 2, 12, 2, 0);
        TextView dots = text("●  ○  ○", 15, GREEN, true);
        dots.setGravity(Gravity.CENTER);
        add(panel, dots, -1, dp(32), 0, 17, 0, 0);

        LinearLayout actions = new LinearLayout(this);
        Button skip = secondaryButton(firstUse ? "跳过" : "关闭");
        Button next = primaryButton("下一步");
        addTodayPressFeedback(skip);
        addTodayPressFeedback(next);
        actions.addView(skip, weightedWithMargins(0, 0, 6, 0));
        actions.addView(next, weightedWithMargins(6, 0, 0, 0));
        add(panel, actions, -1, dp(48), 0, 14, 0, 0);

        Runnable refresh = () -> {
            icon.setText(icons[step[0]]);
            title.setText(titles[step[0]]);
            message.setText(messages[step[0]]);
            dots.setText(step[0] == 0 ? "●  ○  ○" : step[0] == 1 ? "○  ●  ○" : "○  ○  ●");
            next.setText(step[0] < 2 ? "下一步" : firstUse ? "开始使用" : "完成");
        };
        skip.setOnClickListener(v -> {
            if (transitioning[0]) return;
            transitioning[0] = true;
            onboardingPreferences.edit().putBoolean(ONBOARDING_COMPLETE, true).apply();
            panel.animate().alpha(0f).scaleX(.97f).scaleY(.97f).setDuration(170L)
                    .setInterpolator(new PathInterpolator(.40f, 0f, 1f, 1f))
                    .withEndAction(dialog::dismiss).start();
        });
        next.setOnClickListener(v -> {
            if (transitioning[0]) return;
            if (step[0] < 2) {
                transitioning[0] = true;
                next.setEnabled(false);
                step[0] += 1;
                View[] stepViews = {icon, title, message, dots};
                animateOnboardingStep(stepViews, refresh, () -> {
                    transitioning[0] = false;
                    next.setEnabled(true);
                });
                return;
            }
            transitioning[0] = true;
            onboardingPreferences.edit().putBoolean(ONBOARDING_COMPLETE, true).apply();
            panel.animate().alpha(0f).scaleX(.97f).scaleY(.97f).setDuration(190L)
                    .setInterpolator(new PathInterpolator(.40f, 0f, 1f, 1f))
                    .withEndAction(() -> {
                        dialog.dismiss();
                        if (firstUse) go(Page.CREATE);
                    }).start();
        });
        dialog.setOnCancelListener(value ->
                onboardingPreferences.edit().putBoolean(ONBOARDING_COMPLETE, true).apply());

        dialog.setContentView(panel);
        Window dialogWindow = dialog.getWindow();
        if (dialogWindow != null) {
            dialogWindow.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            dialogWindow.setDimAmount(.36f);
        }
        dialog.show();
        if (dialogWindow != null) {
            int maxWidth = Math.min(dp(370), getResources().getDisplayMetrics().widthPixels - dp(38));
            dialogWindow.setLayout(maxWidth, WindowManager.LayoutParams.WRAP_CONTENT);
            dialogWindow.setGravity(Gravity.CENTER);
        }
    }

    private void animateOnboardingStep(View[] views, Runnable swapContent, Runnable finished) {
        if (views.length == 0) {
            swapContent.run();
            finished.run();
            return;
        }
        for (int i = 1; i < views.length; i++) {
            views[i].animate().alpha(0f).translationX(-dp(14)).setDuration(130L)
                    .setInterpolator(new PathInterpolator(.40f, 0f, 1f, 1f)).start();
        }
        views[0].animate().alpha(0f).translationX(-dp(14)).setDuration(130L)
                .setInterpolator(new PathInterpolator(.40f, 0f, 1f, 1f))
                .withEndAction(() -> {
                    swapContent.run();
                    for (View view : views) {
                        view.setAlpha(0f);
                        view.setTranslationX(dp(18));
                    }
                    for (int i = 1; i < views.length; i++) {
                        views[i].animate().alpha(1f).translationX(0f).setDuration(260L)
                                .setInterpolator(new PathInterpolator(.20f, 0f, 0f, 1f)).start();
                    }
                    views[0].animate().alpha(1f).translationX(0f).setDuration(260L)
                            .setInterpolator(new PathInterpolator(.20f, 0f, 0f, 1f))
                            .withEndAction(finished).start();
                }).start();
    }

    private View buildSettingsPage() {
        LinearLayout content = pageColumn();
        content.addView(simpleHeader("设置", "了解树木成长与花园规则。", null));
        add(content, text("成长规则", 17, TEXT, true), -1, -2, 2, 24, 0, 5);
        add(content, infoRow("✓", "30 个成功周期长成", "1、3、5、7、14 个成功周期构成五段成长路程。"), -1, -2, 0, 8, 0, 0);
        add(content, infoRow("◷", "自定义执行周期", "可设置每 N 天完成 M 次；达到 M 次才算一个成功周期。"), -1, -2, 0, 8, 0, 0);
        add(content, infoRow("💧", "森林模式", "周期内达到浇水目标则成长；未达标周期算一次旱死风险。"), -1, -2, 0, 8, 0, 0);
        add(content, infoRow("🏜", "沙漠模式", "周期内不超过允许次数则成长；再记录一次会立即判定失败，并增加涝死风险。"), -1, -2, 0, 8, 0, 0);
        add(content, infoRow("🍂", "阶段容错", "两种模式各阶段达到 1、1、2、3、7 次失败时永久枯萎。"), -1, -2, 0, 8, 0, 0);
        add(content, infoRow("🍂", "不可复苏", "枯萎树会留在花园，但不能继续浇水。"), -1, -2, 0, 8, 0, 0);
        add(content, infoRow("🌳", "成年树", "完成后永久留在花园，不会自动种新树。"), -1, -2, 0, 8, 0, 0);
        add(content, infoRow("🌱", "手动重新种植", "点击“再种一棵”并选择树种后，才开始新周期。"), -1, -2, 0, 8, 0, 0);
        add(content, text("提醒与权限", 17, TEXT, true), -1, -2, 2, 26, 0, 5);
        View notifications = infoRow("🔔", "通知权限", notificationPermissionLabel());
        notifications.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= 33
                    && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestNotificationPermissionIfNeeded();
            } else {
                openNotificationSettings();
            }
        });
        add(content, notifications, -1, -2, 0, 8, 0, 0);
        View xiaomi = infoRow("⚙", "小米 / Redmi 后台运行", "查看通知、自启动与省电设置说明");
        xiaomi.setOnClickListener(v -> showXiaomiReminderGuide());
        add(content, xiaomi, -1, -2, 0, 8, 0, 0);
        add(content, text("帮助", 17, TEXT, true), -1, -2, 2, 26, 0, 5);
        View onboarding = infoRow("?", "新手引导", "重新查看三个核心规则");
        onboarding.setOnClickListener(v -> showOnboarding(false));
        add(content, onboarding, -1, -2, 0, 8, 0, 0);
        add(content, text("数据与版本", 17, TEXT, true), -1, -2, 2, 26, 0, 5);
        add(content, infoRow("⌂", "本地保存", "习惯和浇水记录只保存在这台手机上。"), -1, -2, 0, 8, 0, 0);
        View versionRow = infoRow("i", "习惯森林", "版本 " + appVersionName());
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
        TodoStore developerTodoStore = new TodoStore(this, TodoStore.DEVELOPER_PREFS);
        if (copyCurrentData) developerStore.save(habits); else developerStore.clear();
        if (copyCurrentData) developerTodoStore.save(todos); else developerTodoStore.clear();
        developerPreferences.edit().clear().putBoolean(DEVELOPER_ENABLED, true).apply();
        developerMode = true;
        store = developerStore;
        todoStore = developerTodoStore;
        habits.clear();
        habits.addAll(store.load());
        todos.clear();
        todos.addAll(todoStore.load());
        normalizeTodoOrder();
        for (Habit habit : habits) setDeveloperDate(habit, LocalDate.now());
        activeHabit = null;
        evaluatedDate = "";
        page = Page.TODAY;
        evaluateCompletedDays();
        Toast.makeText(this, "开发者模式已开启，正式数据不受影响", Toast.LENGTH_LONG).show();
        render();
    }

    private void disableDeveloperMode() {
        persistHabits();
        developerPreferences.edit().putBoolean(DEVELOPER_ENABLED, false).apply();
        developerMode = false;
        store = new HabitStore(this, HabitStore.NORMAL_PREFS);
        todoStore = new TodoStore(this, TodoStore.NORMAL_PREFS);
        habits.clear();
        habits.addAll(store.load());
        todos.clear();
        todos.addAll(todoStore.load());
        normalizeTodoOrder();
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
        TextView dateChip = chip("模拟日期 " + dateFor(habit), Color.WHITE, DEVELOPER_ORANGE);
        dateChip.setTag("developer_date_" + habit.id);
        titleRow.addView(dateChip);
        panel.addView(titleRow);

        GardenTree active = habit.activeTree();
        if (active == null) {
            add(panel, text("当前没有培养中的树。先点击“再种一棵”即可继续模拟。", 12, MUTED, false), -1, -2, 0, 10, 0, 0);
            return panel;
        }

        TextView state = text(developerStateLabel(habit), 12, MUTED, false);
        state.setTag("developer_state_" + habit.id);
        add(panel, state, -1, -2, 0, 9, 0, 0);

        LinearLayout dayActions = new LinearLayout(this);
        Button success = secondaryButton(habit.mode == Habit.Mode.DESERT ? "＋ 无水成功周期" : "＋ 完成一次");
        success.setOnClickListener(v -> simulateSuccessfulAction(habit, success));
        Button miss = dangerButton(habit.mode == Habit.Mode.DESERT ? "＋ 涝水失败周期" : "＋ 漏浇一周期");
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

    private void simulateSuccessfulAction(Habit habit, Button source) {
        if (!developerMode || !habit.hasActiveTree()) return;
        LocalDate date = dateFor(habit);
        if (habit.mode == Habit.Mode.DESERT) {
            date = nextSimulationPeriod(habit, date);
            if (!habit.simulateSuccess(date)) return;
            setDeveloperDate(habit, date);
            persistHabits();
            render();
            return;
        }
        if (habit.wateredOn(date)) {
            date = nextSimulationPeriod(habit, date);
            setDeveloperDate(habit, date);
        }
        waterHabit(habit, source);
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
        persistHabits();
        Toast.makeText(this, habit.hasActiveTree()
                ? (habit.mode == Habit.Mode.DESERT ? "已模拟涝水失败周期" : "已模拟漏浇一个周期")
                : "达到容错上限，这棵树已永久枯萎", Toast.LENGTH_SHORT).show();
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
        persistHabits();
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
        persistHabits();
        Toast.makeText(this, "模拟完成：成年树已留在花园", Toast.LENGTH_SHORT).show();
        render();
    }

    private void resetDeveloperTree(Habit habit) {
        if (!developerMode || !habit.resetActiveTree(dateFor(habit))) return;
        persistHabits();
        Toast.makeText(this, "当前测试树已重置", Toast.LENGTH_SHORT).show();
        render();
    }

    private View detailHeader(String title) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        View back = calendarArrowButton(false);
        back.setContentDescription("返回今天");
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
            View back = calendarArrowButton(false);
            back.setContentDescription("返回");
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

    private void renderHistoryCalendar(LinearLayout card) {
        card.removeAllViews();
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        View previous = calendarArrowButton(false);
        previous.setContentDescription("上一个月");
        previous.setOnClickListener(v -> changeHistoryMonth(-1, card));
        header.addView(previous, new LinearLayout.LayoutParams(dp(44), dp(44)));
        Button monthTitle = secondaryButton(historyCalendarMonth.getYear() + "年 "
                + historyCalendarMonth.getMonthValue() + "月  ▾");
        monthTitle.setOnClickListener(v -> showHistoryMonthPicker(card));
        header.addView(monthTitle, new LinearLayout.LayoutParams(0, dp(44), 1));
        View next = calendarArrowButton(true);
        next.setContentDescription("下一个月");
        next.setOnClickListener(v -> changeHistoryMonth(1, card));
        header.addView(next, new LinearLayout.LayoutParams(dp(44), dp(44)));
        card.addView(header, new LinearLayout.LayoutParams(-1, dp(44)));

        LinearLayout todayRow = new LinearLayout(this);
        todayRow.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        todayRow.setClipChildren(false);
        todayRow.setClipToPadding(false);
        Button today = calendarSolidButton("今", 15);
        today.setContentDescription("回到今天");
        boolean alreadyToday = historyCalendarMonth.equals(YearMonth.now())
                && historySelectedDate.equals(LocalDate.now());
        today.setVisibility(alreadyToday ? View.INVISIBLE : View.VISIBLE);
        today.setOnClickListener(v -> {
            historyCalendarMonth = YearMonth.now();
            historySelectedDate = LocalDate.now();
            renderHistoryCalendar(card);
            renderHistoryTodoSection();
        });
        LinearLayout.LayoutParams todayParams = new LinearLayout.LayoutParams(dp(40), dp(40));
        todayParams.gravity = Gravity.CENTER_VERTICAL;
        todayRow.addView(today, todayParams);
        Button addTodo = calendarAddButton();
        addTodo.setContentDescription("添加叶签");
        addTodo.setOnClickListener(v -> showTodoDialog(null));
        LinearLayout.LayoutParams addTodoParams = new LinearLayout.LayoutParams(dp(40), dp(40));
        addTodoParams.setMargins(dp(8), 0, 0, 0);
        addTodoParams.gravity = Gravity.CENTER_VERTICAL;
        todayRow.addView(addTodo, addTodoParams);
        add(card, todayRow, -1, dp(48), 0, 5, 0, 0);

        add(card, buildCalendar(historyCalendarMonth, card), -1, -2, 0, 12, 0, 0);
        add(card, selectedHistoryDaySummary(), -1, -2, 0, 12, 0, 0);
    }

    private void changeHistoryMonth(int amount, LinearLayout card) {
        historyCalendarMonth = historyCalendarMonth.plusMonths(amount);
        int day = Math.min(historySelectedDate.getDayOfMonth(), historyCalendarMonth.lengthOfMonth());
        historySelectedDate = historyCalendarMonth.atDay(day);
        renderHistoryCalendar(card);
        renderHistoryTodoSection();
    }

    private GridLayout buildCalendar(YearMonth month, LinearLayout card) {
        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(7);
        String[] weekdays = {"一", "二", "三", "四", "五", "六", "日"};
        for (String weekday : weekdays) grid.addView(calendarCell(weekday, false, false, false, 0));
        int leading = month.atDay(1).getDayOfWeek().getValue() - 1;
        for (int i = 0; i < leading; i++) grid.addView(calendarCell("", false, false, false, 0));
        for (int day = 1; day <= month.lengthOfMonth(); day++) {
            LocalDate date = month.atDay(day);
            View cell = calendarCell(String.valueOf(day), anyWatered(date),
                    date.equals(LocalDate.now()), date.equals(historySelectedDate), todoDayState(date));
            cell.setOnClickListener(v -> {
                historySelectedDate = date;
                renderHistoryCalendar(card);
                renderHistoryTodoSection();
            });
            grid.addView(cell);
        }
        return grid;
    }

    private View calendarCell(String value, boolean active, boolean today, boolean selected, int todoState) {
        boolean selectedToday = selected && today;
        int warm = Color.rgb(157, 111, 48);
        int color = selectedToday ? Color.WHITE : selected || active || today
                ? GREEN : todoState > 0 ? warm : MUTED;
        TextView cell = text(value, 12, color, selected || active || today || todoState > 0);
        cell.setGravity(Gravity.CENTER);
        if (selectedToday) cell.setBackground(rounded(GREEN, 99));
        else if (selected) cell.setBackground(outlinedRounded(
                active ? SOFT_GREEN : Color.TRANSPARENT, 99, GREEN, 2));
        else if (todoState > 0) cell.setBackground(rounded(Color.rgb(249, 239, 214), 99));
        else if (active) cell.setBackground(rounded(SOFT_GREEN, 99));
        else if (today) cell.setBackground(outlinedRounded(Color.TRANSPARENT, 99, GREEN, 1));
        GridLayout.LayoutParams params = new GridLayout.LayoutParams();
        params.width = 0;
        params.height = dp(38);
        params.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
        params.setMargins(dp(2), dp(2), dp(2), dp(2));
        cell.setLayoutParams(params);
        return cell;
    }

    private int todoDayState(LocalDate date) {
        boolean found = false;
        for (TodoItem item : todos) {
            if (!item.date.equals(date)) continue;
            found = true;
            if (!item.completed) return 2;
        }
        return found ? 1 : 0;
    }

    private View selectedHistoryDaySummary() {
        LinearLayout summary = card(Color.rgb(246, 247, 241));
        summary.setPadding(dp(13), dp(11), dp(13), dp(11));
        String title = historySelectedDate.equals(LocalDate.now()) ? "今天"
                : historySelectedDate.format(DateTimeFormatter.ofPattern("yyyy年M月d日", Locale.CHINA));
        summary.addView(text(title, 14, TEXT, true));
        List<String> events = historyEventsOn(historySelectedDate);
        List<TodoItem> dayTodos = todosOn(historySelectedDate);
        int completed = 0;
        for (TodoItem item : dayTodos) if (item.completed) completed++;
        String habitText = events.isEmpty() ? "当天没有习惯操作" : String.join("；", events);
        String todoText = dayTodos.isEmpty() ? "没有叶签" : completed + " / " + dayTodos.size() + " 片叶签已完成";
        add(summary, text(habitText + " · " + todoText,
                12, events.isEmpty() && dayTodos.isEmpty() ? MUTED : GREEN, false), -1, -2, 0, 5, 0, 0);
        return summary;
    }

    private List<TodoItem> todosOn(LocalDate date) {
        List<TodoItem> result = new ArrayList<>();
        for (TodoItem item : todos) if (item.date.equals(date)) result.add(item);
        result.sort(Comparator.comparing((TodoItem item) -> item.completed)
                .thenComparingInt(item -> item.order)
                .thenComparing(item -> item.title));
        return result;
    }

    private void renderHistoryTodoSection() {
        if (historyTodoSection == null) return;
        historyTodoSection.removeAllViews();
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout title = new LinearLayout(this);
        title.setOrientation(LinearLayout.VERTICAL);
        title.addView(text(historySelectedDate.equals(LocalDate.now())
                ? "今日叶签" : "叶签", 17, TEXT, true));
        title.addView(text(historySelectedDate.equals(LocalDate.now())
                ? "记录今天要完成的小事" : shortDate(historySelectedDate) + "的园丁清单", 12, MUTED, false));
        header.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        historyTodoSection.addView(header, new LinearLayout.LayoutParams(-1, dp(52)));

        List<TodoItem> dayTodos = todosOn(historySelectedDate);
        if (dayTodos.isEmpty()) {
            LinearLayout empty = card(Color.rgb(246, 247, 241));
            empty.setPadding(dp(16), dp(14), dp(16), dp(14));
            empty.addView(text(historySelectedDate.isBefore(LocalDate.now())
                    ? "这一天没有留下叶签" : "还没有叶签，写下一件想完成的小事吧。", 13, MUTED, false));
            add(historyTodoSection, empty, -1, -2, 0, 7, 0, 4);
            return;
        }
        List<TodoItem> pending = new ArrayList<>();
        List<TodoItem> completed = new ArrayList<>();
        for (TodoItem item : dayTodos) {
            if (item.completed) completed.add(item); else pending.add(item);
        }
        add(historyTodoSection, todoSectionHeader("未完成", pending.size(), false), -1, -2, 1, 9, 1, 0);
        if (pending.isEmpty()) {
            add(historyTodoSection, text("这一天没有未完成的叶签", 12, MUTED, false),
                    -1, -2, 12, 8, 0, 2);
        } else {
            for (TodoItem item : pending) add(historyTodoSection, todoRow(item), -1, -2, 0, 7, 0, 3);
        }
        if (!completed.isEmpty()) {
            add(historyTodoSection, todoSectionHeader("已完成", completed.size(), true), -1, -2, 1, 17, 1, 0);
            for (TodoItem item : completed) add(historyTodoSection, todoRow(item), -1, -2, 0, 7, 0, 3);
        }
        configureTodoListDrag(historyTodoSection);
    }

    private View todoSectionHeader(String label, int count, boolean completed) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(text(label, 13, completed ? MUTED : TEXT, true), new LinearLayout.LayoutParams(0, -2, 1));
        row.addView(chip(String.valueOf(count), completed ? Color.rgb(235, 235, 230) : SOFT_GREEN,
                completed ? MUTED : GREEN));
        return row;
    }

    private View todoRow(TodoItem item) {
        LinearLayout row = card(SURFACE);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setClickable(true);
        row.setTag(item);
        row.setContentDescription("编辑叶签：" + item.title);
        row.setOnClickListener(v -> showTodoDialog(item));
        row.setOnLongClickListener(v -> {
            if (!(v.getParent() instanceof LinearLayout)) return false;
            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            ClipData data = ClipData.newPlainText("todo", item.id);
            startOffsetDrag(v, data, item);
            return true;
        });
        addDragPressFeedback(row, row);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(56));
        row.setPadding(dp(10), dp(8), dp(9), dp(8));
        Button check = new Button(this);
        check.setText(item.completed ? "✓" : "");
        check.setTextSize(10);
        check.setTextColor(Color.WHITE);
        check.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        check.setPadding(0, 0, 0, 0);
        check.setMinWidth(0);
        check.setMinHeight(0);
        check.setMinimumWidth(0);
        check.setMinimumHeight(0);
        check.setStateListAnimator(null);
        check.setBackground(item.completed ? rounded(GREEN, 99)
                : outlinedRounded(Color.TRANSPARENT, 99, GREEN, 1));
        check.setClickable(false);
        check.setFocusable(false);
        FrameLayout checkTarget = new FrameLayout(this);
        checkTarget.setContentDescription(item.completed ? "叶签已完成" : "完成叶签");
        FrameLayout.LayoutParams visibleCheckParams = new FrameLayout.LayoutParams(
                dp(20), dp(20), Gravity.CENTER);
        checkTarget.addView(check, visibleCheckParams);
        LinearLayout.LayoutParams checkTargetParams = new LinearLayout.LayoutParams(dp(40), dp(40));
        checkTargetParams.gravity = Gravity.CENTER_VERTICAL;
        row.addView(checkTarget, checkTargetParams);

        LinearLayout copy = new LinearLayout(this);
        copy.setOrientation(LinearLayout.VERTICAL);
        copy.setGravity(Gravity.CENTER_VERTICAL);
        copy.setPadding(dp(12), 0, dp(4), 0);
        TextView name = text(item.title, 15, item.completed ? MUTED : TEXT, true);
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        FrameLayout nameFrame = new FrameLayout(this);
        nameFrame.addView(name, new FrameLayout.LayoutParams(-2, -2));
        View strike = new View(this);
        strike.setBackgroundColor(MUTED);
        strike.setPivotX(0f);
        strike.setScaleX(item.completed ? 1f : 0f);
        FrameLayout.LayoutParams strikeParams = new FrameLayout.LayoutParams(
                1, Math.max(1, dp(1)), Gravity.CENTER_VERTICAL);
        nameFrame.addView(strike, strikeParams);
        copy.addView(nameFrame, new LinearLayout.LayoutParams(-2, -2));
        name.post(() -> {
            int measuredTextWidth = (int) Math.ceil(name.getPaint().measureText(name.getText().toString()));
            int visibleTextWidth = Math.max(1, Math.min(measuredTextWidth, name.getWidth()));
            FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) strike.getLayoutParams();
            params.width = visibleTextWidth;
            strike.setLayoutParams(params);
            strike.setPivotX(0f);
        });
        if (!item.reminderTime.isEmpty()) {
            copy.addView(text("提醒 " + item.reminderTime, 11, MUTED, false));
        }
        row.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
        checkTarget.setOnClickListener(v -> toggleTodo(item, row, checkTarget, check, name, strike));
        if (item.id.equals(todoEntranceAnimationId)) {
            row.setAlpha(0f);
            row.setScaleX(.86f);
            row.setScaleY(.86f);
            row.setTranslationY(-dp(7));
            row.post(() -> row.animate().alpha(1f).scaleX(1f).scaleY(1f).translationY(0f)
                    .setDuration(380L).setInterpolator(new OvershootInterpolator(.55f)).start());
        }
        return row;
    }

    private void toggleTodo(TodoItem item, View row, View checkTarget, Button check,
                            TextView title, View strike) {
        if (todoToggleAnimationRunning) return;
        todoToggleAnimationRunning = true;
        checkTarget.setEnabled(false);
        row.setClickable(false);
        boolean wasCompleted = item.completed;
        String oldCompletedAt = item.completedAt;
        int oldOrder = item.order;
        boolean completing = !wasCompleted;

        if (completing) {
            check.setText("✓");
            check.setBackground(rounded(GREEN, 99));
            check.setAlpha(0f);
            check.setScaleX(.35f);
            check.setScaleY(.35f);
            check.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(280L)
                    .setInterpolator(new OvershootInterpolator(.7f)).start();
            ValueAnimator color = ValueAnimator.ofArgb(TEXT, MUTED);
            color.setStartDelay(90L);
            color.setDuration(260L);
            color.addUpdateListener(value -> title.setTextColor((int) value.getAnimatedValue()));
            color.start();
            strike.setScaleX(0f);
            strike.animate().scaleX(1f).setStartDelay(110L).setDuration(310L)
                    .setInterpolator(new PathInterpolator(.20f, 0f, 0f, 1f)).start();
            row.postDelayed(this::triggerWaterHaptic, 130L);
        } else {
            check.animate().alpha(0f).scaleX(.35f).scaleY(.35f).setDuration(190L).start();
            ValueAnimator color = ValueAnimator.ofArgb(MUTED, TEXT);
            color.setDuration(220L);
            color.addUpdateListener(value -> title.setTextColor((int) value.getAnimatedValue()));
            color.start();
            strike.animate().scaleX(0f).setDuration(220L)
                    .setInterpolator(new PathInterpolator(.40f, 0f, 1f, 1f)).start();
        }

        long exitDelay = completing ? 440L : 240L;
        row.postDelayed(() -> row.animate().alpha(0f).scaleX(.88f).scaleY(.88f)
                .translationX(dp(12)).setDuration(260L)
                .setInterpolator(new PathInterpolator(.40f, 0f, 1f, 1f))
                .withEndAction(() -> {
                    item.completed = completing;
                    item.completedAt = completing ? LocalDateTime.now().toString() : "";
                    item.order = nextTodoOrder(item.date, item.completed, item);
                    persistTodos();
                    todoEntranceAnimationId = item.id;
                    refreshHistoryTodoUi();
                    screenHost.postDelayed(() -> {
                        if (item.id.equals(todoEntranceAnimationId)) todoEntranceAnimationId = "";
                    }, 650L);
                    todoToggleAnimationRunning = false;
                    if (completing) showTodoUndoBar(
                            item, "叶签已完成", wasCompleted, oldCompletedAt, oldOrder, null);
                }).start(), exitDelay);
    }

    private void refreshHistoryTodoUi() {
        if (historyCalendarSwipeArea instanceof LinearLayout) {
            renderHistoryCalendar((LinearLayout) historyCalendarSwipeArea);
        }
        renderHistoryTodoSection();
        renderTodayTodoSection();
        updateTodaySummaryInPlace();
    }

    private void showTodoDialog(TodoItem editing) {
        showTodoDialog(editing, editing == null ? historySelectedDate : editing.date);
    }

    private void showTodoDialog(TodoItem editing, LocalDate suggestedDate) {
        Dialog dialog = new Dialog(this);
        dialog.setCancelable(true);
        dialog.setCanceledOnTouchOutside(true);
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(22), dp(20), dp(22), dp(20));
        panel.setBackground(rounded(SURFACE, 22));
        FrameLayout dialogRoot = new FrameLayout(this);
        dialogRoot.addView(panel, new FrameLayout.LayoutParams(-1, -2));
        TextView heading = text(editing == null ? "写下一片叶签" : "编辑叶签", 20, TEXT, true);
        heading.setGravity(Gravity.CENTER);
        panel.addView(heading);
        add(panel, text("叶签是一次性待办，不会影响树木成长。", 13, MUTED, false), -1, -2, 0, 7, 0, 0);

        EditText name = new EditText(this);
        name.setText(editing == null ? "" : editing.title);
        name.setHint("请输入事件标题");
        name.setTextSize(16);
        name.setTextColor(TEXT);
        name.setHintTextColor(MUTED);
        name.setSingleLine(true);
        name.setPadding(dp(14), 0, dp(14), 0);
        name.setBackground(rounded(SOFT_GREEN, 12));
        name.setFilters(new InputFilter[]{new InputFilter.LengthFilter(40)});
        add(panel, name, -1, dp(50), 0, 17, 0, 0);

        LocalDate initialDate = editing == null ? suggestedDate : editing.date;
        LinearLayout dateInputs = new LinearLayout(this);
        dateInputs.setGravity(Gravity.CENTER);
        WheelPickerView year = wheelPicker(1970, 2100, initialDate.getYear(), false);
        WheelPickerView month = wheelPicker(1, 12, initialDate.getMonthValue(), true);
        WheelPickerView day = wheelPicker(1, initialDate.lengthOfMonth(), initialDate.getDayOfMonth(), true);
        year.setFormatter(value -> value + "年");
        month.setFormatter(value -> value + "月");
        day.setFormatter(value -> value + "日");
        dateInputs.addView(year, new LinearLayout.LayoutParams(0, dp(126), 1.45f));
        dateInputs.addView(month, new LinearLayout.LayoutParams(0, dp(126), 1f));
        dateInputs.addView(day, new LinearLayout.LayoutParams(0, dp(126), 1f));
        Runnable updateDayRange = () -> {
            int oldDay = day.getValue();
            int maxDay;
            try { maxDay = YearMonth.of(year.getValue(), month.getValue()).lengthOfMonth(); }
            catch (Exception ignored) { maxDay = 31; }
            day.setMaxValue(maxDay);
            day.setValue(Math.min(oldDay, maxDay));
        };
        year.setOnValueChangedListener((picker, oldValue, newValue) -> updateDayRange.run());
        month.setOnValueChangedListener((picker, oldValue, newValue) -> updateDayRange.run());
        add(panel, dateInputs, -1, dp(126), 0, 10, 0, 0);

        LocalTime initialTime = LocalTime.now().plusHours(1).withMinute(0);
        boolean hasReminder = editing != null && !editing.reminderTime.isEmpty();
        if (hasReminder) {
            try { initialTime = LocalTime.parse(editing.reminderTime); } catch (Exception ignored) { }
        }
        final boolean[] reminderEnabled = {hasReminder};
        final int[] reminderClock = {initialTime.getHour(), initialTime.getMinute()};
        Button reminderButton = secondaryButton(todoReminderButtonLabel(reminderEnabled[0], reminderClock));
        reminderButton.setOnClickListener(v -> showTodoTimeOverlay(
                dialogRoot, reminderEnabled, reminderClock, reminderButton));
        add(panel, reminderButton, -1, dp(44), 0, 10, 0, 0);

        TextView error = text("请填写名称，并选择有效日期", 12, DANGER, false);
        error.setGravity(Gravity.CENTER);
        error.setVisibility(View.GONE);
        add(panel, error, -1, -2, 0, 7, 0, 0);

        LinearLayout actions = new LinearLayout(this);
        Button cancel = secondaryButton("取消");
        Button save = primaryButton(editing == null ? "保存叶签" : "保存修改");
        cancel.setOnClickListener(v -> dialog.dismiss());
        save.setOnClickListener(v -> {
            String title = name.getText().toString().trim();
            LocalDate selected;
            try {
                selected = LocalDate.of(year.getValue(), month.getValue(), day.getValue());
            } catch (Exception ignored) {
                selected = null;
            }
            if (title.isEmpty() || selected == null) {
                error.setVisibility(View.VISIBLE);
                return;
            }
            String reminderTime = reminderEnabled[0]
                    ? String.format(Locale.CHINA, "%02d:%02d", reminderClock[0], reminderClock[1]) : "";
            if (editing == null) {
                TodoItem created = new TodoItem(title, selected, reminderTime);
                created.order = nextTodoOrder(selected, false, null);
                todos.add(created);
            } else {
                boolean dateChanged = !editing.date.equals(selected);
                editing.title = title;
                editing.date = selected;
                editing.reminderTime = reminderTime;
                if (dateChanged) editing.order = nextTodoOrder(selected, editing.completed, editing);
            }
            persistTodos();
            if (!reminderTime.isEmpty()) requestNotificationPermissionIfNeeded();
            historySelectedDate = selected;
            historyCalendarMonth = YearMonth.from(selected);
            dialog.dismiss();
            refreshHistoryTodoUi();
        });
        actions.addView(cancel, weightedWithMargins(0, 0, 6, 0));
        actions.addView(save, weightedWithMargins(6, 0, 0, 0));
        add(panel, actions, -1, dp(48), 0, 17, 0, 0);
        if (editing != null) {
            Button delete = dangerButton("删除这片叶签");
            delete.setOnClickListener(v -> {
                dialog.dismiss();
                showTodoDeleteConfirmation(editing);
            });
            add(panel, delete, -1, dp(44), 0, 10, 0, 0);
        }
        dialog.setContentView(dialogRoot);
        Window dialogWindow = dialog.getWindow();
        if (dialogWindow != null) {
            dialogWindow.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            dialogWindow.setDimAmount(.36f);
        }
        dialog.show();
        if (dialogWindow != null) {
            dialogWindow.setLayout(Math.min(dp(380), getResources().getDisplayMetrics().widthPixels - dp(38)),
                    WindowManager.LayoutParams.WRAP_CONTENT);
            dialogWindow.setGravity(Gravity.CENTER);
        }
    }

    private String todoReminderButtonLabel(boolean enabled, int[] time) {
        return enabled ? String.format(Locale.CHINA, "提醒时间  %02d:%02d", time[0], time[1])
                : "＋ 添加提醒时间";
    }

    private void showTodoTimeOverlay(FrameLayout root, boolean[] enabled, int[] time, Button source) {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(20), dp(19), dp(20), dp(18));
        panel.setBackground(rounded(SURFACE, 22));
        panel.setElevation(dp(14));
        panel.setClickable(true);

        TextView title = text("选择提醒时间", 20, TEXT, true);
        title.setGravity(Gravity.CENTER);
        panel.addView(title);

        LinearLayout wheels = new LinearLayout(this);
        wheels.setGravity(Gravity.CENTER);
        WheelPickerView hour = wheelPicker(0, 23, time[0], true);
        WheelPickerView minute = wheelPicker(0, 59, time[1], true);
        hour.setFormatter(value -> String.format(Locale.CHINA, "%02d时", value));
        minute.setFormatter(value -> String.format(Locale.CHINA, "%02d分", value));
        wheels.addView(hour, new LinearLayout.LayoutParams(0, dp(138), 1));
        wheels.addView(minute, new LinearLayout.LayoutParams(0, dp(138), 1));
        add(panel, wheels, -1, dp(138), 0, 12, 0, 0);

        FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(Color.argb(92, 35, 43, 37));
        overlay.setClickable(true);
        overlay.setOnClickListener(v -> root.removeView(overlay));
        FrameLayout.LayoutParams panelParams = new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER);
        panelParams.setMargins(dp(12), dp(12), dp(12), dp(12));
        overlay.addView(panel, panelParams);

        if (enabled[0]) {
            Button remove = smallChoice("关闭提醒", false);
            remove.setOnClickListener(v -> {
                enabled[0] = false;
                source.setText(todoReminderButtonLabel(false, time));
                root.removeView(overlay);
            });
            LinearLayout removeRow = new LinearLayout(this);
            removeRow.setGravity(Gravity.CENTER);
            removeRow.addView(remove, new LinearLayout.LayoutParams(dp(96), dp(36)));
            add(panel, removeRow, -1, dp(36), 0, 2, 0, 0);
        }

        LinearLayout actions = new LinearLayout(this);
        Button cancel = secondaryButton("取消");
        Button confirm = primaryButton("确定");
        cancel.setOnClickListener(v -> root.removeView(overlay));
        confirm.setOnClickListener(v -> {
            time[0] = hour.getValue();
            time[1] = minute.getValue();
            enabled[0] = true;
            source.setText(todoReminderButtonLabel(true, time));
            root.removeView(overlay);
        });
        actions.addView(cancel, weightedWithMargins(0, 0, 6, 0));
        actions.addView(confirm, weightedWithMargins(6, 0, 0, 0));
        add(panel, actions, -1, dp(48), 0, 15, 0, 0);
        root.addView(overlay, new FrameLayout.LayoutParams(-1, -1));
    }

    private void showTodoDeleteConfirmation(TodoItem item) {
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
        TextView title = text("删除这片叶签？", 20, TEXT, true);
        title.setGravity(Gravity.CENTER);
        add(panel, title, -1, -2, 0, 8, 0, 0);
        TextView message = text("“" + item.title + "”将从这一天的足迹中移除，且无法恢复。", 13, MUTED, false);
        message.setGravity(Gravity.CENTER);
        add(panel, message, -1, -2, 0, 9, 0, 0);
        LinearLayout actions = new LinearLayout(this);
        Button cancel = secondaryButton("取消");
        Button confirm = dangerButton("确认删除");
        cancel.setOnClickListener(v -> dialog.dismiss());
        confirm.setOnClickListener(v -> {
            todos.remove(item);
            persistTodos();
            dialog.dismiss();
            refreshHistoryTodoUi();
        });
        actions.addView(cancel, weightedWithMargins(0, 0, 6, 0));
        actions.addView(confirm, weightedWithMargins(6, 0, 0, 0));
        add(panel, actions, -1, dp(48), 0, 20, 0, 0);
        dialog.setContentView(panel);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            window.setDimAmount(.38f);
        }
        dialog.show();
        if (window != null) {
            window.setLayout(Math.min(dp(360), getResources().getDisplayMetrics().widthPixels - dp(44)),
                    WindowManager.LayoutParams.WRAP_CONTENT);
            window.setGravity(Gravity.CENTER);
        }
    }

    private void showTodoUndoBar(TodoItem item, String message, boolean previousCompleted,
                                 String previousCompletedAt, int previousOrder, LocalDate previousDate) {
        removeUndoWaterBar();
        int generation = ++undoWaterGeneration;
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(16), 0, dp(8), 0);
        bar.setBackground(rounded(Color.rgb(47, 68, 55), 16));
        bar.setElevation(dp(10));
        bar.addView(text(message, 13, Color.WHITE, true), new LinearLayout.LayoutParams(0, -2, 1));
        Button undo = new Button(this);
        undo.setText("撤销");
        undo.setTextSize(13);
        undo.setTextColor(Color.rgb(205, 236, 211));
        undo.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        undo.setAllCaps(false);
        undo.setStateListAnimator(null);
        undo.setBackgroundColor(Color.TRANSPARENT);
        undo.setOnClickListener(v -> {
            if (previousDate != null) item.date = previousDate;
            else {
                item.completed = previousCompleted;
                item.completedAt = previousCompletedAt == null ? "" : previousCompletedAt;
                item.order = previousOrder;
            }
            persistTodos();
            removeUndoWaterBar();
            refreshHistoryTodoUi();
        });
        bar.addView(undo, new LinearLayout.LayoutParams(dp(72), dp(46)));
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(-1, dp(54), Gravity.BOTTOM);
        params.setMargins(dp(16), 0, dp(16), dp(86));
        screenHost.addView(bar, params);
        undoWaterBar = bar;
        bar.postDelayed(() -> {
            if (generation == undoWaterGeneration) removeUndoWaterBar();
        }, 5000L);
    }

    private List<String> historyEventsOn(LocalDate date) {
        List<String> events = new ArrayList<>();
        String raw = date.toString();
        for (Habit habit : habits) {
            int count = 0;
            for (String actionDate : habit.wateringDates) if (raw.equals(actionDate)) count++;
            if (count == 0) continue;
            String action = habit.mode == Habit.Mode.DESERT ? "记录浇水" : "完成浇水";
            events.add(habit.name + " · " + action + (count > 1 ? " ×" + count : ""));
        }
        return events;
    }

    private void showHistoryMonthPicker(LinearLayout card) {
        Dialog dialog = new Dialog(this);
        dialog.setCancelable(true);
        dialog.setCanceledOnTouchOutside(true);
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(22), dp(20), dp(22), dp(20));
        panel.setBackground(rounded(SURFACE, 22));
        TextView title = text("跳转到年月", 20, TEXT, true);
        title.setGravity(Gravity.CENTER);
        panel.addView(title);
        add(panel, text("选择年月后，再点击月历中的具体日期。", 13, MUTED, false), -1, -2, 0, 8, 0, 0);

        LinearLayout inputs = new LinearLayout(this);
        inputs.setGravity(Gravity.CENTER);
        EditText year = numberInput(historyCalendarMonth.getYear(), "年份");
        year.setFilters(new InputFilter[]{new InputFilter.LengthFilter(4)});
        EditText month = numberInput(historyCalendarMonth.getMonthValue(), "月份");
        month.setFilters(new InputFilter[]{new InputFilter.LengthFilter(2)});
        inputs.addView(year, new LinearLayout.LayoutParams(dp(92), dp(48)));
        inputs.addView(text(" 年 ", 14, TEXT, true));
        inputs.addView(month, new LinearLayout.LayoutParams(dp(70), dp(48)));
        inputs.addView(text(" 月", 14, TEXT, true));
        add(panel, inputs, -1, dp(48), 0, 18, 0, 0);
        TextView error = text("请输入 1970～2100 年及 1～12 月", 12, DANGER, false);
        error.setGravity(Gravity.CENTER);
        error.setVisibility(View.GONE);
        add(panel, error, -1, -2, 0, 7, 0, 0);

        LinearLayout actions = new LinearLayout(this);
        Button cancel = secondaryButton("取消");
        Button confirm = primaryButton("跳转");
        cancel.setOnClickListener(v -> dialog.dismiss());
        confirm.setOnClickListener(v -> {
            int selectedYear = parsePositiveInt(year);
            int selectedMonth = parsePositiveInt(month);
            if (selectedYear < 1970 || selectedYear > 2100 || selectedMonth < 1 || selectedMonth > 12) {
                error.setVisibility(View.VISIBLE);
                return;
            }
            historyCalendarMonth = YearMonth.of(selectedYear, selectedMonth);
            int selectedDay = Math.min(historySelectedDate.getDayOfMonth(), historyCalendarMonth.lengthOfMonth());
            historySelectedDate = historyCalendarMonth.atDay(selectedDay);
            dialog.dismiss();
            renderHistoryCalendar(card);
            renderHistoryTodoSection();
        });
        actions.addView(cancel, weightedWithMargins(0, 0, 6, 0));
        actions.addView(confirm, weightedWithMargins(6, 0, 0, 0));
        add(panel, actions, -1, dp(48), 0, 18, 0, 0);
        dialog.setContentView(panel);
        Window dialogWindow = dialog.getWindow();
        if (dialogWindow != null) {
            dialogWindow.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            dialogWindow.setDimAmount(.36f);
        }
        dialog.show();
        if (dialogWindow != null) {
            dialogWindow.setLayout(Math.min(dp(360), getResources().getDisplayMetrics().widthPixels - dp(44)),
                    WindowManager.LayoutParams.WRAP_CONTENT);
            dialogWindow.setGravity(Gravity.CENTER);
        }
    }

    private List<View> timelineRows() {
        Map<LocalDate, Map<String, Integer>> events = new TreeMap<>(Comparator.reverseOrder());
        for (Habit habit : habits) {
            for (String raw : habit.wateringDates) {
                try {
                    Map<String, Integer> day = events.computeIfAbsent(
                            LocalDate.parse(raw), ignored -> new LinkedHashMap<>());
                    String event = habit.name + (habit.mode == Habit.Mode.DESERT
                            ? " · 记录浇水" : " · 完成浇水");
                    day.put(event, day.getOrDefault(event, 0) + 1);
                }
                catch (Exception ignored) { }
            }
        }
        for (TodoItem item : todos) {
            if (!item.completed) continue;
            Map<String, Integer> day = events.computeIfAbsent(item.date, ignored -> new LinkedHashMap<>());
            String event = "叶签 · " + item.title + " ✓";
            day.put(event, day.getOrDefault(event, 0) + 1);
        }
        List<View> rows = new ArrayList<>();
        int count = 0;
        for (Map.Entry<LocalDate, Map<String, Integer>> entry : events.entrySet()) {
            List<String> descriptions = new ArrayList<>();
            for (Map.Entry<String, Integer> event : entry.getValue().entrySet()) {
                descriptions.add(event.getKey() + (event.getValue() > 1 ? " ×" + event.getValue() : ""));
            }
            rows.add(timelineRow(friendlyTimelineDate(entry.getKey()), String.join("\n", descriptions)));
            if (++count >= 8) break;
        }
        return rows;
    }

    private String friendlyDate(LocalDate date) {
        return friendlyDate(date, LocalDate.now());
    }

    private String friendlyDate(LocalDate date, LocalDate referenceDate) {
        if (date.equals(referenceDate)) return "今天";
        if (date.equals(referenceDate.minusDays(1))) return "昨天";
        return date.format(DateTimeFormatter.ofPattern("M月d日"));
    }

    private String friendlyTimelineDate(LocalDate date) {
        if (!developerMode) return friendlyDate(date);
        boolean yesterday = false;
        String raw = date.toString();
        for (Habit habit : habits) {
            if (!habit.wateringDates.contains(raw)) continue;
            LocalDate reference = dateFor(habit);
            if (date.equals(reference)) return "今天";
            if (date.equals(reference.minusDays(1))) yesterday = true;
        }
        return yesterday ? "昨天" : date.format(DateTimeFormatter.ofPattern("M月d日"));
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

    private int totalActions() {
        int total = totalWaters();
        for (TodoItem item : todos) if (item.completed) total++;
        return total;
    }

    private int activeDays() {
        Set<String> days = new HashSet<>();
        for (Habit habit : habits) days.addAll(habit.wateringDates);
        for (TodoItem item : todos) if (item.completed) days.add(item.date.toString());
        return days.size();
    }

    private View progressBar(Habit habit) {
        FrameLayout track = new FrameLayout(this);
        track.setBackground(rounded(Color.rgb(232, 233, 226), 99));
        View fill = new View(this);
        fill.setBackground(rounded(GREEN, 99));
        track.addView(fill, new FrameLayout.LayoutParams(0, -1));
        track.addOnLayoutChangeListener((view, left, top, right, bottom,
                                         oldLeft, oldTop, oldRight, oldBottom) -> {
            int width = right - left;
            if (width <= 0 || width == oldRight - oldLeft) return;
            ViewGroup.LayoutParams params = fill.getLayoutParams();
            params.width = progressWidth(width, progressFraction(habit));
            fill.setLayoutParams(params);
        });
        return track;
    }

    private void updateProgressBar(FrameLayout track, Habit habit) {
        animateProgressBarToFraction(track, progressFraction(habit), 360L);
    }

    private void animateProgressBarToFraction(FrameLayout track, float fraction, long duration) {
        if (track.getChildCount() == 0) return;
        View fill = track.getChildAt(0);
        int available = track.getWidth() > 0 ? track.getWidth() : dp(280);
        int targetWidth = progressWidth(available, fraction);
        ViewGroup.LayoutParams params = fill.getLayoutParams();
        int startWidth = params.width;
        ValueAnimator animator = ValueAnimator.ofInt(startWidth, targetWidth);
        animator.setDuration(duration);
        animator.setInterpolator(new PathInterpolator(.20f, 0f, 0f, 1f));
        animator.addUpdateListener(value -> {
            ViewGroup.LayoutParams layout = fill.getLayoutParams();
            layout.width = (Integer) value.getAnimatedValue();
            fill.setLayoutParams(layout);
        });
        animator.start();
    }

    private int progressWidth(int available, float fraction) {
        float safeFraction = Math.max(0f, Math.min(1f, fraction));
        return safeFraction <= 0f ? 0 : Math.max(dp(2), (int) (available * safeFraction));
    }

    private float progressFraction(Habit habit) {
        if (!habit.hasActiveTree() && healthOf(habit) == Habit.Health.MATURE) return 1f;
        float completedCycles = habit.currentTreeWaterCount();
        float partialCycle = 0f;
        LocalDate date = dateFor(habit);
        if (!habit.isPaused(date) && !habit.wateredOn(date)) {
            partialCycle = habit.periodProgress(date) / (float) Math.max(1, habit.targetCount);
        }
        return (completedCycles + partialCycle) / 30f;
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

    private View timelineRow(String title, String detail) {
        LinearLayout row = card(SURFACE);
        row.setGravity(Gravity.START);
        row.setPadding(dp(16), dp(13), dp(16), dp(13));
        TextView titleView = text(title, 15, TEXT, true);
        titleView.setGravity(Gravity.START);
        row.addView(titleView, new LinearLayout.LayoutParams(-1, -2));
        TextView detailView = text(detail, 12, MUTED, false);
        detailView.setGravity(Gravity.START);
        add(row, detailView, -1, -2, 0, 4, 0, 0);
        return row;
    }

    private View emptyState(String title, String detail, String icon) {
        return emptyState(title, detail, icon, 46);
    }

    private View emptyState(String title, String detail, String icon, int iconSize) {
        LinearLayout empty = card(SURFACE);
        empty.setGravity(Gravity.CENTER);
        empty.setPadding(dp(22), dp(27), dp(22), dp(26));
        TextView iconView = text(icon, iconSize, GREEN, false);
        iconView.setGravity(Gravity.CENTER);
        iconView.setIncludeFontPadding(true);
        empty.addView(iconView, new LinearLayout.LayoutParams(-1, -2));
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
        addTodayPressFeedback(button);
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

    private View calendarArrowButton(boolean pointsRight) {
        CalendarChevronView button = new CalendarChevronView(this, pointsRight);
        button.setBackground(outlinedRounded(Color.rgb(249, 250, 246), 99,
                Color.rgb(211, 224, 212), 1));
        button.setElevation(dp(1));
        addPressFeedback(button);
        return button;
    }

    private Button calendarAddButton() {
        return calendarSolidButton("＋", 23);
    }

    private Button calendarSolidButton(String label, int textSize) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextSize(textSize);
        button.setTextColor(Color.WHITE);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setGravity(Gravity.CENTER);
        button.setIncludeFontPadding(true);
        button.setPadding(0, 0, 0, 0);
        button.setMinWidth(0);
        button.setMinHeight(0);
        button.setMinimumWidth(0);
        button.setMinimumHeight(0);
        button.setAllCaps(false);
        button.setStateListAnimator(null);
        button.setBackground(rounded(GREEN, 99));
        button.setElevation(dp(3));
        addPressFeedback(button);
        return button;
    }

    private void addPressFeedback(View view) {
        view.setOnTouchListener((target, event) -> {
            rememberPointer(event);
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                target.animate().scaleX(.90f).scaleY(.90f).setDuration(90L).start();
            } else if (event.getActionMasked() == MotionEvent.ACTION_UP
                    || event.getActionMasked() == MotionEvent.ACTION_CANCEL) {
                target.animate().scaleX(1f).scaleY(1f).setDuration(150L)
                        .setInterpolator(new OvershootInterpolator(.55f)).start();
            }
            return false;
        });
    }

    private void addTodayPressFeedback(View view) {
        view.setOnTouchListener((target, event) -> {
            rememberPointer(event);
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                target.animate().cancel();
                target.animate().scaleX(.96f).scaleY(.96f).setDuration(140L)
                        .setInterpolator(new PathInterpolator(.20f, 0f, 0f, 1f)).start();
            } else if (event.getActionMasked() == MotionEvent.ACTION_UP
                    || event.getActionMasked() == MotionEvent.ACTION_CANCEL) {
                target.animate().cancel();
                target.animate().scaleX(1f).scaleY(1f).setDuration(260L)
                        .setInterpolator(new OvershootInterpolator(.45f)).start();
            }
            return false;
        });
    }

    private void addDragPressFeedback(View touchTarget, View animatedTarget) {
        touchTarget.setOnTouchListener((target, event) -> {
            rememberPointer(event);
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                animatedTarget.animate().cancel();
                animatedTarget.animate().scaleX(.975f).scaleY(.975f).setDuration(90L).start();
            } else if ((event.getActionMasked() == MotionEvent.ACTION_UP
                    || event.getActionMasked() == MotionEvent.ACTION_CANCEL)
                    && activeDraggedView != animatedTarget) {
                finishDragFeedback(animatedTarget);
            }
            return false;
        });
    }

    private void addTodayDragPressFeedback(View touchTarget, View animatedTarget) {
        touchTarget.setOnTouchListener((target, event) -> {
            rememberPointer(event);
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                animatedTarget.animate().cancel();
                animatedTarget.animate().scaleX(.985f).scaleY(.985f).setDuration(140L)
                        .setInterpolator(new PathInterpolator(.20f, 0f, 0f, 1f)).start();
            } else if ((event.getActionMasked() == MotionEvent.ACTION_UP
                    || event.getActionMasked() == MotionEvent.ACTION_CANCEL)
                    && activeDraggedView != animatedTarget) {
                finishTodayDragFeedback(animatedTarget);
            }
            return false;
        });
    }

    private void rememberPointer(MotionEvent event) {
        lastPointerRawX = event.getRawX();
        lastPointerRawY = event.getRawY();
    }

    private boolean startOffsetDrag(View dragged, ClipData data, Object localState) {
        int[] location = new int[2];
        dragged.getLocationOnScreen(location);
        float grabX = Float.isNaN(lastPointerRawX)
                ? dragged.getWidth() / 2f : lastPointerRawX - location[0];
        float grabY = Float.isNaN(lastPointerRawY)
                ? dragged.getHeight() / 2f : lastPointerRawY - location[1];
        grabX = Math.max(0f, Math.min(dragged.getWidth(), grabX));
        grabY = Math.max(0f, Math.min(dragged.getHeight(), grabY));
        boolean started = dragged.startDragAndDrop(data,
                new OffsetDragShadowBuilder(dragged, grabX, grabY, .965f), localState, 0);
        if (started) {
            activeDraggedView = dragged;
            dragged.animate().cancel();
            dragged.animate().alpha(.38f).scaleX(.965f).scaleY(.965f)
                    .setDuration(100L).start();
        } else {
            finishDragFeedback(dragged);
        }
        return started;
    }

    private void finishDragFeedback(View dragged) {
        if (activeDraggedView == dragged) activeDraggedView = null;
        dragged.animate().cancel();
        dragged.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(210L)
                .setInterpolator(new OvershootInterpolator(.85f)).start();
    }

    private void finishTodayDragFeedback(View dragged) {
        if (activeDraggedView == dragged) activeDraggedView = null;
        dragged.animate().cancel();
        dragged.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(270L)
                .setInterpolator(new OvershootInterpolator(.5f)).start();
    }

    private String appVersionName() {
        try {
            String version = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
            return version == null || version.isEmpty() ? "未知" : version;
        } catch (Exception ignored) {
            return "未知";
        }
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
        addTodayPressFeedback(button);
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
            case DRY: return new int[]{Color.rgb(246, 235, 201), Color.rgb(133, 92, 28)};
            case DAMP: return new int[]{Color.rgb(235, 230, 205), Color.rgb(126, 100, 47)};
            case FLOODED: return new int[]{Color.rgb(224, 233, 239), Color.rgb(54, 91, 115)};
            case PAUSED: return new int[]{Color.rgb(226, 236, 231), Color.rgb(76, 105, 91)};
            case WAITING: return new int[]{Color.rgb(226, 241, 229), Color.rgb(52, 112, 72)};
            case HEALTHY: return new int[]{Color.rgb(220, 241, 225), Color.rgb(43, 108, 70)};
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
