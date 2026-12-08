package com.primemonir.primerroot;

import android.content.Context;
import android.provider.Settings;

/**
 * Reduced-motion gate. Every animation call site in v2 asks here first:
 * when the system animator duration scale is 0 (or the user has animations
 * off), springs return their end value immediately, pulses become static
 * dots, ambient canvases render one frozen frame, and page transitions
 * become instant fades. One check, everywhere, so no animation can ever
 * run against the user's preference.
 */
public final class MotionPrefs {

    private MotionPrefs() {
    }

    /** True when the system has animations disabled (duration scale == 0). */
    public static boolean reducedMotion(Context ctx) {
        try {
            float scale = Settings.Global.getFloat(
                    ctx.getContentResolver(),
                    Settings.Global.ANIMATOR_DURATION_SCALE, 1f);
            return scale == 0f;
        } catch (Exception e) {
            return false;
        }
    }
}
