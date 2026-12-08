package com.primemonir.primerroot;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

/**
 * Subtle premium patterns behind the main screen: grid, rings, dots, or
 * plain. Drawn from the theme's hairline colour at low alpha — visible
 * enough to feel designed, quiet enough to stay out of the way. The pattern
 * is a background, never a picture: no photo, no gradient wash, nothing loud.
 */
public class WallpaperView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private String mode = ThemeManager.WALLPAPER_NONE;

    public WallpaperView(Context context) {
        super(context);
        init();
    }

    public WallpaperView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public WallpaperView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1f);
        refresh();
    }

    /** Re-reads the wallpaper choice (call from onResume, after Settings). */
    public void refresh() {
        mode = ThemeManager.getWallpaperMode(getContext());
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (ThemeManager.WALLPAPER_NONE.equals(mode)) return;
        float d = getResources().getDisplayMetrics().density;
        int hairline = getResources().getColor(R.color.prime_hairline, getContext().getTheme());
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        switch (mode) {
            case ThemeManager.WALLPAPER_GRID:
                drawGrid(canvas, d, hairline, w, h);
                break;
            case ThemeManager.WALLPAPER_RINGS:
                drawRings(canvas, d, hairline, w, h);
                break;
            case ThemeManager.WALLPAPER_DOTS:
                drawDots(canvas, d, hairline, w, h);
                break;
            default:
                break;
        }
    }

    private static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | ((alpha & 0xFF) << 24);
    }

    private void drawGrid(Canvas c, float d, int hairline, int w, int h) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(withAlpha(hairline, 110));
        float step = 28 * d;
        for (float x = step; x < w; x += step) c.drawLine(x, 0, x, h, paint);
        for (float y = step; y < h; y += step) c.drawLine(0, y, w, y, paint);
    }

    private void drawRings(Canvas c, float d, int hairline, int w, int h) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(withAlpha(hairline, 130));
        float cx = w * 0.85f, cy = h * 0.12f;
        for (int i = 1; i <= 5; i++) {
            c.drawCircle(cx, cy, i * 52 * d, paint);
        }
        float cx2 = w * 0.08f, cy2 = h * 0.92f;
        for (int i = 1; i <= 3; i++) {
            c.drawCircle(cx2, cy2, i * 52 * d, paint);
        }
    }

    private void drawDots(Canvas c, float d, int hairline, int w, int h) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(withAlpha(hairline, 160));
        float step = 28 * d, r = 1.4f * d;
        for (float x = step / 2; x < w; x += step) {
            for (float y = step / 2; y < h; y += step) {
                c.drawCircle(x, y, r, paint);
            }
        }
    }
}
