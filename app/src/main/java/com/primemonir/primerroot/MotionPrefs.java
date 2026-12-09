package com.primemonir.primerroot;

import android.content.Context;
import android.provider.Settings;
import android.view.View;

/**
 * Reduced-motion gate + tactile-haptics gate. Every animation call site
 * in v2 asks here first: when the system animator duration scale is 0
 * (or the user has animations off), springs return their end value
 * immediately, pulses become static dots, ambient canvases render one
 * frozen frame, and page transitions become instant fades. One check,
 * everywhere, so no animation can ever run against the user's preference.
 *
 * <p>v6.0 SOVEREIGN: the user can also toggle Reduced Motion by hand in
 * Settings (EXPERIENCE &amp; HAPTICS) — that choice lives in the UI prefs
 * file and is honoured alongside the system animator scale, so ambient /
 * hero motion can be switched off any time without touching Developer
 * Options. The Tactile Haptics toggle in the same section gates every
 * performHapticFeedback call in the app through {@link #haptic} — a
 * haptic that is off is never felt, and no call site needs its own check.
 */
public final class MotionPrefs {

    /** User override for reduced motion (Settings → Experience & Haptics). */
    public static final String KEY_REDUCED_MOTION = "reduced_motion_user";
    /** User toggle for tactile haptics (Settings → Experience & Haptics). */
    public static final String KEY_TACTILE_HAPTICS = "tactile_haptics";

    private MotionPrefs() {
    }

    /** True when the system has animations disabled (duration scale == 0)
     *  OR the user switched Reduced Motion on in Settings. */
    public static boolean reducedMotion(Context ctx) {
        if (ctx == null) return false;
        try {
            if (ctx.getSharedPreferences(ThemeManager.PREFS_UI, Context.MODE_PRIVATE)
                    .getBoolean(KEY_REDUCED_MOTION, false)) {
                return true;
            }
        } catch (Exception e) {
            // A prefs read must never decide an animation: fall through to
            // the system scale below.
        }
        try {
            float scale = Settings.Global.getFloat(
                    ctx.getContentResolver(),
                    Settings.Global.ANIMATOR_DURATION_SCALE, 1f);
            return scale == 0f;
        } catch (Exception e) {
            return false;
        }
    }

    /** The user's Reduced Motion choice (false = follow the system only). */
    public static boolean userReducedMotion(Context ctx) {
        try {
            return ctx.getSharedPreferences(ThemeManager.PREFS_UI, Context.MODE_PRIVATE)
                    .getBoolean(KEY_REDUCED_MOTION, false);
        } catch (Exception e) {
            return false;
        }
    }

    public static void setUserReducedMotion(Context ctx, boolean on) {
        ctx.getSharedPreferences(ThemeManager.PREFS_UI, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_REDUCED_MOTION, on).apply();
    }

    /** True unless the user switched Tactile Haptics off in Settings. */
    public static boolean hapticsOn(Context ctx) {
        try {
            return ctx.getSharedPreferences(ThemeManager.PREFS_UI, Context.MODE_PRIVATE)
                    .getBoolean(KEY_TACTILE_HAPTICS, true);
        } catch (Exception e) {
            return true;
        }
    }

    public static void setHapticsOn(Context ctx, boolean on) {
        ctx.getSharedPreferences(ThemeManager.PREFS_UI, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_TACTILE_HAPTICS, on).apply();
    }

    /** The single haptic entry point for the whole app: performs the
     *  feedback only when Tactile Haptics is on. Null-safe. */
    public static void haptic(View v, int kind) {
        if (v == null) return;
        try {
            if (!hapticsOn(v.getContext())) return;
        } catch (Exception e) {
            return;
        }
        v.performHapticFeedback(kind);
    }
}
