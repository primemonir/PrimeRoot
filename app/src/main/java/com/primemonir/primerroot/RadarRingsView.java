package com.primemonir.primerroot;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

/**
 * v1.0.0 FINAL — the About Device Hardware Passport's live telemetry
 * rings: three ultra-thin concentric rings that breathe and rotate once
 * every 12s behind the PrimeRoot emblem, plus one small orbiting blip
 * and a gentle horizontal scan beam sweeping top-to-bottom over the
 * same 12s loop (cached gradient, zero per-frame allocation).
 *
 * <p>Zero per-frame allocation: three preallocated Paints, radii computed
 * from the animated phase in onDraw. One 12s ValueAnimator; frozen under
 * reduced motion; stopped on detach.
 */
public class RadarRingsView extends View {

    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringPaint2 = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint blipPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint beamPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private android.graphics.LinearGradient beamGradient;

    private float phase; // 0..1 over the 12s loop
    private boolean running;
    private boolean animatorStarted;
    private ValueAnimator animator;

    public RadarRingsView(Context context) {
        super(context);
        init();
    }

    public RadarRingsView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public RadarRingsView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        float d = getResources().getDisplayMetrics().density;
        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeWidth(1f * d);
        ringPaint.setColor(0x2EFFFFFF); // white 18%
        ringPaint2.setStyle(Paint.Style.STROKE);
        ringPaint2.setStrokeWidth(1f * d);
        ringPaint2.setColor(0x14D4AF37); // gold 8%
        blipPaint.setStyle(Paint.Style.FILL);
        blipPaint.setColor(0xFFD4AF37);
        beamPaint.setStyle(Paint.Style.FILL);
        phase = 0.3f;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w <= 0 || h <= 0) return;
        // Gentle horizontal scan beam: soft white band, transparent at
        // both edges, cached until the size changes.
        float d = getResources().getDisplayMetrics().density;
        float bh = 18f * d;
        beamGradient = new android.graphics.LinearGradient(0, 0, 0, bh,
                new int[]{0x00000000, 0x14FFFFFF, 0x00000000},
                new float[]{0f, 0.5f, 1f},
                android.graphics.Shader.TileMode.CLAMP);
        beamPaint.setShader(beamGradient);
    }

    /** Start/stop the 12s loop. The host activity drives this from
     *  onResume/onPause; the view also stops itself on detach. */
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
            animator.setDuration(12000);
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
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        float cx = w / 2f, cy = h / 2f;
        float maxR = Math.min(w, h) / 2f;
        // Three rings, gently breathing (radius ±3%) and rotating: the
        // rotation is visible through the blip and a small arc gap — the
        // rings themselves are circles, so the eye reads the pulse.
        for (int i = 0; i < 3; i++) {
            float frac = 0.55f + i * 0.22f;
            float breathe = 1f + 0.03f * (float) Math.sin(
                    phase * Math.PI * 2 + i * 2.1f);
            float r = maxR * frac * breathe;
            canvas.drawCircle(cx, cy, r, i == 1 ? ringPaint2 : ringPaint);
        }
        // Gentle horizontal scan beam, top-to-bottom over the 12s loop.
        if (beamGradient != null) {
            float d = getResources().getDisplayMetrics().density;
            float bh = 18f * d;
            float by = phase * h - bh / 2f;
            canvas.save();
            canvas.translate(0, by);
            canvas.drawRect(0, 0, w, bh, beamPaint);
            canvas.restore();
        }
        // Orbiting blip on the middle ring, one revolution per loop.
        float ang = (float) (phase * Math.PI * 2 - Math.PI / 2);
        float br = maxR * 0.77f;
        float bx = cx + br * (float) Math.cos(ang);
        float by = cy + br * (float) Math.sin(ang);
        float d = getResources().getDisplayMetrics().density;
        canvas.drawCircle(bx, by, 3f * d, blipPaint);
    }
}
