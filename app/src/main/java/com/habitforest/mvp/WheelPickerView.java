package com.habitforest.mvp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.OverScroller;

import java.util.Locale;

final class WheelPickerView extends View {
    interface Formatter { String format(int value); }
    interface OnValueChangeListener {
        void onValueChanged(WheelPickerView picker, int oldValue, int newValue);
    }

    private static final int GREEN = Color.rgb(43, 100, 70);
    private static final int FADED = Color.rgb(164, 169, 164);
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final OverScroller scroller;
    private final int minimumFlingVelocity;
    private final int maximumFlingVelocity;
    private int minValue;
    private int maxValue;
    private int value;
    private boolean wrap;
    private float itemHeight;
    private float scrollPosition;
    private float lastTouchY;
    private VelocityTracker velocityTracker;
    private boolean needsSnap;
    private Formatter formatter = number -> String.format(Locale.CHINA, "%d", number);
    private OnValueChangeListener listener;

    WheelPickerView(Context context) {
        super(context);
        scroller = new OverScroller(context);
        scroller.setFriction(.0105f);
        ViewConfiguration configuration = ViewConfiguration.get(context);
        minimumFlingVelocity = configuration.getScaledMinimumFlingVelocity();
        maximumFlingVelocity = configuration.getScaledMaximumFlingVelocity();
        itemHeight = dp(42);
        paint.setTextAlign(Paint.Align.CENTER);
        setClickable(true);
        setFocusable(true);
    }

    void configure(int min, int max, int initial, boolean shouldWrap) {
        minValue = min;
        maxValue = Math.max(min, max);
        wrap = shouldWrap;
        value = clamp(initial);
        scrollPosition = (value - minValue) * itemHeight;
        invalidate();
    }

    void setFormatter(Formatter formatter) {
        this.formatter = formatter == null ? number -> String.valueOf(number) : formatter;
        invalidate();
    }

    void setOnValueChangedListener(OnValueChangeListener listener) { this.listener = listener; }
    int getValue() { return value; }

    void setValue(int newValue) {
        int safe = clamp(newValue);
        scroller.forceFinished(true);
        needsSnap = false;
        scrollPosition = (safe - minValue) * itemHeight;
        updateSelectedValue();
        invalidate();
    }

    void setMaxValue(int max) {
        int oldValue = value;
        maxValue = Math.max(minValue, max);
        value = clamp(value);
        scrollPosition = (value - minValue) * itemHeight;
        if (oldValue != value && listener != null) listener.onValueChanged(this, oldValue, value);
        invalidate();
    }

    @Override protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        float logicalPosition = itemHeight <= 0f ? value - minValue : scrollPosition / itemHeight;
        itemHeight = Math.max(dp(36), height / 3f);
        scrollPosition = logicalPosition * itemHeight;
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (getWidth() == 0 || getHeight() == 0) return;
        float logical = scrollPosition / itemHeight;
        int centerIndex = Math.round(logical);
        float centerY = getHeight() / 2f;
        for (int index = centerIndex - 3; index <= centerIndex + 3; index++) {
            if (!wrap && (index < 0 || index >= range())) continue;
            float rowY = centerY + (index - logical) * itemHeight;
            float distance = Math.abs(rowY - centerY) / itemHeight;
            if (distance > 2.65f) continue;
            float selectedAmount = Math.max(0f, 1f - distance);
            paint.setColor(blend(FADED, GREEN, selectedAmount));
            paint.setTextSize(sp(16f + 5f * selectedAmount));
            paint.setTypeface(selectedAmount > .52f ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            paint.setAlpha(Math.round(255f * Math.max(.16f, 1f - distance * .31f)));
            Paint.FontMetrics metrics = paint.getFontMetrics();
            float baseline = rowY - (metrics.ascent + metrics.descent) / 2f;
            canvas.drawText(formatter.format(valueForIndex(index)), getWidth() / 2f, baseline, paint);
        }
        paint.setAlpha(255);
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                getParent().requestDisallowInterceptTouchEvent(true);
                if (!scroller.isFinished()) {
                    scroller.computeScrollOffset();
                    scrollPosition = scroller.getCurrY();
                    scroller.forceFinished(true);
                }
                needsSnap = false;
                lastTouchY = event.getY();
                obtainVelocityTracker();
                velocityTracker.addMovement(event);
                return true;
            case MotionEvent.ACTION_MOVE:
                velocityTracker.addMovement(event);
                float currentY = event.getY();
                float delta = lastTouchY - currentY;
                lastTouchY = currentY;
                moveBy(delta);
                return true;
            case MotionEvent.ACTION_UP:
                velocityTracker.addMovement(event);
                velocityTracker.computeCurrentVelocity(1000, maximumFlingVelocity);
                float velocity = -velocityTracker.getYVelocity();
                recycleVelocityTracker();
                getParent().requestDisallowInterceptTouchEvent(false);
                if (Math.abs(velocity) > minimumFlingVelocity * 2.2f) startFling(velocity);
                else startSnap();
                performClick();
                return true;
            case MotionEvent.ACTION_CANCEL:
                recycleVelocityTracker();
                getParent().requestDisallowInterceptTouchEvent(false);
                startSnap();
                return true;
            default:
                return super.onTouchEvent(event);
        }
    }

    @Override public boolean performClick() {
        super.performClick();
        return true;
    }

    private void moveBy(float pixels) {
        float target = scrollPosition + pixels;
        if (!wrap) {
            float minimum = 0f;
            float maximum = (range() - 1) * itemHeight;
            if (target < minimum) target = minimum + (target - minimum) * .22f;
            if (target > maximum) target = maximum + (target - maximum) * .22f;
        }
        scrollPosition = target;
        updateSelectedValue();
        invalidate();
    }

    private void startFling(float velocity) {
        int minimum = wrap ? -1_000_000_000 : 0;
        int maximum = wrap ? 1_000_000_000 : Math.round((range() - 1) * itemHeight);
        needsSnap = true;
        scroller.fling(0, Math.round(scrollPosition), 0, Math.round(velocity),
                0, 0, minimum, maximum, 0, wrap ? 0 : Math.round(itemHeight * .45f));
        postInvalidateOnAnimation();
    }

    private void startSnap() {
        float target = Math.round(scrollPosition / itemHeight) * itemHeight;
        if (!wrap) target = Math.max(0f, Math.min((range() - 1) * itemHeight, target));
        int distance = Math.round(target - scrollPosition);
        needsSnap = false;
        if (Math.abs(distance) <= 1) {
            scrollPosition = target;
            updateSelectedValue();
            invalidate();
            return;
        }
        scroller.startScroll(0, Math.round(scrollPosition), 0, distance, 170);
        postInvalidateOnAnimation();
    }

    @Override public void computeScroll() {
        if (scroller.computeScrollOffset()) {
            scrollPosition = scroller.getCurrY();
            updateSelectedValue();
            invalidate();
            postInvalidateOnAnimation();
            return;
        }
        if (needsSnap) startSnap();
    }

    private void updateSelectedValue() {
        int newValue = valueForIndex(Math.round(scrollPosition / itemHeight));
        if (newValue == value) return;
        int oldValue = value;
        value = newValue;
        if (listener != null) listener.onValueChanged(this, oldValue, value);
    }

    private int valueForIndex(int index) {
        if (wrap) return minValue + Math.floorMod(index, range());
        return minValue + Math.max(0, Math.min(range() - 1, index));
    }

    private int range() { return maxValue - minValue + 1; }
    private int clamp(int candidate) { return Math.max(minValue, Math.min(maxValue, candidate)); }

    private void obtainVelocityTracker() {
        recycleVelocityTracker();
        velocityTracker = VelocityTracker.obtain();
    }

    private void recycleVelocityTracker() {
        if (velocityTracker == null) return;
        velocityTracker.recycle();
        velocityTracker = null;
    }

    private int blend(int from, int to, float amount) {
        int red = Math.round(Color.red(from) + (Color.red(to) - Color.red(from)) * amount);
        int green = Math.round(Color.green(from) + (Color.green(to) - Color.green(from)) * amount);
        int blue = Math.round(Color.blue(from) + (Color.blue(to) - Color.blue(from)) * amount);
        return Color.rgb(red, green, blue);
    }

    private float dp(float value) { return value * getResources().getDisplayMetrics().density; }
    private float sp(float value) { return value * getResources().getDisplayMetrics().scaledDensity; }
}
