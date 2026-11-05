package com.habitforest.mvp;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;
import android.view.animation.PathInterpolator;

/** Compact ring that visualizes progress inside the current schedule period. */
final class CycleProgressView extends View {
    private static final int GREEN = Color.rgb(43, 100, 70);
    private static final int WARM = Color.rgb(198, 126, 34);
    private static final int TRACK = Color.rgb(231, 235, 227);
    private static final int TEXT = Color.rgb(38, 58, 46);
    private static final int MUTED = Color.rgb(110, 119, 110);

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF arc = new RectF();
    private float displayedFraction;
    private int current;
    private int target = 1;
    private boolean warm;
    private String centerText;
    private String caption = "次";
    private ValueAnimator animator;

    CycleProgressView(Context context, int current, int target, boolean warm) {
        super(context);
        setProgress(current, target, warm, false);
    }

    void setProgress(int current, int target, boolean warm, boolean animate) {
        int safeTarget = Math.max(1, target);
        int safeCurrent = Math.max(0, Math.min(current, safeTarget));
        float nextFraction = safeCurrent / (float) safeTarget;
        if (animator != null) animator.cancel();
        this.current = safeCurrent;
        this.target = safeTarget;
        this.warm = warm;
        if (!animate) {
            displayedFraction = nextFraction;
            invalidate();
            return;
        }
        animator = ValueAnimator.ofFloat(displayedFraction, nextFraction);
        animator.setDuration(360);
        animator.setInterpolator(new PathInterpolator(.20f, 0f, 0f, 1f));
        animator.addUpdateListener(value -> {
            displayedFraction = (Float) value.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    void setCenterLabel(String centerText, String caption) {
        this.centerText = centerText;
        this.caption = caption == null ? "" : caption;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float stroke = dp(8);
        float inset = stroke / 2f + dp(2);
        arc.set(inset, inset, getWidth() - inset, getHeight() - inset);

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(stroke);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setColor(TRACK);
        canvas.drawArc(arc, 0, 360, false, paint);
        paint.setColor(warm && current < target ? WARM : GREEN);
        canvas.drawArc(arc, -90, 360f * displayedFraction, false, paint);

        paint.setStyle(Paint.Style.FILL);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTypeface(android.graphics.Typeface.create("sans", android.graphics.Typeface.BOLD));
        paint.setTextSize(dp(17));
        paint.setColor(TEXT);
        canvas.drawText(centerText == null ? current + " / " + target : centerText,
                getWidth() / 2f, getHeight() / 2f + dp(2), paint);

        paint.setTypeface(android.graphics.Typeface.create("sans", android.graphics.Typeface.NORMAL));
        paint.setTextSize(dp(10));
        paint.setColor(MUTED);
        canvas.drawText(caption, getWidth() / 2f, getHeight() / 2f + dp(18), paint);
    }

    private float dp(int value) {
        return value * getResources().getDisplayMetrics().density;
    }
}
