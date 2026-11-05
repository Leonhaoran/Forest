package com.habitforest.mvp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

final class CalendarChevronView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final boolean pointsRight;

    CalendarChevronView(Context context, boolean pointsRight) {
        super(context);
        this.pointsRight = pointsRight;
        paint.setColor(Color.rgb(43, 100, 70));
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(2.25f));
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        setClickable(true);
        setFocusable(true);
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float centerX = getWidth() / 2f;
        float centerY = getHeight() / 2f;
        float horizontal = dp(3.6f);
        float vertical = dp(6.2f);
        path.reset();
        if (pointsRight) {
            path.moveTo(centerX - horizontal, centerY - vertical);
            path.lineTo(centerX + horizontal, centerY);
            path.lineTo(centerX - horizontal, centerY + vertical);
        } else {
            path.moveTo(centerX + horizontal, centerY - vertical);
            path.lineTo(centerX - horizontal, centerY);
            path.lineTo(centerX + horizontal, centerY + vertical);
        }
        canvas.drawPath(path, paint);
    }

    @Override public boolean performClick() {
        super.performClick();
        return true;
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }
}
