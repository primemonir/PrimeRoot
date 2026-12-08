package com.primemonir.primerroot;

import android.view.LayoutInflater;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

/**
 * Hand-written view binding for activity_main.xml (no viewbinding, no
 * androidx). Every findViewById in one place, so a renamed id fails here
 * instead of somewhere in the middle of a run.
 */
public final class ActivityMainBinding {
    public final FrameLayout root;
    public final WallpaperView wallpaper;
    public final ScrollView scroll;
    public final ImageView mark;
    public final TextView wordmark;
    public final TextView versionChip;
    public final ImageButton btnSettings;
    public final LinearLayout statusCard;
    public final View statusDot;
    public final TextView statusTitle;
    public final TextView statusSub;
    public final TextView verifiedChip;
    public final TwoStepProgressView progress;
    public final PillButton btnRun;
    public final PillButton btnOpenManager;
    public final LinearLayout setupCard;
    public final LinearLayout rowSuManager;
    public final TextView managerState;
    public final PillButton btnManager;
    public final LinearLayout optionsCard;
    public final TextView modulesSubtitle;
    public final Switch switchModules;
    public final LinearLayout rowAutorun;
    public final TextView tvAutorunTitle;
    public final TextView tvAutorunDesc;
    public final Switch switchAutorun;
    public final LinearLayout rowAutoReboot;
    public final TextView tvRebootTitle;
    public final TextView tvRebootDesc;
    public final Switch switchAutoReboot;
    public final Switch switchAdvancedLog;
    public final LinearLayout rowRecovery;
    public final View recoveryDot;
    public final TextView recoveryState;
    public final LinearLayout logCard;
    public final ImageButton btnShareLog;
    public final TextView logText;
    public final TextView footer;

    private ActivityMainBinding(View rootView) {
        root = (FrameLayout) rootView;
        wallpaper = rootView.findViewById(R.id.wallpaper);
        scroll = rootView.findViewById(R.id.scroll);
        mark = rootView.findViewById(R.id.mark);
        wordmark = rootView.findViewById(R.id.wordmark);
        versionChip = rootView.findViewById(R.id.versionChip);
        btnSettings = rootView.findViewById(R.id.btnSettings);
        statusCard = rootView.findViewById(R.id.statusCard);
        statusDot = rootView.findViewById(R.id.statusDot);
        statusTitle = rootView.findViewById(R.id.statusTitle);
        statusSub = rootView.findViewById(R.id.statusSub);
        verifiedChip = rootView.findViewById(R.id.verifiedChip);
        progress = rootView.findViewById(R.id.progress);
        btnRun = rootView.findViewById(R.id.btnRun);
        btnOpenManager = rootView.findViewById(R.id.btnOpenManager);
        setupCard = rootView.findViewById(R.id.setupCard);
        rowSuManager = rootView.findViewById(R.id.rowSuManager);
        managerState = rootView.findViewById(R.id.managerState);
        btnManager = rootView.findViewById(R.id.btnManager);
        optionsCard = rootView.findViewById(R.id.optionsCard);
        modulesSubtitle = rootView.findViewById(R.id.modulesSubtitle);
        switchModules = rootView.findViewById(R.id.switchModules);
        rowAutorun = rootView.findViewById(R.id.rowAutorun);
        tvAutorunTitle = rootView.findViewById(R.id.tvAutorunTitle);
        tvAutorunDesc = rootView.findViewById(R.id.tvAutorunDesc);
        switchAutorun = rootView.findViewById(R.id.switchAutorun);
        rowAutoReboot = rootView.findViewById(R.id.rowAutoReboot);
        tvRebootTitle = rootView.findViewById(R.id.tvRebootTitle);
        tvRebootDesc = rootView.findViewById(R.id.tvRebootDesc);
        switchAutoReboot = rootView.findViewById(R.id.switchAutoReboot);
        switchAdvancedLog = rootView.findViewById(R.id.switchAdvancedLog);
        rowRecovery = rootView.findViewById(R.id.rowRecovery);
        recoveryDot = rootView.findViewById(R.id.recoveryDot);
        recoveryState = rootView.findViewById(R.id.recoveryState);
        logCard = rootView.findViewById(R.id.logCard);
        btnShareLog = rootView.findViewById(R.id.btnShareLog);
        logText = rootView.findViewById(R.id.logText);
        footer = rootView.findViewById(R.id.footer);
    }

    public static ActivityMainBinding inflate(LayoutInflater inflater) {
        View rootView = inflater.inflate(R.layout.activity_main, null);
        return new ActivityMainBinding(rootView);
    }

    public View getRoot() {
        return root;
    }
}
