package com.habitforest.mvp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.View;

final class GardenDragHandleView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    GardenDragHandleView(Context context) {
        super(context);
        paint.setColor(Color.rgb(98, 121, 103));
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(dp(2));
        setClickable(true);
        setFocusable(true);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float centerX = getWidth() / 2f;
        float centerY = getHeight() / 2f;
        float halfWidth = dp(6);
        float gap = dp(4.5f);
        for (int row = -1; row <= 1; row++) {
            float y = centerY + row * gap;
            canvas.drawLine(centerX - halfWidth, y, centerX + halfWidth, y, paint);
        }
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }
}
