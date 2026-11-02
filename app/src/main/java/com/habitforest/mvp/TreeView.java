package com.habitforest.mvp;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.SparseArray;
import android.view.View;

/**
 * Growth-stage renderer for the three illustrated species in the MVP.
 */
final class TreeView extends View {
    private static final int[][] TREE_STAGES = {
            {
                    R.drawable.oak_stage_1,
                    R.drawable.oak_stage_2,
                    R.drawable.oak_stage_3,
                    R.drawable.oak_stage_4,
                    R.drawable.oak_stage_5,
                    R.drawable.oak_stage_6
            },
            {
                    R.drawable.pine_stage_1,
                    R.drawable.pine_stage_2,
                    R.drawable.pine_stage_3,
                    R.drawable.pine_stage_4,
                    R.drawable.pine_stage_5,
                    R.drawable.pine_stage_6
            },
            {
                    R.drawable.palm_stage_1,
                    R.drawable.palm_stage_2,
                    R.drawable.palm_stage_3,
                    R.drawable.palm_stage_4,
                    R.drawable.palm_stage_5,
                    R.drawable.palm_stage_6
            }
    };
    private static final int[][] DESERT_STAGES = {
            {R.drawable.cactus_stage_1, R.drawable.cactus_stage_2, R.drawable.cactus_stage_3,
                    R.drawable.cactus_stage_4, R.drawable.cactus_stage_5, R.drawable.cactus_stage_6},
            {R.drawable.succulent_stage_1, R.drawable.succulent_stage_2, R.drawable.succulent_stage_3,
                    R.drawable.succulent_stage_4, R.drawable.succulent_stage_5, R.drawable.succulent_stage_6},
            {R.drawable.aloe_stage_1, R.drawable.aloe_stage_2, R.drawable.aloe_stage_3,
                    R.drawable.aloe_stage_4, R.drawable.aloe_stage_5, R.drawable.aloe_stage_6}
    };
    private static final SparseArray<Bitmap> TREE_BITMAPS = new SparseArray<>();
    private final Paint accentPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint imagePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private int species;
    private int stage;
    private Habit.Health health;
    private Habit.Mode mode = Habit.Mode.FOREST;

    TreeView(Context context, Habit habit) {
        super(context);
        setHabit(habit);
        setMinimumHeight(dp(150));
    }

    TreeView(Context context, int species, int stage, Habit.Health health) {
        this(context, species, stage, health, Habit.Mode.FOREST);
    }

    TreeView(Context context, int species, int stage, Habit.Health health, Habit.Mode mode) {
        super(context);
        setTree(species, stage, health, mode);
        setMinimumHeight(dp(150));
    }

    void setHabit(Habit habit) {
        setTree(habit.displaySpecies(), habit.stage(), habit.health(), habit.mode);
    }

    void setTree(int species, int stage, Habit.Health health) {
        setTree(species, stage, health, mode);
    }

    void setTree(int species, int stage, Habit.Health health, Habit.Mode mode) {
        this.species = species;
        this.stage = stage;
        this.health = health;
        this.mode = mode == null ? Habit.Mode.FOREST : mode;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float width = getWidth();
        float height = getHeight();
        float cx = width / 2f;
        float ground = height - dp(18);
        drawStage(canvas, cx, ground, width, height, species, stage, health);
    }

    private void drawStage(Canvas canvas, float cx, float ground, float width, float height,
                           int species, int stage, Habit.Health health) {
        Bitmap bitmap = stageBitmap(species, stage, mode);
        if (bitmap == null) return;

        float size = Math.min(width * .96f, height * .96f);
        float left = cx - size / 2f;
        float top = ground - size + dp(10);
        RectF destination = new RectF(left, top, left + size, top + size);

        imagePaint.setAlpha(alphaFor(health));
        if (health == Habit.Health.WITHERED) {
            ColorMatrix desaturate = new ColorMatrix();
            desaturate.setSaturation(.18f);
            imagePaint.setColorFilter(new ColorMatrixColorFilter(desaturate));
        } else {
            imagePaint.setColorFilter(null);
        }
        canvas.drawBitmap(bitmap, null, destination, imagePaint);
        imagePaint.setAlpha(255);
        imagePaint.setColorFilter(null);
        drawHealthCue(canvas, cx, ground, size, health);
    }

    private Bitmap stageBitmap(int species, int stage, Habit.Mode mode) {
        int[][] stages = mode == Habit.Mode.DESERT ? DESERT_STAGES : TREE_STAGES;
        int safeSpecies = Math.max(0, Math.min(stages.length - 1, species));
        int safeStage = Math.max(0, Math.min(stages[safeSpecies].length - 1, stage));
        int resourceId = stages[safeSpecies][safeStage];
        Bitmap cached = TREE_BITMAPS.get(resourceId);
        if (cached != null && !cached.isRecycled()) return cached;

        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = 2;
        Bitmap decoded = BitmapFactory.decodeResource(getResources(), resourceId, options);
        if (decoded != null) TREE_BITMAPS.put(resourceId, decoded);
        return decoded;
    }

    private void drawHealthCue(Canvas canvas, float cx, float ground, float size, Habit.Health health) {
        accentPaint.setTextAlign(Paint.Align.CENTER);
        accentPaint.setTypeface(Typeface.create("sans", Typeface.NORMAL));
        accentPaint.setTextSize(dp(17));
        accentPaint.setAlpha(255);
        switch (health) {
            case PAUSED:
                canvas.drawText("💤", cx + size * .36f, ground - size * .66f, accentPaint);
                break;
            case DORMANT:
                canvas.drawText("💤", cx + size * .36f, ground - size * .66f, accentPaint);
                break;
            case RECOVERING:
                canvas.drawText("✨", cx + size * .40f, ground - size * .66f, accentPaint);
                break;
            case WITHERED:
                canvas.drawText("🍂", cx + size * .38f, ground - size * .18f, accentPaint);
                break;
            default:
                break;
        }
    }

    private int alphaFor(Habit.Health health) {
        switch (health) {
            case DORMANT: return 170;
            case WITHERED: return 225;
            default: return 255;
        }
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + .5f);
    }
}
