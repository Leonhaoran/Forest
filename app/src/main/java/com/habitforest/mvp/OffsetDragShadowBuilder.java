package com.habitforest.mvp;

import android.graphics.Canvas;
import android.graphics.Point;
import android.view.View;

final class OffsetDragShadowBuilder extends View.DragShadowBuilder {
    private final View source;
    private final float grabX;
    private final float grabY;
    private final float scale;

    OffsetDragShadowBuilder(View source, float grabX, float grabY, float scale) {
        super(source);
        this.source = source;
        this.grabX = grabX;
        this.grabY = grabY;
        this.scale = scale;
    }

    @Override
    public void onProvideShadowMetrics(Point size, Point touch) {
        int width = Math.max(1, source.getWidth());
        int height = Math.max(1, source.getHeight());
        size.set(width, height);
        touch.set(clamp(Math.round(grabX), 0, width), clamp(Math.round(grabY), 0, height));
    }

    @Override
    public void onDrawShadow(Canvas canvas) {
        float centerX = source.getWidth() / 2f;
        float centerY = source.getHeight() / 2f;
        canvas.save();
        canvas.scale(scale, scale, centerX, centerY);
        source.draw(canvas);
        canvas.restore();
    }

    private int clamp(int value, int minimum, int maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }
}
