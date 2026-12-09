package com.primemonir.primerroot;

import android.content.Context;
import android.view.Choreographer;

/**
 * A small damped-harmonic-oscillator spring integrator, driven by
 * Choreographer — the hand-rolled replacement for Compose's spring() /
 * androidx.dynamicanimation, which would pull androidx into a deliberately
 * dependency-free APK.
 *
 * <p>Physics: a spring with stiffness k and damping ratio zeta, integrated
 * semi-implicitly per frame (stable for the constants used here). The
 * caller supplies the target; the spring animates {@code value} toward it
 * and reports each frame through {@link Listener}. When the value is within
 * epsilon of the target and the velocity is ~0, it snaps and finishes.
 *
 * <p>Reduced motion: when {@link MotionPrefs#reducedMotion} is true, the
 * spring jumps to the target immediately and fires one final callback —
 * no frames, no motion.
 *
 * <p>Presets (from the v2 motion spec):
 * <ul>
 *   <li>NAV_MORPH — dampingRatio 0.72, stiffness 380 (floating nav tab).
 *   <li>TOGGLE — dampingRatio 0.8, stiffness 500.
 *   <li>SHEET — dampingRatio 0.85, stiffness 300.
 * </ul>
 */
public final class SpringAnimator {

    /** Callback per frame. {@code value} is the spring position (0..1 for a
     *  normalised spring, or any range the caller chose). */
    public interface Listener {
        void onUpdate(float value);
        void onEnd();
    }

    private final Choreographer choreographer = Choreographer.getInstance();
    private final float stiffness;
    private final float dampingRatio;
    private final boolean reducedMotion;

    private float value;
    private float velocity;
    private float target;
    private Listener listener;
    private boolean running;
    private long lastNanos;

    private final Choreographer.FrameCallback frameCallback = new Choreographer.FrameCallback() {
        @Override
        public void doFrame(long frameTimeNanos) {
            if (!running) return;
            if (lastNanos == 0) lastNanos = frameTimeNanos;
            float dt = Math.min(0.05f, (frameTimeNanos - lastNanos) / 1_000_000_000f);
            lastNanos = frameTimeNanos;
            step(dt);
            if (running) {
                choreographer.postFrameCallback(this);
            }
        }
    };

    /**
     * @param stiffness spring stiffness (higher = snappier).
     * @param dampingRatio 1 = critically damped; &lt;1 overshoots (springy).
     */
    public SpringAnimator(Context ctx, float stiffness, float dampingRatio) {
        this.stiffness = stiffness;
        this.dampingRatio = dampingRatio;
        this.reducedMotion = MotionPrefs.reducedMotion(ctx);
    }

    /** Nav morph preset: dampingRatio 0.72, stiffness 420 (v5.0). */
    public static SpringAnimator navMorph(Context ctx) {
        return new SpringAnimator(ctx, 420f, 0.72f);
    }

    /** Dock hide/show preset (v5.0 §4): dampingRatio 0.80, stiffness 360. */
    public static SpringAnimator dock(Context ctx) {
        return new SpringAnimator(ctx, 360f, 0.80f);
    }

    /** Toggle preset: dampingRatio 0.8, stiffness 500. */
    public static SpringAnimator toggle(Context ctx) {
        return new SpringAnimator(ctx, 500f, 0.8f);
    }

    /** Bottom-sheet preset: dampingRatio 0.85, stiffness 300. */
    public static SpringAnimator sheet(Context ctx) {
        return new SpringAnimator(ctx, 300f, 0.85f);
    }

    /** Press preset (v3.0): dampingRatio 0.65, stiffness 450. */
    public static SpringAnimator press(Context ctx) {
        return new SpringAnimator(ctx, 450f, 0.65f);
    }

    /** Animate {@code value} from its current position to {@code target}. */
    public void animateTo(float from, float to, Listener l) {
        cancel();
        this.value = from;
        this.target = to;
        this.velocity = 0f;
        this.listener = l;
        if (reducedMotion) {
            this.value = to;
            if (l != null) {
                l.onUpdate(to);
                l.onEnd();
            }
            return;
        }
        running = true;
        lastNanos = 0;
        choreographer.postFrameCallback(frameCallback);
    }

    public void cancel() {
        running = false;
        choreographer.removeFrameCallback(frameCallback);
    }

    public boolean isRunning() {
        return running;
    }

    public float getValue() {
        return value;
    }

    private void step(float dt) {
        // Semi-implicit Euler on x'' = -k(x - target) - c*x', where
        // c = 2 * zeta * sqrt(k). Mass is 1.
        float k = stiffness;
        float c = 2f * dampingRatio * (float) Math.sqrt(k);
        float accel = -k * (value - target) - c * velocity;
        velocity += accel * dt;
        value += velocity * dt;
        if (listener != null) listener.onUpdate(value);
        // Settle: close enough and slow enough.
        if (Math.abs(value - target) < 0.001f && Math.abs(velocity) < 0.005f) {
            value = target;
            velocity = 0f;
            running = false;
            if (listener != null) {
                listener.onUpdate(value);
                listener.onEnd();
            }
        }
    }
}
