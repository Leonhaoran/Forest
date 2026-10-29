package com.habitforest.mvp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

final class TreeView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Habit habit;

    TreeView(Context context, Habit habit) {
        super(context);
        this.habit = habit;
        setMinimumHeight(dp(190));
    }

    void setHabit(Habit habit) {
        this.habit = habit;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        float cx = w / 2f;
        float ground = h - dp(22);
        int stage = habit.stage();
        Habit.Health health = habit.health();

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.rgb(224, 211, 180));
        canvas.drawOval(cx - dp(74), ground - dp(8), cx + dp(74), ground + dp(10), paint);

        if (stage == 0) {
            paint.setColor(health == Habit.Health.WITHERED ? Color.rgb(135, 104, 75) : Color.rgb(116, 78, 49));
            canvas.drawOval(cx - dp(18), ground - dp(18), cx + dp(18), ground + dp(2), paint);
            return;
        }

        float trunkHeight = dp(40 + stage * 16);
        float top = ground - trunkHeight;
        int trunkColor = health == Habit.Health.WITHERED ? Color.rgb(118, 93, 72) : Color.rgb(126, 82, 49);
        paint.setColor(trunkColor);
        paint.setStrokeWidth(dp(stage < 3 ? 7 : 12));
        paint.setStrokeCap(Paint.Cap.ROUND);
        canvas.drawLine(cx, ground, cx, top, paint);

        if (stage >= 2) {
            paint.setStrokeWidth(dp(stage < 4 ? 5 : 7));
            canvas.drawLine(cx, top + trunkHeight * .45f, cx - dp(34 + stage * 3), top + dp(18), paint);
            canvas.drawLine(cx, top + trunkHeight * .38f, cx + dp(34 + stage * 3), top + dp(8), paint);
        }
        if (stage >= 4) {
            canvas.drawLine(cx, top + trunkHeight * .68f, cx - dp(48), top + trunkHeight * .48f, paint);
            canvas.drawLine(cx, top + trunkHeight * .62f, cx + dp(50), top + trunkHeight * .40f, paint);
        }

        int leafColor = leafColor(health);
        paint.setColor(leafColor);
        float droop = health == Habit.Health.THIRSTY ? dp(8) : health == Habit.Health.DORMANT ? dp(14) : 0;
        drawLeaf(canvas, cx, top + droop, dp(29 + stage * 2));
        drawLeaf(canvas, cx - dp(38), top + dp(22) + droop, dp(24 + stage));
        drawLeaf(canvas, cx + dp(38), top + dp(15) + droop, dp(25 + stage));
        if (stage >= 3) {
            drawLeaf(canvas, cx - dp(58), top + dp(52) + droop, dp(27));
            drawLeaf(canvas, cx + dp(59), top + dp(48) + droop, dp(28));
            drawLeaf(canvas, cx, top + dp(46) + droop, dp(32));
        }
        if (stage >= 5 && health != Habit.Health.WITHERED) {
            paint.setColor(Color.rgb(239, 168, 151));
            canvas.drawCircle(cx - dp(43), top + dp(15), dp(7), paint);
            canvas.drawCircle(cx + dp(39), top + dp(6), dp(7), paint);
            canvas.drawCircle(cx + dp(5), top + dp(39), dp(7), paint);
        }
        if (health == Habit.Health.RECOVERING) drawRecoverySpark(canvas, cx, top);
    }

    private void drawLeaf(Canvas canvas, float x, float y, float radius) {
        Path path = new Path();
        path.moveTo(x, y - radius);
        path.cubicTo(x + radius, y - radius, x + radius, y + radius * .55f, x, y + radius);
        path.cubicTo(x - radius, y + radius * .55f, x - radius, y - radius, x, y - radius);
        canvas.drawPath(path, paint);
    }

    private void drawRecoverySpark(Canvas canvas, float cx, float top) {
        paint.setColor(Color.rgb(244, 190, 74));
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(3));
        canvas.drawCircle(cx + dp(70), top + dp(8), dp(10), paint);
        canvas.drawLine(cx + dp(70), top - dp(10), cx + dp(70), top - dp(18), paint);
        canvas.drawLine(cx + dp(88), top + dp(8), cx + dp(96), top + dp(8), paint);
        paint.setStyle(Paint.Style.FILL);
    }

    private int leafColor(Habit.Health health) {
        switch (health) {
            case THIRSTY: return Color.rgb(143, 156, 86);
            case DORMANT: return Color.rgb(155, 133, 91);
            case WITHERED: return Color.rgb(137, 105, 76);
            case RECOVERING: return Color.rgb(92, 157, 103);
            case NEW: return Color.rgb(98, 158, 111);
            default: return Color.rgb(55, 132, 82);
        }
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + .5f);
    }
}
