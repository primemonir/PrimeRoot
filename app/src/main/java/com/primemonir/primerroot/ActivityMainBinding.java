package com.primemonir.primerroot;

import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

/**
 * Hand-written view binding for activity_main.xml + the four page layouts
 * (no viewbinding, no androidx). Every findViewById in one place, so a
 * renamed id fails here instead of somewhere in the middle of a run.
 *
 * <p>v2.0 APEX: the single-scroll column is gone. The four pages are the
 * ScrollViews themselves (scrollHome / scrollTools / scroll / scrollSettings);
 * the &lt;include&gt; tags carry no id so they do not override the page roots'
 * own ids. The settings gear (btnSettings) and the advanced-log switch are
 * gone: Settings lives on the nav pill, and the log is always on.
 */
public final class ActivityMainBinding {
    public final FrameLayout root;
    public final WallpaperView wallpaper;

    // Shell: top bar, nav pill, splash.
    public final FrameLayout topBar;
    public final View topBarBg;
    public final View topBarHairline;
    public final ImageView mark;
    public final TextView wordmark;
    public final TextView versionChip;
    public final ImageButton btnTheme;
    public final ImageButton btnDeviceInfo;
    public final FloatingNavView navPill;
    public final FrameLayout splashOverlay;
    public final ImageView splashMark;
    public final ImageView splashBolt;

    // Pages (the ScrollViews are the pages).
    public final ScrollView scrollHome;
    public final ScrollView scrollTools;
    public final ScrollView scroll;
    public final ScrollView scrollSettings;

    // Home: hero status card.
    public final LinearLayout statusCard;
    public final View statusDot;
    public final TextView statusTitle;
    public final TextView statusSub;
    public final TextView verifiedChip;
    public final TextView telemetryPct;
    public final TextView telemetrySu;
    public final TwoStepProgressView progress;
    public final TextView lifecycleStep1;
    public final TextView lifecycleStep2;
    public final TextView lifecycleStep3;
    public final PillButton btnRun;
    public final PillButton btnOpenManager;
    public final LinearLayout setupCard;
    public final LinearLayout rowSuManager;
    public final TextView managerState;
    public final PillButton btnManager;
    public final TextView chipAndroid;
    public final TextView chipKernel;
    public final TextView chipAbi;

    // Tools: Kernel & Root Lab.
    public final LinearLayout optionsCard;
    public final TextView modulesSubtitle;
    public final TextView modulesPill;
    public final Switch switchModules;
    public final LinearLayout expertLockBadge;
    public final PillButton btnUnlockExpert;
    public final LinearLayout rowAutorun;
    public final TextView tvAutorunTitle;
    public final TextView tvAutorunDesc;
    public final Switch switchAutorun;
    public final LinearLayout rowAutoReboot;
    public final TextView tvRebootTitle;
    public final TextView tvRebootDesc;
    public final Switch switchAutoReboot;
    public final LinearLayout rowRecovery;
    public final View recoveryDot;
    public final TextView recoveryState;
    public final LinearLayout rowSelfCheck;
    public final LinearLayout rowDeviceInfo;

    // Logs: Live Diagnostic Console.
    public final LinearLayout logCard;
    public final ImageButton btnShareLog;
    public final TextView logText;
    public final TextView logEmpty;
    public final TextView chipFilterAll;
    public final TextView chipFilterInfo;
    public final TextView chipFilterOk;
    public final TextView chipFilterWarn;
    public final TextView chipFilterErr;
    public final EditText logSearch;
    public final PillButton btnLogPause;
    public final Switch switchLogAutoscroll;
    public final ImageButton btnLogCopy;
    public final ImageButton btnLogExport;
    public final TextView footer;

    // Settings: Theme Studio, Wallpaper Engine, About.
    public final LinearLayout themePreviewCard;
    public final TextView themePreviewTitle;
    public final TextView themePreviewBody;
    public final PillButton themePreviewBtn;
    public final TextView segThemeLight;
    public final TextView segThemeDark;
    public final TextView segThemeSystem;
    public final LinearLayout swatchGold;
    public final LinearLayout swatchEmerald;
    public final LinearLayout swatchCobalt;
    public final LinearLayout swatchCrimson;
    public final TextView wpNone;
    public final TextView wpDots;
    public final TextView wpGrid;
    public final TextView wpRings;
    public final TextView wpWave;
    public final TextView wpCustom;
    public final PillButton btnPickWallpaper;
    public final TextView wallpaperCustomState;
    public final SeekBar sliderBlur;
    public final SeekBar sliderScrim;
    public final PillButton btnWallpaperReset;
    public final Switch switchExpert;
    public final TextView aboutVersion;
    public final TextView aboutAbi;
    public final LinearLayout rowAboutWebsite;
    public final LinearLayout rowAboutWhatsapp;
    public final LinearLayout rowAboutChangelog;
    public final LinearLayout rowAboutCredits;

    private ActivityMainBinding(View rootView) {
        root = (FrameLayout) rootView;
        wallpaper = rootView.findViewById(R.id.wallpaper);

        topBar = rootView.findViewById(R.id.topBar);
        topBarBg = rootView.findViewById(R.id.topBarBg);
        topBarHairline = rootView.findViewById(R.id.topBarHairline);
        mark = rootView.findViewById(R.id.mark);
        wordmark = rootView.findViewById(R.id.wordmark);
        versionChip = rootView.findViewById(R.id.versionChip);
        btnTheme = rootView.findViewById(R.id.btnTheme);
        btnDeviceInfo = rootView.findViewById(R.id.btnDeviceInfo);
        navPill = rootView.findViewById(R.id.navPill);
        splashOverlay = rootView.findViewById(R.id.splashOverlay);
        splashMark = rootView.findViewById(R.id.splashMark);
        splashBolt = rootView.findViewById(R.id.splashBolt);

        scrollHome = rootView.findViewById(R.id.scrollHome);
        scrollTools = rootView.findViewById(R.id.scrollTools);
        scroll = rootView.findViewById(R.id.scroll);
        scrollSettings = rootView.findViewById(R.id.scrollSettings);

        statusCard = rootView.findViewById(R.id.statusCard);
        statusDot = rootView.findViewById(R.id.statusDot);
        statusTitle = rootView.findViewById(R.id.statusTitle);
        statusSub = rootView.findViewById(R.id.statusSub);
        verifiedChip = rootView.findViewById(R.id.verifiedChip);
        telemetryPct = rootView.findViewById(R.id.telemetryPct);
        telemetrySu = rootView.findViewById(R.id.telemetrySu);
        progress = rootView.findViewById(R.id.progress);
        lifecycleStep1 = rootView.findViewById(R.id.lifecycleStep1);
        lifecycleStep2 = rootView.findViewById(R.id.lifecycleStep2);
        lifecycleStep3 = rootView.findViewById(R.id.lifecycleStep3);
        btnRun = rootView.findViewById(R.id.btnRun);
        btnOpenManager = rootView.findViewById(R.id.btnOpenManager);
        setupCard = rootView.findViewById(R.id.setupCard);
        rowSuManager = rootView.findViewById(R.id.rowSuManager);
        managerState = rootView.findViewById(R.id.managerState);
        btnManager = rootView.findViewById(R.id.btnManager);
        chipAndroid = rootView.findViewById(R.id.chipAndroid);
        chipKernel = rootView.findViewById(R.id.chipKernel);
        chipAbi = rootView.findViewById(R.id.chipAbi);

        optionsCard = rootView.findViewById(R.id.optionsCard);
        modulesSubtitle = rootView.findViewById(R.id.modulesSubtitle);
        modulesPill = rootView.findViewById(R.id.modulesPill);
        switchModules = rootView.findViewById(R.id.switchModules);
        expertLockBadge = rootView.findViewById(R.id.expertLockBadge);
        btnUnlockExpert = rootView.findViewById(R.id.btnUnlockExpert);
        rowAutorun = rootView.findViewById(R.id.rowAutorun);
        tvAutorunTitle = rootView.findViewById(R.id.tvAutorunTitle);
        tvAutorunDesc = rootView.findViewById(R.id.tvAutorunDesc);
        switchAutorun = rootView.findViewById(R.id.switchAutorun);
        rowAutoReboot = rootView.findViewById(R.id.rowAutoReboot);
        tvRebootTitle = rootView.findViewById(R.id.tvRebootTitle);
        tvRebootDesc = rootView.findViewById(R.id.tvRebootDesc);
        switchAutoReboot = rootView.findViewById(R.id.switchAutoReboot);
        rowRecovery = rootView.findViewById(R.id.rowRecovery);
        recoveryDot = rootView.findViewById(R.id.recoveryDot);
        recoveryState = rootView.findViewById(R.id.recoveryState);
        rowSelfCheck = rootView.findViewById(R.id.rowSelfCheck);
        rowDeviceInfo = rootView.findViewById(R.id.rowDeviceInfo);

        logCard = rootView.findViewById(R.id.logCard);
        btnShareLog = rootView.findViewById(R.id.btnShareLog);
        logText = rootView.findViewById(R.id.logText);
        logEmpty = rootView.findViewById(R.id.logEmpty);
        chipFilterAll = rootView.findViewById(R.id.chipFilterAll);
        chipFilterInfo = rootView.findViewById(R.id.chipFilterInfo);
        chipFilterOk = rootView.findViewById(R.id.chipFilterOk);
        chipFilterWarn = rootView.findViewById(R.id.chipFilterWarn);
        chipFilterErr = rootView.findViewById(R.id.chipFilterErr);
        logSearch = rootView.findViewById(R.id.logSearch);
        btnLogPause = rootView.findViewById(R.id.btnLogPause);
        switchLogAutoscroll = rootView.findViewById(R.id.switchLogAutoscroll);
        btnLogCopy = rootView.findViewById(R.id.btnLogCopy);
        btnLogExport = rootView.findViewById(R.id.btnLogExport);
        footer = rootView.findViewById(R.id.footer);

        themePreviewCard = rootView.findViewById(R.id.themePreviewCard);
        themePreviewTitle = rootView.findViewById(R.id.themePreviewTitle);
        themePreviewBody = rootView.findViewById(R.id.themePreviewBody);
        themePreviewBtn = rootView.findViewById(R.id.themePreviewBtn);
        segThemeLight = rootView.findViewById(R.id.segThemeLight);
        segThemeDark = rootView.findViewById(R.id.segThemeDark);
        segThemeSystem = rootView.findViewById(R.id.segThemeSystem);
        swatchGold = rootView.findViewById(R.id.swatchGold);
        swatchEmerald = rootView.findViewById(R.id.swatchEmerald);
        swatchCobalt = rootView.findViewById(R.id.swatchCobalt);
        swatchCrimson = rootView.findViewById(R.id.swatchCrimson);
        wpNone = rootView.findViewById(R.id.wpNone);
        wpDots = rootView.findViewById(R.id.wpDots);
        wpGrid = rootView.findViewById(R.id.wpGrid);
        wpRings = rootView.findViewById(R.id.wpRings);
        wpWave = rootView.findViewById(R.id.wpWave);
        wpCustom = rootView.findViewById(R.id.wpCustom);
        btnPickWallpaper = rootView.findViewById(R.id.btnPickWallpaper);
        wallpaperCustomState = rootView.findViewById(R.id.wallpaperCustomState);
        sliderBlur = rootView.findViewById(R.id.sliderBlur);
        sliderScrim = rootView.findViewById(R.id.sliderScrim);
        btnWallpaperReset = rootView.findViewById(R.id.btnWallpaperReset);
        switchExpert = rootView.findViewById(R.id.switchExpert);
        aboutVersion = rootView.findViewById(R.id.aboutVersion);
        aboutAbi = rootView.findViewById(R.id.aboutAbi);
        rowAboutWebsite = rootView.findViewById(R.id.rowAboutWebsite);
        rowAboutWhatsapp = rootView.findViewById(R.id.rowAboutWhatsapp);
        rowAboutChangelog = rootView.findViewById(R.id.rowAboutChangelog);
        rowAboutCredits = rootView.findViewById(R.id.rowAboutCredits);
    }

    public static ActivityMainBinding inflate(LayoutInflater inflater) {
        View rootView = inflater.inflate(R.layout.activity_main, null);
        return new ActivityMainBinding(rootView);
    }

    public View getRoot() {
        return root;
    }
}
