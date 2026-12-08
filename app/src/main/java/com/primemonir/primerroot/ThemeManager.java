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

    public static final String THEME_SYSTEM = "system";
    public static final String THEME_LIGHT = "light";
    public static final String THEME_DARK = "dark";

    public static final String WALLPAPER_NONE = "none";
    public static final String WALLPAPER_GRID = "grid";
    public static final String WALLPAPER_RINGS = "rings";
    public static final String WALLPAPER_DOTS = "dots";

    private ThemeManager() {
    }

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(PREFS_UI, Context.MODE_PRIVATE);
    }

    public static String getThemeMode(Context ctx) {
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

    /** Returns a context whose resources resolve to the chosen theme. Call
     *  from attachBaseContext, before any view is inflated. */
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
