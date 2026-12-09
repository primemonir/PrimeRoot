package com.primemonir.primerroot;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;

/**
 * Theme (Light / Dark / System) and wallpaper selection.
 *
 * <p>Stored in a separate credential-protected prefs file ("primerroot_ui"),
 * NOT in the device-protected "primerroot" file the exploit reads — the theme
 * is UI-only, and keeping it out of the file bootstrap.c parses means a UI
 * preference can never confuse the native side.
 *
 * <p>No appcompat: the night mode is applied by overriding the configuration's
 * uiMode in attachBaseContext, which makes the values-night resources resolve.
 * A theme change therefore needs the activity to recreate.
 */
public final class ThemeManager {
    public static final String PREFS_UI = "primerroot_ui";
    public static final String KEY_THEME = "theme_mode";
    public static final String KEY_WALLPAPER = "wallpaper_mode";
    /** Custom photo wallpaper (filesDir/custom_wallpaper.jpg), set by the
     *  Settings photo picker. Empty = no custom photo. */
    public static final String KEY_CUSTOM_WALLPAPER = "custom_wallpaper";
    /** Blur intensity 0..100 for the custom photo (RenderEffect, API 31+). */
    public static final String KEY_WALLPAPER_BLUR = "wallpaper_blur";
    /** Contrast scrim 20..85 (%) darkening the wallpaper under the cards. */
    public static final String KEY_WALLPAPER_SCRIM = "wallpaper_scrim";

    public static final String THEME_SYSTEM = "system";
    public static final String THEME_LIGHT = "light";
    public static final String THEME_DARK = "dark";

    /** v2.2.1: one-time migration flag. Phones that already stored
     *  "system" (Prime's included — his system theme is light, which is
     *  why v2.2.0 booted white) are moved to "dark" exactly once on the
     *  first v2.2.1 launch. A later EXPLICIT System choice in Theme
     *  Studio is respected: the flag is already set, so the migration
     *  never runs again. */
    public static final String KEY_DARK_MIGRATED = "migrated_to_dark_default_v221";

    /** v3.0: the v2.2.2 screenshots still read theme=system with a LIGHT
     *  UI — Prime re-picked System in Theme Studio (or the v2.2.1 flag
     *  was set while "system" was re-stored afterwards), so the old
     *  migration no longer fires. This second one-time pass moves any
     *  stored "system" to "dark" once more, so v3.0 launches dark even
     *  for a phone that drifted back to System. An EXPLICIT System
     *  choice made AFTER this pass is still respected. */
    public static final String KEY_DARK_MIGRATED_V30 = "migrated_to_dark_default_v300";

    public static final String WALLPAPER_NONE = "none";
    public static final String WALLPAPER_GRID = "grid";
    public static final String WALLPAPER_RINGS = "rings";
    public static final String WALLPAPER_DOTS = "dots";
    public static final String WALLPAPER_WAVE = "wave";
    public static final String WALLPAPER_CUSTOM = "custom";

    /** All ambient canvas modes, in the order the Settings picker shows them. */
    public static final String[] WALLPAPER_MODES = {
            WALLPAPER_NONE, WALLPAPER_DOTS, WALLPAPER_GRID,
            WALLPAPER_RINGS, WALLPAPER_WAVE, WALLPAPER_CUSTOM
    };

    private ThemeManager() {
    }

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(PREFS_UI, Context.MODE_PRIVATE);
    }

    public static String getThemeMode(Context ctx) {
        // v2.2.1: Dark is the default. v2.2.0 defaulted to SYSTEM and
        // Prime's phone runs a light system theme, so the app booted
        // white (light prime_paper) even though the dark #101318 canvas
        // existed in values-night — it was just never selected.
        return prefs(ctx).getString(KEY_THEME, THEME_DARK);
    }

    /** v2.2.1 one-time migration: a stored "system" becomes "dark".
     *  Runs before the theme resolves (see {@link #wrap}), so the very
     *  first v2.2.1 launch already paints dark. Idempotent: the flag is
     *  set on the first pass whatever the stored value was, so an
     *  explicit later choice is never overwritten. Safe to call from
     *  attachBaseContext — apply() updates the in-memory prefs
     *  synchronously, so the getThemeMode() right after it sees "dark". */
    public static void migrateStoredSystemToDark(Context ctx) {
        SharedPreferences sp = prefs(ctx);
        if (sp.getBoolean(KEY_DARK_MIGRATED, false)) return;
        SharedPreferences.Editor ed = sp.edit();
        if (THEME_SYSTEM.equals(sp.getString(KEY_THEME, THEME_DARK))) {
            ed.putString(KEY_THEME, THEME_DARK);
        }
        ed.putBoolean(KEY_DARK_MIGRATED, true);
        ed.apply();
    }

    /** v3.0 second pass: same move, new flag — see KEY_DARK_MIGRATED_V30. */
    public static void migrateStoredSystemToDarkV30(Context ctx) {
        SharedPreferences sp = prefs(ctx);
        if (sp.getBoolean(KEY_DARK_MIGRATED_V30, false)) return;
        SharedPreferences.Editor ed = sp.edit();
        if (THEME_SYSTEM.equals(sp.getString(KEY_THEME, THEME_DARK))) {
            ed.putString(KEY_THEME, THEME_DARK);
        }
        ed.putBoolean(KEY_DARK_MIGRATED_V30, true);
        ed.apply();
    }

    public static void setThemeMode(Context ctx, String mode) {
        prefs(ctx).edit().putString(KEY_THEME, mode).apply();
    }

    public static String getWallpaperMode(Context ctx) {
        return prefs(ctx).getString(KEY_WALLPAPER, WALLPAPER_NONE);
    }

    public static void setWallpaperMode(Context ctx, String mode) {
        prefs(ctx).edit().putString(KEY_WALLPAPER, mode).apply();
    }

    /** True when a custom photo has been picked and its file still exists. */
    public static boolean hasCustomWallpaper(Context ctx) {
        if (!prefs(ctx).getBoolean(KEY_CUSTOM_WALLPAPER, false)) return false;
        return new java.io.File(ctx.getFilesDir(), "custom_wallpaper.jpg").exists();
    }

    public static void setCustomWallpaper(Context ctx, boolean on) {
        prefs(ctx).edit().putBoolean(KEY_CUSTOM_WALLPAPER, on).apply();
    }

    public static int getWallpaperBlur(Context ctx) {
        return prefs(ctx).getInt(KEY_WALLPAPER_BLUR, 0);
    }

    public static void setWallpaperBlur(Context ctx, int blur0to100) {
        prefs(ctx).edit().putInt(KEY_WALLPAPER_BLUR,
                Math.max(0, Math.min(100, blur0to100))).apply();
    }

    public static int getWallpaperScrim(Context ctx) {
        return prefs(ctx).getInt(KEY_WALLPAPER_SCRIM, 45);
    }

    public static void setWallpaperScrim(Context ctx, int scrim20to85) {
        prefs(ctx).edit().putInt(KEY_WALLPAPER_SCRIM,
                Math.max(20, Math.min(85, scrim20to85))).apply();
    }

    /** Returns a context whose resources resolve to the chosen theme. Call
     *  from attachBaseContext, before any view is inflated. Runs the
     *  v2.2.1 stored-"system" → "dark" migration first, so a phone that
     *  already stored "system" paints dark on its first v2.2.1 launch. */
    public static Context wrap(Context base) {
        migrateStoredSystemToDark(base);
        migrateStoredSystemToDarkV30(base);
        String mode = getThemeMode(base);
        if (THEME_SYSTEM.equals(mode)) return base;
        int night = THEME_DARK.equals(mode)
                ? Configuration.UI_MODE_NIGHT_YES
                : Configuration.UI_MODE_NIGHT_NO;
        Configuration config = new Configuration(base.getResources().getConfiguration());
        config.uiMode = (config.uiMode & ~Configuration.UI_MODE_NIGHT_MASK) | night;
        return base.createConfigurationContext(config);
    }
}
