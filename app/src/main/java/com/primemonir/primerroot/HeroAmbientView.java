package com.primemonir.primerroot;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

/**
 * v1.0.0 FINAL — the living Home hero background.
 *
 * <p>A flagship instrument panel, not a static gradient: 3 slow organic
 * light orbs (sapphire/cobalt #1D4ED8 + gold #D4AF37, emerald #10B981
 * when rooted) drift on 9–14s sine-wave phase cycles behind a
 * micro-telemetry dot grid, with a slow diagonal specular sweep across
 * the top rim. 60–120 FPS, zero per-frame allocation:
 *
 * <ul>
 *   <li>Every gradient is rendered ONCE into an offscreen bitmap on size
 *       change (the View-stack equivalent of drawWithCache) — a frame is
 *       three drawBitmap calls plus one translated sweep bitmap.
 *   <li>One ValueAnimator (14s loop, linear) drives all phases; the
 *       orbs read different periods off the same clock, so the motion
 *       stays organic without extra animators.
 *   <li>Reduced motion (system animator scale 0, or the user's Settings
 *       toggle) freezes one static frame — no animator ever starts.
 *   <li>The animator only runs while attached AND {@link #setRunning}
 *       is true, so a backgrounded activity spends nothing.
 * </ul>
 *
 * <p>v1.0.0 FINAL — Cyber-Kernel Live Hero: on top of the orbs, a
 * subtle precision circuit-matrix grid (5% alpha), 7 softly pulsing
 * data-stream vertical bars / micro-packets drifting at varied speeds
 * (6–11s phases, 8–14% opacity in accent / emerald), a razor-thin 1dp
 * horizontal laser telemetry scanline sweeping top-to-bottom every
 * 4.5s with a soft 24dp trailing gradient fade, and a top-lit 1dp
 * metallic specular rim (white 18% top → 3% bottom). Same GPU
 * contract: everything cached on size change, zero per-frame
 * allocation, frozen under reduced motion.
 *
 * <p>The host clips this view to the hero card's rounded outline
 * (statusCard.setClipToOutline(true) in MainActivity.setupHero), so the
 * orbs never paint square corners over the 26dp card radius.
 */
public class HeroAmbientView extends View {

    /** Orb fill alphas (18–26%), heavily feathered. */
    private static final int ORB_ALPHA_SAPPHIRE = 64; // 25%
    private static final int ORB_ALPHA_ACCENT = 52;   // 20%

    private final Paint bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    /** Data-stream bars: x fraction, height fraction, period (s), phase. */
    private static final float[][] BARS = {
            {0.08f, 0.35f, 6f, 0.0f}, {0.22f, 0.55f, 8f, 1.3f},
            {0.36f, 0.28f, 11f, 2.6f}, {0.50f, 0.62f, 7f, 0.7f},
            {0.64f, 0.40f, 9f, 3.9f}, {0.78f, 0.50f, 6.5f, 2.1f},
            {0.92f, 0.30f, 10f, 4.6f},
    };
    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rimTopPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rimSidePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint scanLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final android.graphics.RectF barRect = new android.graphics.RectF();

    /** One orb: base position (fractions of the view), drift amplitude,
     *  radius (fraction of width), period, colour role. */
    private static final class Orb {
        final float baseX, baseY, ampX, ampY, radiusFrac, periodS, phase;
        final boolean accent;

        Orb(float bx, float by, float ax, float ay, float r, float p, float ph, boolean ac) {
            baseX = bx; baseY = by; ampX = ax; ampY = ay;
            radiusFrac = r; periodS = p; phase = ph; accent = ac;
        }
    }

    private static final Orb[] ORBS = {
            // Large slow sapphire bloom, upper-left.
            new Orb(0.24f, 0.30f, 0.10f, 0.07f, 0.55f, 14f, 0.0f, false),
            // Smaller cobalt drift, lower-right.
            new Orb(0.78f, 0.72f, 0.08f, 0.09f, 0.42f, 11f, 2.1f, false),
            // Accent wisp (gold idle / emerald rooted), top-right.
            new Orb(0.72f, 0.18f, 0.07f, 0.06f, 0.34f, 9f, 4.2f, true),
    };

    private Bitmap sapphireOrb;
    private Bitmap accentOrb;
    private Bitmap dotGrid;
    private Bitmap circuitGrid;
    private Bitmap scanBeam;
    private Bitmap sweep;
    /** Orb bitmap radii, in px, matching the cached bitmaps. */
    private float sapphireRadiusPx;
    private float accentRadiusPx;

    private boolean rooted;
    private boolean running;
    private boolean animatorStarted;
    private float phase; // 0..1 over the 14s loop
    private ValueAnimator animator;

    public HeroAmbientView(Context context) {
        super(context);
        init();
    }

    public HeroAmbientView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public HeroAmbientView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        // A frozen mid-drift frame, so the first paint already looks alive
        // even before the animator starts (and forever, under reduced motion).
        phase = 0.35f;
        rimTopPaint.setColor(0x2EFFFFFF); // white 18% — top-lit specular rim
        rimTopPaint.setStrokeWidth(1f);
        rimSidePaint.setColor(0x08FFFFFF); // white 3% — sides + bottom
        rimSidePaint.setStrokeWidth(1f);
        scanLinePaint.setColor(0x66FFFFFF);
        scanLinePaint.setStrokeWidth(1f);
    }

    /** Rooted state switches the accent orb gold → emerald. */
    public void setRooted(boolean isRooted) {
        if (rooted == isRooted) return;
        rooted = isRooted;
        buildAccentOrb();
        invalidate();
    }

    /** Start/stop the motion loop. Called from the activity's onResume /
     *  onPause; the animator also stops itself on detach. */
    public void setRunning(boolean run) {
        running = run;
        if (run) startAnimator();
        else stopAnimator();
    }

    private void startAnimator() {
        if (animatorStarted || !running) return;
        if (MotionPrefs.reducedMotion(getContext())) return;
        if (animator == null) {
            animator = ValueAnimator.ofFloat(0f, 1f);
            animator.setDuration(14000);
            animator.setRepeatCount(ValueAnimator.INFINITE);
            animator.setInterpolator(new LinearInterpolator());
            animator.addUpdateListener(a -> {
                phase = (float) a.getAnimatedValue();
                invalidate();
            });
        }
        animator.start();
        animatorStarted = true;
    }

    private void stopAnimator() {
        if (animator != null) animator.cancel();
        animatorStarted = false;
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (running) startAnimator();
    }

    @Override
    protected void onDetachedFromWindow() {
        stopAnimator();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w <= 0 || h <= 0) return;
        buildOrbBitmaps(w);
        buildDotGrid(w, h);
        buildCircuitGrid(w, h);
        buildScanBeam(w, h);
        buildSweep(w, h);
    }

    /** Precision circuit-matrix grid, 5% alpha — one bitmap, drawn once. */
    private void buildCircuitGrid(int w, int h) {
        recycle(circuitGrid);
        circuitGrid = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(circuitGrid);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0x0DFFFFFF); // white 5%
        p.setStrokeWidth(1f);
        float d = getResources().getDisplayMetrics().density;
        float step = 26 * d;
        for (float x = step; x < w; x += step) c.drawLine(x, 0, x, h, p);
        for (float y = step; y < h; y += step) c.drawLine(0, y, w, y, p);
    }

    /** The scanline's 24dp trailing gradient fade — one bitmap, drawn once. */
    private void buildScanBeam(int w, int h) {
        recycle(scanBeam);
        float d = getResources().getDisplayMetrics().density;
        int bh = Math.max(2, Math.round(24 * d));
        scanBeam = Bitmap.createBitmap(w, bh, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(scanBeam);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new android.graphics.LinearGradient(0, 0, 0, bh,
                new int[]{0x00000000, 0x1FFFFFFF},
                new float[]{0f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, bh, p);
    }

    /** One feathered radial bitmap per orb colour, at the largest radius
     *  any orb of that colour needs (smaller orbs scale it down at draw). */
    private void buildOrbBitmaps(int w) {
        recycle(sapphireOrb);
        sapphireRadiusPx = 0.55f * w;
        sapphireOrb = orbBitmap(sapphireRadiusPx, 0xFF1D4ED8, ORB_ALPHA_SAPPHIRE);
        buildAccentOrb();
    }

    private void buildAccentOrb() {
        recycle(accentOrb);
        int w = getWidth();
        if (w <= 0) return;
        accentRadiusPx = 0.42f * w;
        accentOrb = orbBitmap(accentRadiusPx,
                rooted ? 0xFF10B981 : 0xFFD4AF37, ORB_ALPHA_ACCENT);
    }

    private static Bitmap orbBitmap(float radiusPx, int color, int alpha) {
        int r = Math.max(2, Math.round(radiusPx));
        int size = r * 2;
        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        int core = (color & 0x00FFFFFF) | (alpha << 24);
        p.setShader(new RadialGradient(r, r, r,
                new int[]{core, 0x00000000},
                new float[]{0f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(r, r, r, p);
        return bmp;
    }

    /** Micro-telemetry dot grid, 4% alpha — one bitmap, drawn once. */
    private void buildDotGrid(int w, int h) {
        recycle(dotGrid);
        dotGrid = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(dotGrid);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0x0AFFFFFF); // white at 4%
        float d = getResources().getDisplayMetrics().density;
        float step = 26 * d;
        float r = 1.1f * d;
        for (float x = step / 2; x < w; x += step) {
            for (float y = step / 2; y < h; y += step) {
                c.drawCircle(x, y, r, p);
            }
        }
    }

    /** Diagonal specular band, transparent at both ends, for the slow
     *  top-rim sweep. Drawn translated across the view, looped. */
    private void buildSweep(int w, int h) {
        recycle(sweep);
        int sw = Math.max(2, w / 2);
        int sh = Math.max(2, h);
        sweep = Bitmap.createBitmap(sw, sh, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(sweep);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new android.graphics.LinearGradient(0, 0, sw, 0,
                new int[]{0x00000000, 0x14FFFFFF, 0x00000000},
                new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        // A diagonal band: rotate the canvas so the gradient runs at ~20°.
        c.save();
        c.rotate(-20, sw / 2f, sh / 2f);
        c.drawRect(-sw, -sh, sw * 2, sh * 2, p);
        c.restore();
    }

    private static void recycle(Bitmap b) {
        if (b != null && !b.isRecycled()) b.recycle();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        if (dotGrid != null) canvas.drawBitmap(dotGrid, 0, 0, bitmapPaint);
        if (circuitGrid != null) canvas.drawBitmap(circuitGrid, 0, 0, bitmapPaint);
        // Data-stream bars: 7 vertical micro-packets, 8–14% opacity,
        // each on its own 6–11s phase, drifting gently in place.
        float d = getResources().getDisplayMetrics().density;
        float barW = 3f * d;
        for (int i = 0; i < BARS.length; i++) {
            float[] b = BARS[i];
            float cycles = 14f / b[2];
            float ang = (float) (phase * cycles * Math.PI * 2 + b[3]);
            float pulse = 0.5f + 0.5f * (float) Math.sin(ang);
            int alpha = (int) (255 * (0.08f + 0.06f * pulse));
            int color = (i % 2 == 0)
                    ? (rooted ? 0xFF10B981 : 0xFFD4AF37) : 0xFF10B981;
            barPaint.setColor((color & 0x00FFFFFF) | (alpha << 24));
            float bx = b[0] * w;
            float bh = b[1] * h * (0.7f + 0.3f * pulse);
            float by = h * 0.15f + h * 0.10f * (float) Math.sin(ang * 0.5f);
            barRect.set(bx - barW / 2f, by, bx + barW / 2f, by + bh);
            canvas.drawRoundRect(barRect, barW / 2f, barW / 2f, barPaint);
        }
        // Laser telemetry scanline: one sweep top-to-bottom every 4.5s.
        if (scanBeam != null && !scanBeam.isRecycled()) {
            float scanCycles = 14f / 4.5f;
            float scanPhase = (phase * scanCycles) % 1f;
            float sy = scanPhase * h;
            canvas.drawBitmap(scanBeam, 0, sy - scanBeam.getHeight(), bitmapPaint);
            canvas.drawLine(0, sy, w, sy, scanLinePaint);
        }
        // Top-lit 1dp metallic specular rim.
        canvas.drawLine(0, 0.5f, w, 0.5f, rimTopPaint);
        canvas.drawLine(0.5f, 0, 0.5f, h, rimSidePaint);
        canvas.drawLine(w - 0.5f, 0, w - 0.5f, h, rimSidePaint);
        canvas.drawLine(0, h - 0.5f, w, h - 0.5f, rimSidePaint);
        // Orbs: each reads its own period off the shared 14s clock.
        for (Orb o : ORBS) {
            float cycles = 14f / o.periodS;
            float ang = (float) (phase * cycles * Math.PI * 2 + o.phase);
            float cx = (o.baseX + o.ampX * (float) Math.sin(ang)) * w;
            float cy = (o.baseY + o.ampY * (float) Math.cos(ang * 0.9f)) * h;
            Bitmap bmp = o.accent ? accentOrb : sapphireOrb;
            float radiusPx = o.accent ? accentRadiusPx : sapphireRadiusPx;
            if (bmp == null || bmp.isRecycled()) continue;
            float want = o.radiusFrac * w;
            float scale = want / (radiusPx * 2f);
            float size = bmp.getWidth() * scale;
            canvas.drawBitmap(bmp, cx - size / 2f, cy - size / 2f,
                    bitmapPaint);
        }
        // Specular sweep: one slow pass per 14s loop, top half only.
        if (sweep != null && !sweep.isRecycled()) {
            float travel = w * 1.5f + sweep.getWidth();
            float x = -sweep.getWidth() + phase * travel;
            canvas.save();
            canvas.clipRect(0, 0, w, h / 2f);
            canvas.drawBitmap(sweep, x, -h * 0.25f, bitmapPaint);
            canvas.restore();
        }
    }
}
