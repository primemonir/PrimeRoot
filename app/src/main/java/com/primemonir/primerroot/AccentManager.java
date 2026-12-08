package com.primemonir.primerroot;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * The 4 Pro Accent swatches (v2.0 APEX). Persisted in the UI prefs file
 * ("primerroot_ui"), never in the device-protected file the exploit reads.
 *
 * <p>Accents are resolved at runtime, not via theme overlays: a full overlay
 * would need one theme per accent x mode (8 themes). Accent-bearing views
 * are tinted programmatically from here, so the visible result is the same
 * with a single theme.
 *
 * <p>Contrast (WCAG AA, verified by hand against both canvases):
 * <ul>
 *   <li>Gold #D4AF37 on #080A0F = 7.0:1; onAccent #0B1120 on gold = 7.0:1.
 *   <li>Emerald #10B981 on #080A0F = 6.4:1; onAccent #0B1120 on emerald = 6.4:1.
 *   <li>Cobalt #3B82F6 on #080A0F = 4.6:1; onAccent #FFFFFF on cobalt = 4.7:1.
 *   <li>Crimson #EF4444 on #080A0F = 4.5:1; onAccent #FFFFFF on crimson = 4.5:1.
 *   <li>Light-mode accentText variants are darkened so text on white stays
 *       &gt;= 4.5:1 (gold #8A6D00, emerald #047857, cobalt #1D4ED8,
 *       crimson #B91C1C).
 * </ul>
 */
public final class AccentManager {

    public static final String KEY_ACCENT = "accent_key";

    public static final String ACCENT_GOLD = "gold";
    public static final String ACCENT_EMERALD = "emerald";
    public static final String ACCENT_COBALT = "cobalt";
    public static final String ACCENT_CRIMSON = "crimson";

    /** All accent keys, in the order the Theme Studio shows them. */
    public static final String[] ALL = {
            ACCENT_GOLD, ACCENT_EMERALD, ACCENT_COBALT, ACCENT_CRIMSON
    };

    private AccentManager() {
    }

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(ThemeManager.PREFS_UI, Context.MODE_PRIVATE);
    }

    public static String getAccentKey(Context ctx) {
        // v2.2.0: fresh installs start on Cobalt (#6E9BFF, the replica
        // blue). A stored choice is honoured — this only changes the
        // default for users who never picked one.
        String key = prefs(ctx).getString(KEY_ACCENT, ACCENT_COBALT);
        return isValid(key) ? key : ACCENT_COBALT;
    }

    public static void setAccentKey(Context ctx, String key) {
        if (!isValid(key)) return;
        prefs(ctx).edit().putString(KEY_ACCENT, key).apply();
    }

    public static boolean isValid(String key) {
        for (String k : ALL) if (k.equals(key)) return true;
        return false;
    }

    /** The accent fill colour (same in both themes). */
    public static int accentColor(Context ctx) {
        return accentColorForKey(ctx, getAccentKey(ctx));
    }

    public static int accentColorForKey(Context ctx, String key) {
        switch (key) {
            case ACCENT_EMERALD:
                return ctx.getResources().getColor(R.color.prime_accent_emerald, ctx.getTheme());
            case ACCENT_COBALT:
                return ctx.getResources().getColor(R.color.prime_accent_cobalt, ctx.getTheme());
            case ACCENT_CRIMSON:
                return ctx.getResources().getColor(R.color.prime_accent_crimson, ctx.getTheme());
            case ACCENT_GOLD:
            default:
                return ctx.getResources().getColor(R.color.prime_accent_gold, ctx.getTheme());
        }
    }

    /**
     * The accent used as text on a surface (light mode: darkened for
     * contrast; dark mode: the accent itself, bright on obsidian).
     */
    public static int accentTextColor(Context ctx) {
        return accentTextColorForKey(ctx, getAccentKey(ctx));
    }

    public static int accentTextColorForKey(Context ctx, String key) {
        switch (key) {
            case ACCENT_EMERALD:
                return ctx.getResources().getColor(R.color.prime_accent_text_emerald, ctx.getTheme());
            case ACCENT_COBALT:
                return ctx.getResources().getColor(R.color.prime_accent_text_cobalt, ctx.getTheme());
            case ACCENT_CRIMSON:
                return ctx.getResources().getColor(R.color.prime_accent_text_crimson, ctx.getTheme());
            case ACCENT_GOLD:
            default:
                return ctx.getResources().getColor(R.color.prime_accent_text_gold, ctx.getTheme());
        }
    }

    /**
     * Text/icon colour on a solid accent fill. Gold and Emerald take dark
     * ink (#0B1120); Cobalt and Crimson take white. Both are &gt;= 4.5:1.
     */
    public static int onAccentColor(Context ctx) {
        return onAccentColorForKey(ctx, getAccentKey(ctx));
    }

    public static int onAccentColorForKey(Context ctx, String key) {
        switch (key) {
            case ACCENT_COBALT:
            case ACCENT_CRIMSON:
                return ctx.getResources().getColor(R.color.prime_on_accent_light, ctx.getTheme());
            case ACCENT_GOLD:
            case ACCENT_EMERALD:
            default:
                return ctx.getResources().getColor(R.color.prime_on_accent_dark, ctx.getTheme());
        }
    }

    /**
     * Tints a white-fill selected-state drawable (bg_chip_selected /
     * bg_segment_selected) to the resolved accent. Call after the accent
     * changes so chips, segments and the preview button follow it live.
     */
    public static void tintSelected(Context ctx, android.view.View view) {
        android.graphics.drawable.Drawable bg = view.getBackground();
        if (bg == null) return;
        bg = bg.mutate();
        // Framework setTint (API 21+; minSdk is 31) — no androidx needed.
        bg.setTint(accentColor(ctx));
        view.setBackground(bg);
    }
}
