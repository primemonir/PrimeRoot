package com.primemonir.primerroot;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.os.Build;
import android.util.AttributeSet;
import android.view.View;

import java.io.File;

/**
 * Subtle premium patterns behind the main screen: grid, rings, dots, wave,
 * or a custom photo — drawn from the theme's hairline colour at low alpha,
 * quiet enough to stay out of the way. The pattern is a background, never
 * a picture: no photo, no gradient wash, nothing loud.
 *
 * <p>Layering order: Base Canvas Color → Wallpaper / Ambient Layer →
 * Contrast Scrim → Elevated Cards. The custom photo is drawn centre-cropped
 * from filesDir/custom_wallpaper.jpg (downsampled to ≤1440px at pick time
 * so it persists across reboots without URI expiry); blur is a
 * RenderEffect on this view (API 31+, which is the minSdk) and the scrim
 * is a flat dark rect on top. Ambient canvases are static single-frame
 * draws — no animation loop, no battery cost, and frozen by definition
 * under reduced motion.
 */
public class WallpaperView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    /** v6.0 SOVEREIGN luxury canvas: a top radial ambient aura drawn
     *  under every pattern — Obsidian Atelier (#111B33 at 38% fading to
     *  transparent by ~45% height) in dark mode, a soft white zenith
     *  highlight (70%) in light mode. The gradient is built once per
     *  size change (drawWithCache discipline) and never per frame. */
    private final Paint auraPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private android.graphics.RadialGradient auraGradient;
    private String mode = ThemeManager.WALLPAPER_NONE;
    private Bitmap customPhoto;
    private int blur;
    private int scrim;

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
        Context ctx = getContext();
        mode = ThemeManager.getWallpaperMode(ctx);
        blur = ThemeManager.getWallpaperBlur(ctx);
        scrim = ThemeManager.getWallpaperScrim(ctx);
        if (customPhoto != null) {
            customPhoto.recycle();
            customPhoto = null;
        }
        if (ThemeManager.WALLPAPER_CUSTOM.equals(mode)
                && ThemeManager.hasCustomWallpaper(ctx)) {
            File f = new File(ctx.getFilesDir(), "custom_wallpaper.jpg");
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
            customPhoto = BitmapFactory.decodeFile(f.getAbsolutePath(), opts);
            if (customPhoto == null) mode = ThemeManager.WALLPAPER_NONE;
        } else if (ThemeManager.WALLPAPER_CUSTOM.equals(mode)) {
            mode = ThemeManager.WALLPAPER_NONE;
        }
        // Blur is a RenderEffect on the whole view (API 31+ = minSdk). It
        // blurs the photo; the flat scrim rect is unaffected by blurring.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (customPhoto != null && blur > 0) {
                float radius = (blur / 100f) * 25f;
                setRenderEffect(RenderEffect.createBlurEffect(
                        radius, radius, Shader.TileMode.CLAMP));
            } else {
                setRenderEffect(null);
            }
        }
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        buildAura(w, h);
    }

    /** The ambient aura for the current theme, cached until the size
     *  changes. Centre at the top edge, radius half the height, so the
     *  glow has faded cleanly to transparent by ~45% of the screen. */
    private void buildAura(int w, int h) {
        if (w <= 0 || h <= 0) {
            auraGradient = null;
            return;
        }
        boolean dark = (getResources().getConfiguration().uiMode
                & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        int core = dark ? 0x61111B33 : 0xB3FFFFFF; // 38% / 70% alpha
        auraGradient = new android.graphics.RadialGradient(
                w / 2f, 0f, h * 0.5f,
                new int[]{core, 0x00000000},
                new float[]{0f, 1f}, Shader.TileMode.CLAMP);
        auraPaint.setShader(auraGradient);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        // The luxury canvas aura is the base layer in every mode — even
        // Plain, which used to be a flat sheet.
        if (auraGradient == null) buildAura(w, h);
        if (auraGradient != null) canvas.drawRect(0, 0, w, h, auraPaint);
        if (customPhoto != null) {
            drawPhoto(canvas, w, h);
            drawScrim(canvas, w, h);
            return;
        }
        if (ThemeManager.WALLPAPER_NONE.equals(mode)) return;
        float d = getResources().getDisplayMetrics().density;
        int hairline = getResources().getColor(R.color.prime_hairline, getContext().getTheme());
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
            case ThemeManager.WALLPAPER_WAVE:
                drawWave(canvas, d, hairline, w, h);
                break;
            default:
                break;
        }
    }

    /** Centre-crop the photo to cover the view. */
    private void drawPhoto(Canvas canvas, int w, int h) {
        if (customPhoto == null || customPhoto.isRecycled()) return;
        float vw = w, vh = h;
        float bw = customPhoto.getWidth(), bh = customPhoto.getHeight();
        float scale = Math.max(vw / bw, vh / bh);
        float dw = bw * scale, dh = bh * scale;
        float dx = (vw - dw) / 2f, dy = (vh - dh) / 2f;
        android.graphics.RectF dst = new android.graphics.RectF(dx, dy, dx + dw, dy + dh);
        canvas.drawBitmap(customPhoto, null, dst, null);
    }

    /** Flat dark scrim so cards stay readable over a photo. */
    private void drawScrim(Canvas canvas, int w, int h) {
        int alpha = Math.round((scrim / 100f) * 255);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor((alpha << 24) | 0x000000);
        canvas.drawRect(0, 0, w, h, paint);
        paint.setStyle(Paint.Style.STROKE);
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

    /** Subtle ambient wave: three sine lines drifting across the canvas.
     *  Drawn once (static frame) — no animation loop, no battery cost. */
    private void drawWave(Canvas c, float d, int hairline, int w, int h) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1f * d);
        float[] baseY = {h * 0.22f, h * 0.5f, h * 0.78f};
        float[] amp = {18 * d, 26 * d, 14 * d};
        int[] alphas = {90, 120, 70};
        for (int k = 0; k < 3; k++) {
            paint.setColor(withAlpha(hairline, alphas[k]));
            android.graphics.Path path = new android.graphics.Path();
            for (float x = 0; x <= w; x += 4 * d) {
                float y = baseY[k] + (float) (amp[k] * Math.sin((x / w) * Math.PI * 2 + k * 1.3));
                if (x == 0) path.moveTo(x, y);
                else path.lineTo(x, y);
            }
            c.drawPath(path, paint);
        }
    }
}
