package com.habitforest.mvp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

final class SectionChevronView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private boolean collapsed;

    SectionChevronView(Context context, boolean collapsed) {
        super(context);
        this.collapsed = collapsed;
        paint.setColor(Color.rgb(43, 100, 70));
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(2f));
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        setBackgroundColor(Color.TRANSPARENT);
        setRotation(collapsed ? 0f : 180f);
        setContentDescription(collapsed ? "展开" : "收起");
    }

    void setCollapsed(boolean collapsed) {
        this.collapsed = collapsed;
        animate().rotation(collapsed ? 0f : 180f).setDuration(210L).start();
        setContentDescription(collapsed ? "展开" : "收起");
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float centerX = getWidth() / 2f;
        float centerY = getHeight() / 2f;
        float horizontal = dp(5.5f);
        float vertical = dp(3.4f);
        path.reset();
        path.moveTo(centerX - horizontal, centerY - vertical);
        path.lineTo(centerX, centerY + vertical);
        path.lineTo(centerX + horizontal, centerY - vertical);
        canvas.drawPath(path, paint);
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }
}
