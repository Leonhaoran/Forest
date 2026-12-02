package com.habitforest.mvp;

import android.app.Activity;
import android.app.Dialog;
import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.LayoutTransition;
import android.animation.ValueAnimator;
import android.content.ClipData;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Bundle;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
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
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.time.Duration;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

public final class MainActivity extends Activity {
    private static final int BG = Color.rgb(245, 241, 232);
    private static final int SURFACE = Color.WHITE;
    private static final int TEXT = Color.rgb(38, 58, 46);
    private static final int MUTED = Color.rgb(110, 119, 110);
    private static final int GREEN = Color.rgb(43, 100, 70);
    private static final int SOFT_GREEN = Color.rgb(226, 239, 228);
    private static final int FOREST_SECTION_BG = Color.rgb(249, 250, 246);
    private static final int FOREST_SECTION_BORDER = Color.rgb(196, 215, 199);
    private static final int DESERT_SECTION_BG = Color.rgb(252, 248, 239);
    private static final int DESERT_SECTION_BORDER = Color.rgb(225, 204, 163);
    private static final int DESERT_SECTION_ACCENT = Color.rgb(246, 232, 201);
    private static final int DESERT_SECTION_TEXT = Color.rgb(137, 93, 42);
    private static final int DISABLED_BUTTON = Color.rgb(235, 241, 236);
    private static final int DISABLED_BUTTON_TEXT = Color.argb(104, 43, 100, 70);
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
    private static final String USER_NAME = "user_name";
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
    private HabitStore store;
    private Page page = Page.TODAY;
    private Habit activeHabit;
    private String evaluatedDate = "";
    private final Handler uiHandler = new Handler(Looper.getMainLooper());
    private final Runnable midnightRefresh = () -> {
        refreshForNewDate();
        scheduleMidnightRefresh();
    };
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
    private FrameLayout historyMonthViewport;
    private View historyCurrentMonthContent;
    private View historyCandidateMonthContent;
    private int historyMonthSwipeDirection;
    private boolean todayForestCollapsed;
    private boolean todayDesertCollapsed;
    private boolean gardenForestCollapsed;
    private boolean gardenDesertCollapsed;
    private boolean historyCalendarGestureActive;
    private boolean historyCalendarSwipeConsumed;
    private boolean historyCalendarSwipeRejected;
    private float lastPointerRawX = Float.NaN;
    private float lastPointerRawY = Float.NaN;
    private View activeDraggedView;

    private enum Page {
        TODAY, FOREST, HISTORY, CREATE, DETAIL, EDIT, PLANT, SETTINGS,
        SETTINGS_RULES, SETTINGS_DATA,
        DEVELOPER_SETUP
    }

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
        habits.addAll(store.load());
        if (!developerMode && !habits.isEmpty()
                && !onboardingPreferences.getBoolean(ONBOARDING_COMPLETE, false)) {
            // Existing installations should not be interrupted by a first-use guide after upgrading.
            onboardingPreferences.edit().putBoolean(ONBOARDING_COMPLETE, true).apply();
        }
        evaluateCompletedDays();
        render();
        boolean needsOnboarding = !developerMode && habits.isEmpty()
                && !onboardingPreferences.getBoolean(ONBOARDING_COMPLETE, false);
        if (needsOnboarding) {
            screenHost.post(() -> showOnboarding(true));
        } else {
            screenHost.post(() -> promptForUserNameIfMissing(this::render));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshForNewDate();
        scheduleMidnightRefresh();
    }

    @Override
    protected void onPause() {
        uiHandler.removeCallbacks(midnightRefresh);
        super.onPause();
    }

    private boolean refreshForNewDate() {
        if (store == null || evaluationMarker().equals(evaluatedDate)) return false;
        evaluateCompletedDays();
        removeUndoWaterBar();
        if (isMainPage(page) || page == Page.DETAIL) render();
        return true;
    }

    private void scheduleMidnightRefresh() {
        uiHandler.removeCallbacks(midnightRefresh);
        if (developerMode) return;
        ZonedDateTime now = ZonedDateTime.now();
        ZonedDateTime nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay(now.getZone());
        uiHandler.postDelayed(midnightRefresh, Math.max(1L, Duration.between(now, nextMidnight).toMillis()));
    }

    private void evaluateCompletedDays() {
        for (Habit habit : habits) habit.evaluate(dateFor(habit));
        // Saving here also upgrades legacy 0.2 data to the garden schema on first launch.
        persistHabits();
        evaluatedDate = evaluationMarker();
    }

    private void persistHabits() {
        store.save(habits);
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
            go(Page.SETTINGS_DATA);
        } else if (page == Page.SETTINGS_RULES || page == Page.SETTINGS_DATA) {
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
                if (historyCurrentMonthContent != null) historyCurrentMonthContent.animate().cancel();
                if (historyCandidateMonthContent != null) historyCandidateMonthContent.animate().cancel();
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
                    prepareHistoryMonthSwipe(moveX < 0);
                }
                if (historyCalendarSwipeConsumed) {
                    updateHistoryMonthSwipe(moveX);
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
                            && (velocity < 0) == (historyMonthSwipeDirection > 0);
                    boolean commit = Math.abs(distance) > width * .22f || velocityMatches;
                    finishHistoryCalendarSwipe(commit, velocity);
                    historyCalendarGestureActive = false;
                    recycleSwipeVelocityTracker();
                    return true;
                }
                historyCalendarGestureActive = false;
                recycleSwipeVelocityTracker();
                break;
            case MotionEvent.ACTION_CANCEL:
                if (historyCalendarSwipeConsumed) finishHistoryCalendarSwipe(false, 0f);
                historyCalendarGestureActive = false;
                recycleSwipeVelocityTracker();
                break;
            default:
                break;
        }
        return super.dispatchTouchEvent(event);
    }

    private void prepareHistoryMonthSwipe(boolean swipeLeft) {
        if (historyMonthViewport == null || historyCurrentMonthContent == null) return;
        historyMonthSwipeDirection = swipeLeft ? 1 : -1;
        YearMonth candidateMonth = historyCalendarMonth.plusMonths(historyMonthSwipeDirection);
        int day = Math.min(historySelectedDate.getDayOfMonth(), candidateMonth.lengthOfMonth());
        historyCandidateMonthContent = buildHistoryMonthContent(
                candidateMonth, candidateMonth.atDay(day), null, false);
        int width = historyMonthViewport.getWidth();
        if (width <= 0) width = Math.max(dp(280), getResources().getDisplayMetrics().widthPixels - dp(62));
        historyCandidateMonthContent.setTranslationX(historyMonthSwipeDirection * width);
        historyCandidateMonthContent.setAlpha(.92f);
        historyMonthViewport.addView(historyCandidateMonthContent,
                new FrameLayout.LayoutParams(-1, -2));
    }

    private void updateHistoryMonthSwipe(float distance) {
        if (historyCurrentMonthContent == null || historyCandidateMonthContent == null
                || historyMonthViewport == null) return;
        int width = Math.max(historyMonthViewport.getWidth(), dp(280));
        float directed = historyMonthSwipeDirection > 0
                ? Math.min(0f, distance) : Math.max(0f, distance);
        float limited = Math.max(-width, Math.min(width, directed));
        float progress = Math.min(1f, Math.abs(limited) / width);
        historyCurrentMonthContent.setTranslationX(limited);
        historyCurrentMonthContent.setAlpha(1f - .08f * progress);
        historyCandidateMonthContent.setTranslationX(
                limited + historyMonthSwipeDirection * width);
        historyCandidateMonthContent.setAlpha(.92f + .08f * progress);
    }

    private void finishHistoryCalendarSwipe(boolean commit, float velocity) {
        View current = historyCurrentMonthContent;
        View candidate = historyCandidateMonthContent;
        FrameLayout viewport = historyMonthViewport;
        int direction = historyMonthSwipeDirection;
        historyCalendarSwipeConsumed = false;
        historyCalendarSwipeRejected = false;
        if (current == null || candidate == null || viewport == null || direction == 0) return;
        PathInterpolator easing = new PathInterpolator(.20f, 0f, 0f, 1f);
        int width = Math.max(viewport.getWidth(), dp(280));
        long duration = Math.abs(velocity) > dp(900) ? 230L : SWIPE_SETTLE_MS;
        if (!commit) {
            current.animate().translationX(0f).alpha(1f).setDuration(duration)
                    .setInterpolator(easing).start();
            candidate.animate().translationX(direction * width).alpha(.92f).setDuration(duration)
                    .setInterpolator(easing).withEndAction(() -> {
                        if (candidate.getParent() == viewport) viewport.removeView(candidate);
                        if (historyCandidateMonthContent == candidate) historyCandidateMonthContent = null;
                        historyMonthSwipeDirection = 0;
                    }).start();
            return;
        }
        current.animate().translationX(-direction * width).alpha(.92f)
                .setDuration(duration).setInterpolator(easing).start();
        candidate.animate().translationX(0f).alpha(1f).setDuration(duration)
                .setInterpolator(easing).withEndAction(() -> {
                    historyCalendarMonth = historyCalendarMonth.plusMonths(direction);
                    int day = Math.min(historySelectedDate.getDayOfMonth(), historyCalendarMonth.lengthOfMonth());
                    historySelectedDate = historyCalendarMonth.atDay(day);
                    historyMonthSwipeDirection = 0;
                    historyCandidateMonthContent = null;
                    if (viewport.getParent() instanceof LinearLayout) {
                        renderHistoryCalendar((LinearLayout) viewport.getParent());
                    }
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
                case SETTINGS_RULES: screen = buildSettingsRulesPage(); break;
                case SETTINGS_DATA: screen = buildSettingsDataPage(); break;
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
        mainShell.setBackgroundColor(Color.TRANSPARENT);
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
        shell.setBackgroundColor(Color.TRANSPARENT);
        shell.addView(content, new LinearLayout.LayoutParams(-1, 0, 1));
        shell.addView(bottomNavigation(selected), new LinearLayout.LayoutParams(-1, dp(72)));
        return shell;
    }

    private View bottomNavigation(Page selected) {
        LinearLayout nav = new LinearLayout(this);
        nav.setPadding(dp(12), dp(7), dp(12), dp(9));
        nav.setBackgroundColor(SURFACE);
        nav.setElevation(dp(10));
        nav.addView(navButton(R.drawable.nav_today_icon, "今天", Page.TODAY, selected), weighted());
        nav.addView(navButton(R.drawable.nav_garden_icon, "花园", Page.FOREST, selected), weighted());
        nav.addView(navButton(R.drawable.nav_history_icon, "足迹", Page.HISTORY, selected), weighted());
        nav.addView(navButton(R.drawable.nav_settings_icon, "设置", Page.SETTINGS, selected), weighted());
        return nav;
    }

    private View navButton(int iconRes, String label, Page target, Page selected) {
        LinearLayout button = new LinearLayout(this);
        button.setOrientation(LinearLayout.VERTICAL);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(4), dp(3), dp(4), dp(3));
        button.setClickable(true);
        button.setFocusable(true);
        button.setContentDescription(label);
        boolean active = target == selected;
        button.setBackground(active ? rounded(SOFT_GREEN, 16) : null);

        ImageView icon = new ImageView(this);
        icon.setImageResource(iconRes);
        icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        icon.setAlpha(active ? 1f : .62f);
        button.addView(icon, new LinearLayout.LayoutParams(dp(29), dp(29)));

        TextView text = new TextView(this);
        text.setText(label);
        text.setTextSize(12);
        text.setGravity(Gravity.CENTER);
        text.setTextColor(active ? GREEN : MUTED);
        text.setTypeface(Typeface.DEFAULT, active ? Typeface.BOLD : Typeface.NORMAL);
        LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(-2, -2);
        textParams.topMargin = dp(1);
        button.addView(text, textParams);

        button.setOnClickListener(v -> go(target));
        addPressFeedback(button);
        return button;
    }

    private View buildTodayPage() {
        LinearLayout content = pageColumn();
        ScrollView pageScroll = scroll(content);
        content.addView(todayHeader());
        add(content, summaryCard(), -1, -2, 0, 20, 0, 6);

        List<Habit> forestHabits = new ArrayList<>();
        List<Habit> desertHabits = new ArrayList<>();
        for (Habit habit : habits) {
            if (habit.mode == Habit.Mode.DESERT) desertHabits.add(habit); else forestHabits.add(habit);
        }

        SectionChevronView forestToggle = new SectionChevronView(this, todayForestCollapsed);
        LinearLayout forestHeader = todaySectionHeader(
                "森林", forestHabits.size(), false, forestToggle, todayForestCollapsed);
        LinearLayout forestSection = todaySectionContainer(false);
        forestSection.setTag("FOREST");
        forestSection.addView(forestHeader, new LinearLayout.LayoutParams(-1, dp(48)));
        LinearLayout forestBody = todayHabitSectionBody(forestHabits, Habit.Mode.FOREST, pageScroll);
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
                "沙漠", desertHabits.size(), true, desertToggle, todayDesertCollapsed);
        LinearLayout desertSection = todaySectionContainer(true);
        desertSection.setTag("DESERT");
        desertSection.addView(desertHeader, new LinearLayout.LayoutParams(-1, dp(48)));
        LinearLayout desertBody = todayHabitSectionBody(desertHabits, Habit.Mode.DESERT, pageScroll);
        desertBody.setVisibility(todayDesertCollapsed ? View.GONE : View.VISIBLE);
        desertSection.addView(desertBody, new LinearLayout.LayoutParams(-1, -2));
        desertHeader.setOnClickListener(v -> {
            todayDesertCollapsed = !todayDesertCollapsed;
            desertToggle.setCollapsed(todayDesertCollapsed);
            animateTodaySectionCount(desertHeader, todayDesertCollapsed);
            animateTodayCollapsibleSection(desertBody, !todayDesertCollapsed);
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
        for (String key : loadTodaySectionOrder()) {
            View section = sectionViews.get(key);
            if (section != null) sections.addView(section, todaySectionLayoutParams(sections.getChildCount() == 0));
        }
        configureTodaySectionDrag(sections, forestSection, forestHeader);
        configureTodaySectionDrag(sections, desertSection, desertHeader);
        addTodayDragPressFeedback(forestHeader, forestSection);
        addTodayDragPressFeedback(desertHeader, desertSection);
        content.addView(sections, new LinearLayout.LayoutParams(-1, -2));
        add(content, new View(this), -1, dp(20), 0, 0, 0, 0);
        return pageScroll;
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

    private LinearLayout todaySectionHeader(String title, int count, boolean desert,
                                            SectionChevronView toggle, boolean collapsed) {
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(14), 0, dp(8), 0);
        header.setBackgroundColor(Color.TRANSPARENT);
        header.setClickable(true);
        header.setFocusable(true);
        header.addView(text(title, 17, TEXT, true), new LinearLayout.LayoutParams(0, -2, 1));
        int accent = desert ? DESERT_SECTION_ACCENT : SOFT_GREEN;
        int accentText = desert ? DESERT_SECTION_TEXT : GREEN;
        TextView countChip = chip(String.valueOf(count), accent, accentText);
        countChip.setTag("today_section_count");
        countChip.setVisibility(collapsed ? View.VISIBLE : View.GONE);
        LinearLayout.LayoutParams chipParams = new LinearLayout.LayoutParams(-2, -2);
        chipParams.setMargins(0, 0, dp(8), 0);
        header.addView(countChip, chipParams);
        FrameLayout toggleBackground = new FrameLayout(this);
        toggleBackground.setBackground(rounded(accent, 99));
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

    private LinearLayout todaySectionContainer(boolean desert) {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(dp(8), dp(5), dp(8), dp(9));
        container.setBackground(outlinedRounded(
                desert ? DESERT_SECTION_BG : FOREST_SECTION_BG,
                21,
                desert ? DESERT_SECTION_BORDER : FOREST_SECTION_BORDER,
                1));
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
        String raw = onboardingPreferences.getString(TODAY_SECTION_ORDER, "FOREST,DESERT");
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
            if (!todayForestCollapsed || !todayDesertCollapsed) {
                Toast.makeText(this, "请先折叠森林和沙漠，再长按拖动排序", Toast.LENGTH_SHORT).show();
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

    private LinearLayout todayHabitSectionBody(List<Habit> modeHabits, Habit.Mode mode, ScrollView pageScroll) {
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        if (modeHabits.isEmpty()) {
            boolean desert = mode == Habit.Mode.DESERT;
            add(body, emptyState(desert ? "还没有沙漠植物" : "还没有森林树木",
                    desert ? "创建一个少做型习惯，培养耐旱植物。" : "创建一个坚持型习惯，从一颗种子开始。",
                    desert ? "🌵" : "🌳", 66), -1, -2, 0, 10, 0, 3);
        } else {
            LinearLayout list = new LinearLayout(this);
            list.setOrientation(LinearLayout.VERTICAL);
            for (Habit habit : modeHabits) add(list, compactHabitCard(habit), -1, -2, 0, 10, 0, 3);
            configureHabitListDrag(list, pageScroll, mode, false);
            body.addView(list, new LinearLayout.LayoutParams(-1, -2));
        }
        String label = mode == Habit.Mode.DESERT
                ? "种下一株新植物" : "种下一棵新树";
        Button create = primaryButton(label);
        addTodayPressFeedback(create);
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

    private View summaryCard() {
        LinearLayout card = card(SOFT_GREEN);
        card.setPadding(dp(18), dp(17), dp(18), dp(17));
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(text("概览", 16, TEXT, true), new LinearLayout.LayoutParams(0, -2, 1));
        int wateringCount = todayWateringCount();
        String state = todaySummaryState(wateringCount);
        TextView stateChip = chip(state, Color.rgb(207, 228, 212), GREEN);
        stateChip.setTag("today_summary_state");
        top.addView(stateChip);
        card.addView(top);

        int desertErrorCount = todayDesertWateringCount();
        LinearLayout metrics = new LinearLayout(this);
        metrics.setGravity(Gravity.CENTER_VERTICAL);
        metrics.addView(summaryMetric(String.valueOf(wateringCount), "今日浇水次数",
                        "today_summary_count"),
                new LinearLayout.LayoutParams(0, -2, 1));
        View divider = new View(this);
        divider.setTag("today_summary_desert_error_divider");
        divider.setBackgroundColor(Color.rgb(174, 202, 179));
        divider.setVisibility(desertErrorCount > 0 ? View.VISIBLE : View.GONE);
        LinearLayout.LayoutParams dividerParams = new LinearLayout.LayoutParams(dp(1), dp(48));
        dividerParams.setMargins(dp(12), 0, dp(12), 0);
        metrics.addView(divider, dividerParams);
        View desertErrorMetric = summaryMetric(String.valueOf(desertErrorCount),
                "今日错误浇水次数", "today_summary_desert_error_count");
        desertErrorMetric.setTag("today_summary_desert_error_metric");
        desertErrorMetric.setVisibility(desertErrorCount > 0 ? View.VISIBLE : View.GONE);
        metrics.addView(desertErrorMetric, new LinearLayout.LayoutParams(0, -2, 1));
        add(card, metrics, -1, -2, 0, 13, 0, 0);
        return card;
    }

    private View summaryMetric(String value, String label, String tag) {
        LinearLayout metric = new LinearLayout(this);
        metric.setOrientation(LinearLayout.VERTICAL);
        metric.setGravity(Gravity.CENTER);
        TextView number = text(value, 26, GREEN, true);
        number.setGravity(Gravity.CENTER);
        number.setTag(tag);
        metric.addView(number, new LinearLayout.LayoutParams(-1, -2));
        TextView caption = text(label, 12, TEXT, false);
        caption.setGravity(Gravity.CENTER);
        add(metric, caption, -1, -2, 0, 3, 0, 0);
        return metric;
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

    private int todayDesertWateringCount() {
        int count = 0;
        for (Habit habit : habits) {
            if (habit.mode != Habit.Mode.DESERT) continue;
            String targetDate = dateFor(habit).toString();
            for (String actionDate : habit.wateringDates) {
                if (targetDate.equals(actionDate)) count++;
            }
        }
        return count;
    }

    private String todaySummaryState(int wateringCount) {
        if (wateringCount == 0) return "今日未浇水";
        return allActiveForestHabitsCompleted() ? "今日已完成" : "今日有进展";
    }

    private boolean allActiveForestHabitsCompleted() {
        boolean hasActiveForestHabit = false;
        for (Habit habit : habits) {
            if (habit.mode != Habit.Mode.FOREST || !habit.hasActiveTree()) continue;
            LocalDate date = dateFor(habit);
            if (habit.isPaused(date) || habit.isWaitingForPeriodStart(date)) continue;
            hasActiveForestHabit = true;
            if (!habit.wateredOn(date)) return false;
        }
        return hasActiveForestHabit;
    }

    private View compactHabitCard(Habit habit) {
        LinearLayout card = card(SURFACE);
        card.setTag(habit);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(12), dp(9), dp(12), dp(9));
        card.setOnClickListener(v -> openHabit(habit));
        configureHabitCardDrag(card, card, habit);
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
        boolean canAct = awaitingPlant || (!paused && !waiting && !wateredToday);
        String waterLabel = awaitingPlant ? "再种一棵" : paused ? "休息至 " + shortDate(habit.pausedUntilDate())
                : waiting ? "新周期明天开始"
                : habit.mode == Habit.Mode.DESERT ? desertWaterButtonLabel(habit, dateFor(habit), false)
                : wateredToday ? "本周期已完成 ✓" : "浇水  " + habit.periodProgress(dateFor(habit)) + " / " + habit.targetCount;
        Button water = canAct ? primaryButton(waterLabel) : secondaryButton(waterLabel);
        addTodayPressFeedback(water);
        water.setTag("habit_water_" + habit.id);
        water.setEnabled(canAct);
        styleActionButton(water, canAct);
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
        if (wateringAnimationRunning || refreshForNewDate()) return;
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

        uiHandler.postDelayed(() -> {
            if (isFinishing() || isDestroyed() || !date.equals(dateFor(habit))) {
                wateringAnimationRunning = false;
                refreshForNewDate();
                return;
            }
            if (!habit.water(date)) {
                wateringAnimationRunning = false;
                persistHabits();
                render();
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
            uiHandler.postDelayed(() -> {
                wateringAnimationRunning = false;
                if (isFinishing() || isDestroyed() || !date.equals(dateFor(habit))) return;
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
        if (refreshForNewDate()) return;
        LocalDate confirmationDate = dateFor(habit);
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
        int nextCount = habit.periodProgress(confirmationDate) + 1;
        boolean reachesFailure = nextCount >= habit.targetCount;
        int allowed = desertAllowedCount(habit);
        TextView message = text(reachesFailure
                ? "本周期最多允许 " + allowed + " 次；这将是第 " + nextCount + " 次，会立即判定失败。"
                : "记录后已使用 " + nextCount + " / " + allowed + " 次允许额度，当前周期仍然安全。",
                13, MUTED, false);
        message.setGravity(Gravity.CENTER);
        add(panel, message, -1, -2, 0, 9, 0, 0);
        LinearLayout actions = new LinearLayout(this);
        Button cancel = cancelButton();
        Button confirm = reachesFailure ? dangerButton("确认浇过水") : primaryButton("确认浇过水");
        cancel.setOnClickListener(v -> dialog.dismiss());
        confirm.setOnClickListener(v -> {
            dialog.dismiss();
            if (confirmationDate.equals(dateFor(habit))) waterHabit(habit, source);
            else refreshForNewDate();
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
                label = "再种一棵";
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
            boolean canAct = awaitingPlant || (!paused && !waiting && !completed);
            water.setEnabled(canAct);
            styleActionButton(water, canAct);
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

    private void styleActionButton(Button button, boolean enabled) {
        button.setEnabled(enabled);
        applyButtonPalette(button, Color.WHITE, GREEN, 14);
        button.setAlpha(1f);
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
        undo.setTextColor(Color.WHITE);
        undo.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        undo.setAllCaps(false);
        undo.setStateListAnimator(null);
        undo.setBackground(rounded(DANGER, 12));
        undo.setPadding(dp(12), 0, dp(12), 0);
        undo.setOnClickListener(v -> {
            if (!date.equals(dateFor(habit))) {
                removeUndoWaterBar();
                refreshForNewDate();
                return;
            }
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
        TextView desertErrorCountView = screenHost.findViewWithTag(
                "today_summary_desert_error_count");
        View desertErrorMetric = screenHost.findViewWithTag(
                "today_summary_desert_error_metric");
        View desertErrorDivider = screenHost.findViewWithTag(
                "today_summary_desert_error_divider");
        TextView state = screenHost.findViewWithTag("today_summary_state");
        if (count == null && state == null) return;
        int wateringCount = todayWateringCount();
        int desertErrorCount = todayDesertWateringCount();
        if (count != null) count.setText(String.valueOf(wateringCount));
        if (desertErrorCountView != null) {
            desertErrorCountView.setText(String.valueOf(desertErrorCount));
        }
        updateDesertErrorMetricVisibility(
                desertErrorMetric, desertErrorDivider, desertErrorCount > 0);
        if (state != null) state.setText(todaySummaryState(wateringCount));
    }

    private void updateDesertErrorMetricVisibility(View metric, View divider, boolean show) {
        if (metric == null || divider == null) return;
        metric.animate().cancel();
        divider.animate().cancel();
        if (show) {
            if (metric.getVisibility() == View.VISIBLE) return;
            metric.setVisibility(View.VISIBLE);
            divider.setVisibility(View.VISIBLE);
            metric.setAlpha(0f);
            metric.setScaleX(.88f);
            metric.setScaleY(.88f);
            divider.setAlpha(0f);
            metric.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(260L)
                    .setInterpolator(new OvershootInterpolator(.45f)).start();
            divider.animate().alpha(1f).setDuration(190L).start();
        } else {
            metric.setVisibility(View.GONE);
            divider.setVisibility(View.GONE);
            metric.setAlpha(1f);
            metric.setScaleX(1f);
            metric.setScaleY(1f);
            divider.setAlpha(1f);
        }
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
        content.addView(simpleHeader(gardenOwnerTitle(), "一个习惯对应一座花园，每棵树都会留下。", null));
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
        if (!forestHabits.isEmpty()) configureHabitListDrag(forestList, pageScroll, Habit.Mode.FOREST, true);
        if (!desertHabits.isEmpty()) configureHabitListDrag(desertList, pageScroll, Habit.Mode.DESERT, true);
        return pageScroll;
    }

    private LinearLayout gardenModeHeader(String title, int count, boolean desert,
                                          SectionChevronView toggle, boolean collapsed) {
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(6), 0, 0, 0);
        header.setClickable(true);
        header.setFocusable(true);
        ImageView marker = new ImageView(this);
        marker.setImageResource(desert
                ? R.drawable.garden_desert_icon : R.drawable.garden_forest_icon);
        marker.setScaleType(ImageView.ScaleType.FIT_CENTER);
        marker.setPadding(dp(3), dp(3), dp(3), dp(3));
        marker.setBackground(rounded(desert ? DESERT_SECTION_ACCENT : SOFT_GREEN, 12));
        header.addView(marker, new LinearLayout.LayoutParams(dp(40), dp(40)));
        TextView label = text(title, 18, TEXT, true);
        LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(0, -2, 1);
        labelParams.setMargins(dp(11), 0, 0, 0);
        header.addView(label, labelParams);
        TextView countChip = chip(String.valueOf(count),
                desert ? DESERT_SECTION_ACCENT : SOFT_GREEN,
                desert ? DESERT_SECTION_TEXT : GREEN);
        countChip.setTag("garden_section_count");
        countChip.setVisibility(collapsed ? View.VISIBLE : View.GONE);
        LinearLayout.LayoutParams countParams = new LinearLayout.LayoutParams(-2, -2);
        countParams.setMargins(0, 0, dp(8), 0);
        header.addView(countChip, countParams);
        FrameLayout toggleBackground = new FrameLayout(this);
        toggleBackground.setBackground(rounded(
                desert ? DESERT_SECTION_ACCENT : SOFT_GREEN, 99));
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
                desert ? DESERT_SECTION_BG : FOREST_SECTION_BG,
                21,
                desert ? DESERT_SECTION_BORDER : FOREST_SECTION_BORDER,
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
        Button create = primaryButton(desert ? "种下一株新植物" : "种下一棵新树");
        addTodayPressFeedback(create);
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
                ? Color.rgb(249, 232, 198) : Color.rgb(225, 236, 218));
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
        configureHabitCardDrag(garden, header, habit);
        configureHabitCardDrag(garden, garden, habit);
        garden.addView(header);

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setVisibility(View.VISIBLE);
        add(body, gardenCanvas(habit), -1, dp(310), 0, 10, 0, 0);

        if (!habit.hasActiveTree()) {
            Button plant = primaryButton("再种一棵");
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

    private void configureHabitCardDrag(View card, View touchTarget, Habit habit) {
        addDragPressFeedback(touchTarget, card);
        touchTarget.setOnLongClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            startOffsetDrag(card, ClipData.newPlainText("habit", habit.id), card);
            return true;
        });
    }

    private void configureHabitListDrag(LinearLayout container, ScrollView pageScroll, Habit.Mode mode,
                                        boolean gardenSpacing) {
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
                        ViewGroup.LayoutParams params = dragged.getLayoutParams();
                        container.removeView(dragged);
                        container.addView(dragged, targetIndex, params);
                        if (gardenSpacing) {
                            for (int i = 0; i < container.getChildCount(); i++) {
                                container.getChildAt(i).setLayoutParams(gardenListParams(i == 0));
                            }
                        }
                    }
                    return true;
                case DragEvent.ACTION_DROP:
                    saveHabitOrder(container, mode);
                    return true;
                case DragEvent.ACTION_DRAG_ENDED:
                    finishDragFeedback(dragged);
                    saveHabitOrder(container, mode);
                    return true;
                default:
                    return true;
            }
        });
    }

    private void saveHabitOrder(LinearLayout container, Habit.Mode mode) {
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
        GardenCanvasView canvas = new GardenCanvasView(this, habit.mode);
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

        Button close = primaryButton("知道了");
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
        LinearLayout calendarCard = card(SURFACE);
        calendarCard.setPadding(dp(15), dp(15), dp(15), dp(16));
        renderHistoryCalendar(calendarCard);
        add(content, calendarCard, -1, -2, 0, 18, 0, 0);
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
        boolean canWater = awaitingPlant || (!paused && !waiting && !wateredToday);
        String detailWaterLabel = awaitingPlant ? "再种一棵" : paused ? "习惯休息中"
                : waiting ? "新周期明天开始"
                : habit.mode == Habit.Mode.DESERT ? desertWaterButtonLabel(habit, detailDate, true)
                : wateredToday ? "本周期已经完成 ✓"
                    : "给小树浇水  " + habit.periodProgress(detailDate) + " / " + habit.targetCount;
        Button water = canWater ? primaryButton(detailWaterLabel) : secondaryButton(detailWaterLabel);
        addPressFeedback(water);
        water.setTag("habit_water_" + habit.id);
        water.setEnabled(canWater);
        styleActionButton(water, canWater);
        water.setOnClickListener(v -> {
            if (!habit.hasActiveTree()) openPlantPicker(habit);
            else if (habit.mode == Habit.Mode.DESERT) showDesertWaterConfirmation(habit, water);
            else waterHabit(habit, water);
        });
        add(content, water, -1, dp(52), 0, 16, 0, 0);
        Button advancePeriod = dangerButton("提前开始下一周期");
        advancePeriod.setTag("habit_advance_period_" + habit.id);
        advancePeriod.setVisibility(habit.canAdvanceCompletedPeriod(detailDate) ? View.VISIBLE : View.GONE);
        advancePeriod.setOnClickListener(v -> showAdvancePeriodConfirmation(habit));
        add(content, advancePeriod, -1, dp(46), 0, 9, 0, 0);
        if (habit.canUndoLatestAction(detailDate)) {
            Button undoLatest = dangerButton(habit.mode == Habit.Mode.DESERT ? "撤销本周期浇水" : "撤销本周期最近一次浇水");
            undoLatest.setOnClickListener(v -> {
                if (refreshForNewDate()) return;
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
            Button pause = primaryButton(paused ? "提前恢复习惯" : "暂停习惯");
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
        Button edit = primaryButton("编辑习惯");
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
        add(card, text("暂停至 " + formatTreeDate(habit.pausedUntil) + "（含当天）。暂停期间不累计漏浇。",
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
        Button cancel = cancelButton();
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
        TextView icon = text(desertFailure ? "🌵" : "🌱", 34, TEXT, false);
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
        Button cancel = cancelButton();
        cancel.setOnClickListener(v -> dialog.dismiss());
        Button confirm = dangerButton("开始下一周期");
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
        Button cancel = cancelButton();
        cancel.setOnClickListener(v -> dialog.dismiss());
        Button confirm = dangerButton("确认删除");
        confirm.setOnClickListener(v -> {
            dialog.dismiss();
            habits.remove(habit);
            Set<String> trackedIds = store.trackedHabitIds();
            if (trackedIds.remove(habit.id)) store.trackHabits(trackedIds);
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
        final int[] selectedTemplate = {-1};
        final String[][] templateNames = {{"喝水", "运动", "阅读", "整理房间"}, {"少吃甜食", "不熬夜", "少喝奶茶", "少点外卖"}};
        final String[][] templateLabels = {{"喝水 · 1天8次", "运动 · 7天3次", "阅读 · 1天1次", "整理房间 · 7天1次"},
                {"甜食 · 7天最多2次", "熬夜 · 1天最多0次", "奶茶 · 7天最多1次", "外卖 · 7天最多2次"}};
        final int[][][] templateSchedules = {{{1, 8}, {7, 3}, {1, 1}, {7, 1}}, {{7, 3}, {1, 1}, {7, 2}, {7, 3}}};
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
        add(content, text("生长模式", 13, MUTED, true), -1, -2, 0, 20, 0, 8);
        LinearLayout modeRow = new LinearLayout(this);
        Button forestMode = secondaryButton("🌳  森林 · 按时浇水");
        Button desertMode = secondaryButton("🌵  沙漠 · 控制浇水");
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
                        selectedTemplate[0] = index;
                        styleTemplateChoices(templateButtons, selectedTemplate[0]);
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
            selectedTemplate[0] = -1;
            styleTemplateChoices(templateButtons, selectedTemplate[0]);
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

        Button save = primaryButton(editing ? "保存修改" : "种下这棵树");
        save.setOnClickListener(v -> {
            String name = input.getText().toString().trim();
            if (name.isEmpty()) {
                error.setText("请输入习惯名称");
                error.setVisibility(View.VISIBLE);
                input.requestFocus();
                return;
            }
            for (Habit habit : habits) {
                if (habit != existing && habit.name.equals(name)) {
                    error.setText("这个习惯名称已存在，请换一个");
                    error.setVisibility(View.VISIBLE);
                    input.requestFocus();
                    return;
                }
            }
            int periodDays = daysPicker.getValue();
            int displayedCount = countPicker.getValue();
            boolean desert = selectedMode[0] == Habit.Mode.DESERT;
            int targetCount = desert ? displayedCount + 1 : displayedCount;
            error.setVisibility(View.GONE);
            if (editing) {
                existing.name = name;
                existing.changeSchedule(periodDays, targetCount, dateFor(existing));
                persistHabits();
                go(Page.DETAIL);
            } else {
                Habit habit = new Habit(name, species[0], periodDays, targetCount, selectedMode[0]);
                habits.add(habit);
                persistHabits();
                go(Page.TODAY);
            }
        });
        LinearLayout formActions = new LinearLayout(this);
        Button cancel = cancelButton();
        cancel.setOnClickListener(v -> back.run());
        formActions.addView(cancel, weightedWithMargins(0, 0, 6, 0));
        formActions.addView(save, weightedWithMargins(6, 0, 0, 0));
        add(content, formActions, -1, dp(54), 0, 28, 0, 28);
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
            if (choices[i].isEnabled()) {
                choices[i].setTextColor(active ? Color.WHITE : GREEN);
                choices[i].setBackground(rounded(active ? GREEN : SOFT_GREEN, 14));
            } else {
                choices[i].setTextColor(DISABLED_BUTTON_TEXT);
                choices[i].setBackground(rounded(DISABLED_BUTTON, 14));
            }
            choices[i].setAlpha(1f);
        }
    }

    private String userName() {
        return onboardingPreferences == null ? ""
                : onboardingPreferences.getString(USER_NAME, "").trim();
    }

    private String gardenOwnerTitle() {
        String name = userName();
        return name.isEmpty() ? "我的花园" : name + "的花园";
    }

    private void promptForUserNameIfMissing(Runnable afterSaved) {
        if (!userName().isEmpty()) {
            if (afterSaved != null) afterSaved.run();
            return;
        }
        showUserNameDialog(true, afterSaved);
    }

    private void showUserNameDialog(boolean required, Runnable afterSaved) {
        Dialog dialog = new Dialog(this);
        dialog.setCancelable(!required);
        dialog.setCanceledOnTouchOutside(false);
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(22), dp(20), dp(22), dp(20));
        panel.setBackground(rounded(SURFACE, 22));

        TextView title = text(required ? "给花园起个名字" : "修改用户名称", 20, TEXT, true);
        title.setGravity(Gravity.CENTER);
        panel.addView(title);
        add(panel, text("支持中文名和英文名，最多 20 个字符。", 13, MUTED, false),
                -1, -2, 0, 8, 0, 0);

        EditText input = new EditText(this);
        input.setText(userName());
        input.setHint("请输入你的名字");
        input.setTextSize(16);
        input.setTextColor(TEXT);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(20)});
        input.setPadding(dp(15), 0, dp(15), 0);
        input.setBackground(rounded(SOFT_GREEN, 14));
        add(panel, input, -1, dp(52), 0, 18, 0, 0);
        TextView error = text("请输入 1～20 个字符的名称", 12, DANGER, false);
        error.setVisibility(View.GONE);
        add(panel, error, -1, -2, 2, 6, 0, 0);

        LinearLayout actions = new LinearLayout(this);
        if (!required) {
            Button cancel = cancelButton();
            cancel.setOnClickListener(v -> dialog.dismiss());
            actions.addView(cancel, weightedWithMargins(0, 0, 6, 0));
        }
        Button confirm = primaryButton(required ? "保存并继续" : "保存");
        confirm.setOnClickListener(v -> {
            String name = input.getText().toString().trim();
            if (name.isEmpty() || name.length() > 20) {
                error.setVisibility(View.VISIBLE);
                return;
            }
            onboardingPreferences.edit().putString(USER_NAME, name).apply();
            dialog.dismiss();
            if (afterSaved != null) afterSaved.run();
        });
        actions.addView(confirm, required
                ? new LinearLayout.LayoutParams(-1, -1)
                : weightedWithMargins(6, 0, 0, 0));
        add(panel, actions, -1, dp(48), 0, 14, 0, 0);

        dialog.setContentView(panel);
        Window dialogWindow = dialog.getWindow();
        if (dialogWindow != null) {
            dialogWindow.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            dialogWindow.setDimAmount(.36f);
        }
        dialog.show();
        if (dialogWindow != null) {
            int maxWidth = Math.min(dp(360), getResources().getDisplayMetrics().widthPixels - dp(44));
            dialogWindow.setLayout(maxWidth, WindowManager.LayoutParams.WRAP_CONTENT);
            dialogWindow.setGravity(Gravity.CENTER);
            dialogWindow.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
        }
        input.requestFocus();
        input.setSelection(input.length());
    }

    private void showOnboarding(boolean firstUse) {
        Dialog dialog = new Dialog(this);
        dialog.setCancelable(true);
        dialog.setCanceledOnTouchOutside(false);

        String[] icons = {"🌳  🌵", "💧  🌵", "🌱  🌳"};
        String[] titles = {"两种模式，两种坚持", "完成每个周期，见证植物成长", "每棵植物都会留下"};
        String[] messages = {
                "森林适合培养“多做一点”的习惯：每完成一次目标，就为植物浇一次水。\n沙漠适合管理“少做一点”的习惯：控制浇水次数，守住自己设定的上限。",
                "在森林中，周期内达到目标次数即为成功；在沙漠中，不超过允许次数即为成功。\n每完成一个成功周期，植物都会向下一个成长阶段迈进。",
                "成年或枯萎的植物都会留在对应花园中。\n每次浇水也会沉淀为足迹，记录你一路坚持的过程。"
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
                    .withEndAction(() -> {
                        dialog.dismiss();
                        if (firstUse) promptForUserNameIfMissing(() -> go(Page.CREATE));
                    }).start();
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
                        if (firstUse) promptForUserNameIfMissing(() -> go(Page.CREATE));
                    }).start();
        });
        dialog.setOnCancelListener(value -> {
            onboardingPreferences.edit().putBoolean(ONBOARDING_COMPLETE, true).apply();
            if (firstUse) screenHost.post(() -> promptForUserNameIfMissing(() -> go(Page.CREATE)));
        });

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
        content.addView(simpleHeader("设置", "管理个人资料并了解应用规则。", null));
        add(content, settingsNavigationRow(R.drawable.settings_profile_icon,
                "个人资料", userName(),
                false, () -> showUserNameDialog(false, this::render)), -1, dp(76), 0, 24, 0, 0);
        add(content, settingsNavigationRow(R.drawable.settings_rules_icon,
                "成长规则", "查看植物成长、周期与枯萎规则",
                true, () -> go(Page.SETTINGS_RULES)), -1, dp(76), 0, 10, 0, 0);
        add(content, settingsNavigationRow(R.drawable.settings_help_icon,
                "帮助", "重新查看新手引导",
                false, () -> showOnboarding(false)), -1, dp(76), 0, 10, 0, 0);
        add(content, settingsNavigationRow(R.drawable.settings_data_icon,
                "数据与版本", "本地数据、版本与开发者选项",
                true, () -> go(Page.SETTINGS_DATA)), -1, dp(76), 0, 10, 0, 24);
        return scroll(content);
    }

    private View buildSettingsRulesPage() {
        LinearLayout content = pageColumn();
        content.addView(simpleHeader("成长规则", "了解周期、成长与枯萎机制。",
                () -> go(Page.SETTINGS)));
        add(content, infoRow(R.drawable.rules_growth_cycles_icon, "30 个成功周期长成", "1、3、5、7、14 个成功周期构成五段成长路程。"), -1, -2, 0, 8, 0, 0);
        add(content, infoRow(R.drawable.rules_custom_cycle_icon, "自定义执行周期", "可设置每 N 天完成 M 次；达到 M 次才算一个成功周期。"), -1, -2, 0, 8, 0, 0);
        add(content, infoRow(R.drawable.rules_forest_mode_icon, "森林模式", "周期内达到浇水目标则成长；未达标周期算一次旱死风险。"), -1, -2, 0, 8, 0, 0);
        add(content, infoRow(R.drawable.rules_desert_mode_icon, "沙漠模式", "周期内不超过允许次数则成长；再记录一次会立即判定失败，并增加涝死风险。"), -1, -2, 0, 8, 0, 0);
        add(content, infoRow(R.drawable.rules_tolerance_icon, "阶段容错", "两种模式各阶段达到 1、1、2、3、7 次失败时永久枯萎。"), -1, -2, 0, 8, 0, 0);
        add(content, infoRow(R.drawable.rules_wilted_icon, "不可复苏", "枯萎树会留在花园，但不能继续浇水。"), -1, -2, 0, 8, 0, 0);
        add(content, infoRow(R.drawable.rules_adult_tree_icon, "成年树", "完成后永久留在花园，不会自动种新树。"), -1, -2, 0, 8, 0, 0);
        add(content, infoRow(R.drawable.rules_replant_icon, "手动重新种植", "点击“再种一棵”并选择树种后，才开始新周期。"), -1, -2, 0, 8, 0, 24);
        return scroll(content);
    }


    private View buildSettingsDataPage() {
        LinearLayout content = pageColumn();
        content.addView(simpleHeader("数据与版本", "查看本地存储与当前版本。",
                () -> go(Page.SETTINGS)));
        add(content, infoRow(R.drawable.data_local_save_icon, "本地保存", "习惯和浇水记录只保存在这台手机上。"), -1, -2, 0, 8, 0, 0);
        View versionRow = infoRow(R.drawable.data_version_icon, "习惯森林", "版本 " + appVersionName());
        if (isDebuggable() && !developerMode) versionRow.setOnClickListener(v -> handleDeveloperVersionTap());
        add(content, versionRow, -1, -2, 0, 8, 0, developerMode ? 0 : 24);
        if (developerMode) {
            add(content, text("开发者模式", 17, DEVELOPER_ORANGE, true), -1, -2, 2, 26, 0, 5);
            add(content, infoRow(R.drawable.data_sandbox_icon, "测试数据已隔离", "当前所有操作都不会修改正式花园。"), -1, -2, 0, 8, 0, 0);
            Button exitDeveloper = primaryButton("退出开发者模式");
            exitDeveloper.setOnClickListener(v -> disableDeveloperMode());
            add(content, exitDeveloper, -1, dp(48), 0, 12, 0, 24);
        }
        return scroll(content);
    }

    private View settingsNavigationRow(int iconRes, String title, String subtitle,
                                       boolean showChevron, Runnable action) {
        LinearLayout row = card(SURFACE);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(12), dp(8), dp(10), dp(8));
        ImageView iconView = new ImageView(this);
        iconView.setImageResource(iconRes);
        iconView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iconView.setPadding(dp(7), dp(7), dp(7), dp(7));
        iconView.setBackground(rounded(SOFT_GREEN, 14));
        row.addView(iconView, new LinearLayout.LayoutParams(dp(48), dp(48)));
        LinearLayout copy = new LinearLayout(this);
        copy.setOrientation(LinearLayout.VERTICAL);
        copy.setGravity(Gravity.CENTER_VERTICAL);
        copy.addView(text(title, 16, TEXT, true));
        add(copy, text(subtitle, 12, MUTED, false), -1, -2, 0, 3, 0, 0);
        LinearLayout.LayoutParams copyParams = new LinearLayout.LayoutParams(0, -1, 1);
        copyParams.setMargins(dp(13), 0, dp(6), 0);
        row.addView(copy, copyParams);
        if (showChevron) {
            CalendarChevronView chevron = new CalendarChevronView(this, true);
            chevron.setAlpha(.55f);
            row.addView(chevron, new LinearLayout.LayoutParams(dp(28), dp(42)));
        }
        row.setContentDescription(title + "，" + subtitle);
        row.setOnClickListener(v -> action.run());
        addTodayPressFeedback(row);
        return row;
    }

    private View buildDeveloperSetupPage() {
        LinearLayout content = pageColumn();
        content.addView(simpleHeader("开启开发者模式", "选择测试环境的起点。", () -> go(Page.SETTINGS_DATA)));
        LinearLayout notice = card(Color.rgb(253, 239, 222));
        notice.setPadding(dp(17), dp(16), dp(17), dp(16));
        notice.addView(text("正式数据不会被修改", 17, DEVELOPER_ORANGE, true));
        add(notice, text("开发者模式使用独立存储。退出后会立即回到真实日期和正式花园。", 13, MUTED, false), -1, -2, 0, 8, 0, 0);
        add(content, notice, -1, -2, 0, 24, 0, 0);

        Button copy = primaryButton("复制当前花园到测试环境");
        copy.setOnClickListener(v -> enableDeveloperMode(true));
        add(content, copy, -1, dp(54), 0, 18, 0, 0);
        Button blank = dangerButton("创建空白测试花园");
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
        scheduleMidnightRefresh();
        Toast.makeText(this, "开发者模式已开启，正式数据不受影响", Toast.LENGTH_LONG).show();
        render();
    }

    private void disableDeveloperMode() {
        persistHabits();
        developerPreferences.edit().putBoolean(DEVELOPER_ENABLED, false).apply();
        developerMode = false;
        scheduleMidnightRefresh();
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
        Button success = primaryButton(habit.mode == Habit.Mode.DESERT ? "无水成功周期" : "完成一次");
        success.setOnClickListener(v -> simulateSuccessfulAction(habit, success));
        Button miss = dangerButton(habit.mode == Habit.Mode.DESERT ? "涝水失败周期" : "漏浇一周期");
        miss.setOnClickListener(v -> simulateMissedDay(habit));
        dayActions.addView(success, weightedWithMargins(0, 0, 5, 0));
        dayActions.addView(miss, weightedWithMargins(5, 0, 0, 0));
        add(panel, dayActions, -1, dp(46), 0, 12, 0, 0);

        LinearLayout jumpActions = new LinearLayout(this);
        Button nextStage = primaryButton("跳到下一阶段");
        nextStage.setOnClickListener(v -> simulateToNextStage(habit));
        Button mature = primaryButton("模拟至成年");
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
        row.addView(new View(this), new LinearLayout.LayoutParams(dp(44), dp(44)));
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
        historyCandidateMonthContent = null;
        historyMonthSwipeDirection = 0;
        LinearLayout monthSelector = new LinearLayout(this);
        monthSelector.setGravity(Gravity.CENTER);
        int dropDownWidth = dp(32);
        monthSelector.addView(new View(this), new LinearLayout.LayoutParams(dropDownWidth, 1));
        TextView monthTitle = text(historyCalendarMonth.getYear() + "年 "
                + historyCalendarMonth.getMonthValue() + "月", 16, TEXT, true);
        monthTitle.setGravity(Gravity.CENTER_VERTICAL);
        monthTitle.setSingleLine(true);
        monthSelector.addView(monthTitle, new LinearLayout.LayoutParams(-2, dp(48)));
        TextView monthDropDown = text("▾", 17, GREEN, true);
        monthDropDown.setGravity(Gravity.CENTER);
        monthDropDown.setContentDescription("跳转到年月");
        monthDropDown.setClickable(true);
        addTodayPressFeedback(monthDropDown);
        monthDropDown.setOnClickListener(v -> showHistoryMonthPicker(card));
        monthSelector.addView(monthDropDown, new LinearLayout.LayoutParams(dropDownWidth, dp(48)));
        List<Habit> tracked = trackedHistoryHabits();
        String trackingStatus = tracked.isEmpty() ? ""
                : tracked.size() == 1 ? "正在追踪 · " + tracked.get(0).name
                : "正在追踪 · " + tracked.size() + " 个习惯";
        Button track = tracked.isEmpty()
                ? styledButton("追踪习惯", GREEN, SOFT_GREEN) : primaryButton("追踪中");
        track.setTextSize(13);
        track.setSingleLine(true);
        track.setMinWidth(0);
        track.setMinimumWidth(0);
        track.setPadding(dp(10), 0, dp(10), 0);
        track.setContentDescription(tracked.isEmpty() ? "追踪习惯" : trackingStatus + "，点击更改");
        track.setOnClickListener(v -> showHistoryHabitPicker());
        FrameLayout header = new FrameLayout(this) {
            @Override
            protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                FrameLayout.LayoutParams trackParams = (FrameLayout.LayoutParams) track.getLayoutParams();
                trackParams.topMargin = 0;
                super.onMeasure(widthMeasureSpec, heightMeasureSpec);
                int sideSpace = (getMeasuredWidth() - monthSelector.getMeasuredWidth()) / 2;
                if (sideSpace < track.getMeasuredWidth() + dp(4)) {
                    trackParams.topMargin = monthSelector.getMeasuredHeight();
                    super.onMeasure(widthMeasureSpec, heightMeasureSpec);
                }
            }
        };
        header.addView(monthSelector, new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL));
        header.addView(track, new FrameLayout.LayoutParams(-2, dp(48), Gravity.TOP | Gravity.END));
        card.addView(header, new LinearLayout.LayoutParams(-1, -2));
        if (!tracked.isEmpty()) {
            TextView trackingLabel = text(trackingStatus, 12, GREEN, true);
            trackingLabel.setGravity(Gravity.END);
            trackingLabel.setMaxLines(1);
            trackingLabel.setEllipsize(TextUtils.TruncateAt.END);
            add(card, trackingLabel, -1, -2, 0, 6, 0, 0);
        }

        historyMonthViewport = new FrameLayout(this);
        historyMonthViewport.setClipChildren(true);
        historyMonthViewport.setClipToPadding(true);
        historyCurrentMonthContent = buildHistoryMonthContent(
                historyCalendarMonth, historySelectedDate, card, true);
        historyMonthViewport.addView(historyCurrentMonthContent,
                new FrameLayout.LayoutParams(-1, -2));
        historyCalendarSwipeArea = historyMonthViewport;
        add(card, historyMonthViewport, -1, -2, 0, 12, 0, 0);
    }

    private View buildHistoryMonthContent(YearMonth month, LocalDate selectedDate,
                                          LinearLayout card, boolean interactive) {
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);

        LinearLayout todayRow = new LinearLayout(this);
        todayRow.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        todayRow.setClipChildren(false);
        todayRow.setClipToPadding(false);
        Button today = calendarSolidButton("今", 15);
        today.setContentDescription("回到今天");
        boolean alreadyToday = month.equals(YearMonth.now())
                && selectedDate.equals(LocalDate.now());
        today.setVisibility(alreadyToday ? View.INVISIBLE : View.VISIBLE);
        if (interactive && card != null) {
            today.setOnClickListener(v -> {
                historyCalendarMonth = YearMonth.now();
                historySelectedDate = LocalDate.now();
                renderHistoryCalendar(card);
            });
        }
        LinearLayout.LayoutParams todayParams = new LinearLayout.LayoutParams(dp(40), dp(40));
        todayParams.gravity = Gravity.CENTER_VERTICAL;
        todayRow.addView(today, todayParams);
        List<Habit> tracked = trackedHistoryHabits();
        boolean filtering = !tracked.isEmpty();
        List<Habit> calendarHabits = filtering ? tracked : habits;
        add(content, buildCalendar(month, selectedDate, card, interactive, calendarHabits, filtering),
                -1, -2, 0, 0, 0, 0);
        add(content, todayRow, -1, dp(48), 0, 8, 0, 0);
        add(content, selectedHistoryDaySummary(selectedDate, calendarHabits, filtering),
                -1, -2, 0, 12, 0, 0);
        return content;
    }

    private void changeHistoryMonth(int amount, LinearLayout card) {
        historyCalendarMonth = historyCalendarMonth.plusMonths(amount);
        int day = Math.min(historySelectedDate.getDayOfMonth(), historyCalendarMonth.lengthOfMonth());
        historySelectedDate = historyCalendarMonth.atDay(day);
        renderHistoryCalendar(card);
    }

    private GridLayout buildCalendar(YearMonth month, LocalDate selectedDate,
                                     LinearLayout card, boolean interactive, List<Habit> calendarHabits,
                                     boolean includeCycleFootprints) {
        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(7);
        String[] weekdays = {"一", "二", "三", "四", "五", "六", "日"};
        for (String weekday : weekdays) grid.addView(calendarCell(weekday, false, false, false));
        int leading = month.atDay(1).getDayOfWeek().getValue() - 1;
        for (int i = 0; i < leading; i++) grid.addView(calendarCell("", false, false, false));
        for (int day = 1; day <= month.lengthOfMonth(); day++) {
            LocalDate date = month.atDay(day);
            boolean hasFootprint = hasCalendarFootprint(date, calendarHabits, includeCycleFootprints);
            View cell = calendarCell(String.valueOf(day), hasFootprint,
                    date.equals(LocalDate.now()), date.equals(selectedDate));
            if (interactive && card != null) {
                cell.setOnClickListener(v -> {
                    historySelectedDate = date;
                    renderHistoryCalendar(card);
                });
            }
            grid.addView(cell);
        }
        return grid;
    }

    private View calendarCell(String value, boolean active, boolean today, boolean selected) {
        boolean selectedToday = selected && today;
        int color = selectedToday ? Color.WHITE : selected || active || today ? GREEN : MUTED;
        TextView cell = text(value, 12, color, selected || active || today);
        cell.setGravity(Gravity.CENTER);
        if (selectedToday) cell.setBackground(rounded(GREEN, 99));
        else if (selected) cell.setBackground(outlinedRounded(
                active ? SOFT_GREEN : Color.TRANSPARENT, 99, GREEN, 2));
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

    private View selectedHistoryDaySummary(LocalDate selectedDate, List<Habit> calendarHabits,
                                           boolean includeCycleFootprints) {
        LinearLayout summary = card(Color.rgb(246, 247, 241));
        summary.setPadding(dp(13), dp(11), dp(13), dp(11));
        String title = selectedDate.equals(LocalDate.now()) ? "今天"
                : selectedDate.format(DateTimeFormatter.ofPattern("yyyy年M月d日", Locale.CHINA));
        summary.addView(text(title, 14, TEXT, true));
        List<String> events = historyEventsOn(selectedDate, calendarHabits, includeCycleFootprints);
        String habitText = events.isEmpty() ? "当天没有习惯足迹" : String.join("\n", events);
        add(summary, text(habitText,
                12, events.isEmpty() ? MUTED : GREEN, false), -1, -2, 0, 5, 0, 0);
        return summary;
    }

    private List<String> historyEventsOn(LocalDate date, List<Habit> calendarHabits, boolean includeCycleFootprints) {
        List<String> events = new ArrayList<>();
        String raw = date.toString();
        for (Habit habit : calendarHabits) {
            int count = 0;
            for (String actionDate : habit.wateringDates) if (raw.equals(actionDate)) count++;
            if (count > 0) {
                String action = habit.mode == Habit.Mode.DESERT ? "记录浇水" : "完成浇水";
                events.add(habit.name + " · " + action + (count > 1 ? " ×" + count : ""));
            }
            if (includeCycleFootprints) {
                for (CycleFootprint footprint : habit.cycleFootprintsOn(date)) {
                    String description = habit.name + " · " + footprint.result.label;
                    if (!footprint.start.equals(footprint.through)) {
                        description += " · " + shortDate(footprint.start) + " 至 " + shortDate(footprint.through);
                    }
                    events.add(description);
                }
            }
        }
        return events;
    }

    private List<Habit> trackedHistoryHabits() {
        Set<String> ids = store.trackedHabitIds();
        List<Habit> tracked = new ArrayList<>();
        for (Habit habit : habits) if (ids.contains(habit.id)) tracked.add(habit);
        return tracked;
    }

    private void showHistoryHabitPicker() {
        Dialog dialog = new Dialog(this);
        dialog.setCancelable(true);
        dialog.setCanceledOnTouchOutside(true);
        LinearLayout panel = card(FOREST_SECTION_BG);
        panel.setPadding(dp(18), dp(19), dp(18), dp(16));
        TextView title = text("追踪习惯", 20, TEXT, true);
        title.setGravity(Gravity.CENTER);
        panel.addView(title, new LinearLayout.LayoutParams(-1, -2));

        ScrollView scroll = new ScrollView(this) {
            @Override
            protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                int maxHeight = getResources().getDisplayMetrics().heightPixels * 48 / 100;
                int mode = MeasureSpec.getMode(heightMeasureSpec);
                int height = mode == MeasureSpec.UNSPECIFIED ? maxHeight
                        : Math.min(maxHeight, MeasureSpec.getSize(heightMeasureSpec));
                super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(height, MeasureSpec.AT_MOST));
            }
        };
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout options = new LinearLayout(this);
        options.setOrientation(LinearLayout.VERTICAL);
        options.setClipChildren(false);
        scroll.addView(options, new ScrollView.LayoutParams(-1, -2));

        Set<String> selectedIds = new HashSet<>();
        for (Habit tracked : trackedHistoryHabits()) selectedIds.add(tracked.id);
        Runnable applySelection = () -> {
            for (int i = 0; i < options.getChildCount(); i++) {
                View option = options.getChildAt(i);
                Object id = option.getTag();
                option.setSelected(id == null ? selectedIds.isEmpty() : selectedIds.contains(id));
            }
            store.trackHabits(selectedIds);
            if (page == Page.HISTORY && historyMonthViewport != null
                    && historyMonthViewport.getParent() instanceof LinearLayout) {
                renderHistoryCalendar((LinearLayout) historyMonthViewport.getParent());
            }
        };
        View.OnClickListener clearSelection = v -> {
            if (selectedIds.isEmpty()) return;
            selectedIds.clear();
            applySelection.run();
        };
        View all = historyHabitOption(null, selectedIds.isEmpty());
        all.setOnClickListener(clearSelection);
        add(options, all, -1, -2, 0, 0, 0, 0);
        View firstSelected = null;
        for (Habit habit : habits) {
            boolean selected = selectedIds.contains(habit.id);
            View option = historyHabitOption(habit, selected);
            option.setTag(habit.id);
            option.setOnClickListener(v -> {
                if (!selectedIds.remove(habit.id)) selectedIds.add(habit.id);
                applySelection.run();
            });
            add(options, option, -1, -2, 0, 7, 0, 0);
            if (firstSelected == null && selected) firstSelected = option;
        }
        if (firstSelected != null) {
            View firstTrackedOption = firstSelected;
            scroll.post(() -> scroll.scrollTo(0, Math.max(0, firstTrackedOption.getTop() - dp(8))));
        }
        add(panel, scroll, -1, -2, 0, 14, 0, 0);
        LinearLayout actions = new LinearLayout(this);
        Button clear = styledButton("清空", GREEN, SOFT_GREEN);
        clear.setOnClickListener(clearSelection);
        Button done = primaryButton("完成");
        done.setOnClickListener(v -> dialog.dismiss());
        actions.addView(clear, weightedWithMargins(0, 0, 5, 0));
        actions.addView(done, weightedWithMargins(5, 0, 0, 0));
        add(panel, actions, -1, dp(48), 0, 14, 0, 0);
        dialog.setContentView(panel);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            window.setDimAmount(.36f);
        }
        dialog.show();
        if (window != null) {
            int width = Math.min(dp(360), getResources().getDisplayMetrics().widthPixels - dp(44));
            window.setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT);
            window.setGravity(Gravity.CENTER);
        }
    }

    private View historyHabitOption(Habit habit, boolean selected) {
        boolean desert = habit != null && habit.mode == Habit.Mode.DESERT;
        int accent = desert ? DESERT_SECTION_TEXT : GREEN;
        int background = desert ? DESERT_SECTION_ACCENT : SOFT_GREEN;
        int border = desert ? DESERT_SECTION_BORDER : FOREST_SECTION_BORDER;
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(60));
        row.setPadding(dp(10), dp(8), dp(12), dp(8));
        row.setBackground(historyOptionStates(outlinedRounded(background, 16, accent, 2),
                outlinedRounded(SURFACE, 16, border, 1)));
        row.setFocusable(true);
        addTodayPressFeedback(row);

        ImageView icon = new ImageView(this);
        int iconRes = habit == null ? R.drawable.nav_history_icon
                : desert ? R.drawable.garden_desert_icon : R.drawable.garden_forest_icon;
        icon.setImageResource(iconRes);
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        icon.setBackground(historyOptionStates(rounded(SURFACE, 12), rounded(background, 12)));
        icon.setPadding(dp(4), dp(4), dp(4), dp(4));
        icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(icon, new LinearLayout.LayoutParams(dp(40), dp(40)));

        LinearLayout labels = new LinearLayout(this);
        labels.setOrientation(LinearLayout.VERTICAL);
        TextView name = text(habit == null ? "全部习惯" : habit.name, 15, TEXT, true);
        name.setMaxLines(2);
        name.setEllipsize(TextUtils.TruncateAt.END);
        labels.addView(name);
        if (habit != null) labels.addView(text(desert ? "沙漠" : "森林", 12, accent, false));
        LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(0, -2, 1);
        labelParams.setMargins(dp(10), 0, dp(8), 0);
        row.addView(labels, labelParams);

        TextView check = text("✓", 15, Color.WHITE, true);
        check.setGravity(Gravity.CENTER);
        check.setTextColor(new ColorStateList(
                new int[][]{new int[]{android.R.attr.state_selected}, new int[]{}},
                new int[]{Color.WHITE, Color.TRANSPARENT}));
        check.setBackground(historyOptionStates(rounded(accent, 99), new ColorDrawable(Color.TRANSPARENT)));
        check.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(check, new LinearLayout.LayoutParams(dp(24), dp(24)));
        row.setSelected(selected);
        return row;
    }

    private StateListDrawable historyOptionStates(Drawable selected, Drawable normal) {
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_selected}, selected);
        states.addState(new int[]{}, normal);
        return states;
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

        LinearLayout wheels = new LinearLayout(this);
        wheels.setGravity(Gravity.CENTER);
        WheelPickerView year = wheelPicker(1970, 2100,
                historyCalendarMonth.getYear(), false);
        WheelPickerView month = wheelPicker(1, 12,
                historyCalendarMonth.getMonthValue(), true);
        year.setFormatter(value -> value + "年");
        month.setFormatter(value -> value + "月");
        year.setContentDescription("选择年份");
        month.setContentDescription("选择月份");
        wheels.addView(year, new LinearLayout.LayoutParams(0, dp(138), 1));
        wheels.addView(month, new LinearLayout.LayoutParams(0, dp(138), 1));
        add(panel, wheels, -1, dp(138), 0, 12, 0, 0);

        LinearLayout actions = new LinearLayout(this);
        Button cancel = cancelButton();
        Button confirm = primaryButton("跳转");
        cancel.setOnClickListener(v -> dialog.dismiss());
        confirm.setOnClickListener(v -> {
            int selectedYear = year.getValue();
            int selectedMonth = month.getValue();
            historyCalendarMonth = YearMonth.of(selectedYear, selectedMonth);
            int selectedDay = Math.min(historySelectedDate.getDayOfMonth(), historyCalendarMonth.lengthOfMonth());
            historySelectedDate = historyCalendarMonth.atDay(selectedDay);
            dialog.dismiss();
            renderHistoryCalendar(card);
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

    private boolean hasCalendarFootprint(LocalDate date, List<Habit> calendarHabits,
                                         boolean includeCycleFootprints) {
        String raw = date.toString();
        for (Habit habit : calendarHabits) {
            if (habit.wateringDates.contains(raw)
                    || (includeCycleFootprints && !habit.cycleFootprintsOn(date).isEmpty())) return true;
        }
        return false;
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

    private View infoRow(int iconRes, String title, String detail) {
        LinearLayout row = card(SURFACE);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(14), dp(13), dp(14), dp(13));
        ImageView iconView = new ImageView(this);
        iconView.setImageResource(iconRes);
        iconView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iconView.setPadding(dp(2), dp(2), dp(2), dp(2));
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
        scroll.setBackgroundColor(Color.TRANSPARENT);
        ScrollableBackgroundLayout background = new ScrollableBackgroundLayout(this);
        LinearLayout foreground = new LinearLayout(this);
        foreground.setOrientation(LinearLayout.VERTICAL);
        foreground.addView(content, new LinearLayout.LayoutParams(-1, -2));
        View footerSpace = new View(this);
        footerSpace.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        foreground.addView(footerSpace, new LinearLayout.LayoutParams(-1, dp(112)));
        background.addView(foreground, new FrameLayout.LayoutParams(-1, -2));
        scroll.addView(background, new ScrollView.LayoutParams(-1, -2));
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

    private void styleTemplateChoices(Button[] choices, int selected) {
        for (int i = 0; i < choices.length; i++) {
            Button choice = choices[i];
            if (choice == null) continue;
            boolean active = i == selected;
            choice.setTextColor(active ? Color.WHITE : GREEN);
            choice.setBackground(rounded(active ? GREEN : SOFT_GREEN, 99));
            choice.setAlpha(1f);
        }
    }

    private Button iconButton(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextSize(21);
        button.setTextColor(Color.WHITE);
        button.setGravity(Gravity.CENTER);
        button.setPadding(0, 0, 0, 0);
        button.setStateListAnimator(null);
        button.setBackground(rounded(GREEN, 99));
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
    private Button secondaryButton(String label) { return styledButton(label, Color.WHITE, GREEN); }
    private Button dangerButton(String label) { return styledButton(label, Color.WHITE, DANGER); }
    private Button cancelButton() { return styledButton("取消", GREEN, SOFT_GREEN); }

    private Button styledButton(String label, int foreground, int background) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextSize(14);
        applyButtonPalette(button, foreground, background, 14);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setAllCaps(false);
        button.setGravity(Gravity.CENTER);
        button.setStateListAnimator(null);
        addTodayPressFeedback(button);
        return button;
    }

    private void applyButtonPalette(Button button, int foreground, int background, int radiusDp) {
        button.setTextColor(new ColorStateList(
                new int[][]{new int[]{-android.R.attr.state_enabled}, new int[]{}},
                new int[]{DISABLED_BUTTON_TEXT, foreground}));
        StateListDrawable backgrounds = new StateListDrawable();
        backgrounds.addState(new int[]{-android.R.attr.state_enabled}, rounded(DISABLED_BUTTON, radiusDp));
        backgrounds.addState(new int[]{}, rounded(background, radiusDp));
        button.setBackground(backgrounds);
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
