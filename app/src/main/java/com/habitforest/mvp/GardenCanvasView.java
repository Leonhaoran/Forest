package com.habitforest.mvp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.widget.FrameLayout;

/** A quiet two-row garden backdrop used behind the individually clickable trees. */
final class GardenCanvasView extends FrameLayout {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();
    private final boolean desert;

    GardenCanvasView(Context context, Habit.Mode mode) {
        super(context);
        desert = mode == Habit.Mode.DESERT;
        setWillNotDraw(false);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float width = getWidth();
        float height = getHeight();

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(desert ? Color.rgb(251, 241, 216) : Color.rgb(235, 243, 229));
        canvas.drawRoundRect(0, 0, width, height, dp(18), dp(18), paint);

        paint.setColor(desert ? Color.rgb(239, 211, 154) : Color.rgb(215, 232, 204));
        oval.set(-dp(35), dp(94), width + dp(50), height + dp(78));
        canvas.drawOval(oval, paint);
        paint.setColor(desert ? Color.rgb(226, 190, 119) : Color.rgb(203, 224, 190));
        oval.set(-dp(60), dp(178), width + dp(72), height + dp(88));
        canvas.drawOval(oval, paint);

        drawStone(canvas, dp(36), height - dp(35), 10, 5);
        drawStone(canvas, width * .47f, height - dp(24), 13, 6);
        drawStone(canvas, width - dp(48), height - dp(48), 9, 5);
        for (int i = 0; i < Math.max(3, (int) (width / dp(135))); i++) {
            float x = dp(66) + i * dp(129);
            float y = height - dp(34 + (i % 2) * 18);
            if (desert) drawDryGrass(canvas, x, y);
            else drawFlower(canvas, x, y, i % 2 == 0
                        ? Color.rgb(244, 193, 145) : Color.rgb(224, 177, 197));
        }
    }

    private void drawStone(Canvas canvas, float x, float y, int widthDp, int heightDp) {
        paint.setColor(desert ? Color.rgb(174, 145, 103) : Color.rgb(173, 183, 164));
        oval.set(x - dp(widthDp), y - dp(heightDp), x + dp(widthDp), y + dp(heightDp));
        canvas.drawOval(oval, paint);
    }

    private void drawDryGrass(Canvas canvas, float x, float y) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(1.4f));
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setColor(Color.rgb(151, 119, 62));
        canvas.drawLine(x, y, x, y - dp(10), paint);
        canvas.drawLine(x, y - dp(4), x - dp(6), y - dp(9), paint);
        canvas.drawLine(x, y - dp(4), x + dp(6), y - dp(10), paint);
        paint.setStyle(Paint.Style.FILL);
    }

    private void drawFlower(Canvas canvas, float x, float y, int color) {
        paint.setStrokeWidth(dp(1));
        paint.setColor(Color.rgb(116, 158, 96));
        canvas.drawLine(x, y, x, y - dp(9), paint);
        paint.setColor(color);
        canvas.drawCircle(x - dp(2), y - dp(10), dp(2), paint);
        canvas.drawCircle(x + dp(2), y - dp(10), dp(2), paint);
        canvas.drawCircle(x, y - dp(13), dp(2), paint);
        paint.setColor(Color.rgb(235, 190, 79));
        canvas.drawCircle(x, y - dp(11), dp(1.4f), paint);
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }
}
