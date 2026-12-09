package com.primemonir.primerroot;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.widget.Switch;
import android.widget.TextView;

/**
 * Settings: appearance (theme + wallpaper), root options (expert mode), and
 * About — Prime Monir, his links, and the upstream credit. Nothing here
 * touches the exploit; it only writes preferences MainActivity reads back.
 */
public class SettingsActivity extends Activity {
    private static final String TAG = "primerroot";

    private WallpaperView wallpaper;
    private String themeMode;
    private String wallpaperMode;

    private TextView themeLight;
    private TextView themeDark;
    private TextView themeSystem;
    private TextView wpNone;
    private TextView wpGrid;
    private TextView wpRings;
    private TextView wpDots;

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(ThemeManager.wrap(ScaleFix.wrap(newBase)));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        wallpaper = findViewById(R.id.wallpaper);
        themeMode = ThemeManager.getThemeMode(this);
        wallpaperMode = ThemeManager.getWallpaperMode(this);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        // Theme segmented control.
        themeLight = findViewById(R.id.themeLight);
        themeDark = findViewById(R.id.themeDark);
        themeSystem = findViewById(R.id.themeSystem);
        themeLight.setOnClickListener(v -> setTheme(ThemeManager.THEME_LIGHT));
        themeDark.setOnClickListener(v -> setTheme(ThemeManager.THEME_DARK));
        themeSystem.setOnClickListener(v -> setTheme(ThemeManager.THEME_SYSTEM));
        paintTheme();

        // Wallpaper segmented control.
        wpNone = findViewById(R.id.wpNone);
        wpGrid = findViewById(R.id.wpGrid);
        wpRings = findViewById(R.id.wpRings);
        wpDots = findViewById(R.id.wpDots);
        wpNone.setOnClickListener(v -> setWallpaper(ThemeManager.WALLPAPER_NONE));
        wpGrid.setOnClickListener(v -> setWallpaper(ThemeManager.WALLPAPER_GRID));
        wpRings.setOnClickListener(v -> setWallpaper(ThemeManager.WALLPAPER_RINGS));
        wpDots.setOnClickListener(v -> setWallpaper(ThemeManager.WALLPAPER_DOTS));
        paintWallpaper();

        // Expert mode: the same device-protected prefs file the exploit and
        // BootReceiver read ("primerroot"), so the flag survives here and
        // gates Autorun / Auto reboot / the recovery writers on the main screen.
        SharedPreferences sp = createDeviceProtectedStorageContext()
                .getSharedPreferences("primerroot", MODE_PRIVATE);
        Switch expert = findViewById(R.id.switchExpert);
        expert.setChecked(sp.getBoolean("expert_mode", false));
        expert.setOnCheckedChangeListener((btn, on) ->
                sp.edit().putBoolean("expert_mode", on).apply());

        // About.
        TextView version = findViewById(R.id.aboutVersion);
        version.setText(getString(R.string.version_format, BuildConfig.VERSION_NAME));
        findViewById(R.id.linkWebsite).setOnClickListener(v ->
                openUrl("https://prime-web.netlify.app/"));
        findViewById(R.id.linkWhatsapp).setOnClickListener(v ->
                openUrl("https://chat.whatsapp.com/G3fj286qXSH084ImYzkT5U?s=cl&p=a&iam=2"));
        findViewById(R.id.linkTelegram).setOnClickListener(v ->
                openUrl("https://t.me/Primemonir"));
        findViewById(R.id.linkYoutube).setOnClickListener(v ->
                openUrl("https://youtube.com/@pm-tech01"));
        findViewById(R.id.linkSource).setOnClickListener(v ->
                openUrl("https://github.com/primemonir/PrimeRoot"));
    }

    private void setTheme(String mode) {
        if (mode.equals(themeMode)) return;
        themeMode = mode;
        ThemeManager.setThemeMode(this, mode);
        paintTheme();
        // The night mode is read in attachBaseContext, so the activity has to
        // be recreated for the new theme to apply everywhere.
        recreate();
    }

    private void setWallpaper(String mode) {
        if (mode.equals(wallpaperMode)) return;
        wallpaperMode = mode;
        ThemeManager.setWallpaperMode(this, mode);
        paintWallpaper();
        wallpaper.refresh();
    }

    /** Selected segment: gold fill, ink text. Unselected: hairline outline,
     *  primary text. */
    private void paintSegment(TextView v, boolean selected) {
        v.setBackgroundResource(selected
                ? R.drawable.bg_segment_selected : R.drawable.bg_segment);
        v.setTextColor(getColor(selected
                ? R.color.prime_ink : R.color.prime_text_primary));
    }

    private void paintTheme() {
        paintSegment(themeLight, ThemeManager.THEME_LIGHT.equals(themeMode));
        paintSegment(themeDark, ThemeManager.THEME_DARK.equals(themeMode));
        paintSegment(themeSystem, ThemeManager.THEME_SYSTEM.equals(themeMode));
    }

    private void paintWallpaper() {
        paintSegment(wpNone, ThemeManager.WALLPAPER_NONE.equals(wallpaperMode));
        paintSegment(wpGrid, ThemeManager.WALLPAPER_GRID.equals(wallpaperMode));
        paintSegment(wpRings, ThemeManager.WALLPAPER_RINGS.equals(wallpaperMode));
        paintSegment(wpDots, ThemeManager.WALLPAPER_DOTS.equals(wallpaperMode));
    }

    private void openUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            Log.i(TAG, "no browser for " + url);
        }
    }
}
