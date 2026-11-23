package com.habitforest.mvp;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.widget.FrameLayout;

final class ScrollableBackgroundLayout extends FrameLayout {
    private static final int TOP_SLICE_HEIGHT = 700;
    private static final int BOTTOM_SLICE_START = 1750;
    private static final int BACKGROUND_COLOR = Color.rgb(245, 241, 232);

    private final Bitmap illustration;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

    ScrollableBackgroundLayout(Context context) {
        super(context);
        Drawable drawable = context.getDrawable(R.drawable.app_background);
        illustration = drawable instanceof BitmapDrawable
                ? ((BitmapDrawable) drawable).getBitmap() : null;
        setWillNotDraw(false);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawColor(BACKGROUND_COLOR);
        if (illustration == null || illustration.getWidth() == 0 || getWidth() == 0) return;

        float scale = getWidth() / (float) illustration.getWidth();
        int topSourceHeight = Math.min(TOP_SLICE_HEIGHT, illustration.getHeight());
        int bottomSourceStart = Math.min(BOTTOM_SLICE_START, illustration.getHeight());
        int bottomSourceHeight = illustration.getHeight() - bottomSourceStart;
        int topHeight = Math.round(topSourceHeight * scale);
        int bottomHeight = Math.round(bottomSourceHeight * scale);

        if (topHeight + bottomHeight > getHeight()) {
            float fit = getHeight() / (float) (topHeight + bottomHeight);
            topHeight = Math.round(topHeight * fit);
            bottomHeight = getHeight() - topHeight;
        }

        Rect topSource = new Rect(0, 0, illustration.getWidth(), topSourceHeight);
        Rect topTarget = new Rect(0, 0, getWidth(), topHeight);
        canvas.drawBitmap(illustration, topSource, topTarget, paint);

        Rect bottomSource = new Rect(0, bottomSourceStart,
                illustration.getWidth(), illustration.getHeight());
        Rect bottomTarget = new Rect(0, getHeight() - bottomHeight,
                getWidth(), getHeight());
        canvas.drawBitmap(illustration, bottomSource, bottomTarget, paint);
    }
}
