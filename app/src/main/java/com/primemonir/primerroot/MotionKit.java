package com.primemonir.primerroot;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.PathInterpolator;
import android.widget.ProgressBar;
import android.widget.ScrollView;

/**
 * v3.0 motion kit — the View-stack implementation of the flagship
 * animations (no Compose in this app, by design):
 *
 * <ul>
 *   <li>Page transitions: directional crossfade + 18dp slide + 0.97→1.0
 *       scale, 260ms, FastOutSlowIn.
 *   <li>Staggered card entrance: translationY 24dp→0, alpha 0→1,
 *       40ms stagger per card (v5.0).
 *   <li>Hero bars: 0→live value, 700ms, decelerate.
 *   <li>Status-dot breathing glow: 2200ms, infinite reverse.
 *   <li>Hero sheen: slow-drifting arc ribbons.
 *   <li>Tactile spring press: scale to 0.96 + spring back
 *       (dampingRatio 0.65, stiffness 450) + haptic.
 * </ul>
 *
 * <p>Every entry point checks {@link MotionPrefs#reducedMotion} first:
 * when the system animator duration scale is 0, everything jumps to
 * its end state with no frames at all.
 */
public final class MotionKit {

    /** FastOutSlowIn (Compose's default easing) as a framework interpolator. */
    public static final PathInterpolator FAST_OUT_SLOW_IN =
            new PathInterpolator(0.4f, 0f, 0.2f, 1f);

    private static final float PRESS_SCALE = 0.96f;

    private MotionKit() {
    }

    /** Page enter: crossfade + 18dp slide + 0.97→1.0 scale, 260ms. */
    public static void animatePageIn(View page) {
        animatePageIn(page, 0);
    }

    /** v5.0 §5C: directional shared-axis tab transition — fade + 20dp
     *  horizontal slide (direction: -1 left, +1 right, 0 = the old
     *  18dp vertical slide) + 0.98→1.0 subtle depth zoom, 240ms
     *  (v1.0.0 §6: the shared-axis standard). */
    public static void animatePageIn(View page, int direction) {
        if (MotionPrefs.reducedMotion(page.getContext())) {
            page.setAlpha(1f);
            page.setTranslationX(0f);
            page.setTranslationY(0f);
            page.setScaleX(1f);
            page.setScaleY(1f);
            return;
        }
        float d = page.getResources().getDisplayMetrics().density;
        page.setAlpha(0f);
        if (direction == 0) {
            page.setTranslationX(0f);
            page.setTranslationY(18 * d);
            page.setScaleX(0.97f);
            page.setScaleY(0.97f);
        } else {
            page.setTranslationX(direction * 20 * d);
            page.setTranslationY(0f);
            page.setScaleX(0.98f);
            page.setScaleY(0.98f);
        }
        page.animate().alpha(1f).translationX(0f).translationY(0f)
                .scaleX(1f).scaleY(1f)
                .setDuration(240).setInterpolator(FAST_OUT_SLOW_IN).start();
    }

    /** Staggered entrance for a page's cards: 24dp→0, alpha 0→1, 45ms apart. */
    public static void staggerIn(ScrollView page) {
        if (page.getChildCount() == 0) return;
        View child = page.getChildAt(0);
        if (!(child instanceof ViewGroup)) return;
        ViewGroup column = (ViewGroup) child;
        if (MotionPrefs.reducedMotion(page.getContext())) return;
        float d = page.getResources().getDisplayMetrics().density;
        for (int i = 0; i < column.getChildCount(); i++) {
            View card = column.getChildAt(i);
            if (card.getVisibility() != View.VISIBLE) continue;
            card.setAlpha(0f);
            card.setTranslationY(24 * d);
            card.animate().alpha(1f).translationY(0f)
                    .setStartDelay(i * 40L).setDuration(260)
                    .setInterpolator(FAST_OUT_SLOW_IN).start();
        }
    }

    /** Hero bar: animate 0→target (0..100) over 700ms, decelerate. */
    public static void animateBar(ProgressBar bar, int target) {
        if (bar == null) return;
        target = Math.max(0, Math.min(100, target));
        if (MotionPrefs.reducedMotion(bar.getContext())) {
            bar.setProgress(target);
            return;
        }
        ObjectAnimator anim = ObjectAnimator.ofInt(
                bar, "progress", bar.getProgress(), target);
        anim.setDuration(700);
        anim.setInterpolator(new DecelerateInterpolator());
        anim.start();
    }

    /** Status-dot breathing glow: alpha + scale, 2200ms, infinite reverse. */
    public static ValueAnimator startBreathing(View dot) {
        if (dot == null) return null;
        if (MotionPrefs.reducedMotion(dot.getContext())) {
            dot.setAlpha(1f);
            dot.setScaleX(1f);
            dot.setScaleY(1f);
            return null;
        }
        ValueAnimator pulse = ValueAnimator.ofFloat(1f, 0.45f);
        pulse.setDuration(2200);
        pulse.setRepeatCount(ValueAnimator.INFINITE);
        pulse.setRepeatMode(ValueAnimator.REVERSE);
        pulse.addUpdateListener(a -> {
            float v = (float) a.getAnimatedValue();
            dot.setAlpha(v);
            float s = 1f + (1f - v) * 0.45f;
            dot.setScaleX(s);
            dot.setScaleY(s);
        });
        pulse.start();
        return pulse;
    }

    /** Slow-drifting sheen: an arc ribbon drifts sideways, 4s, infinite reverse. */
    public static ValueAnimator startSheen(View ribbon) {
        if (ribbon == null) return null;
        if (MotionPrefs.reducedMotion(ribbon.getContext())) return null;
        float d = ribbon.getResources().getDisplayMetrics().density;
        ValueAnimator drift = ValueAnimator.ofFloat(-12 * d, 12 * d);
        drift.setDuration(4000);
        drift.setRepeatCount(ValueAnimator.INFINITE);
        drift.setRepeatMode(ValueAnimator.REVERSE);
        drift.setInterpolator(new DecelerateInterpolator());
        drift.addUpdateListener(a -> ribbon.setTranslationX((float) a.getAnimatedValue()));
        drift.start();
        return drift;
    }

    /** Theme-icon rotation: moon/sun spins 180° with the mode change. */
    public static void rotateIcon(View icon, Runnable end) {
        if (icon == null) {
            if (end != null) end.run();
            return;
        }
        if (MotionPrefs.reducedMotion(icon.getContext())) {
            if (end != null) end.run();
            return;
        }
        icon.animate().rotationBy(180f).setDuration(250)
                .setInterpolator(FAST_OUT_SLOW_IN)
                .withEndAction(end).start();
    }

    /**
     * Tactile spring press: scale to 0.96 on touch-down, spring back on
     * release (dampingRatio 0.65, stiffness 450) + KEYBOARD_TAP haptic.
     * The touch listener returns false so the view's own click still fires.
     */
    /** v1.0.0 §2: press feedback with an explicit down-scale — the
     *  quick toggles bounce 0.93f -> 1.0f, everything else 0.96f. */
    public static void attachPressScale(View v, float downScale) {
        if (v == null) return;
        v.setOnTouchListener((view, ev) -> {
            switch (ev.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    MotionPrefs.haptic(view, HapticFeedbackConstants.KEYBOARD_TAP);
                    springScale(view, downScale);
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    springScale(view, 1f);
                    break;
                default:
                    break;
            }
            return false;
        });
    }

    public static void attachPress(View v) {
        attachPressScale(v, PRESS_SCALE);
    }

    private static final class PressState {
        float scale = 1f;
        SpringAnimator spring;
    }

    private static void springScale(View v, float target) {
        PressState state = (PressState) v.getTag();
        if (state == null) {
            state = new PressState();
            v.setTag(state);
        }
        if (state.spring == null) {
            state.spring = new SpringAnimator(v.getContext(), 450f, 0.65f);
        }
        final PressState s = state;
        state.spring.animateTo(state.scale, target, new SpringAnimator.Listener() {
            @Override
            public void onUpdate(float value) {
                s.scale = value;
                v.setScaleX(value);
                v.setScaleY(value);
            }

            @Override
            public void onEnd() {
                s.scale = target;
                v.setScaleX(target);
                v.setScaleY(target);
            }
        });
    }
}
