package com.primemonir.primerroot;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

/**
 * v1.0.0 FINAL — the sub-1-second luxury cold-start loading screen.
 *
 * <p>ZERO logo, ZERO image banner: pure procedural vector geometry +
 * precision typography, drawn by one custom View. Total duration is
 * strictly 780ms (&lt; 1 second), once per cold app process launch — the
 * host guards that with a process-scoped static flag, so a Dark/Light
 * toggle or a tab switch can never replay it. Reduced Motion drops to a
 * 150ms quick fade (the host handles the fade; this view just paints one
 * static finished frame).
 *
 * <p>Design: deep stealth canvas (#06080D dark / #F2F5FA light) with an
 * ultra-subtle radial ambient glow + a faint 16dp technical dot grid (4%
 * alpha). Centerpiece 84dp: two razor-thin (1.5dp) counter-rotating
 * segmented precision arcs (accent + emerald ticks) around a tiny pulsing
 * core dot + one expanding telemetry ripple ring. 18dp below: the
 * wide-tracked wordmark "PRIMEROOT" (16sp Bold, +0.28em tracking, pure
 * text) + a rapid JetBrains Mono 11sp boot line stepping "INIT KERNEL
 * ENV" → "VERIFYING SU" → "SYSTEM READY". A centred 140dp × 2dp filament
 * bar fills 0%→100% with a glowing leading tip.
 *
 * <p>GPU contract: every Paint / gradient / bitmap is built once (in
 * {@link #onSizeChanged} or {@code init}) and reused — zero allocations
 * inside {@link #onDraw}. One 780ms ValueAnimator drives everything; the
 * view never starts it under reduced motion.
 */
public class BootSplashView extends View {

    /** Total boot duration: strictly under one second. */
    public static final long DURATION_MS = 780L;

    private static final String[] BOOT_LINES = {
            "INIT KERNEL ENV", "VERIFYING SU", "SYSTEM READY"
    };

    private final Paint bgPaint = new Paint();
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint corePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ripplePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint wordPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint barTrackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint barFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tipPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF arcRect = new RectF();
    private final RectF barRect = new RectF();

    private Bitmap dotGrid;
    private RadialGradient glowGradient;
    private RadialGradient tipGradient;
    private boolean dark;
    private int accent;
    private float progress; // 0..1 over the 780ms run
    private float density;
    private ValueAnimator animator;
    private Runnable onFinished;

    public BootSplashView(Context context) {
        super(context);
        init(context);
    }

    public BootSplashView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public BootSplashView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context ctx) {
        density = getResources().getDisplayMetrics().density;
        dark = (getResources().getConfiguration().uiMode
                & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        accent = AccentManager.accentColor(ctx);
        int bg = dark ? 0xFF06080D : 0xFFF2F5FA;
        bgPaint.setColor(bg);
        bgPaint.setStyle(Paint.Style.FILL);
        arcPaint.setStyle(Paint.Style.STROKE);
        arcPaint.setStrokeWidth(1.5f * density);
        arcPaint.setStrokeCap(Paint.Cap.ROUND);
        corePaint.setStyle(Paint.Style.FILL);
        ripplePaint.setStyle(Paint.Style.STROKE);
        ripplePaint.setStrokeWidth(1f * density);
        wordPaint.setColor(dark ? 0xFFF1F5F9 : 0xFF0B1120);
        wordPaint.setTextSize(16f * getResources().getDisplayMetrics().scaledDensity);
        wordPaint.setLetterSpacing(0.28f);
        wordPaint.setTextAlign(Paint.Align.CENTER);
        try {
            Typeface bold = getResources().getFont(R.font.plus_jakarta_sans);
            wordPaint.setTypeface(Typeface.create(bold, Typeface.BOLD));
        } catch (Exception e) {
            wordPaint.setTypeface(Typeface.DEFAULT_BOLD);
        }
        linePaint.setColor(dark ? 0xFF94A3B8 : 0xFF475569);
        linePaint.setTextSize(11f * getResources().getDisplayMetrics().scaledDensity);
        linePaint.setTextAlign(Paint.Align.CENTER);
        try {
            linePaint.setTypeface(getResources().getFont(R.font.jetbrains_mono));
        } catch (Exception e) {
            linePaint.setTypeface(Typeface.MONOSPACE);
        }
        barTrackPaint.setStyle(Paint.Style.FILL);
        barTrackPaint.setColor(dark ? 0x1FFFFFFF : 0x1A0B1120);
        barFillPaint.setStyle(Paint.Style.FILL);
        barFillPaint.setColor(accent);
        tipPaint.setStyle(Paint.Style.FILL);
    }

    /**
     * Runs the 780ms boot. Under reduced motion the view paints one static
     * finished frame and {@code onFinished} fires immediately — the host
     * then does its 150ms quick fade.
     */
    public void start(Runnable onFinished) {
        this.onFinished = onFinished;
        if (MotionPrefs.reducedMotion(getContext())) {
            progress = 1f;
            invalidate();
            if (onFinished != null) onFinished.run();
            return;
        }
        if (animator != null) animator.cancel();
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(DURATION_MS);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(a -> {
            progress = (float) a.getAnimatedValue();
            invalidate();
        });
        animator.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                if (BootSplashView.this.onFinished != null) {
                    BootSplashView.this.onFinished.run();
                }
            }
        });
        animator.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        if (animator != null) animator.cancel();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w <= 0 || h <= 0) return;
        buildDotGrid(w, h);
        glowGradient = new RadialGradient(w / 2f, h * 0.42f, Math.min(w, h) * 0.75f,
                new int[]{(accent & 0x00FFFFFF) | (0x14 << 24), 0x00000000},
                new float[]{0f, 1f}, Shader.TileMode.CLAMP);
        glowPaint.setShader(glowGradient);
        float tipR = 6f * density;
        tipGradient = new RadialGradient(0, 0, tipR,
                new int[]{(accent & 0x00FFFFFF) | (0xCC << 24), 0x00000000},
                new float[]{0f, 1f}, Shader.TileMode.CLAMP);
        tipPaint.setShader(tipGradient);
    }

    /** Faint 16dp technical dot grid, 4% alpha — one bitmap, drawn once. */
    private void buildDotGrid(int w, int h) {
        if (dotGrid != null && !dotGrid.isRecycled()) dotGrid.recycle();
        dotGrid = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(dotGrid);
        gridPaint.setColor(dark ? 0x0AFFFFFF : 0x0A0B1120);
        float step = 16f * density;
        float r = 1f * density;
        for (float x = step / 2; x < w; x += step) {
            for (float y = step / 2; y < h; y += step) {
                c.drawCircle(x, y, r, gridPaint);
            }
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        canvas.drawRect(0, 0, w, h, bgPaint);
        if (glowGradient != null) canvas.drawRect(0, 0, w, h, glowPaint);
        if (dotGrid != null && !dotGrid.isRecycled()) canvas.drawBitmap(dotGrid, 0, 0, null);

        float d = density;
        float cx = w / 2f;
        float cy = h * 0.42f;
        float t = progress;

        // Telemetry ripple: one ring expanding 14dp -> 54dp, fading out.
        float rippleR = (14f + 40f * t) * d;
        ripplePaint.setColor((accent & 0x00FFFFFF)
                | ((int) (0x4D * (1f - t)) << 24));
        canvas.drawCircle(cx, cy, rippleR, ripplePaint);

        // Two counter-rotating segmented precision arcs (84dp centerpiece).
        float outerR = 42f * d;
        float innerR = 32f * d;
        float outerRot = t * 180f;          // clockwise
        float innerRot = -t * 240f;         // counter-clockwise
        arcPaint.setColor(accent);
        arcRect.set(cx - outerR, cy - outerR, cx + outerR, cy + outerR);
        for (int i = 0; i < 3; i++) {
            canvas.drawArc(arcRect, outerRot + i * 120f, 70f, false, arcPaint);
        }
        arcPaint.setColor(0xFF10B981); // emerald ticks
        arcRect.set(cx - innerR, cy - innerR, cx + innerR, cy + innerR);
        for (int i = 0; i < 2; i++) {
            canvas.drawArc(arcRect, innerRot + i * 180f, 90f, false, arcPaint);
        }

        // Pulsing core dot: 3dp -> 4.5dp -> 3dp over 390ms cycles.
        float pulse = (float) (0.5 + 0.5 * Math.sin(t * Math.PI * 4));
        float coreR = (3f + 1.5f * pulse) * d;
        corePaint.setColor(accent);
        corePaint.setAlpha((int) (200 + 55 * pulse));
        canvas.drawCircle(cx, cy, coreR, corePaint);

        // Typography: wide-tracked wordmark + live boot status line.
        float wordY = cy + 84f * d;
        canvas.drawText("PRIMEROOT", cx, wordY, wordPaint);
        String line = BOOT_LINES[Math.min(2, (int) (t * 3))];
        Paint.FontMetrics fm = linePaint.getFontMetrics();
        float lineY = wordY + 26f * d - fm.top;
        canvas.drawText(line, cx, lineY, linePaint);

        // Filament progress bar: 140dp x 2dp, 0% -> 100%, glowing tip.
        float barW = 140f * d;
        float barH = 2f * d;
        float barY = lineY + 30f * d;
        barRect.set(cx - barW / 2f, barY, cx + barW / 2f, barY + barH);
        canvas.drawRoundRect(barRect, barH / 2f, barH / 2f, barTrackPaint);
        float fillW = barW * t;
        if (fillW > 0) {
            barRect.set(cx - barW / 2f, barY, cx - barW / 2f + fillW, barY + barH);
            canvas.drawRoundRect(barRect, barH / 2f, barH / 2f, barFillPaint);
            // Glowing leading tip.
            canvas.save();
            canvas.translate(cx - barW / 2f + fillW, barY + barH / 2f);
            canvas.drawCircle(0, 0, 6f * d, tipPaint);
            canvas.restore();
        }
    }
}
