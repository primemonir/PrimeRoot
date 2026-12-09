package com.primemonir.primerroot;

import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

/**
 * Hand-written view binding for activity_main.xml + the page layouts
 * (no viewbinding, no androidx). Every findViewById in one place, so a
 * renamed id fails here instead of somewhere in the middle of a run.
 *
 * <p>v2.2.1 CRITICAL FIX: the header is ONLY the 30dp logo + bold
 * "PrimeRoot" (versionChip / btnTheme / btnDeviceInfo are gone — version
 * lives in About, theme via the hero Dark toggle, device info via the
 * hero chevron / About page), and the pageHost weight-1 LinearLayout is
 * GONE — the shell is a RelativeLayout (topBar alignParentTop, each
 * page layout_below topBar + alignParentBottom), so there is ZERO
 * layout_weight on the launch path. The "PrimeRoot — loading…" fallback
 * is deleted entirely.
 *
 * <p>Kept (GONE) inside the inlined Home so every backend call site
 * keeps working: the TwoStepProgressView (progress), the lifecycle
 * strip, and the device telemetry chips. The visible hero bars are
 * plain ProgressBars driven from the same setSeg1/setSeg2 state.
 */
public final class ActivityMainBinding {
    public final FrameLayout root;
    public final WallpaperView wallpaper;

    // Shell: slim top bar (v3.0: 28dp logo + wordmark + live status pill
    // + About icon), floating morphing pill nav, splash. Search is GONE.
    public final FrameLayout topBar;
    public final View topBarBg;
    public final View topBarHairline;
    public final ImageView mark;
    public final TextView wordmark;
    // v1.0.0 FINAL slim header: brand group shows ONLY on Home; the
    // per-page title + one contextual action replace it elsewhere.
    public final LinearLayout brandGroup;
    public final TextView pageTitle;
    public final ImageButton pageAction;
    public final TextView headerStatusPill;
    // v5.1 TITANIUM POLISH fields.
    public final LinearLayout topBarContent;
    public final LinearLayout headerActivityPill;
    public final View headerActivityDot;
    public final LinearLayout heroActionRow;
    public final PillButton btnHeroOpenManager;
    public final TextView copyBanner;
    public final LinearLayout spotlightCard;
    public final LinearLayout rowSpotWebsite;
    public final LinearLayout rowSpotCommunity;
    public final LinearLayout rowSpotWhatsNew;
    public final LinearLayout rowSpotCredits;
    public final ImageButton btnHeaderAbout;
    public final FloatingNavView floatingNav;
    public final FrameLayout splashOverlay;
    public final BootSplashView splashBoot;
    // v1.0.0 FINAL: sticky About header (lives outside the About
    // ScrollView so it never scrolls away).
    public final FrameLayout aboutTopBar;
    public final View aboutTopBarBg;
    public final LinearLayout aboutTopBarContent;

    // Pages (the ScrollViews are the pages).
    public final ScrollView scrollHome;
    public final ScrollView scrollTools;
    public final ScrollView scroll;
    public final ScrollView scrollSettings;
    public final ScrollView scrollAbout;

    // Home: hero status card.
    public final FrameLayout statusCard;
    public final View statusDot;
    public final TextView statusTitle;
    public final TextView statusSub;
    public final TextView verifiedChip;
    public final TextView telemetryPct;
    public final TextView telemetrySu;
    public final TextView heroVersionLine;
    // v1.0.0 FINAL: the living hero canvas + travelling bar pulses.
    public final HeroAmbientView heroAmbient;
    public final View heroPulsePatch;
    public final View heroPulseSu;
    public final ProgressBar heroBarPatch;
    public final ProgressBar heroBarSu;
    public final TextView heroCapPatch;
    public final TextView heroCapSu;
    public final TwoStepProgressView progress;
    public final TextView lifecycleStep1;
    public final TextView lifecycleStep2;
    public final TextView lifecycleStep3;
    public final TextView stripSub;
    public final PillButton btnRun;
    public final PillButton btnRebootChip;
    public final TextView chipAndroid;
    public final TextView chipKernel;
    public final TextView chipAbi;
    // Home: 4 circular quick toggles + 4 bento cards.
    public final LinearLayout togModules;
    public final LinearLayout togAutorun;
    public final LinearLayout togDark;
    public final LinearLayout togAutoReboot;
    public final TextView bentoManagerBadge;
    public final LinearLayout cardRootManager;
    public final LinearLayout cardLiveLogs;
    public final LinearLayout cardAppearance;
    public final LinearLayout cardRecovery;

    // About & Hardware page.
    public final ImageButton btnAboutBack;
    // v1.0.0: Copy Report is a compact 34dp icon-pill, not a text pill.
    public final ImageButton btnCopyReport;
    public final RadarRingsView aboutRings;
    public final TextView aboutVersionPill;
    public final LinearLayout aboutTelemetryRow;
    public final LinearLayout aboutTelemetryBox;
    public final ImageView aboutTelemetryChevron;
    public final TextView aboutModel;
    public final TextView aboutModelSub;
    public final TextView aboutChipAndroid;
    public final TextView aboutChipManager;
    public final TextView aboutChipDev;
    public final TextView hwCpuValue;
    public final TextView hwCpuSub;
    public final TextView hwMemValue;
    public final TextView hwMemSub;
    public final TextView hwStorageValue;
    public final TextView hwStorageSub;
    public final ProgressBar hwStorageBar;
    public final TextView hwDisplayValue;
    public final TextView hwDisplaySub;
    public final TextView hwBatteryValue;
    public final TextView hwBatterySub;
    public final TextView hwKernelValue;
    public final TextView hwKernelSub;
    // v1.0.0 FINAL: rowAboutSite / rowAboutCommunity are GONE — the
    // duplicate Developer card that held them is deleted; the unified
    // spotlight card (rowSpot*) is the only Developer & Brand card.

    // Tools: Kernel & Root Lab — v5.0: three sculptural bento cards.
    public final LinearLayout cardManagerModules;
    public final LinearLayout cardExpertAutomation;
    public final LinearLayout cardSystemUtilities;
    public final LinearLayout rowRootManager;
    public final TextView managerBadge;
    public final TextView managerPkgText;
    public final ImageView expertLockIcon;
    public final TextView expertStatePill;
    public final LinearLayout rowRebootDevice;
    public final TextView selfCheckState;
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
    public final ImageView recoveryDot;
    public final TextView recoveryState;
    public final LinearLayout rowSelfCheck;
    public final LinearLayout rowDeviceInfo;

    // Logs: Live Diagnostic Console — v5.0: stepper, banner, terminal header.
    // v1.0.0: connected track + fill, collapsible search, pill controls.
    public final LinearLayout logStepper;
    public final View stepTrackBg;
    public final View stepTrackFill;
    public final TextView logStepState;
    public final TextView logStepTimer;
    public final TextView stepNode1;
    public final TextView stepLabel1;
    public final TextView stepNode2;
    public final TextView stepLabel2;
    public final TextView stepNode3;
    public final TextView stepLabel3;
    public final TextView stepNode4;
    public final TextView stepLabel4;
    public final LinearLayout rootSuccessBanner;
    public final TextView rootSuccessText;
    public final ProgressBar rootSuccessProgress;
    public final PillButton btnStayHere;
    public final View logLiveDot;
    public final TextView logLiveLabel;
    public final TextView logLineCount;
    public final TextView logManagerName;
    public final PillButton btnLogRunNow;
    public final LinearLayout logCard;
    public final ImageButton btnShareLog;
    public final TextView logText;
    public final TextView logEmpty;
    public final View logEmptyCursor;
    public final LinearLayout logSearchBox;
    public final ImageButton btnLogSearchToggle;
    public final TextView logAutoscrollPill;
    public final TextView chipFilterAll;
    public final TextView chipFilterInfo;
    public final TextView chipFilterOk;
    public final TextView chipFilterWarn;
    public final TextView chipFilterErr;
    public final EditText logSearch;
    public final PillButton btnLogPause;
    public final ImageButton btnLogCopy;
    public final ImageButton btnLogExport;

    // Settings: Theme Studio, Wallpaper Engine, About.
    // v1.0.0: sliding segment indicator + 56dp live swatch strip.
    // v1.0.0 FINAL: segIndicator is GONE — the selected segment
    // carries its own solid accent fill (see refreshThemeStudio).
    public final View ringGold;
    public final View ringEmerald;
    public final View ringCobalt;
    public final View ringCrimson;
    public final ImageView checkGold;
    public final ImageView checkEmerald;
    public final ImageView checkCobalt;
    public final ImageView checkCrimson;
    public final LinearLayout accentStrip;
    public final View stripTileCanvas;
    public final View stripTileCard;
    public final View stripTileAccent;
    public final TextView stripMeta;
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
    public final LinearLayout wallpaperCustomPanel;
    public final ImageView wallpaperThumb;
    public final PillButton btnPickWallpaper;
    public final TextView wallpaperCustomState;
    public final SeekBar sliderBlur;
    public final TextView sliderBlurValue;
    public final SeekBar sliderScrim;
    public final TextView sliderScrimValue;
    public final PillButton btnWallpaperReset;
    // v1.0.0 §4 sections 2–3: manager row, auto-open, expert, haptics,
    // reduced motion + the About Device row in section 4.
    public final LinearLayout rowSettingsManager;
    public final TextView settingsManagerName;
    public final ImageView settingsExpertIcon;
    public final Switch switchAutoOpen;
    public final Switch switchHaptics;
    public final Switch switchReducedMotion;
    public final LinearLayout rowSettingsAboutDevice;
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
        headerStatusPill = rootView.findViewById(R.id.headerStatusPill);
        brandGroup = rootView.findViewById(R.id.brandGroup);
        pageTitle = rootView.findViewById(R.id.pageTitle);
        pageAction = rootView.findViewById(R.id.pageAction);
        topBarContent = rootView.findViewById(R.id.topBarContent);
        headerActivityPill = rootView.findViewById(R.id.headerActivityPill);
        headerActivityDot = rootView.findViewById(R.id.headerActivityDot);
        heroActionRow = rootView.findViewById(R.id.heroActionRow);
        btnHeroOpenManager = rootView.findViewById(R.id.btnHeroOpenManager);
        copyBanner = rootView.findViewById(R.id.copyBanner);
        spotlightCard = rootView.findViewById(R.id.spotlightCard);
        rowSpotWebsite = rootView.findViewById(R.id.rowSpotWebsite);
        rowSpotCommunity = rootView.findViewById(R.id.rowSpotCommunity);
        rowSpotWhatsNew = rootView.findViewById(R.id.rowSpotWhatsNew);
        rowSpotCredits = rootView.findViewById(R.id.rowSpotCredits);
        btnHeaderAbout = rootView.findViewById(R.id.btnHeaderAbout);
        floatingNav = rootView.findViewById(R.id.floatingNav);
        splashOverlay = rootView.findViewById(R.id.splashOverlay);
        splashBoot = rootView.findViewById(R.id.splashBoot);
        aboutTopBar = rootView.findViewById(R.id.aboutTopBar);
        aboutTopBarBg = rootView.findViewById(R.id.aboutTopBarBg);
        aboutTopBarContent = rootView.findViewById(R.id.aboutTopBarContent);

        scrollHome = rootView.findViewById(R.id.scrollHome);
        scrollTools = rootView.findViewById(R.id.scrollTools);
        scroll = rootView.findViewById(R.id.scroll);
        scrollSettings = rootView.findViewById(R.id.scrollSettings);
        scrollAbout = rootView.findViewById(R.id.scrollAbout);

        statusCard = rootView.findViewById(R.id.statusCard);
        statusDot = rootView.findViewById(R.id.statusDot);
        statusTitle = rootView.findViewById(R.id.statusTitle);
        statusSub = rootView.findViewById(R.id.statusSub);
        verifiedChip = rootView.findViewById(R.id.verifiedChip);
        telemetryPct = rootView.findViewById(R.id.telemetryPct);
        telemetrySu = rootView.findViewById(R.id.telemetrySu);
        heroVersionLine = rootView.findViewById(R.id.heroVersionLine);
        heroAmbient = rootView.findViewById(R.id.heroAmbient);
        heroPulsePatch = rootView.findViewById(R.id.heroPulsePatch);
        heroPulseSu = rootView.findViewById(R.id.heroPulseSu);
        heroBarPatch = rootView.findViewById(R.id.heroBarPatch);
        heroBarSu = rootView.findViewById(R.id.heroBarSu);
        heroCapPatch = rootView.findViewById(R.id.heroCapPatch);
        heroCapSu = rootView.findViewById(R.id.heroCapSu);
        progress = rootView.findViewById(R.id.progress);
        lifecycleStep1 = rootView.findViewById(R.id.lifecycleStep1);
        lifecycleStep2 = rootView.findViewById(R.id.lifecycleStep2);
        lifecycleStep3 = rootView.findViewById(R.id.lifecycleStep3);
        stripSub = rootView.findViewById(R.id.stripSub);
        btnRun = rootView.findViewById(R.id.btnRun);
        btnRebootChip = rootView.findViewById(R.id.btnRebootChip);
        chipAndroid = rootView.findViewById(R.id.chipAndroid);
        chipKernel = rootView.findViewById(R.id.chipKernel);
        chipAbi = rootView.findViewById(R.id.chipAbi);
        togModules = rootView.findViewById(R.id.togModules);
        togAutorun = rootView.findViewById(R.id.togAutorun);
        togDark = rootView.findViewById(R.id.togDark);
        togAutoReboot = rootView.findViewById(R.id.togAutoReboot);
        bentoManagerBadge = rootView.findViewById(R.id.bentoManagerBadge);
        cardRootManager = rootView.findViewById(R.id.cardRootManager);
        cardLiveLogs = rootView.findViewById(R.id.cardLiveLogs);
        cardAppearance = rootView.findViewById(R.id.cardAppearance);
        cardRecovery = rootView.findViewById(R.id.cardRecovery);

        btnAboutBack = rootView.findViewById(R.id.btnAboutBack);
        btnCopyReport = rootView.findViewById(R.id.btnCopyReport);
        aboutRings = rootView.findViewById(R.id.aboutRings);
        aboutVersionPill = rootView.findViewById(R.id.aboutVersionPill);
        aboutTelemetryRow = rootView.findViewById(R.id.aboutTelemetryRow);
        aboutTelemetryBox = rootView.findViewById(R.id.aboutTelemetryBox);
        aboutTelemetryChevron = rootView.findViewById(R.id.aboutTelemetryChevron);
        aboutModel = rootView.findViewById(R.id.aboutModel);
        aboutModelSub = rootView.findViewById(R.id.aboutModelSub);
        aboutChipAndroid = rootView.findViewById(R.id.aboutChipAndroid);
        aboutChipManager = rootView.findViewById(R.id.aboutChipManager);
        aboutChipDev = rootView.findViewById(R.id.aboutChipDev);
        hwCpuValue = rootView.findViewById(R.id.hwCpuValue);
        hwCpuSub = rootView.findViewById(R.id.hwCpuSub);
        hwMemValue = rootView.findViewById(R.id.hwMemValue);
        hwMemSub = rootView.findViewById(R.id.hwMemSub);
        hwStorageValue = rootView.findViewById(R.id.hwStorageValue);
        hwStorageSub = rootView.findViewById(R.id.hwStorageSub);
        hwStorageBar = rootView.findViewById(R.id.hwStorageBar);
        hwDisplayValue = rootView.findViewById(R.id.hwDisplayValue);
        hwDisplaySub = rootView.findViewById(R.id.hwDisplaySub);
        hwBatteryValue = rootView.findViewById(R.id.hwBatteryValue);
        hwBatterySub = rootView.findViewById(R.id.hwBatterySub);
        hwKernelValue = rootView.findViewById(R.id.hwKernelValue);
        hwKernelSub = rootView.findViewById(R.id.hwKernelSub);
        // rowAboutSite / rowAboutCommunity deleted with the card.

        cardManagerModules = rootView.findViewById(R.id.cardManagerModules);
        cardExpertAutomation = rootView.findViewById(R.id.cardExpertAutomation);
        cardSystemUtilities = rootView.findViewById(R.id.cardSystemUtilities);
        rowRootManager = rootView.findViewById(R.id.rowRootManager);
        managerBadge = rootView.findViewById(R.id.managerBadge);
        managerPkgText = rootView.findViewById(R.id.managerPkgText);
        expertLockIcon = rootView.findViewById(R.id.expertLockIcon);
        expertStatePill = rootView.findViewById(R.id.expertStatePill);
        rowRebootDevice = rootView.findViewById(R.id.rowRebootDevice);
        selfCheckState = rootView.findViewById(R.id.selfCheckState);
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

        logStepper = rootView.findViewById(R.id.logStepper);
        stepTrackBg = rootView.findViewById(R.id.stepTrackBg);
        stepTrackFill = rootView.findViewById(R.id.stepTrackFill);
        logStepState = rootView.findViewById(R.id.logStepState);
        logStepTimer = rootView.findViewById(R.id.logStepTimer);
        stepNode1 = rootView.findViewById(R.id.stepNode1);
        stepLabel1 = rootView.findViewById(R.id.stepLabel1);
        stepNode2 = rootView.findViewById(R.id.stepNode2);
        stepLabel2 = rootView.findViewById(R.id.stepLabel2);
        stepNode3 = rootView.findViewById(R.id.stepNode3);
        stepLabel3 = rootView.findViewById(R.id.stepLabel3);
        stepNode4 = rootView.findViewById(R.id.stepNode4);
        stepLabel4 = rootView.findViewById(R.id.stepLabel4);
        rootSuccessBanner = rootView.findViewById(R.id.rootSuccessBanner);
        rootSuccessText = rootView.findViewById(R.id.rootSuccessText);
        rootSuccessProgress = rootView.findViewById(R.id.rootSuccessProgress);
        btnStayHere = rootView.findViewById(R.id.btnStayHere);
        logLiveDot = rootView.findViewById(R.id.logLiveDot);
        logLiveLabel = rootView.findViewById(R.id.logLiveLabel);
        logLineCount = rootView.findViewById(R.id.logLineCount);
        logManagerName = rootView.findViewById(R.id.logManagerName);
        btnLogRunNow = rootView.findViewById(R.id.btnLogRunNow);
        logCard = rootView.findViewById(R.id.logCard);
        btnShareLog = rootView.findViewById(R.id.btnShareLog);
        logText = rootView.findViewById(R.id.logText);
        logEmpty = rootView.findViewById(R.id.logEmpty);
        logEmptyCursor = rootView.findViewById(R.id.logEmptyCursor);
        logSearchBox = rootView.findViewById(R.id.logSearchBox);
        btnLogSearchToggle = rootView.findViewById(R.id.btnLogSearchToggle);
        logAutoscrollPill = rootView.findViewById(R.id.logAutoscrollPill);
        chipFilterAll = rootView.findViewById(R.id.chipFilterAll);
        chipFilterInfo = rootView.findViewById(R.id.chipFilterInfo);
        chipFilterOk = rootView.findViewById(R.id.chipFilterOk);
        chipFilterWarn = rootView.findViewById(R.id.chipFilterWarn);
        chipFilterErr = rootView.findViewById(R.id.chipFilterErr);
        logSearch = rootView.findViewById(R.id.logSearch);
        btnLogPause = rootView.findViewById(R.id.btnLogPause);
        btnLogCopy = rootView.findViewById(R.id.btnLogCopy);
        btnLogExport = rootView.findViewById(R.id.btnLogExport);

        ringGold = rootView.findViewById(R.id.ringGold);
        ringEmerald = rootView.findViewById(R.id.ringEmerald);
        ringCobalt = rootView.findViewById(R.id.ringCobalt);
        ringCrimson = rootView.findViewById(R.id.ringCrimson);
        checkGold = rootView.findViewById(R.id.checkGold);
        checkEmerald = rootView.findViewById(R.id.checkEmerald);
        checkCobalt = rootView.findViewById(R.id.checkCobalt);
        checkCrimson = rootView.findViewById(R.id.checkCrimson);
        accentStrip = rootView.findViewById(R.id.accentStrip);
        stripTileCanvas = rootView.findViewById(R.id.stripTileCanvas);
        stripTileCard = rootView.findViewById(R.id.stripTileCard);
        stripTileAccent = rootView.findViewById(R.id.stripTileAccent);
        stripMeta = rootView.findViewById(R.id.stripMeta);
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
        wallpaperCustomPanel = rootView.findViewById(R.id.wallpaperCustomPanel);
        wallpaperThumb = rootView.findViewById(R.id.wallpaperThumb);
        btnPickWallpaper = rootView.findViewById(R.id.btnPickWallpaper);
        wallpaperCustomState = rootView.findViewById(R.id.wallpaperCustomState);
        sliderBlur = rootView.findViewById(R.id.sliderBlur);
        sliderBlurValue = rootView.findViewById(R.id.sliderBlurValue);
        sliderScrim = rootView.findViewById(R.id.sliderScrim);
        sliderScrimValue = rootView.findViewById(R.id.sliderScrimValue);
        btnWallpaperReset = rootView.findViewById(R.id.btnWallpaperReset);
        rowSettingsManager = rootView.findViewById(R.id.rowSettingsManager);
        settingsManagerName = rootView.findViewById(R.id.settingsManagerName);
        settingsExpertIcon = rootView.findViewById(R.id.settingsExpertIcon);
        switchAutoOpen = rootView.findViewById(R.id.switchAutoOpen);
        switchHaptics = rootView.findViewById(R.id.switchHaptics);
        switchReducedMotion = rootView.findViewById(R.id.switchReducedMotion);
        rowSettingsAboutDevice = rootView.findViewById(R.id.rowSettingsAboutDevice);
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
