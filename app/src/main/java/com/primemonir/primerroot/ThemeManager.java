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

    /** v6.0 SOVEREIGN: the v2.2.1 / v3.0 one-time migrations that moved a
     *  stored "system" to "dark" are DELETED. They made the app boot dark
     *  even for users who never chose Dark, and they would defeat the v6.0
     *  SYSTEM default below (a fresh install stores nothing, so the
     *  migration would have converted the default straight back to dark).
     *  Stored values are now left exactly as the user left them: an
     *  explicit Light / Dark pick is respected, and anything the old
     *  migrations wrote stays until the user re-picks in Settings. */
    public static final String KEY_DARK_MIGRATED = "migrated_to_dark_default_v221";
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
        // v6.0 SOVEREIGN: SYSTEM is the default. A fresh install mirrors
        // the Android OS Dark/Light setting on first launch; the user can
        // still override to Light or Dark in Settings, and a stored
        // explicit choice is always respected (see the note on the
        // deleted v2.2.1/v3.0 migrations above).
        return prefs(ctx).getString(KEY_THEME, THEME_SYSTEM);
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
     *  from attachBaseContext, before any view is inflated. v6.0: no
     *  migration runs here any more — the v2.2.1/v3.0 stored-"system" →
     *  "dark" passes are deleted, so a fresh install resolves SYSTEM. */
    public static Context wrap(Context base) {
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
