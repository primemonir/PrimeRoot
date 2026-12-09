package com.primemonir.primerroot;

import android.app.Activity;
import android.content.ComponentName;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.text.SpannableString;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;
import android.util.Log;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * PrimeRoot main screen.
 *
 * <p>The exploit, kernel module, SELinux handling, ksud staging, Autorun /
 * Auto reboot / Modules logic and the recovery (D2) behaviour are exactly
 * what DirtyFrag shipped — this file only rewires them onto the new screen:
 * one scrolling column (status, run, setup, options, log), a settings
 * activity instead of the overflow menu, and dialogs instead of the toolbar
 * popups. The movable card stack, the toolbar pills and the KSU morph are
 * gone; nothing they did survives as a behaviour.
 */
public class MainActivity extends Activity implements IReporter {

    private static final String TAG = "primerroot";

    private ActivityMainBinding binding;
    private final Handler mMain = new Handler(Looper.getMainLooper());
    private final Executor mExec = Executors.newSingleThreadExecutor();
    private final StringBuilder logBuffer = new StringBuilder();
    private File lastLogFile;
    private boolean running;
    private boolean runArmed;
    private boolean expertMode;
    /** v2.0 APEX: the log is always on (it has its own page now); the
     *  advanced-log toggle is gone, so there is no advancedLog field. */
    private String exploitPhase = "";
    private int cleanupSteps;
    private float seg1;
    /** v3.0: seg2's live value (for the hero-bar entrance animation). */
    private float seg2v;
    /** v3.0: hero sheen drift animators (restarted on resume). */
    // v1.0.0 FINAL: HeroAmbientView / RadarRingsView own their animators.
    private android.animation.ValueAnimator stepTrackAnim;
    private android.animation.ValueAnimator stepPulse;
    private android.animation.ValueAnimator barPulsePatch;
    private android.animation.ValueAnimator barPulseSu;
    private android.animation.ObjectAnimator logCursorBlink;
    private boolean logSearchExpanded = false;
    /** Page indexes (v3.0: the floating morphing pill nav is the way
     *  between pages; bento cards and the hero chevron land here too).
     *  Restored across recreation. */
    public static final int PAGE_HOME = 0;
    public static final int PAGE_TOOLS = 1;
    public static final int PAGE_LOGS = 2;
    public static final int PAGE_SETTINGS = 3;
    public static final int PAGE_ABOUT = 4;
    private int currentPage = PAGE_HOME;
    private int lastShownPage = PAGE_HOME;
    /** v5.0: live activity step — 0 idle, 1 Init, 2 Patch, 3 Verify SU, 4 Launch. */
    private int activityStep;
    private long runStartMs;
    private Runnable runLabelTicker;
    private int runDots;
    private Runnable runClockTicker;
    private android.animation.ValueAnimator rootBannerAnimator;
    private boolean rootBannerCancelled;
    private boolean dockHiddenByScroll;
    /** Per-line timestamps for the syntax-highlighted console rows. */
    private final List<String> logLineTimes = new ArrayList<>();
    /** Log console state: pause, filter, search, auto-scroll. */
    private boolean logPaused;
    private String logFilter = "ALL";
    private String logQuery = "";
    private boolean logAutoscroll = true;
    /** Whether the splash has already played this process (no replay on
     *  rotation/recreation). */
    private static boolean splashShown;
    /** The last public-API reading, kept for the recovery dialog. Null until first read. */
    private D2Status.Result mOdin;
    /** The last DMC vault reading, taken through su when that was possible. Null until the
     *  vault has been read once; d2Prefs() keeps it across restarts. See D2Writer. */
    private D2Writer.Vault mVault;
    /** Whether a su binary was on the path the last time the root watch looked. The watch exists
     *  because both halves of the download-mode answer die with a reboot, and the owner restores
     *  one of them by hand from this screen. See startRootWatch. */
    private boolean mSuWasPresent;
    /** The watch itself, null while the app is in the background. See startRootWatch. */
    private Runnable mRootWatch;
    /** True once the Autorun Writer's write has been attempted against the current root, so a
     *  refused or unanswered su stays a state rather than becoming a loop - the rule the switch
     *  on the card already follows for a press. Cleared when su leaves the path. Written from the
     *  executor that reads the vault and cleared from the main thread that watches for root, so
     *  it is volatile rather than a race that happens to work. */
    private volatile boolean mAutorunTried;
    /** How often the root watch looks. The look is three file stats, not an su call. */
    private static final long ROOT_WATCH_MS = 2000L;
    private boolean moduleRefresh;

    // v2.2.1: the "PrimeRoot — loading…" fallback is DELETED, not moved.
    // It was added as the LAST child of the root (topmost z-order), shown
    // by a 2s check when Home was height 0, and hideFallbackView() only
    // ever ran from verifyFirstPaint() BEFORE that check — so once shown
    // it stayed forever and bled over the search modal (screenshot
    // 65163). The dashboard now paints on frame 1 with safe defaults
    // (XML: "Not rooted", Patch 0%, SU "Checking…", manager
    // "KernelSU-Next") and hydrates asynchronously, probe by probe.

    /** Device-protected storage context: bootstrap.c reads its prefs from
     *  /data/user_de/0/com.primemonir.primerroot/, so every pref the exploit
     *  depends on must live there, not in credential-protected storage. */
    private Context mDeCtx;
    /** Package name of the SU manager whose libksud.so gets staged, or null. */
    private String suManagerPkg;
    private CharSequence suManagerLabel;
    /** A failed run locks the Run button until reboot (page-cache patch). */
    private boolean failedRun;
    /** Raw "***FAILED***: ..." text from the exploit, used for the failure log. */
    private String lastFailReason;
    /** Whether an update is available (from the GitHub release check). */
    private boolean updateAvailable;
    /** The theme this activity was created with; a change recreates it. */
    private String currentThemeMode;

    @Override
    public void report(String msg) {
        Log.i(TAG, msg.trim());
        mMain.post(() -> {
            // Drive the two-step progress bar from the raw (unfiltered) lines.
            for (String line : msg.split("\n", -1)) {
                driveProgress(line.trim());
            }
            for (String line : msg.split("\n", -1)) {
                String t = line.trim();
                // Skip empty lines to keep the log compact.
                if (t.isEmpty()) {
                    continue;
                }
                // Drop byte-progress counters ("0 ?", "512 ?", ...).
                if (t.matches("\\d+\\s*(\\u2026|\\.{3})?")) {
                    continue;
                }
                // Drop internal patch/hook details and raw result markers: the
                // app renders its own SETUP/EXPLOIT/INIT/CLEANUP headers and
                // synthesizes a single failure line instead of the raw one.
                if (t.contains("hook=") || t.equals("ksud start: SUCCESS")
                        || t.contains("ERROR - ")) {
                    continue;
                }
                // Strip hex file offsets: ".../libc.so+0x6e8b0" -> ".../libc.so"
                t = t.replaceAll("\\+0x[0-9a-fA-F]+$", "");
                t = stripHeader(t);
                appendLog(t);
            }
            if (logAutoscroll && !logPaused) {
                binding.scroll.post(() -> binding.scroll.fullScroll(View.FOCUS_DOWN));
            }
        });
    }

    /** All raw log lines, in order — the source of truth the filter and
     *  search re-render from (logText only ever holds the visible slice). */
    private final List<String> logLines = new ArrayList<>();

    private void appendLog(String line) {
        logLines.add(line);
        logLineTimes.add(currentTime());
        if (logLineMatches(line)) {
            binding.logText.append(styleLogLine(line,
                    logLineTimes.get(logLineTimes.size() - 1)));
            binding.logText.append("\n");
        }
        logBuffer.append(line).append('\n');
        updateLogEmpty();
        updateLogCounts();
        saveLog();
    }

    /** Whether one line passes the console's current filter + search. */
    private boolean logLineMatches(String line) {
        if (!"ALL".equals(logFilter)) {
            String up = line.toUpperCase(Locale.ROOT);
            boolean hit;
            switch (logFilter) {
                case "INFO":
                    hit = !isHeader(line) && !up.contains("OK") && !up.contains("WARN")
                            && !up.contains("ERROR") && !up.contains("FAILED");
                    break;
                case "OK":
                    hit = up.contains("OK") || up.contains("SUCCESS") || up.contains("VERIFIED");
                    break;
                case "WARN":
                    hit = up.contains("WARN");
                    break;
                case "ERR":
                    hit = up.contains("ERROR") || up.contains("FAILED") || up.contains("EXCEPTION");
                    break;
                default:
                    hit = true;
                    break;
            }
            if (!hit) return false;
        }
        if (!logQuery.isEmpty()) {
            return line.toLowerCase(Locale.ROOT).contains(logQuery);
        }
        return true;
    }

    /** Rebuilds the visible log from the raw lines (filter/search change). */
    private void renderLog() {
        binding.logText.setText("");
        for (int i = 0; i < logLines.size(); i++) {
            String line = logLines.get(i);
            if (logLineMatches(line)) {
                String time = i < logLineTimes.size() ? logLineTimes.get(i) : "--:--:--";
                binding.logText.append(styleLogLine(line, time));
                binding.logText.append("\n");
            }
        }
        updateLogEmpty();
        updateLogCounts();
        if (logAutoscroll && !logPaused) {
            binding.scroll.post(() -> binding.scroll.fullScroll(View.FOCUS_DOWN));
        }
    }

    /** Empty state: "No log yet" with no lines at all, "No matching lines"
     *  when a filter/search hides everything. */
    private void updateLogEmpty() {
        boolean any = !logLines.isEmpty();
        boolean shown = binding.logText.length() == 0;
        binding.logEmpty.setVisibility(shown ? View.VISIBLE : View.GONE);
        binding.btnLogRunNow.setVisibility(shown && !any ? View.VISIBLE : View.GONE);
        // v1.0.0 §3: the animated terminal cursor rides the empty state only.
        binding.logEmptyCursor.setVisibility(shown && !any ? View.VISIBLE : View.GONE);
        if (shown) {
            binding.logEmpty.setText(any
                    ? R.string.log_no_match
                    : R.string.log_empty_title);
        }
    }

    /** Translates raw native log lines into two-step progress-bar states.
     *  STRICTLY LINEAR: seg 1 (the exploit run) climbs to 100% and only then does seg 2
     *  (verification) start climbing. The two bars never move at the same time.
     *  Seg 1 tracks setup + file patching + the hook firing; seg 2 tracks the bootstrap,
     *  which reports progress by touching /dev/dfm* nodes that exp.c polls for 70 seconds. */
    private void driveProgress(String t) {
        if (t.isEmpty()) return;
        // v4.0 marker table: a failure is reported as "<stage>: ERROR - <reason>".
        int err = t.indexOf("ERROR - ");
        if (err >= 0) {
            lastFailReason = t.substring(err + "ERROR - ".length()).trim();
        }
        switch (t) {
            case "=== setup ===":
                exploitPhase = "setup";
                updateActivityStep(1);
                setSeg1(0.05f);
                break;
            case "=== exploit (patching files) ===":
                exploitPhase = "exploit";
                updateActivityStep(2);
                setSeg1(0.15f);
                break;
            case "=== init  ===":
                // The run bar is nearly done; the verification bar stays EMPTY until the
                // module is actually in and the exploit bar has read 100%.
                exploitPhase = "init";
                updateActivityStep(3);
                setSeg1(0.98f);
                break;
            case "=== cleanup ===":
                exploitPhase = "cleanup";
                cleanupSteps = 0;
                break;
            default:
                break;
        }
        if (exploitPhase.equals("setup") && t.startsWith("found ko_target:")) {
            setSeg1(0.10f);
        }
        if (exploitPhase.equals("exploit")) {
            if (t.startsWith("patch: crash_dump64")) {
                setSeg1(0.30f);
            } else if (t.contains("<- dfroot.ko")) {
                setSeg1(0.50f);
            } else if (t.startsWith("Finding symbol offsets")) {
                setSeg1(0.60f);
            } else if (t.contains("<- shellcode")) {
                setSeg1(0.75f);
            } else if (t.contains("<- trampoline")) {
                setSeg1(0.90f);
            } else if (t.startsWith("Triggering hook")) {
                setSeg1(0.95f);
            }
        }
        // Run bar finishes here - the module is in, nothing left to patch.
        if (t.startsWith("libc++: loading custom module")) {
            setSeg1(1f);
        }
        // Verification bar: one step per bootstrap marker (see exp.c markers[]).
        // v4.0 renamed every marker and dropped the "env adopted" / "partitions set
        // ro" confirmations, so these steps are re-keyed to the new table.
        if (t.startsWith("kernel module: launching bootstrap")) {
            setSeg2(0.14f, R.string.progress_verification, 0xFFFFFFFF);
        }
        if (t.startsWith("bootstrap: loading app preferences file")) {
            setSeg2(0.28f, R.string.progress_verification, 0xFFFFFFFF);
        }
        if (t.startsWith("bootstrap: cloning zygote env")
                || t.startsWith("bootstrap: WARNING - clone zygote env failed")) {
            setSeg2(0.42f, R.string.progress_verification, 0xFFFFFFFF);
        }
        if (t.startsWith("bootstrap: setting partitions ro")
                || t.startsWith("bootstrap: WARNING - set partitions ro failed")) {
            setSeg2(0.57f, R.string.progress_verification, 0xFFFFFFFF);
        }
        if (t.startsWith("bootstrap: disabling ksu modules")) {
            setSeg2(0.71f, R.string.progress_verification, 0xFFFFFFFF);
        }
        if (t.startsWith("bootstrap: starting SU daemon")) {
            setSeg2(0.85f, R.string.progress_verification, 0xFFFFFFFF);
        }
        if (t.equals("ksud start: SUCCESS")) {
            setSeg1(1f);
            setSeg2(1f, R.string.progress_verified, 0xFFFFFFFF);
            updateActivityStep(4);
        }
        if (exploitPhase.equals("cleanup") && t.startsWith("restoring")) {
            cleanupSteps++;
        }
    }

    private void setSeg1(float p) {
        seg1 = p;
        binding.progress.setSeg1(p, getString(R.string.progress_percent, Math.round(p * 100)));
        binding.telemetryPct.setText(getString(R.string.progress_percent, Math.round(p * 100)));
        binding.heroBarPatch.setProgress(Math.round(p * 100));
        updateLifecycle(p >= 1f, false);
        updateBarPulses();
    }

    private void setSeg2(float p, int labelRes, int color) {
        seg2v = p;
        binding.progress.setSeg2(p, labelRes, color);
        binding.telemetrySu.setText(getString(labelRes));
        binding.heroBarSu.setProgress(Math.round(p * 100));
        updateLifecycle(seg1 >= 1f, p >= 1f);
        updateBarPulses();
    }

    /** v1.0.0 §2: a gentle travelling light pulse rides each telemetry
     *  bar while that bar has progress (0% = hidden, 100% = still
     *  travelling). Frozen + hidden under reduced motion. */
    private void updateBarPulses() {
        startBarPulse(binding.heroPulsePatch, binding.heroBarPatch,
                seg1 > 0f, barPulsePatch);
        startBarPulse(binding.heroPulseSu, binding.heroBarSu,
                seg2v > 0f, barPulseSu);
    }

    private void startBarPulse(View pulse, android.widget.ProgressBar bar, boolean show,
            android.animation.ValueAnimator current) {
        if (!show || MotionPrefs.reducedMotion(this)) {
            if (current != null) current.cancel();
            pulse.setVisibility(View.GONE);
            return;
        }
        if (current != null && current.isRunning()) return;
        pulse.setVisibility(View.VISIBLE);
        android.animation.ValueAnimator anim =
                android.animation.ValueAnimator.ofFloat(0f, 1f);
        anim.setDuration(1800);
        anim.setRepeatCount(android.animation.ValueAnimator.INFINITE);
        anim.addUpdateListener(a -> {
            float t = (float) a.getAnimatedValue();
            int w = bar.getWidth() - pulse.getWidth();
            pulse.setTranslationX(t * Math.max(0, w));
        });
        anim.start();
        if (pulse == binding.heroPulsePatch) barPulsePatch = anim;
        else barPulseSu = anim;
    }

    /** 3-Step Lifecycle Strip: Patch lights when seg1 is done, Reboot when
     *  the run has finished and a reboot is the next step, SU Active when
     *  verification is done. Active steps take the accent text colour. */
    private void updateLifecycle(boolean patchDone, boolean suDone) {
        int active = AccentManager.accentTextColor(this);
        int idle = getColor(R.color.prime_text_muted);
        binding.lifecycleStep1.setTextColor(patchDone ? active : idle);
        binding.lifecycleStep2.setTextColor(
                (patchDone && !suDone) || failedRun ? active : idle);
        binding.lifecycleStep3.setTextColor(suDone ? active : idle);
    }

    /** v2.0 APEX: the log is always on (it has its own page now), so there is
     *  no advanced-log toggle and no fade — only the share button still
     *  gates on a finished run. */
    private void updateLogVisibility() {
        boolean hasRun = logBuffer.length() > 0
                || (lastLogFile != null && lastLogFile.exists());
        // Share button: any FINISHED run. Hidden while a run is in flight
        // (the log is being written) and shown for a saved log from a
        // previous boot, which is finished by definition.
        setShareButtonVisible(hasRun && !running);
        updateLogEmpty();
    }

    /** Pop the share button in/out with a fade + 0.6x -> 1x scale. */
    private void setShareButtonVisible(boolean show) {
        android.widget.ImageButton b = binding.btnShareLog;
        boolean wasVisible = b.getVisibility() == View.VISIBLE
                && b.getAlpha() > 0.99f;
        if (show && !wasVisible) {
            b.setVisibility(View.VISIBLE);
            b.setAlpha(0f);
            b.setScaleX(0.6f);
            b.setScaleY(0.6f);
            b.postDelayed(() -> b.animate()
                    .alpha(1f).scaleX(1f).scaleY(1f).setDuration(180).start(), 150);
        } else if (show) {
            b.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(120).start();
        } else if (wasVisible) {
            b.animate().alpha(0f).scaleX(0.6f).scaleY(0.6f).setDuration(200)
                    .withEndAction(() -> b.setVisibility(View.GONE)).start();
        }
    }

    /** "=== setup ===" -> "SETUP"; "=== exploit (patching files) ===" ->
     *  "PATCHING"; "=== exploit failed: x ===" -> "EXPLOIT FAILED: X". */
    private static String stripHeader(String t) {
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("^===\\s*(.*?)\\s*===$").matcher(t);
        if (!m.matches()) return t;
        String h = m.group(1).toUpperCase(Locale.ROOT);
        // The native binary still prints "=== exploit (patching files) ===";
        // the UI shows the short form.
        if (h.equals("EXPLOIT (PATCHING FILES)")) return "PATCHING";
        return h;
    }

    /** The log's first line. Deliberately generic: the device banner that
     *  ExploitRunner prints immediately below it already carries manufacturer,
     *  model, Android version, patch level and kernel version. */
    private static final String LOG_HEADER = "SYSTEM";

    /** Header lines render big, white and bold; the rest is dimmed. The log
     *  panel is dark in both themes, so these colours are fixed, not themed. */
    private boolean isHeader(String line) {
        return line.equals("SETUP") || line.equals("PATCHING")
                || line.equals("EXPLOIT (PATCHING FILES)")
                || line.equals("INIT") || line.equals("CLEANUP")
                || line.startsWith("EXPLOIT FAILED")
                || line.equals(LOG_HEADER);
    }

    /** v5.0 §5A: syntax-highlighted console rows — dimmed timestamp, tiny
     *  color-coded severity tag ([OK] emerald, [INFO] cobalt, [WARN] amber,
     *  [ERR] crimson), crisp #E2E8F0 message text. Headers stay big white
     *  bold. The tag lives only in the displayed span, never in the raw
     *  line, so filters and the saved log file are unaffected. */
    private CharSequence styleLogLine(String line, String time) {
        if (isHeader(line)) {
            SpannableString ss = new SpannableString(line);
            ss.setSpan(new StyleSpan(Typeface.BOLD), 0, ss.length(), 0);
            ss.setSpan(new RelativeSizeSpan(1.3f), 0, ss.length(), 0);
            ss.setSpan(new ForegroundColorSpan(0xFFFFFFFF), 0, ss.length(), 0);
            return ss;
        }
        String up = line.toUpperCase(Locale.ROOT);
        String tag;
        int tagColor;
        if (up.contains("ERROR") || up.contains("FAILED") || up.contains("EXCEPTION")) {
            tag = "[ERR] ";
            tagColor = 0xFFF87171;
        } else if (up.contains("WARN")) {
            tag = "[WARN] ";
            tagColor = 0xFFFBBF24;
        } else if (up.contains("OK") || up.contains("SUCCESS") || up.contains("VERIFIED")) {
            tag = "[OK] ";
            tagColor = 0xFF34D399;
        } else {
            tag = "[INFO] ";
            tagColor = 0xFF6E9BFF;
        }
        android.text.SpannableStringBuilder sb = new android.text.SpannableStringBuilder();
        int t0 = sb.length();
        sb.append(time).append(" ");
        sb.setSpan(new ForegroundColorSpan(0xFF64748B), t0, sb.length(), 0);
        int g0 = sb.length();
        sb.append(tag);
        sb.setSpan(new ForegroundColorSpan(tagColor), g0, sb.length(), 0);
        sb.setSpan(new StyleSpan(Typeface.BOLD), g0, sb.length(), 0);
        int m0 = sb.length();
        sb.append(line);
        sb.setSpan(new ForegroundColorSpan(0xFFE2E8F0), m0, sb.length(), 0);
        return sb;
    }

    private static String currentTime() {
        return new java.text.SimpleDateFormat("HH:mm:ss", Locale.ROOT)
                .format(new java.util.Date());
    }

    private void saveLog() {
        try (FileOutputStream out = new FileOutputStream(lastLogFile)) {
            out.write(logBuffer.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
        } catch (IOException ignored) {
        }
        // Remember which boot this log came from - it is invalidated on reboot.
        createDeviceProtectedStorageContext()
                .getSharedPreferences("primerroot", MODE_PRIVATE)
                .edit().putInt("log_boot_count", bootCount()).apply();
    }

    private int bootCount() {
        try {
            return android.provider.Settings.Global.getInt(getContentResolver(),
                    android.provider.Settings.Global.BOOT_COUNT, -1);
        } catch (Exception e) {
            return -1;
        }
    }

    private String readLastLog() {
        if (lastLogFile == null || !lastLogFile.exists()) return "";
        try (java.io.FileInputStream in = new java.io.FileInputStream(lastLogFile);
             java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream()) {
            byte[] buf = new byte[8192];
            for (int n; (n = in.read(buf)) != -1; ) bos.write(buf, 0, n);
            String log = bos.toString(java.nio.charset.StandardCharsets.UTF_8.name()).trim();
            // Normalize exploit-result headers to lowercase (older runs saved
            // them uppercase); the file gets rewritten on next save.
            java.util.regex.Matcher m = java.util.regex.Pattern
                    .compile("(===\\s*exploit\\s+(?:success|failed[^=]*)\\s*===)",
                            java.util.regex.Pattern.CASE_INSENSITIVE)
                    .matcher(log);
            // The StringBuilder overloads of appendReplacement/appendTail only exist
            // from API 34 on, and minSdk is 31, so this normaliser used to die with
            // NoSuchMethodError on anything older than Android 14. StringBuffer has
            // carried both overloads since the first API level.
            StringBuffer sb = new StringBuffer();
            while (m.find()) m.appendReplacement(sb, java.util.regex.Matcher
                    .quoteReplacement(m.group().toLowerCase(Locale.ROOT)));
            m.appendTail(sb);
            return sb.toString();
        } catch (IOException e) {
            return "";
        }
    }

    /**
     * Screen zoom and Font size are locked for the duration of the activity,
     * and the chosen theme (Light / Dark / System) is applied here, before any
     * view is inflated. See {@link ScaleFix} and {@link ThemeManager}.
     */
    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(ThemeManager.wrap(ScaleFix.wrap(newBase)));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // v1.0.0 FINAL (P0 header fix): the window draws edge-to-edge and
        // the status-bar inset is applied EXACTLY ONCE, in
        // applyHeroSafeArea(), on the top header wrapper. Before this,
        // the decor ALSO fitted system windows, so after any recreate
        // (theme toggle) the content started below the status bar AND
        // the header added statusBarPx again — a ~48dp dead gap that
        // persisted until the next cold start. With decor fitting off,
        // the geometry is identical on first launch and every recreate.
        getWindow().setDecorFitsSystemWindows(false);
        mDeCtx = createDeviceProtectedStorageContext();
        currentThemeMode = ThemeManager.getThemeMode(this);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Log.i(TAG, "version " + BuildConfig.VERSION_NAME);
        // v2.2.1: NO loading gate. The dashboard paints on frame 1 with
        // the safe defaults already in the XML (status "Not rooted",
        // Patch 0%, SU "Checking…", manager "KernelSU-Next"); the async
        // probes below (root watch, recovery, update check, hardware)
        // hydrate it probe by probe, each guarded so a failed probe can
        // never block or crash the UI. There is no fallback view any more
        // — nothing may ever draw a "loading…" label over the UI again.

        // Header (v2.2.1, per 65047.jpg): ONLY the 30dp logo + bold
        // "PrimeRoot". No version chip, no theme button, no device-info
        // button in the top bar. Version lives in About (setupAboutRows),
        // theme via the hero Dark toggle, device info via the hero
        // chevron / About page.
        // v3.0: the Logs version footer is deleted — no floating text
        // over the wallpaper anywhere in the app.

        // Edge-to-edge: the top bar sits under the status bar and the
        // floating nav hovers 16dp above the gesture bar. Both insets
        // are applied here so the shell never draws under a system bar.
        binding.root.setOnApplyWindowInsetsListener((v, insets) -> {
            // v1.0.0 §1b: the status-bar inset is measured ONCE, in
            // applyHeroSafeArea(), and applied to topBarContent there.
            // Padding the top bar here too stacked the inset on top of
            // the 48dp row and left a dead top gap.
            int nav = insets.getInsets(android.view.WindowInsets.Type.navigationBars()).bottom;
            android.view.ViewGroup.MarginLayoutParams lp =
                    (android.view.ViewGroup.MarginLayoutParams) binding.floatingNav.getLayoutParams();
            int base = (int) (16 * getResources().getDisplayMetrics().density + 0.5f);
            if (lp.bottomMargin != base + nav) {
                lp.bottomMargin = base + nav;
                binding.floatingNav.setLayoutParams(lp);
            }
            return insets;
        });
        setupTopBarElevation(binding.scrollHome);
        setupTopBarElevation(binding.scrollTools);
        setupTopBarElevation(binding.scroll);
        setupTopBarElevation(binding.scrollSettings);
        setupTopBarElevation(binding.scrollAbout);
        updateDeviceChips();
        // v5.0: no system scrollbars anywhere; status/nav icon polarity
        // follows the effective theme (dark icons on light, light on dark).
        hideAllScrollbars();
        applySystemBarPolarity();
        applyHeroSafeArea();

        // Crash-proof splash: dark obsidian, logo reveal (650ms), then
        // gone. First creation only; instant under reduced motion.
        if (savedInstanceState == null && !splashShown) showSplash();

        // Restore the page across recreation (rotation / theme change).
        if (savedInstanceState != null) {
            currentPage = savedInstanceState.getInt("page", PAGE_HOME);
        }
        showPage(currentPage, false);
        // v2.1.0 P0: verify the first paint actually landed (see
        // verifyFirstPaint) — never again assume it did.
        verifyFirstPaint();
        // v2.2.0 blank-proof, kept in v2.2.1: one unconditional
        // second-chance pass that forces a NEW measure/layout + decor
        // invalidate (see secondChanceFirstPaint).
        secondChanceFirstPaint();
        // v3.0: the v2.2.2 self-diagnosis system is DELETED — it proved
        // the dashboard renders, so the canaries and the on-screen
        // diagnostic leave with it.

        // Update check: when GitHub has a newer release, the version chip
        // turns gold and reads "Update available"; tapping it opens the
        // releases page. No newer release, no change — the header stays plain.
        mExec.execute(this::checkForAppUpdate);

        // Recovery / download mode: the row in the Options card. Tapping it
        // opens the dialog of facts behind the dot — the verdict the
        // bootloader will reach for a download-mode request, and the readings
        // that verdict is built from. See showRecoveryPopup.
        binding.rowRecovery.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.KEYBOARD_TAP);
            showRecoveryPopup();
        });
        mExec.execute(this::refreshRecovery);

        // Tools page: SU / environment self-check and the device info sheet.
        binding.rowSelfCheck.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.KEYBOARD_TAP);
            showSelfCheck();
        });
        binding.rowDeviceInfo.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.KEYBOARD_TAP);
            showDeviceInfoSheet();
        });

        // SU Manager: upstream 3.2 deleted the bundled assets/ksud, so the
        // exploit stages libksud.so out of the chosen manager's
        // nativeLibraryDir and refuses to run without one. Only apps that
        // actually ship that library are offered.
        loadSuManagerPref();
        // v3.0: the duplicate white "Root manager / Select" card below
        // the Home bento grid is deleted — the manager is picked from
        // the Root Manager bottom sheet (bento card / hero strip).

        // KSU modules toggle: since 3.2 this is a plain preference, not a root
        // operation. bootstrap.c reads disable_modules and touches a `disable`
        // flag file in every installed module before ksud runs, so the toggle
        // works before the device is rooted and applies on the next root.
        moduleRefresh = true;
        binding.switchModules.setChecked(!mDeCtx.getSharedPreferences("primerroot", MODE_PRIVATE)
                .getBoolean("disable_modules", false));
        moduleRefresh = false;
        binding.modulesSubtitle.setText(binding.switchModules.isChecked()
                ? R.string.modules_enabled
                : R.string.modules_disabled);
        binding.switchModules.setOnCheckedChangeListener((btn, on) -> {
            if (moduleRefresh) return;
            MotionPrefs.haptic(btn, HapticFeedbackConstants.CONTEXT_CLICK);
            applyModuleState(on);
        });

        // Autorun (BootReceiver component) and Auto reboot (soft_reboot pref).
        // Both are gated by Expert Mode, which lives in Settings now.
        ComponentName bootReceiver = new ComponentName(this, BootReceiver.class);
        int state = getPackageManager().getComponentEnabledSetting(bootReceiver);
        boolean bootEnabled = state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED;
        binding.switchAutorun.setChecked(bootEnabled);
        binding.switchAutorun.setOnCheckedChangeListener((btn, checked) -> {
            MotionPrefs.haptic(btn, HapticFeedbackConstants.CONTEXT_CLICK);
            getPackageManager().setComponentEnabledSetting(bootReceiver,
                checked ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                        : PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP);
            binding.switchAutoReboot.setEnabled(checked && expertMode);
        });

        boolean autoSoftReboot = createDeviceProtectedStorageContext()
                .getSharedPreferences("primerroot", MODE_PRIVATE)
                .getBoolean("auto_soft_reboot", false);
        binding.switchAutoReboot.setChecked(autoSoftReboot);
        binding.switchAutoReboot.setEnabled(bootEnabled && expertMode);
        binding.switchAutoReboot.setOnCheckedChangeListener((btn, checked) -> {
            MotionPrefs.haptic(btn, HapticFeedbackConstants.CONTEXT_CLICK);
            createDeviceProtectedStorageContext()
                    .getSharedPreferences("primerroot", MODE_PRIVATE)
                    .edit().putBoolean("auto_soft_reboot", checked).apply();
        });

        // Expert mode gates the autorun row: locked until toggled in Settings.
        expertMode = createDeviceProtectedStorageContext()
                .getSharedPreferences("primerroot", MODE_PRIVATE)
                .getBoolean("expert_mode", false);
        applyExpertMode();

        // /dev/df on its own only proves the hook's mutex was won. Reading that as root is what let
        // a boot where ksud never came up describe itself as rooted (see RootState), so the two
        // halves are reported apart: rooted, or hooked-without-root and locked until a reboot.
        final RootState.State bootState = RootState.state();
        if (bootState == RootState.State.ROOTED) {
            setRootedState(true);
        } else if (bootState == RootState.State.HOOKED_NO_ROOT) {
            setHookedNoRootState();
        }

        // Show the log from the last run, if any. No run yet -> log hidden.
        // A log saved before the current boot is stale: delete it so a reboot
        // always starts with a clean screen (log + share icon hidden).
        lastLogFile = new File(createDeviceProtectedStorageContext().getFilesDir(), "last_run.log");
        int savedBoot = createDeviceProtectedStorageContext()
                .getSharedPreferences("primerroot", MODE_PRIVATE).getInt("log_boot_count", -1);
        if (lastLogFile.exists() && savedBoot != bootCount()) {
            lastLogFile.delete();
            createDeviceProtectedStorageContext()
                    .getSharedPreferences("primerroot", MODE_PRIVATE)
                    .edit().putBoolean("last_run_success", false).apply();
        }
        String last = readLastLog();
        boolean hasLastLog = !last.isEmpty();
        if (hasLastLog) {
            appendLog(LOG_HEADER);
            for (String l : last.split("\n")) {
                String t = stripHeader(l.trim());
                // Skip stale headers, old result lines and duplicate header lines.
                if (t.isEmpty()
                        || t.equals("LAST RUN")
                        || t.equals("EXPLOIT SUCCESS")
                        || t.equals(LOG_HEADER)) {
                    continue;
                }
                appendLog(t);
            }
        }

        // v2.0 APEX: the log is always on (its own page). Set up the four
        // pages' controls, then paint the log + share state.
        setupModulesPill();
        setupLogsConsole();
        setupThemeStudio();
        setupWallpaperEngine();
        setupAboutRows();
        setupExpertSwitch();
        // v3.0: hero, quick toggles, bento cards, floating nav, About.
        setupHero();
        setupQuickToggles();
        setupBentoCards();
        setupNav();
        setupAboutPage();
        setupV5();
        setupV51();
        setupV1(); // v1.0.0 FINAL: manager row, auto-open, haptics, reduced motion.
        fillAboutHardware();
        updateQuickToggles();
        applyAccent();
        updateLogVisibility();

        // Restore the simple status for the current state. Live evidence about this boot outranks a
        // remembered run: a hooked-without-root boot says so itself, and gets believed over either
        // the last log's failure line or last_run_success - which an older build could have left
        // true precisely because it misread this same state as a success.
        boolean rootedNow = bootState == RootState.State.ROOTED;
        boolean hookedNoRoot = bootState == RootState.State.HOOKED_NO_ROOT;
        boolean lastSuccess = hasLastLog
                && createDeviceProtectedStorageContext()
                        .getSharedPreferences("primerroot", MODE_PRIVATE)
                        .getBoolean("last_run_success", false);
        boolean lastFailed = hasLastLog
                && last.toLowerCase(Locale.ROOT).contains("=== exploit failed");
        if (hookedNoRoot) {
            // Nothing at all used to be drawn on this path: a boot that was hooked without root
            // showed an empty bar, which reads as "nothing happened" when the truth is that the
            // patch landed and the root did not. The two segments may disagree, so they do.
            setSeg1(1f);
            setSeg2(1f, R.string.progress_no_su, 0xFFE57373);
        } else if (rootedNow || lastSuccess) {
            setSeg1(1f);
            setSeg2(1f, R.string.progress_verified, 0xFFFFFFFF);
        } else if (lastFailed) {
            setFailedState();
        }

        binding.btnRun.setOnClickListener(v -> {
            if (running) return;
            // v5.0 §1: Run is ALWAYS Run. Rooted -> the pill opens the
            // manager (setRootedState); hooked -> the pill is a locked
            // status and Reboot lives in Tools + the Home quick chip.
            RootState.State st = RootState.state();
            if (st == RootState.State.ROOTED) {
                MotionPrefs.haptic(v, HapticFeedbackConstants.CONFIRM);
                openKsu();
                return;
            }
            // Two-tap confirmation: first tap arms ("Are you sure"), second runs.
            if (!runArmed) {
                runArmed = true;
                MotionPrefs.haptic(v, HapticFeedbackConstants.KEYBOARD_TAP);
                binding.btnRun.setText(R.string.run_confirm);
                return;
            }
            runArmed = false;
            MotionPrefs.haptic(v, HapticFeedbackConstants.CONFIRM);
            running = true;
            activityStep = 1;
            runStartMs = android.os.SystemClock.elapsedRealtime();
            startRunClock();
            binding.btnRun.setEnabled(false);
            setRunButtonStyle(false);
            setBtnRunIcon(R.drawable.ic_play);
            startRunLabelTicker();
            binding.statusSub.setText(R.string.home_diagnosis_running);
            updateHeroState();
            updateHeaderStatus();
            startStatusPulse();
            binding.logText.setText("");
            logLines.clear();
            logLineTimes.clear();
            logBuffer.setLength(0);
            if (lastLogFile.exists()) lastLogFile.delete();
            createDeviceProtectedStorageContext()
                    .getSharedPreferences("primerroot", MODE_PRIVATE)
                    .edit().putBoolean("last_run_success", false).apply();
            appendLog(LOG_HEADER);
            binding.progress.reset();
            updateLogVisibility();
            updateLogStepper(1);
            // v5.0: Run streams live — jump to the Live Logs tab with
            // auto-scroll ON, so the kernel output is visible immediately.
            setLogAutoscroll(true);
            showPage(PAGE_LOGS, true);
            mExec.execute(this::runExploit);
        });

        // Subtle push-in + keyboard-tap haptic on the run button.
        binding.btnRun.setOnTouchListener((v, ev) -> {
            switch (ev.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    MotionPrefs.haptic(v, HapticFeedbackConstants.KEYBOARD_TAP);
                    v.animate().scaleX(0.96f).scaleY(0.96f).setDuration(80).start();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.animate().scaleX(1f).scaleY(1f).setDuration(120).start();
                    break;
                default:
                    break;
            }
            return false;
        });

        // Run stays locked until an SU manager is selected (and, after a failed
        // run, until the device has been rebooted).
        updateRunButton();
    }

    /** Expert mode off: the autorun rows are inaccessible - greyed text and
     *  disabled toggles, titles suffixed with (Expert) - and the lock badge
     *  with its Unlock button shows above them. */
    private void applyExpertMode() {
        boolean ok = expertMode;
        binding.tvAutorunTitle.setText(ok ? R.string.autorun : R.string.autorun_expert);
        binding.tvRebootTitle.setText(ok ? R.string.auto_reboot : R.string.auto_reboot_expert);
        binding.tvAutorunTitle.setTextColor(getColor(ok
                ? R.color.prime_text_primary : R.color.prime_text_muted));
        binding.tvAutorunDesc.setTextColor(getColor(ok
                ? R.color.prime_text_secondary : R.color.prime_text_muted));
        binding.tvRebootTitle.setTextColor(getColor(ok
                ? R.color.prime_text_primary : R.color.prime_text_muted));
        binding.tvRebootDesc.setTextColor(getColor(ok
                ? R.color.prime_text_secondary : R.color.prime_text_muted));
        binding.switchAutorun.setEnabled(ok);
        binding.switchAutoReboot.setEnabled(ok && binding.switchAutorun.isChecked());
        binding.expertLockBadge.setVisibility(ok ? View.GONE : View.VISIBLE);
        binding.switchExpert.setChecked(ok);
        // v1.0.0 §4 S2: the Settings Expert row mirrors the lock state.
        binding.settingsExpertIcon.setImageResource(ok ? R.drawable.ic_check : R.drawable.ic_lock);
        binding.settingsExpertIcon.setColorFilter(getColor(ok
                ? R.color.prime_success : R.color.prime_text_muted));
        // v5.0: Expert Automation card header — lock icon + Locked/Unlocked pill.
        binding.expertStatePill.setText(ok ? R.string.expert_state_unlocked : R.string.expert_state_locked);
        binding.expertLockIcon.setImageResource(ok ? R.drawable.ic_check : R.drawable.ic_lock);
        binding.expertLockIcon.setColorFilter(getColor(ok
                ? R.color.prime_success : R.color.prime_text_muted));
        binding.expertStatePill.setTextColor(getColor(ok
                ? R.color.prime_text_primary : R.color.prime_text_secondary));
        updateQuickToggles();
    }

    /** The Expert toggle lives in the Settings page now (not a separate
     *  activity). Turning it on unlocks the Tools page's expert rows. */
    private void setupExpertSwitch() {
        binding.switchExpert.setOnCheckedChangeListener((btn, on) -> {
            MotionPrefs.haptic(btn, HapticFeedbackConstants.CONTEXT_CLICK);
            expertMode = on;
            createDeviceProtectedStorageContext()
                    .getSharedPreferences("primerroot", MODE_PRIVATE)
                    .edit().putBoolean("expert_mode", on).apply();
            applyExpertMode();
        });
        binding.btnUnlockExpert.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.KEYBOARD_TAP);
            showPage(PAGE_SETTINGS, true);
            binding.switchExpert.requestFocus();
        });
    }

    /** v1.0.0 §4 S2–S3: Default Root Manager row, Auto-Open Manager on
     *  Success, Tactile Haptics, Reduced Motion, the About Device row,
     *  and the Tools Reboot tile's dark-glass treatment. */
    private void setupV1() {
        binding.rowSettingsManager.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.CONTEXT_CLICK);
            showSuManagerPopup();
        });
        binding.switchAutoOpen.setChecked(autoOpenManager());
        binding.switchAutoOpen.setOnCheckedChangeListener((btn, on) -> {
            MotionPrefs.haptic(btn, HapticFeedbackConstants.CONTEXT_CLICK);
            createDeviceProtectedStorageContext()
                    .getSharedPreferences("primerroot", MODE_PRIVATE)
                    .edit().putBoolean("auto_open_manager", on).apply();
        });
        binding.switchHaptics.setChecked(MotionPrefs.hapticsOn(this));
        binding.switchHaptics.setOnCheckedChangeListener((btn, on) -> {
            MotionPrefs.haptic(btn, HapticFeedbackConstants.CONTEXT_CLICK);
            MotionPrefs.setHapticsOn(this, on);
        });
        binding.switchReducedMotion.setChecked(MotionPrefs.userReducedMotion(this));
        binding.switchReducedMotion.setOnCheckedChangeListener((btn, on) -> {
            MotionPrefs.haptic(btn, HapticFeedbackConstants.CONTEXT_CLICK);
            MotionPrefs.setUserReducedMotion(this, on);
            recreate();
        });
        binding.rowSettingsAboutDevice.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.CONTEXT_CLICK);
            showPage(PAGE_ABOUT, true);
        });
        // v1.0.0 §1c: the Tools Reboot tile gets the same bordered
        // dark-glass treatment as the hero Reboot chip in dark mode.
        if (isDarkEffective()) {
            android.graphics.drawable.GradientDrawable tileBg =
                    new android.graphics.drawable.GradientDrawable();
            tileBg.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
            tileBg.setColor(0xFF171C28);
            tileBg.setStroke(dp(1), 0xFF2A3244);
            tileBg.setCornerRadius(dp(20));
            binding.rowRebootDevice.setBackground(tileBg);
            android.widget.ImageView tileIcon =
                    (android.widget.ImageView) binding.rowRebootDevice.getChildAt(0);
            if (tileIcon != null) {
                tileIcon.setImageTintList(ColorStateList.valueOf(0xFFF1F5F9));
            }
        }
    }

    /** v1.0.0 §4 S2: Auto-Open Manager on Success — default ON, so the
     *  v5.0 Run -> Live Logs -> auto-launch flow is preserved unless
     *  the user turns it off in Settings. */
    private boolean autoOpenManager() {
        return createDeviceProtectedStorageContext()
                .getSharedPreferences("primerroot", MODE_PRIVATE)
                .getBoolean("auto_open_manager", true);
    }

    /** v1.0.0 §1b: the Settings header action — restores the v1.0.0
     *  defaults (System theme, Cobalt accent, Plain background, blur
     *  0, scrim 45%) and repaints live; recreates only when the theme
     *  itself changed. */
    private void resetAppearance() {
        String before = ThemeManager.getThemeMode(this);
        ThemeManager.setThemeMode(this, ThemeManager.THEME_SYSTEM);
        AccentManager.setAccentKey(this, AccentManager.ACCENT_COBALT);
        ThemeManager.setWallpaperMode(this, ThemeManager.WALLPAPER_NONE);
        ThemeManager.setWallpaperBlur(this, 0);
        ThemeManager.setWallpaperScrim(this, 45);
        binding.wallpaper.refresh();
        android.widget.Toast.makeText(this, R.string.settings_reset_done,
                android.widget.Toast.LENGTH_SHORT).show();
        if (!ThemeManager.THEME_SYSTEM.equals(before)) {
            currentThemeMode = ThemeManager.THEME_SYSTEM;
            recreate();
            return;
        }
        applyAccent();
        refreshThemeStudio();
        refreshWallpaperUI();
    }

    /** Re-read the SU manager selection when returning to the app: the user may
     *  have installed or uninstalled a manager while we were in the background,
     *  and the Run button has to reflect that immediately. A theme change in
     *  Settings recreates the activity; a wallpaper change just redraws. */
    @Override
    protected void onResume() {
        super.onResume();
        // Re-assert the edge-to-edge contract on every return (theme
        // changes recreate the activity, so onCreate already ran — this
        // is the cheap idempotent guard, never a second inset path).
        getWindow().setDecorFitsSystemWindows(false);
        if (!ThemeManager.getThemeMode(this).equals(currentThemeMode)) {
            recreate();
            return;
        }
        binding.wallpaper.refresh();
        applyAccent();
        refreshThemeStudio();
        refreshWallpaperUI();
        updateQuickToggles();
        expertMode = createDeviceProtectedStorageContext()
                .getSharedPreferences("primerroot", MODE_PRIVATE)
                .getBoolean("expert_mode", false);
        applyExpertMode();
        loadSuManagerPref();
        fillAboutHardware();
        updateRunButton();
        startRootWatch();
        startStatusPulse();
        updateAmbientRunning(); // v1.0.0: ambient views run only on their page.
        // v2.1.0 P0: re-verify the shell is actually painted on every
        // return to the foreground.
        verifyFirstPaint();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("page", currentPage);
    }

    @Override
    protected void onPause() {
        stopRootWatch();
        stopStatusPulse();
        // v1.0.0: the ambient views stop on detach — pause them explicitly.
        binding.heroAmbient.setRunning(false);
        binding.aboutRings.setRunning(false);
        super.onPause();
    }

    /**
     * Watch for root arriving while the app is open, and refresh the recovery reading when it
     * does.
     *
     * <p>The reason this exists is a reboot. It takes both halves of the download-mode answer with
     * it - the vendor clears byte 2, and PrimeRoot's root is a page-cache patch - so on a phone
     * that has just come back the app starts with no su to ask, paints grey with "byte 2 not read
     * here, needs root", and then the owner reroots from this very screen. Nothing used to read the
     * vault again after that: the pill stayed grey, then went red only once the app was killed and
     * reopened, which is a fact nobody should have to know in order to find out that the byte needs
     * writing before they try to flash. Measured on the S25 that developed this feature: exploit
     * back up at 22:52:20, vault finally answering "not-authorized" at 22:52:28 - eight seconds of
     * that gap is the process being killed, not the phone thinking about it.
     *
     * <p>Edge-triggered on purpose. The look itself is three file stats, but what a change
     * triggers is a vault read through su, which a root manager may answer with a prompt. Polling
     * that would be nagging the owner; reacting to su appearing or vanishing is one call per
     * transition. It runs while the activity is in the foreground for the same reason - a watch in
     * the background spends grants nobody is there to answer, and the boot path already covers a
     * device nobody is looking at.
     */
    private void startRootWatch() {
        stopRootWatch();
        // Seeded with the state at resume, so returning to an app that was already rooted does not
        // spend a second reading on top of the one the activity already took.
        mSuWasPresent = D2Writer.suPresent();
        mRootWatch = new Runnable() {
            @Override
            public void run() {
                boolean up = D2Writer.suPresent();
                if (up != mSuWasPresent) {
                    mSuWasPresent = up;
                    // A root that went away is a root that has not been promised anything yet.
                    if (!up) mAutorunTried = false;
                    mExec.execute(MainActivity.this::refreshRecovery);
                }
                mMain.postDelayed(this, ROOT_WATCH_MS);
            }
        };
        mMain.postDelayed(mRootWatch, ROOT_WATCH_MS);
    }

    private void stopRootWatch() {
        if (mRootWatch != null) {
            mMain.removeCallbacks(mRootWatch);
            mRootWatch = null;
        }
    }

    /** Applies the Modules card. Since 3.2 this is a preference write, not a
     *  root operation: bootstrap.c reads disable_modules and touches a
     *  `disable` flag file in every installed module before it starts ksud
     *  (a broken module otherwise bootloops the device). OFF = modules stay
     *  disabled on the next root, ON = modules load. No su required. */
    private void applyModuleState(boolean on) {
        SharedPreferences sp = mDeCtx.getSharedPreferences("primerroot", MODE_PRIVATE);
        SharedPreferences.Editor ed = sp.edit();
        if (on) ed.remove("disable_modules");
        else ed.putBoolean("disable_modules", true);
        ed.apply();
        // The subtitle is the whole message. Nothing is announced over the bottom
        // of the screen for a switch the user can already see move.
        binding.modulesSubtitle.setText(on
                ? R.string.modules_enabled
                : R.string.modules_disabled);
        updateModulesPill(on);
        updateQuickToggles();
    }

    /** The Modules live-state pill next to the switch. */
    private void setupModulesPill() {
        updateModulesPill(binding.switchModules.isChecked());
    }

    private void updateModulesPill(boolean on) {
        binding.modulesPill.setText(on ? R.string.modules_enabled : R.string.modules_off);
        binding.modulesPill.setTextColor(getColor(on
                ? R.color.prime_text_primary : R.color.prime_text_muted));
        // v5.0: the state pill pops (1.12x -> 1.0x spring) on change.
        if (!MotionPrefs.reducedMotion(this)) {
            binding.modulesPill.setScaleX(1.12f);
            binding.modulesPill.setScaleY(1.12f);
            binding.modulesPill.animate().scaleX(1f).scaleY(1f)
                    .setDuration(260).setInterpolator(MotionKit.FAST_OUT_SLOW_IN).start();
        }
    }

    // ---- v2.0 APEX shell: pages, splash, pulse -------------------------------
    // ---- v2.2.0 replica: hero, toggles, bento, search, About ----------------

    /** Switches the visible page (the ScrollViews are the pages). The page
     *  cross-fades 220ms with an 8dp slide (instant under reduced motion).
     *
     * <p>v2.1.0 P0: this used to NO-OP for a page that already reported
     *  VISIBLE — so if inflation ever left the Home page GONE, zero-alpha
     *  or zero-size, nothing ever repaired it and the screen stayed blank
     *  below the top bar (the v2.0.0 field report). The selected page is
     *  now ALWAYS asserted: VISIBLE, opaque, unshifted, with any stale
     *  animation cancelled first; hidden pages are reset to opaque too, so
     *  a later show can never inherit a stuck alpha.
     *
     * <p>v3.0: the floating nav mirrors the page, and opening About
     *  refreshes its live hardware readings. */
    private void showPage(int index) {
        showPage(index, true);
    }

    private void showPage(int index, boolean animate) {
        if (index < 0 || index > 4) return;
        int direction = Integer.compare(index, lastShownPage);
        lastShownPage = index;
        currentPage = index;
        ScrollView[] pages = {binding.scrollHome, binding.scrollTools,
                binding.scroll, binding.scrollSettings, binding.scrollAbout};
        for (int i = 0; i < pages.length; i++) {
            ScrollView p = pages[i];
            p.animate().cancel();
            if (i == index) {
                p.setVisibility(View.VISIBLE);
                if (animate) {
                    // v3.0: directional crossfade + 18dp slide + 0.97→1.0
                    // scale, 260ms FastOutSlowIn, then the cards stagger in.
                    MotionKit.animatePageIn(p, direction);
                    MotionKit.staggerIn(p);
                    if (i == PAGE_HOME) animateHeroBars();
                } else {
                    p.setAlpha(1f);
                    p.setTranslationY(0f);
                    p.setScaleX(1f);
                    p.setScaleY(1f);
                }
            } else {
                p.setVisibility(View.GONE);
                p.setAlpha(1f);
                p.setTranslationY(0f);
                p.setScaleX(1f);
                p.setScaleY(1f);
            }
        }
        // v5.0 §3b/§3e: About Device is a sub-screen — ONE slim contextual
        // header only. The main Top App Bar and the bottom dock hide
        // completely (zero overlap over Storage/Battery), and the About
        // page drops its header top margin so its own header sits at the
        // top — just below the status bar (v5.1: statusBarPx, not 0).
        boolean about = index == PAGE_ABOUT;
        binding.topBar.setVisibility(about ? View.GONE : View.VISIBLE);
        binding.aboutTopBar.setVisibility(about ? View.VISIBLE : View.GONE);
        // v1.0.0 §1b: brand header ONLY on Home; Tools/Logs/Settings get
        // a minimal 22sp page title + one contextual action icon.
        if (!about) updateTopBarForPage(index);
        updateAmbientRunning();
        if (binding.floatingNav != null) {
            binding.floatingNav.setVisibility(about ? View.GONE : View.VISIBLE);
            if (!about) {
                dockHiddenByScroll = false;
                binding.floatingNav.setDockHidden(false, false);
            }
        }
        if (about) {
            // The About ScrollView starts below the sticky 44dp header
            // (status bar + 44dp + 8dp gap), exactly like every other
            // page — its own header sits at the top and never scrolls.
            int topPx = statusBarPx + (int) (44 * getResources().getDisplayMetrics().density + 0.5f)
                    + (int) (8 * getResources().getDisplayMetrics().density + 0.5f);
            android.view.ViewGroup.MarginLayoutParams lp =
                    (android.view.ViewGroup.MarginLayoutParams)
                            binding.scrollAbout.getLayoutParams();
            if (lp.topMargin != topPx) {
                lp.topMargin = topPx;
                binding.scrollAbout.setLayoutParams(lp);
            }
        }
        // v3.0: the floating nav mirrors the current page — bento cards,
        // the hero chevron and back navigation all land here too. The
        // About page has no nav tab, so the nav keeps its last tab.
        if (binding.floatingNav != null && index != PAGE_ABOUT) {
            int tab = index == PAGE_TOOLS ? FloatingNavView.TAB_TOOLS
                    : index == PAGE_LOGS ? FloatingNavView.TAB_LOGS
                    : index == PAGE_SETTINGS ? FloatingNavView.TAB_SETTINGS
                    : FloatingNavView.TAB_HOME;
            if (binding.floatingNav.getSelectedTab() != tab) {
                binding.floatingNav.setSelectedTab(tab, false);
            }
        }
        if (index == PAGE_ABOUT) fillAboutHardware();
        // A fresh page starts at the top; the top bar's elevation follows it.
        pages[index].post(() -> updateTopBarElevation(pages[index].getScrollY()));
    }

    /** v3.0: the hero bars sweep 0→live value (700ms, decelerate) every
     *  time Home is entered. */
    private void animateHeroBars() {
        binding.heroBarPatch.setProgress(0);
        binding.heroBarSu.setProgress(0);
        MotionKit.animateBar(binding.heroBarPatch, Math.round(seg1 * 100));
        MotionKit.animateBar(binding.heroBarSu, Math.round(seg2v * 100));
        updateBarPulses();
    }

    /** v1.0.0 §1b: the slim header's per-page face. Home keeps the
     *  PrimeRoot brand group; every other page shows a clean 22sp bold
     *  title + one contextual action (Self-Check / Export / Reset). */
    private void updateTopBarForPage(int index) {
        boolean home = index == PAGE_HOME;
        binding.brandGroup.setVisibility(home ? View.VISIBLE : View.GONE);
        binding.headerActivityPill.setVisibility(home ? View.VISIBLE : View.GONE);
        binding.btnHeaderAbout.setVisibility(home ? View.VISIBLE : View.GONE);
        if (home) {
            binding.pageTitle.setVisibility(View.GONE);
            binding.pageAction.setVisibility(View.GONE);
            return;
        }
        binding.pageTitle.setVisibility(View.VISIBLE);
        binding.pageAction.setVisibility(View.VISIBLE);
        int titleRes;
        int iconRes;
        int descRes;
        if (index == PAGE_TOOLS) {
            titleRes = R.string.page_tools_title;
            iconRes = R.drawable.ic_refresh;
            descRes = R.string.self_check;
        } else if (index == PAGE_LOGS) {
            titleRes = R.string.page_logs_title;
            iconRes = R.drawable.ic_download;
            descRes = R.string.log_export;
        } else {
            titleRes = R.string.page_settings_title;
            iconRes = R.drawable.ic_refresh;
            descRes = R.string.settings_reset;
        }
        binding.pageTitle.setText(titleRes);
        binding.pageAction.setImageResource(iconRes);
        binding.pageAction.setContentDescription(getString(descRes));
    }

    /** v1.0.0 §2/§5: the living hero canvas runs only while Home is the
     *  current page; the About radar rings only while About is. Both
     *  freeze under reduced motion (their views check that themselves). */
    private void updateAmbientRunning() {
        binding.heroAmbient.setRunning(currentPage == PAGE_HOME);
        binding.aboutRings.setRunning(currentPage == PAGE_ABOUT);
    }

    /** v3.0: the floating morphing pill nav + the slim header's About
     *  button + the hero version line. */
    private void setupNav() {
        binding.floatingNav.setOnTabSelectedListener(tab -> {
            int page = tab == FloatingNavView.TAB_TOOLS ? PAGE_TOOLS
                    : tab == FloatingNavView.TAB_LOGS ? PAGE_LOGS
                    : tab == FloatingNavView.TAB_SETTINGS ? PAGE_SETTINGS
                    : PAGE_HOME;
            showPage(page, true);
        });
        binding.btnHeaderAbout.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.KEYBOARD_TAP);
            showPage(PAGE_ABOUT, true);
        });
        MotionKit.attachPress(binding.btnHeaderAbout);
        // v1.0.0 §1b: the per-page header action — Self-Check on Tools,
        // Export on Logs, Reset on Settings (Home hides the button).
        binding.pageAction.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.CONTEXT_CLICK);
            if (currentPage == PAGE_TOOLS) showSelfCheck();
            else if (currentPage == PAGE_LOGS) shareLog();
            else if (currentPage == PAGE_SETTINGS) resetAppearance();
        });
        refreshManagerDisplays();
        updateHeaderStatus();
    }

    /** v5.0 §3c: high-contrast live status pill in BOTH modes — the old
     *  frosted pill was white-on-white in light mode (screenshot 67083:
     *  "Patch landed" invisible). Amber pill: #FEF3C7/#92400E in light,
     *  #29200D/#FBBF24 in dark; Root Active gets an emerald pill. While a
     *  run is live the pill shows the live activity step. */
    private void updateHeaderStatus() {
        RootState.State st = RootState.state();
        int res;
        if (running) {
            res = activityStep >= 3 ? R.string.header_activity_verify
                    : activityStep == 2 ? R.string.header_activity_patch
                    : R.string.header_activity_init;
        } else if (st == RootState.State.ROOTED) {
            res = R.string.header_status_rooted;
        } else if (st == RootState.State.HOOKED_NO_ROOT || failedRun) {
            res = R.string.header_status_hooked;
        } else {
            res = R.string.header_status_idle;
        }
        binding.headerStatusPill.setText(res);
        boolean dark = isDarkEffective();
        int bg;
        int fg;
        if (!running && st == RootState.State.ROOTED) {
            bg = dark ? 0xFF052E22 : 0xFFD1FAE5;
            fg = dark ? 0xFF34D399 : 0xFF065F46;
        } else {
            bg = dark ? 0xFF29200D : 0xFFFEF3C7;
            fg = dark ? 0xFFFBBF24 : 0xFF92400E;
        }
        android.graphics.drawable.GradientDrawable pillBg =
                new android.graphics.drawable.GradientDrawable();
        pillBg.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
        pillBg.setColor(bg);
        float d = getResources().getDisplayMetrics().density;
        pillBg.setCornerRadius(12 * d);
        binding.headerActivityPill.setBackground(pillBg);
        binding.headerStatusPill.setTextColor(fg);
        // v5.1 Part 2a: pulsing live dot — emerald when rooted, amber
        // while working or idle.
        binding.headerActivityDot.setBackgroundTintList(
                ColorStateList.valueOf((!running && st == RootState.State.ROOTED)
                        ? 0xFF34D399 : 0xFFFBBF24));
        updateActivityPulse();
    }

    /** v1.0.0 §1b: the hero clears the slim header on every device —
     *  top margin = status bar + 44dp header + 8dp gap. The header
     *  itself is pushed below the status bar too: its old 48dp row used
     *  to sit half under the status bar, which is why the hero looked
     *  clipped in the v3.0 screenshots. */
    private void applyHeroSafeArea() {
        int resId = getResources().getIdentifier("status_bar_height", "dimen", "android");
        statusBarPx = resId > 0 ? getResources().getDimensionPixelSize(resId)
                : (int) (24 * getResources().getDisplayMetrics().density + 0.5f);
        float d = getResources().getDisplayMetrics().density;
        int headerPx = (int) (44 * d + 0.5f);
        int topPx = statusBarPx + headerPx + (int) (8 * d + 0.5f);
        // ONE inset path: top bar height = status bar + exactly 44dp of
        // content; the content row itself is 44dp in XML, so the header
        // height can never drift by even 1dp across theme toggles.
        android.view.ViewGroup.LayoutParams topLp = binding.topBar.getLayoutParams();
        topLp.height = statusBarPx + headerPx;
        binding.topBar.setLayoutParams(topLp);
        binding.topBarContent.setPadding(0, statusBarPx, 0, 0);
        // The sticky About header shares the same geometry.
        android.view.ViewGroup.LayoutParams aboutLp = binding.aboutTopBar.getLayoutParams();
        aboutLp.height = statusBarPx + headerPx;
        binding.aboutTopBar.setLayoutParams(aboutLp);
        binding.aboutTopBarContent.setPadding(0, statusBarPx, 0, 0);
        for (android.widget.ScrollView page : new android.widget.ScrollView[]{
                binding.scrollHome, binding.scrollTools, binding.scroll,
                binding.scrollSettings}) {
            android.view.ViewGroup.MarginLayoutParams lp =
                    (android.view.ViewGroup.MarginLayoutParams) page.getLayoutParams();
            if (lp.topMargin != topPx) {
                lp.topMargin = topPx;
                page.setLayoutParams(lp);
            }
        }
        // About is a sub-screen: its own header keeps only the status-bar
        // margin (see showPage).
    }

    /** v5.1 Part 2a: the activity dot breathes while a run is in flight
     *  or root is active, and sits still otherwise (and always under
     *  reduced motion). */
    private void updateActivityPulse() {
        boolean live = running || RootState.state() == RootState.State.ROOTED;
        if (!live || MotionPrefs.reducedMotion(this)) {
            if (activityPulse != null) activityPulse.cancel();
            binding.headerActivityDot.setAlpha(1f);
            binding.headerActivityDot.setScaleX(1f);
            binding.headerActivityDot.setScaleY(1f);
            return;
        }
        if (activityPulse != null && activityPulse.isRunning()) return;
        activityPulse = MotionKit.startBreathing(binding.headerActivityDot);
    }

    /** v5.1 Part 2b: the hero restyles per root state with a 450ms
     *  crossfade — cobalt idle, amber-rimmed Patch Landed, emerald
     *  Root Active. The state pill (the verified-chip slot in the hero's
     *  top row) shows the same state in words. */
    private void applyHeroVisualState() {
        RootState.State st = RootState.state();
        float d = getResources().getDisplayMetrics().density;
        int[] colors;
        int strokeColor;
        int strokePx;
        if (!running && st == RootState.State.ROOTED) {
            colors = new int[]{0xFF072E24, 0xFF0A1F1A, 0xFF091216};
            strokeColor = 0x5910B981; // #10B981 at 35%
            strokePx = 2;
        } else if (!running && (st == RootState.State.HOOKED_NO_ROOT || failedRun)) {
            colors = new int[]{0xFF0E234E, 0xFF0C152A, 0xFF0A0E17};
            strokeColor = 0x47F59E0B; // #F59E0B at 28%
            strokePx = 2;
        } else {
            colors = new int[]{0xFF0E234E, 0xFF0C152A, 0xFF0A0E17};
            strokeColor = 0x386E9BFF;
            strokePx = 1;
        }
        android.graphics.drawable.GradientDrawable target =
                new android.graphics.drawable.GradientDrawable(
                        android.graphics.drawable.GradientDrawable.Orientation.TL_BR, colors);
        target.setCornerRadius(26 * d);
        target.setStroke((int) (strokePx * d + 0.5f), strokeColor);
        // v1.0.0 §2: in Light Mode the hero is a Deep Titanium-Sapphire
        // Luxury Jewel — crisp 1.5dp inner highlight + a soft 16dp
        // diffused elevation shadow — instead of a pasted-on dark slab.
        if (!isDarkEffective()) {
            target.setStroke((int) (1.5f * d + 0.5f), 0x80FFFFFF);
            binding.statusCard.setElevation(16 * d);
        } else {
            binding.statusCard.setElevation(2 * d);
        }
        // v1.0.0 §2: the living canvas turns gold/emerald once rooted.
        binding.heroAmbient.setRooted(st == RootState.State.ROOTED);
        // State pill: tinted chip, amber for Patch Landed, emerald for Root Active.
        int pillBg;
        int pillFg;
        int pillRes;
        if (!running && st == RootState.State.ROOTED) {
            pillBg = 0xFF065F46;
            pillFg = 0xFF6EE7B7;
            pillRes = R.string.hero_pill_rooted;
        } else if (!running && (st == RootState.State.HOOKED_NO_ROOT || failedRun)) {
            pillBg = 0xFF92400E;
            pillFg = 0xFFFDE68A;
            pillRes = R.string.hero_pill_patch;
        } else {
            pillRes = 0;
            pillBg = 0;
            pillFg = 0;
        }
        if (pillRes == 0) {
            binding.verifiedChip.setVisibility(View.GONE);
        } else {
            android.graphics.drawable.GradientDrawable chipBg =
                    new android.graphics.drawable.GradientDrawable();
            chipBg.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
            chipBg.setColor(pillBg);
            chipBg.setCornerRadius(8 * d);
            binding.verifiedChip.setBackground(chipBg);
            binding.verifiedChip.setText(pillRes);
            binding.verifiedChip.setTextColor(pillFg);
            binding.verifiedChip.setVisibility(View.VISIBLE);
        }
        if (heroCurrentBg == null || MotionPrefs.reducedMotion(this)) {
            binding.statusCard.setBackground(target);
            heroCurrentBg = target;
            return;
        }
        android.graphics.drawable.TransitionDrawable cross =
                new android.graphics.drawable.TransitionDrawable(
                        new android.graphics.drawable.Drawable[]{heroCurrentBg, target});
        cross.setCrossFadeEnabled(true);
        binding.statusCard.setBackground(cross);
        cross.startTransition(450);
        heroCurrentBg = target;
    }

    /** v5.1 Part 2b: the hero action row — Open <Manager> when rooted,
     *  Reboot when a reboot is the way back; the row hides when both
     *  pills are gone. */
    private void refreshHeroActionRow() {
        boolean rooted = !running && RootState.state() == RootState.State.ROOTED;
        boolean showReboot = RootState.state() == RootState.State.ROOTED
                || RootState.state() == RootState.State.HOOKED_NO_ROOT || failedRun;
        if (rooted && suManagerPkg != null) {
            String label = suManagerLabel != null ? suManagerLabel.toString()
                    : getString(R.string.manager_none);
            binding.btnHeroOpenManager.setText(getString(R.string.hero_open_manager, label));
            binding.btnHeroOpenManager.setVisibility(View.VISIBLE);
        } else {
            binding.btnHeroOpenManager.setVisibility(View.GONE);
        }
        binding.btnRebootChip.setVisibility(showReboot ? View.VISIBLE : View.GONE);
        if (showReboot) styleRebootChip();
        binding.heroActionRow.setVisibility(
                (binding.btnHeroOpenManager.getVisibility() == View.VISIBLE
                        || binding.btnRebootChip.getVisibility() == View.VISIBLE)
                        ? View.VISIBLE : View.GONE);
    }

    /** v1.0.0 §1c: the Reboot Device pill is a bordered dark-glass pill in
     *  dark mode (#171C28, 1dp #2A3244, bright #E2E8F0 icon + text) so
     *  the power icon can never vanish; in light mode it is a clean
     *  white pill with a hairline border and dark ink. */
    private void styleRebootChip() {
        boolean dark = isDarkEffective();
        int fill = dark ? 0xFF171C28 : 0xFFFFFFFF;
        int stroke = dark ? 0xFF2A3244 : 0xFFE2E8F0;
        int fg = dark ? 0xFFF1F5F9 : getColor(R.color.prime_text_primary);
        binding.btnRebootChip.setBackgroundTintList(ColorStateList.valueOf(fill));
        binding.btnRebootChip.setStrokeColor(ColorStateList.valueOf(stroke));
        binding.btnRebootChip.setTextColor(fg);
        android.graphics.drawable.Drawable[] ds = binding.btnRebootChip.getCompoundDrawables();
        if (ds[0] != null) ds[0].setTint(fg);
    }

    /** v5.1 wiring: header activity pill, hero Open pill, spotlight rows. */
    private void setupV51() {
        binding.headerActivityPill.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.CLOCK_TICK);
            showPage(PAGE_LOGS, true);
        });
        binding.btnHeroOpenManager.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.CONFIRM);
            if (!openKsu()) {
                hapticReject();
                android.widget.Toast.makeText(this, R.string.manager_not_installed,
                        android.widget.Toast.LENGTH_LONG).show();
            }
        });
        MotionKit.attachPress(binding.btnHeroOpenManager);
        binding.rowSpotWebsite.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.CONTEXT_CLICK);
            openUrl("https://prime-web.netlify.app/");
        });
        binding.rowSpotCommunity.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.CONTEXT_CLICK);
            openUrl("https://chat.whatsapp.com/G3fj286qXSH084ImYzkT5U?s=cl&p=a&iam=2");
        });
        binding.rowSpotWhatsNew.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.CONTEXT_CLICK);
            showSpotlightSheet(getString(R.string.spotlight_whatsnew),
                    getString(R.string.spotlight_whatsnew_body));
        });
        binding.rowSpotCredits.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.CONTEXT_CLICK);
            showSpotlightSheet(getString(R.string.spotlight_credits),
                    getString(R.string.spotlight_credits_body));
        });
        updateAccentStrip();
    }

    /** v5.1 Part 1d: What's New / Credits sheet in About Device. */
    private void showSpotlightSheet(String title, String body) {
        float md = getResources().getDisplayMetrics().density;
        android.widget.LinearLayout box = new android.widget.LinearLayout(this);
        box.setOrientation(android.widget.LinearLayout.VERTICAL);
        box.setPadding((int) (20 * md), (int) (8 * md), (int) (20 * md), (int) (8 * md));
        TextView text = new TextView(this);
        text.setText(body);
        text.setTextColor(getColor(R.color.prime_text_primary));
        text.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 15);
        text.setLineSpacing(0f, 1.35f);
        box.addView(text);
        SheetDialog.show(this, title, box, getString(R.string.ok), null, null);
    }

    /** v5.1 Part 2g: "Report copied" pill banner, auto-dismissing. */
    private void showCopyBanner() {
        binding.copyBanner.setVisibility(View.VISIBLE);
        binding.copyBanner.setAlpha(0f);
        binding.copyBanner.animate().alpha(1f).setDuration(180).start();
        binding.copyBanner.removeCallbacks(copyBannerHide);
        binding.copyBanner.postDelayed(copyBannerHide, 1800);
    }

    /** v5.1 Part 2e: REJECT haptic for locked / failed actions. */
    private void hapticReject() {
        MotionPrefs.haptic(getWindow().getDecorView(),
                HapticFeedbackConstants.REJECT);
    }

    /** v1.0.0 §4: the LIVE PREVIEW box is DELETED — its place is a
     *  compact 56dp inline Accent & Surface Swatch Strip: three tiles
     *  (live canvas / card surface / active accent) + one monospace
     *  meta line (Theme · Accent · Wallpaper). Every selection still
     *  feeds back live across the actual screen (300ms transitions). */
    private void updateAccentStrip() {
        setStripTile(binding.stripTileCanvas, getColor(R.color.prime_paper), false);
        setStripTile(binding.stripTileCard, getColor(R.color.prime_surface), false);
        setStripTile(binding.stripTileAccent, AccentManager.accentColor(this), true);
        String theme = ThemeManager.getThemeMode(this);
        int themeRes = ThemeManager.THEME_LIGHT.equals(theme) ? R.string.theme_light
                : ThemeManager.THEME_DARK.equals(theme) ? R.string.theme_dark
                : R.string.theme_system;
        String accentKey = AccentManager.getAccentKey(this);
        int accentRes = AccentManager.ACCENT_EMERALD.equals(accentKey)
                ? R.string.accent_emerald
                : AccentManager.ACCENT_COBALT.equals(accentKey) ? R.string.accent_cobalt
                : AccentManager.ACCENT_CRIMSON.equals(accentKey) ? R.string.accent_crimson
                : R.string.accent_gold;
        String mode = ThemeManager.getWallpaperMode(this);
        int wpRes = ThemeManager.WALLPAPER_DOTS.equals(mode) ? R.string.wallpaper_dots
                : ThemeManager.WALLPAPER_GRID.equals(mode) ? R.string.wallpaper_grid
                : ThemeManager.WALLPAPER_RINGS.equals(mode) ? R.string.wallpaper_rings
                : ThemeManager.WALLPAPER_WAVE.equals(mode) ? R.string.wallpaper_wave
                : ThemeManager.WALLPAPER_CUSTOM.equals(mode) ? R.string.wallpaper_custom
                : R.string.wallpaper_none;
        binding.stripMeta.setText(getString(R.string.settings_live_meta,
                getString(themeRes), getString(accentRes), getString(wpRes)));
    }

    private void setStripTile(View tile, int color, boolean round) {
        android.graphics.drawable.GradientDrawable d =
                new android.graphics.drawable.GradientDrawable();
        if (round) {
            d.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        } else {
            d.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
            d.setCornerRadius(dp(8));
        }
        d.setColor(color);
        d.setStroke(dp(1), getColor(R.color.prime_hairline));
        tile.setBackground(d);
    }

    /** v2.1.0 P0 watchdog: the first paint is VERIFIED, not assumed. After
     *  layout, the selected page must be VISIBLE with real height and full
     *  opacity, and the splash overlay must be gone. If any of those is
     *  wrong — on any
     *  device, for any reason — the shell is forced visible again and the
     *  failure is written to logcat, so a blank screen can never again
     *  fail silently. Runs on launch and on every resume; a healthy
     *  screen costs one cheap post() and returns immediately.
     *
     * <p>v2.2.0: the measured geometry is ALWAYS logged (not only on
     *  failure), so the next field report comes with numbers instead of
     *  a bare screenshot.
     *
     * <p>v2.2.1: the fallback is gone — there is no "loading…" view left
     *  to hide, so a healthy paint just returns. A bad paint is still
     *  forced visible and logged. */
    private void verifyFirstPaint() {
        binding.root.post(() -> {
            ScrollView[] pages = {binding.scrollHome, binding.scrollTools,
                    binding.scroll, binding.scrollSettings, binding.scrollAbout};
            ScrollView sel = pages[currentPage];
            boolean splashStuck = binding.splashOverlay.getVisibility() == View.VISIBLE;
            boolean pageBad = sel.getVisibility() != View.VISIBLE
                    || sel.getHeight() == 0 || sel.getAlpha() < 1f;
            if (!splashStuck && !pageBad) {
                return;
            }
            Log.w(TAG, "first-paint watchdog: splashStuck=" + splashStuck
                    + " pageBad=" + pageBad + " — forcing the shell visible");
            if (splashStuck) {
                binding.splashOverlay.setVisibility(View.GONE);
                binding.splashOverlay.setAlpha(1f);
            }
            showPage(currentPage, false);
            binding.root.requestLayout();
        });
    }

    /** v2.2.0 blank-proof, second chance: after the first traversal, force
     *  the Home container VISIBLE + opaque + unshifted, then a NEW
     *  measure/layout pass and an explicit invalidate of the whole decor
     *  — once, not in a loop. (v2.1.0's watchdog did the first half; the
     *  missing half was forcing a new traversal in case the first one
     *  committed a stale display list.) */
    private void secondChanceFirstPaint() {
        binding.root.post(() -> {
            // v1.0.0 §1a: settle ONLY the current page. The old code forced
            // scrollHome VISIBLE unconditionally — which painted Home
            // behind Settings/Tools/Logs on every resume, the exact
            // ghost-bleed the v1.0.0 gate forbids.
            ScrollView[] pages = {binding.scrollHome, binding.scrollTools,
                    binding.scroll, binding.scrollSettings, binding.scrollAbout};
            ScrollView sel = pages[currentPage];
            sel.setVisibility(View.VISIBLE);
            sel.setAlpha(1f);
            sel.setTranslationY(0f);
            binding.root.requestLayout();
            getWindow().getDecorView().invalidate();
        });
    }


    /** The top bar gains its surface + hairline once the current page has
     *  scrolled. One listener per page, all driving the same bar. */
    private void setupTopBarElevation(ScrollView page) {
        page.setOnScrollChangeListener((v, sx, sy, ox, oy) -> {
            updateTopBarElevation(sy);
            onPageScrolled(sy, oy);
        });
    }

    /** v5.0 §4: scrolling down hides the floating dock, scrolling up (or
     *  reaching the top) springs it back. Tab switches reset it (showPage). */
    private void onPageScrolled(int sy, int oy) {
        if (binding.floatingNav == null || currentPage == PAGE_ABOUT) return;
        int dy = sy - oy;
        if (dy > 12) setDockHiddenByScroll(true);
        else if (dy < -8 || sy == 0) setDockHiddenByScroll(false);
    }

    private void setDockHiddenByScroll(boolean hidden) {
        if (dockHiddenByScroll == hidden) return;
        dockHiddenByScroll = hidden;
        binding.floatingNav.setDockHidden(hidden, true);
    }

    /** v5.0 §3c: 100% seamless/transparent at scroll 0, fading smoothly
     *  into frosted glass (0.88 alpha + hairline) on scroll. */
    private void updateTopBarElevation(int scrollY) {
        boolean elevated = scrollY > 0;
        float bgTarget = elevated ? 0.88f : 0f;
        float target = elevated ? 1f : 0f;
        if (binding.topBarBg.getAlpha() == bgTarget
                && binding.aboutTopBarBg.getAlpha() == bgTarget) return;
        binding.aboutTopBarBg.setAlpha(bgTarget);
        if (MotionPrefs.reducedMotion(this)) {
            binding.topBarBg.setAlpha(bgTarget);
            binding.topBarHairline.setAlpha(target);
            return;
        }
        binding.topBarBg.animate().alpha(bgTarget).setDuration(160).start();
        binding.topBarHairline.animate().alpha(target).setDuration(160).start();
    }

    /** Effective dark, honouring the Light/Dark/System choice. (Used by
     *  the hero Dark toggle visual; the old top-bar theme button that
     *  also used it is gone in v2.2.1.) */
    private boolean isDarkEffective() {
        return ThemeManager.THEME_DARK.equals(ThemeManager.getThemeMode(this))
                || (ThemeManager.THEME_SYSTEM.equals(ThemeManager.getThemeMode(this))
                && (getResources().getConfiguration().uiMode
                & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                == android.content.res.Configuration.UI_MODE_NIGHT_YES);
    }

    /** Quick Light <-> Dark toggle; the full Light/Dark/System choice
     *  lives in the Settings page's Theme Studio. */
    private void toggleTheme() {
        String mode = ThemeManager.getThemeMode(this);
        String next = ThemeManager.THEME_DARK.equals(mode)
                ? ThemeManager.THEME_LIGHT : ThemeManager.THEME_DARK;
        ThemeManager.setThemeMode(this, next);
        currentThemeMode = next;
        // v5.0 §5C: 320ms reactive switch — fade out 160ms before the
        // recreate so there is no hard flash (ThemeManager still needs the
        // recreate: the theme resolves in attachBaseContext).
        if (MotionPrefs.reducedMotion(this)) {
            MotionKit.rotateIcon(toggleIcon(), this::recreate);
            return;
        }
        binding.root.animate().alpha(0f).setDuration(160)
                .setInterpolator(MotionKit.FAST_OUT_SLOW_IN)
                .withEndAction(() -> MotionKit.rotateIcon(toggleIcon(), this::recreate))
                .start();
    }

    /** The moon/sun ImageView inside the Dark quick-toggle well.
     *  v1.0.0 §2: the toggle is now a 60dp frame — the 52dp well is
     *  child 1 (child 0 is the active glow halo). */
    private android.widget.ImageView toggleIcon() {
        try {
            android.view.ViewGroup outer =
                    (android.view.ViewGroup) binding.togDark.getChildAt(0);
            android.view.ViewGroup circle = (android.view.ViewGroup) outer.getChildAt(1);
            return (android.widget.ImageView) circle.getChildAt(0);
        } catch (Exception e) {
            return null;
        }
    }

    // ---- v2.2.0 replica: hero, quick toggles, bento, search, About -------

    /** The hero card is the door to Screen 2 (About device). */
    private void setupHero() {
        binding.statusCard.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.KEYBOARD_TAP);
            showPage(PAGE_ABOUT, true);
        });
        MotionKit.attachPress(binding.statusCard);
        MotionKit.attachPress(binding.btnRun);
        // v1.0.0 §2: clip the hero so the living canvas + bar pulses stay
        // inside its 28dp radius; the ambient view starts via
        // updateAmbientRunning() (page + lifecycle gated).
        binding.statusCard.setClipToOutline(true);
        updateBarPulses();
    }

    /** The 4 circular quick toggles, wired to the real controls:
     *  Modules = the KernelSU Modules switch; Autorun / Auto reboot =
     *  the expert-gated switches (expert lock prompts first);
     *  Dark theme = the live Light/Dark toggle. */
    private void setupQuickToggles() {
        // v1.0.0 §2: spring press bounce 0.93f -> 1.0f on the 4 wells.
        MotionKit.attachPressScale(binding.togModules, 0.93f);
        MotionKit.attachPressScale(binding.togAutorun, 0.93f);
        MotionKit.attachPressScale(binding.togDark, 0.93f);
        MotionKit.attachPressScale(binding.togAutoReboot, 0.93f);
        binding.togModules.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.KEYBOARD_TAP);
            binding.switchModules.setChecked(!binding.switchModules.isChecked());
            updateQuickToggles();
        });
        binding.togAutorun.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.KEYBOARD_TAP);
            if (!expertMode) {
                showExpertLocked();
                return;
            }
            binding.switchAutorun.setChecked(!binding.switchAutorun.isChecked());
            updateQuickToggles();
        });
        binding.togDark.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.KEYBOARD_TAP);
            toggleTheme();
            // v1.0.0 §2: smooth 180° icon morph on the theme toggle.
            android.widget.ImageView icon = toggleIcon();
            if (icon != null && !MotionPrefs.reducedMotion(this)) {
                icon.animate().rotationBy(180f).setDuration(300)
                        .setInterpolator(MotionKit.FAST_OUT_SLOW_IN).start();
            }
        });
        binding.togAutoReboot.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.KEYBOARD_TAP);
            if (!expertMode) {
                showExpertLocked();
                return;
            }
            binding.switchAutoReboot.setChecked(!binding.switchAutoReboot.isChecked());
            updateQuickToggles();
        });
    }

    /** Expert gate, as a bottom sheet: the Tools lock badge says the same
     *  thing, but a tap on a hero toggle cannot scroll the user there to
     *  read it. */
    private void showExpertLocked() {
        SheetDialog.showConfirm(this, getString(R.string.expert_locked_title),
                getString(R.string.expert_locked_body),
                getString(R.string.expert_unlock),
                d -> { d.dismiss(); showPage(PAGE_SETTINGS, true); },
                getString(R.string.cancel));
    }

    /** Paints the 4 toggle circles from the live switch/theme state.
     *  Active: solid #6E9BFF fill, dark #0A1120 icon. Inactive: frosted
     *  translucent fill, light #E2E8F0 icon. */
    private void updateQuickToggles() {
        setToggleVisual(binding.togModules, binding.switchModules.isChecked());
        setToggleVisual(binding.togAutorun, binding.switchAutorun.isChecked());
        // v1.0.0 FINAL: the Dark toggle's halo is neutral frosted white,
        // NOT the accent — with the Crimson accent the old accent halo
        // read as a red error ring around the sun icon (screenshot 67109).
        setToggleVisual(binding.togDark, isDarkEffective(), 0x40FFFFFF);
        setToggleVisual(binding.togAutoReboot, binding.switchAutoReboot.isChecked());
        // v3.0: the Dark toggle shows the sun while dark (tap → light)
        // and the moon while light (tap → dark).
        android.widget.ImageView darkIcon = toggleIcon();
        if (darkIcon != null) {
            darkIcon.setImageResource(isDarkEffective()
                    ? R.drawable.ic_sun : R.drawable.ic_moon);
        }
    }

    private void setToggleVisual(LinearLayout tog, boolean on) {
        setToggleVisual(tog, on, AccentManager.accentColor(this));
    }

    private void setToggleVisual(LinearLayout tog, boolean on, int haloColor) {
        // v1.0.0 §2: the toggle is now a 60dp frame holding the 52dp glass
        // well (child 1) + the active glow halo ring (child 0).
        android.view.ViewGroup outer = (android.view.ViewGroup) tog.getChildAt(0);
        View halo = outer.getChildAt(0);
        View circle = outer.getChildAt(1);
        circle.setBackgroundResource(on
                ? R.drawable.bg_circle_blue : R.drawable.bg_circle_frost);
        android.widget.ImageView icon = (android.widget.ImageView) ((android.view.ViewGroup) circle).getChildAt(0);
        icon.setImageTintList(ColorStateList.valueOf(
                on ? 0xFF0A1120 : 0xFFE2E8F0));
        if (on) {
            halo.setVisibility(View.VISIBLE);
            halo.setBackgroundTintList(ColorStateList.valueOf(haloColor));
            halo.setAlpha(0.55f);
        } else {
            halo.setVisibility(View.GONE);
        }
    }


    /** The 2x2 bento grid: Root Manager opens the manager picker, the
     *  other three open their pages. */
    private void setupBentoCards() {
        MotionKit.attachPress(binding.cardRootManager);
        MotionKit.attachPress(binding.cardLiveLogs);
        MotionKit.attachPress(binding.cardAppearance);
        MotionKit.attachPress(binding.cardRecovery);
        binding.cardRootManager.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.KEYBOARD_TAP);
            showSuManagerPopup();
        });
        binding.cardLiveLogs.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.KEYBOARD_TAP);
            showPage(PAGE_LOGS, true);
        });
        binding.cardAppearance.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.KEYBOARD_TAP);
            showPage(PAGE_SETTINGS, true);
        });
        binding.cardRecovery.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.KEYBOARD_TAP);
            showPage(PAGE_TOOLS, true);
        });
    }

    /** Screen 2 (About device): back button + the two outbound rows. */
    private void setupAboutPage() {
        binding.btnAboutBack.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.KEYBOARD_TAP);
            showPage(PAGE_HOME, true);
        });
        binding.btnCopyReport.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.KEYBOARD_TAP);
            copyReport();
        });
        MotionKit.attachPress(binding.btnCopyReport);
        binding.aboutTelemetryRow.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.KEYBOARD_TAP);
            toggleTelemetry();
        });
        MotionKit.attachPress(binding.aboutTelemetryRow);
    }

    /** v3.0: the About page's Copy Report — the full device report as
     *  plain text on the clipboard. */
    private void copyReport() {
        StringBuilder sb = new StringBuilder();
        sb.append("PrimeRoot ").append(BuildConfig.VERSION_NAME).append(" — Device Report\n");
        sb.append("Model: ").append(dash(android.os.Build.MODEL)).append(" (")
                .append(deviceBoardLine()).append(")\n");
        sb.append("Android: ").append(dash(android.os.Build.VERSION.RELEASE))
                .append(" (API ").append(android.os.Build.VERSION.SDK_INT).append(")\n");
        sb.append("Processor: ").append(SocDetector.socModel()).append(" · ")
                .append(Runtime.getRuntime().availableProcessors()).append(" cores")
                .append(readMaxFreqSuffix()).append("\n");
        sb.append("RAM: ").append(readTotalRam()).append(" (free ")
                .append(readFreeRam()).append(")\n");
        sb.append("Storage: ").append(readStorageTotal(true)).append(" total, ")
                .append(readStorageFree(true)).append(" free\n");
        sb.append("Battery: ").append(readBatteryLevel()).append(" · ")
                .append(readBatteryStatus()).append(" · ").append(readBatteryHealth())
                .append(" · ").append(readBatteryTemp()).append("\n");
        sb.append("Display: ").append(readDisplaySize()).append(" · ")
                .append(readDisplayDensity()).append(" · ").append(readRefreshRate()).append("\n");
        sb.append("Kernel: ").append(dash(readKernelVersion())).append("\n");
        sb.append("Manager: ").append(suManagerLabel != null
                ? suManagerLabel.toString() : getString(R.string.su_manager_required))
                .append("\n");
        android.content.ClipboardManager cm = (android.content.ClipboardManager)
                getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(android.content.ClipData.newPlainText(
                    "PrimeRoot report", sb.toString()));
        }
        showCopyBanner();
    }

    /** v3.0: Full A–Z Telemetry — the About page's expandable grouped
     *  cards (same readers as the Device Info sheet, grouped). */
    private boolean telemetryExpanded;

    private void toggleTelemetry() {
        telemetryExpanded = !telemetryExpanded;
        if (telemetryExpanded && binding.aboutTelemetryBox.getChildCount() == 0) {
            buildTelemetryBox();
        }
        binding.aboutTelemetryBox.setVisibility(
                telemetryExpanded ? View.VISIBLE : View.GONE);
        binding.aboutTelemetryChevron.animate()
                .rotation(telemetryExpanded ? 180f : 0f).setDuration(200).start();
    }

    private void buildTelemetryBox() {
        float md = getResources().getDisplayMetrics().density;
        String[][] groups = {
                {"§", getString(R.string.device_section_device)},
                {getString(R.string.device_model), dash(android.os.Build.MODEL)},
                {getString(R.string.device_device), dash(android.os.Build.DEVICE)},
                {getString(R.string.device_board), dash(android.os.Build.BOARD)},
                {getString(R.string.device_hardware), dash(android.os.Build.HARDWARE)},
                {"§", getString(R.string.device_section_system)},
                {getString(R.string.device_android_version),
                        "Android " + dash(android.os.Build.VERSION.RELEASE)
                                + " (API " + android.os.Build.VERSION.SDK_INT + ")"},
                {getString(R.string.device_kernel_version), KernelInfo.fullRelease()},
                {"§", getString(R.string.device_section_cpu)},
                {getString(R.string.device_cpu), SocDetector.socModel()},
                {getString(R.string.device_cores),
                        String.valueOf(Runtime.getRuntime().availableProcessors())},
                {getString(R.string.device_ram_total), readTotalRam()},
                {"§", getString(R.string.device_section_storage)},
                {getString(R.string.device_storage_total), readStorageTotal(true)},
                {getString(R.string.device_storage_free), readStorageFree(true)},
                {"§", getString(R.string.device_section_battery)},
                {getString(R.string.device_battery_level), readBatteryLevel()},
                {getString(R.string.device_battery_status), readBatteryStatus()},
                {getString(R.string.device_battery_health), readBatteryHealth()},
                {getString(R.string.device_battery_temp), readBatteryTemp()},
                {getString(R.string.device_battery_voltage), readBatteryVoltage()},
                {getString(R.string.device_battery_tech), readBatteryTech()},
                {"§", getString(R.string.device_section_display)},
                {getString(R.string.device_display), readDisplaySize()},
                {getString(R.string.device_density), readDisplayDensity()},
                {getString(R.string.device_refresh), readRefreshRate()},
                {"§", getString(R.string.device_section_sensors)},
                {getString(R.string.device_sensors), readSensors()},
        };
        for (int i = 0; i < groups.length; i++) {
            String[] r = groups[i];
            if ("§".equals(r[0])) {
                binding.aboutTelemetryBox.addView(
                        infoSectionText(r[1], md, i == 0), infoSectionLp(md, i == 0));
            } else {
                binding.aboutTelemetryBox.addView(
                        odinRowText(r[0], r[1]), odinRowLp(md));
            }
            if (i < groups.length - 1) {
                binding.aboutTelemetryBox.addView(odinSep(md), odinSepLp(md));
            }
        }
    }

    /** Fills Screen 2 from the same public-API readers the Device Info
     *  sheet uses — model, SoC + cores + max freq, RAM, storage total /
     *  used + bar, display size + refresh + resolution, battery level /
     *  status, kernel + ABI. A value that cannot be read shows "—",
     *  never an invented number. */
    /** v2.2.1: a failed probe NEVER blocks or crashes the UI — the whole
     *  hydration is guarded, and on failure the hardware card shows "—"
     *  inline instead of blanking anything. Each reader already returns
     *  "—" on its own failure; this is the outer guard for the rest. */
    private void fillAboutHardware() {
        try {
        binding.aboutModel.setText(dash(android.os.Build.MODEL));
        // v1.0.0 §5: crisp monospace spec line — MODEL · ABI · Android ver.
        String abi = android.os.Build.SUPPORTED_ABIS.length > 0
                ? android.os.Build.SUPPORTED_ABIS[0] : "arm64";
        binding.aboutModelSub.setText("Android " + android.os.Build.VERSION.RELEASE
                + " · Kernel " + KernelInfo.shortRelease() + " · " + abi);
        binding.aboutVersionPill.setText("v" + BuildConfig.VERSION_NAME);
        binding.aboutChipAndroid.setText("Android " + android.os.Build.VERSION.RELEASE);
        binding.aboutChipManager.setText(shortManagerLabel());
        binding.aboutChipDev.setText("Prime Monir");

        binding.hwCpuValue.setText(SocDetector.socModel());
        binding.hwCpuSub.setText(getString(R.string.hw_cores_format,
                Runtime.getRuntime().availableProcessors()) + readMaxFreqSuffix());
        binding.hwMemValue.setText(readTotalRam());
        binding.hwMemSub.setText(R.string.hw_ram);

        long totalBytes = storageBytes(true, true);
        long freeBytes = storageBytes(true, false);
        long usedBytes = Math.max(0, totalBytes - freeBytes);
        binding.hwStorageValue.setText(formatBytes(totalBytes));
        binding.hwStorageSub.setText(getString(R.string.hw_used_format, formatBytes(usedBytes)));
        binding.hwStorageBar.setProgress(totalBytes > 0
                ? (int) (usedBytes * 100 / totalBytes) : 0);

        android.util.DisplayMetrics m = getResources().getDisplayMetrics();
        double inches = Math.sqrt((double) m.widthPixels * m.widthPixels
                + (double) m.heightPixels * m.heightPixels) / m.densityDpi;
        String hz = readRefreshRate();
        binding.hwDisplayValue.setText(String.format(Locale.ROOT, "%.2f\" · %s",
                inches, "—".equals(hz) ? "—" : hz));
        binding.hwDisplaySub.setText(m.widthPixels + " × " + m.heightPixels);

        binding.hwBatteryValue.setText(readBatteryLevel());
        binding.hwBatterySub.setText(readBatteryStatus());

        binding.hwKernelValue.setText(KernelInfo.shortRelease());
        binding.hwKernelSub.setText(android.os.Build.SUPPORTED_ABIS.length > 0
                ? android.os.Build.SUPPORTED_ABIS[0] : "—");
        } catch (Exception e) {
            Log.w(TAG, "fillAboutHardware failed: " + e);
            binding.hwCpuValue.setText("—");
            binding.hwMemValue.setText("—");
            binding.hwStorageValue.setText("—");
            binding.hwDisplayValue.setText("—");
            binding.hwBatteryValue.setText("—");
            binding.hwKernelValue.setText("—");
        }
    }

    private static long storageBytes(boolean internal, boolean total) {
        try {
            java.io.File path = internal
                    ? android.os.Environment.getDataDirectory()
                    : android.os.Environment.getExternalStorageDirectory();
            android.os.StatFs sf = new android.os.StatFs(path.getPath());
            return total
                    ? sf.getBlockSizeLong() * sf.getBlockCountLong()
                    : sf.getBlockSizeLong() * sf.getAvailableBlocksLong();
        } catch (Exception e) {
            return 0;
        }
    }

    /** " · up to 2.05 GHz" from cpuinfo_max_freq, or "" when unreadable. */
    private static String readMaxFreqSuffix() {
        try (java.io.BufferedReader r = new java.io.BufferedReader(
                new java.io.FileReader(
                        "/sys/devices/system/cpu/cpu0/cpufreq/cpuinfo_max_freq"))) {
            String line = r.readLine();
            if (line == null) return "";
            long khz = Long.parseLong(line.trim());
            return " · up to " + String.format(Locale.ROOT, "%.2f GHz", khz / 1000000.0);
        } catch (Exception e) {
            return "";
        }
    }

    /** Home page device telemetry chips: Android, kernel, ABI.
     *  v2.2.1: guarded like fillAboutHardware — a failed probe shows
     *  "—" inline, never blocks or crashes the UI. */
    private void updateDeviceChips() {
        try {
        binding.chipAndroid.setText("Android " + android.os.Build.VERSION.RELEASE);
        binding.chipKernel.setText("• Kernel " + KernelInfo.shortRelease() + " •");
        binding.chipAbi.setText("v" + BuildConfig.VERSION_NAME);
        } catch (Exception e) {
            Log.w(TAG, "updateDeviceChips failed: " + e);
            binding.chipAndroid.setText("Android " + android.os.Build.VERSION.RELEASE);
            binding.chipKernel.setText("• Kernel unknown •");
            binding.chipAbi.setText("v" + BuildConfig.VERSION_NAME);
        }
    }

    /** v1.0.0 FINAL: the zero-fail kernel reader — Os.uname().release,
     *  then os.version, then /proc/version (see KernelInfo). The old
     *  /proc-only reader left the Kernel bento showing "—" in the field.
     *  Returns the FULL release; {@link KernelInfo#shortRelease()} is
     *  the display form. Never empty, never "—". */
    private static String readKernelVersion() {
        return KernelInfo.fullRelease();
    }

    /** v1.0.0 FINAL: the sub-1-second luxury cold-start screen.
     *  BootSplashView draws the whole thing procedurally (radar arcs,
     *  wordmark, boot line, filament bar) — ZERO logo, ZERO banner.
     *  780ms total, then a 200ms fade + a subtle 1.03f → 1.0f settle
     *  over the already-rendered Home underneath. Runs once per cold
     *  app process (process-scoped static flag, NOT SharedPreferences),
     *  so a theme toggle or tab switch can never replay it. Reduced
     *  Motion drops to a 150ms quick fade.
     *
     * <p>v2.1.0 P0: a hard 1500ms fallback forces the overlay GONE even if
     *  the animator chain above ever stalls — a stuck opaque overlay is
     *  indistinguishable from a blank screen, so dismissal no longer
     *  depends on the animation completing. */
    private void showSplash() {
        splashShown = true;
        binding.splashOverlay.setVisibility(View.VISIBLE);
        binding.splashOverlay.setAlpha(1f);
        binding.splashOverlay.postDelayed(() -> {
            if (binding.splashOverlay.getVisibility() == View.VISIBLE) {
                Log.w(TAG, "splash fallback: overlay still visible — forcing GONE");
                binding.splashOverlay.setVisibility(View.GONE);
                binding.splashOverlay.setAlpha(1f);
            }
        }, 1500);
        boolean reduced = MotionPrefs.reducedMotion(this);
        binding.splashBoot.start(() -> {
            long fadeMs = reduced ? 150 : 200;
            if (!reduced) {
                binding.root.setScaleX(1.03f);
                binding.root.setScaleY(1.03f);
                binding.root.animate().scaleX(1f).scaleY(1f)
                        .setDuration(fadeMs).start();
            }
            binding.splashOverlay.animate().alpha(0f).setDuration(fadeMs)
                    .withEndAction(() -> {
                        binding.splashOverlay.setVisibility(View.GONE);
                        binding.splashOverlay.setAlpha(1f);
                    }).start();
        });
    }

    /** Breathing status dot: a slow alpha pulse while root is live (or a run
     *  is in flight). Static otherwise. Frozen under reduced motion. */
    private android.animation.ValueAnimator statusPulse;

    // v5.1 TITANIUM POLISH: hero safe-area height, hero crossfade state,
    // activity-pill pulse, copy-banner auto-hide.
    private int statusBarPx;
    private android.graphics.drawable.Drawable heroCurrentBg;
    private android.animation.ValueAnimator activityPulse;
    private final Runnable copyBannerHide = () -> binding.copyBanner.animate()
            .alpha(0f).setDuration(250)
            .withEndAction(() -> binding.copyBanner.setVisibility(View.GONE)).start();

    private void startStatusPulse() {
        if (MotionPrefs.reducedMotion(this)) return;
        if (statusPulse != null && statusPulse.isRunning()) return;
        stopStatusPulse();
        // v3.0: breathing glow — 2200ms, infinite reverse (alpha + scale).
        statusPulse = MotionKit.startBreathing(binding.statusDot);
    }

    private void stopStatusPulse() {
        if (statusPulse != null) {
            statusPulse.cancel();
            statusPulse = null;
        }
        if (binding.statusDot != null) {
            binding.statusDot.setAlpha(1f);
            binding.statusDot.setScaleX(1f);
            binding.statusDot.setScaleY(1f);
        }
    }

    // ---- v2.0 APEX: Logs console ---------------------------------------------

    private void setupLogsConsole() {
        binding.chipFilterAll.setOnClickListener(v -> setLogFilter("ALL"));
        binding.chipFilterInfo.setOnClickListener(v -> setLogFilter("INFO"));
        binding.chipFilterOk.setOnClickListener(v -> setLogFilter("OK"));
        binding.chipFilterWarn.setOnClickListener(v -> setLogFilter("WARN"));
        binding.chipFilterErr.setOnClickListener(v -> setLogFilter("ERR"));
        binding.logSearch.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int st, int c, int a) {
            }

            @Override
            public void onTextChanged(CharSequence s, int st, int b, int c) {
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
                logQuery = s.toString().toLowerCase(Locale.ROOT).trim();
                renderLog();
            }
        });
        binding.btnLogPause.setOnClickListener(v -> {
            logPaused = !logPaused;
            binding.btnLogPause.setText(logPaused
                    ? R.string.log_resume : R.string.log_pause);
            MotionPrefs.haptic(v, HapticFeedbackConstants.CONTEXT_CLICK);
        });
        // v1.0.0 §3: the big Search box is a compact inline icon button —
        // tapping it expands the field (focus + keyboard) and tapping
        // again collapses it. Auto-scroll is a pill, not a Switch.
        binding.btnLogSearchToggle.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.CONTEXT_CLICK);
            logSearchExpanded = !logSearchExpanded;
            binding.logSearchBox.setVisibility(
                    logSearchExpanded ? View.VISIBLE : View.GONE);
            binding.logSearchBox.setAlpha(logSearchExpanded ? 0f : 1f);
            binding.logSearchBox.animate().alpha(logSearchExpanded ? 1f : 0f)
                    .setDuration(180).start();
            if (logSearchExpanded) {
                binding.logSearch.requestFocus();
                android.view.inputmethod.InputMethodManager imm =
                        (android.view.inputmethod.InputMethodManager)
                                getSystemService(INPUT_METHOD_SERVICE);
                if (imm != null) {
                    imm.showSoftInput(binding.logSearch,
                            android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT);
                }
            } else {
                binding.logSearch.clearFocus();
            }
        });
        binding.logAutoscrollPill.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.CONTEXT_CLICK);
            setLogAutoscroll(!logAutoscroll);
        });
        updateAutoscrollPill();
        // v1.0.0 §3: the empty-state terminal cursor blinks (530ms);
        // frozen at full alpha under reduced motion.
        if (MotionPrefs.reducedMotion(this)) {
            binding.logEmptyCursor.setAlpha(1f);
        } else {
            logCursorBlink = android.animation.ObjectAnimator.ofFloat(
                    binding.logEmptyCursor, "alpha", 1f, 0f);
            logCursorBlink.setDuration(530);
            logCursorBlink.setRepeatMode(android.animation.ValueAnimator.REVERSE);
            logCursorBlink.setRepeatCount(android.animation.ValueAnimator.INFINITE);
            logCursorBlink.start();
        }
        binding.btnLogCopy.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.KEYBOARD_TAP);
            copyLog();
        });
        binding.btnLogExport.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.KEYBOARD_TAP);
            exportLog();
        });
        binding.btnShareLog.setOnClickListener(v -> shareLog());
        // v5.0: the LIVE dot breathes; Run Now jumps Home and arms Run.
        binding.logLiveDot.setBackgroundTintList(ColorStateList.valueOf(0xFF10B981));
        MotionKit.startBreathing(binding.logLiveDot);
        binding.btnLogRunNow.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.KEYBOARD_TAP);
            showPage(PAGE_HOME, true);
            if (canRun()) binding.btnRun.performClick();
        });
        setLogFilter("ALL");
        updateLogCounts();
    }

    private void setLogFilter(String filter) {
        logFilter = filter;
        TextView[] chips = {binding.chipFilterAll, binding.chipFilterInfo,
                binding.chipFilterOk, binding.chipFilterWarn, binding.chipFilterErr};
        String[] keys = {"ALL", "INFO", "OK", "WARN", "ERR"};
        int onAccent = AccentManager.onAccentColor(this);
        int muted = getColor(R.color.prime_text_secondary);
        for (int i = 0; i < chips.length; i++) {
            boolean sel = keys[i].equals(filter);
            chips[i].setBackgroundResource(sel
                    ? R.drawable.bg_chip_selected : R.drawable.bg_chip);
            if (sel) AccentManager.tintSelected(this, chips[i]);
            chips[i].setTextColor(sel ? onAccent : muted);
        }
        renderLog();
    }

    /** Copies the visible (filtered) log to the clipboard. */
    private void copyLog() {
        String text = binding.logText.getText().toString();
        if (text.trim().isEmpty()) return;
        android.content.ClipboardManager cm = (android.content.ClipboardManager)
                getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(android.content.ClipData.newPlainText("PrimeRoot log", text));
        }
        android.widget.Toast.makeText(this, R.string.log_copied,
                android.widget.Toast.LENGTH_SHORT).show();
    }

    /** Exports the full log as primerroot_log.txt to Downloads. */
    private void exportLog() {
        shareLog();
    }

    // ---- v2.0 APEX: Theme Studio + accent ------------------------------------

    private void setupThemeStudio() {
        // v5.1 Part 2e: CONTEXT_CLICK for segments + swatches.
        binding.segThemeLight.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.CONTEXT_CLICK);
            setThemeMode(ThemeManager.THEME_LIGHT);
        });
        binding.segThemeDark.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.CONTEXT_CLICK);
            setThemeMode(ThemeManager.THEME_DARK);
        });
        binding.segThemeSystem.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.CONTEXT_CLICK);
            setThemeMode(ThemeManager.THEME_SYSTEM);
        });
        binding.swatchGold.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.CONTEXT_CLICK);
            setAccent(AccentManager.ACCENT_GOLD);
        });
        binding.swatchEmerald.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.CONTEXT_CLICK);
            setAccent(AccentManager.ACCENT_EMERALD);
        });
        binding.swatchCobalt.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.CONTEXT_CLICK);
            setAccent(AccentManager.ACCENT_COBALT);
        });
        binding.swatchCrimson.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.CONTEXT_CLICK);
            setAccent(AccentManager.ACCENT_CRIMSON);
        });
        // v1.0.0: the LIVE PREVIEW box (and its button) is deleted —
        // the strip + live screen feedback replace it.
        refreshThemeStudio();
    }

    private void setThemeMode(String mode) {
        ThemeManager.setThemeMode(this, mode);
        currentThemeMode = mode;
        recreate();
    }

    private void setAccent(String key) {
        AccentManager.setAccentKey(this, key);
        applyAccent();
        refreshThemeStudio();
    }

    /** v1.0.0 FINAL §4: paints the selected theme segment + accent
     *  swatch. The selected segment carries its OWN solid accent fill
     *  (8dp rounded pill, accent colour) + guaranteed high-contrast
     *  onAccent text — no sliding indicator, no layout-timing
     *  dependency, so the text can never sit on bare gray again. Called
     *  on setup and whenever the accent changes (live, no recreation). */
    private void refreshThemeStudio() {
        String mode = ThemeManager.getThemeMode(this);
        TextView[] segs = {binding.segThemeLight, binding.segThemeDark, binding.segThemeSystem};
        String[] modes = {ThemeManager.THEME_LIGHT, ThemeManager.THEME_DARK, ThemeManager.THEME_SYSTEM};
        int onAccent = AccentManager.onAccentColor(this);
        int muted = getColor(R.color.prime_text_secondary);
        float d = getResources().getDisplayMetrics().density;
        for (int i = 0; i < segs.length; i++) {
            boolean sel = modes[i].equals(mode);
            if (sel) {
                android.graphics.drawable.GradientDrawable fill =
                        new android.graphics.drawable.GradientDrawable();
                fill.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
                fill.setColor(AccentManager.accentColor(this));
                fill.setCornerRadius(8 * d);
                segs[i].setBackground(fill);
                segs[i].setTextColor(onAccent);
            } else {
                segs[i].setBackground(null);
                segs[i].setTextColor(muted);
            }
        }
        String accent = AccentManager.getAccentKey(this);
        LinearLayout[] swatches = {binding.swatchGold, binding.swatchEmerald,
                binding.swatchCobalt, binding.swatchCrimson};
        String[] keys = {AccentManager.ACCENT_GOLD, AccentManager.ACCENT_EMERALD,
                AccentManager.ACCENT_COBALT, AccentManager.ACCENT_CRIMSON};
        for (int i = 0; i < swatches.length; i++) {
            setSwatchSelected(swatches[i], keys[i].equals(accent));
        }
        updateAccentStrip();
    }

    /** v1.0.0 FINAL §4: the selected swatch ALWAYS shows a crisp outer
     *  2.5dp selection ring (tinted to the accent) + a centred
     *  high-contrast checkmark inside the circle (onAccent colour:
     *  white on Cobalt/Crimson, dark ink on Gold/Emerald). The old code
     *  drew the ring as the wrapper's background in the accent colour —
     *  invisible against a same-colour circle, with no check at all
     *  (screenshot 67117: Crimson selected, no ring, no check). */
    private void setSwatchSelected(LinearLayout swatch, boolean selected) {
        View ring = null;
        android.widget.ImageView check = null;
        // Child 0 is the 56dp frame holding circle (0) + ring (1) + check (2).
        try {
            android.view.ViewGroup frame = (android.view.ViewGroup) swatch.getChildAt(0);
            ring = frame.getChildAt(1);
            check = (android.widget.ImageView) frame.getChildAt(2);
        } catch (Exception e) {
            return;
        }
        if (ring == null || check == null) return;
        if (!selected) {
            ring.setVisibility(View.GONE);
            check.setVisibility(View.GONE);
            return;
        }
        ring.setBackgroundTintList(ColorStateList.valueOf(AccentManager.accentColor(this)));
        ring.setVisibility(View.VISIBLE);
        check.setImageTintList(ColorStateList.valueOf(AccentManager.onAccentColor(this)));
        check.setVisibility(View.VISIBLE);
    }

    /** Applies the resolved accent everywhere it lives: preview pill,
     *  progress bar, selected chips/segments, switches. Live — no
     *  recreation, so the Theme Studio preview is genuinely live.
     *  (v2.2.0: the Run pill is always the white replica CTA — see
     *  setRunButtonStyle — so it is no longer accent-tinted here.) */
    private void applyAccent() {
        updateRunButton();
        tintSeekBars();
        if (binding.floatingNav != null) binding.floatingNav.refreshAccent();
        updateHeaderStatus();
        binding.progress.invalidate();
        tintSwitch(binding.switchModules);
        tintSwitch(binding.switchAutorun);
        tintSwitch(binding.switchAutoReboot);
        tintSwitch(binding.switchExpert);
        tintSwitch(binding.switchAutoOpen);
        tintSwitch(binding.switchHaptics);
        tintSwitch(binding.switchReducedMotion);
        // Re-paint whichever chips are currently selected.
        setLogFilter(logFilter);
        refreshThemeStudio();
        refreshWallpaperUI();
        updateLifecycle(seg1 >= 1f, false);
    }

    /** v3.0: the Blur / Contrast sliders are tinted by the ACTIVE accent
     *  (they used to sit stuck on gold whatever the swatch said). */
    private void tintSeekBars() {
        int accent = AccentManager.accentColor(this);
        for (android.widget.SeekBar bar
                : new android.widget.SeekBar[]{binding.sliderBlur, binding.sliderScrim}) {
            if (bar == null) continue;
            bar.setProgressTintList(ColorStateList.valueOf(accent));
            bar.setThumbTintList(ColorStateList.valueOf(accent));
        }
    }

    /** A switch's checked track/thumb follow the accent; unchecked stays
     *  the quiet track + white thumb. */
    private void tintSwitch(Switch sw) {
        if (sw == null) return;
        int accent = AccentManager.accentColor(this);
        int track = getColor(R.color.prime_progress_track);
        int accentTrack = (accent & 0x00FFFFFF) | (0x59 << 24);
        sw.setTrackTintList(new ColorStateList(
                new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                new int[]{accentTrack, track}));
        sw.setThumbTintList(new ColorStateList(
                new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                new int[]{accent, 0xFFFFFFFF}));
    }

    // ---- v2.0 APEX: Wallpaper engine ------------------------------------------

    private static final int REQ_PICK_WALLPAPER = 1001;

    private void setupWallpaperEngine() {
        // v5.1 Part 2e: CONTEXT_CLICK for wallpaper chips.
        binding.wpNone.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.CONTEXT_CLICK);
            setWallpaperMode(ThemeManager.WALLPAPER_NONE);
        });
        binding.wpDots.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.CONTEXT_CLICK);
            setWallpaperMode(ThemeManager.WALLPAPER_DOTS);
        });
        binding.wpGrid.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.CONTEXT_CLICK);
            setWallpaperMode(ThemeManager.WALLPAPER_GRID);
        });
        binding.wpRings.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.CONTEXT_CLICK);
            setWallpaperMode(ThemeManager.WALLPAPER_RINGS);
        });
        binding.wpWave.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.CONTEXT_CLICK);
            setWallpaperMode(ThemeManager.WALLPAPER_WAVE);
        });
        binding.wpCustom.setOnClickListener(v -> {
            if (ThemeManager.hasCustomWallpaper(this)) {
                setWallpaperMode(ThemeManager.WALLPAPER_CUSTOM);
            } else {
                pickWallpaper();
            }
        });
        binding.btnPickWallpaper.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.CONTEXT_CLICK);
            pickWallpaper();
        });
        binding.sliderBlur.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(android.widget.SeekBar s, int p, boolean fromUser) {
                if (!fromUser) return;
                ThemeManager.setWallpaperBlur(MainActivity.this, p);
                binding.wallpaper.refresh();
                binding.sliderBlurValue.setText(p + "%");
            }

            @Override
            public void onStartTrackingTouch(android.widget.SeekBar s) {
            }

            @Override
            public void onStopTrackingTouch(android.widget.SeekBar s) {
                // v5.1 Part 2e: CLOCK_TICK for sliders.
                MotionPrefs.haptic(s, HapticFeedbackConstants.CLOCK_TICK);
            }
        });
        binding.sliderScrim.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(android.widget.SeekBar s, int p, boolean fromUser) {
                if (!fromUser) return;
                ThemeManager.setWallpaperScrim(MainActivity.this, p);
                binding.wallpaper.refresh();
                binding.sliderScrimValue.setText(p + "%");
            }

            @Override
            public void onStartTrackingTouch(android.widget.SeekBar s) {
            }

            @Override
            public void onStopTrackingTouch(android.widget.SeekBar s) {
                // v5.1 Part 2e: CLOCK_TICK for sliders.
                MotionPrefs.haptic(s, HapticFeedbackConstants.CLOCK_TICK);
            }
        });
        binding.btnWallpaperReset.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.CONTEXT_CLICK);
            ThemeManager.setWallpaperMode(this, ThemeManager.WALLPAPER_NONE);
            ThemeManager.setWallpaperBlur(this, 0);
            ThemeManager.setWallpaperScrim(this, 45);
            binding.wallpaper.refresh();
            refreshWallpaperUI();
        });
        refreshWallpaperUI();
    }

    private void setWallpaperMode(String mode) {
        ThemeManager.setWallpaperMode(this, mode);
        binding.wallpaper.refresh();
        refreshWallpaperUI();
    }

    /** Paints the selected wallpaper chip + the blur/scrim sliders. */
    private void refreshWallpaperUI() {
        String mode = ThemeManager.getWallpaperMode(this);
        TextView[] chips = {binding.wpNone, binding.wpDots, binding.wpGrid,
                binding.wpRings, binding.wpWave, binding.wpCustom};
        String[] modes = {ThemeManager.WALLPAPER_NONE, ThemeManager.WALLPAPER_DOTS,
                ThemeManager.WALLPAPER_GRID, ThemeManager.WALLPAPER_RINGS,
                ThemeManager.WALLPAPER_WAVE, ThemeManager.WALLPAPER_CUSTOM};
        int onAccent = AccentManager.onAccentColor(this);
        int muted = getColor(R.color.prime_text_secondary);
        for (int i = 0; i < chips.length; i++) {
            boolean sel = modes[i].equals(mode);
            chips[i].setBackgroundResource(sel
                    ? R.drawable.bg_chip_selected : R.drawable.bg_chip);
            if (sel) AccentManager.tintSelected(this, chips[i]);
            chips[i].setTextColor(sel ? onAccent : muted);
        }
        binding.sliderBlur.setProgress(ThemeManager.getWallpaperBlur(this));
        binding.sliderScrim.setProgress(ThemeManager.getWallpaperScrim(this));
        tintSeekBars();
        // v3.0: thumbnail of the picked photo (placeholder icon when none).
        try {
            java.io.File photo = new java.io.File(getFilesDir(), "custom_wallpaper.jpg");
            if (photo.exists()) {
                android.graphics.Bitmap bmp =
                        android.graphics.BitmapFactory.decodeFile(photo.getAbsolutePath());
                if (bmp != null) {
                    binding.wallpaperThumb.setImageBitmap(bmp);
                    binding.wallpaperThumb.setImageTintList(null);
                }
            }
        } catch (Exception e) {
            // Placeholder icon stays.
        }
        binding.wallpaperCustomState.setText(ThemeManager.hasCustomWallpaper(this)
                ? getString(R.string.wallpaper_custom) : getString(R.string.wallpaper_custom_empty));
        boolean custom = ThemeManager.WALLPAPER_CUSTOM.equals(mode);
        // v1.0.0 §4: the Custom Wallpaper panel shows ONLY when Custom
        // Photo is selected — no dead controls on the other modes.
        binding.wallpaperCustomPanel.setVisibility(custom ? View.VISIBLE : View.GONE);
        binding.sliderBlur.setEnabled(custom);
        binding.sliderScrim.setEnabled(custom);
        binding.sliderBlur.setAlpha(custom ? 1f : 0.4f);
        binding.sliderScrim.setAlpha(custom ? 1f : 0.4f);
        binding.sliderBlurValue.setText(ThemeManager.getWallpaperBlur(this) + "%");
        binding.sliderScrimValue.setText(ThemeManager.getWallpaperScrim(this) + "%");
        updateAccentStrip();
    }

    /** ACTION_OPEN_DOCUMENT (not PickVisualMedia — framework only, no
     *  androidx): the user picks a photo, it is downsampled to <=1440px and
     *  copied to filesDir/custom_wallpaper.jpg so it survives reboots
     *  without URI expiry. */
    private void pickWallpaper() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        try {
            startActivityForResult(intent, REQ_PICK_WALLPAPER);
        } catch (Exception e) {
            Log.i(TAG, "no picker for wallpaper: " + e);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_PICK_WALLPAPER || resultCode != RESULT_OK || data == null) return;
        Uri uri = data.getData();
        if (uri == null) return;
        mExec.execute(() -> {
            boolean ok = saveCustomWallpaper(uri);
            mMain.post(() -> {
                if (ok) {
                    ThemeManager.setCustomWallpaper(this, true);
                    setWallpaperMode(ThemeManager.WALLPAPER_CUSTOM);
                } else {
                    android.widget.Toast.makeText(this, R.string.wallpaper_custom_empty,
                            android.widget.Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    /** Downsamples the picked image to <=1440px on its longest side and
     *  writes it as a JPEG to filesDir/custom_wallpaper.jpg. */
    private boolean saveCustomWallpaper(Uri uri) {
        try {
            android.graphics.BitmapFactory.Options bounds =
                    new android.graphics.BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (java.io.InputStream in = getContentResolver().openInputStream(uri)) {
                android.graphics.BitmapFactory.decodeStream(in, null, bounds);
            }
            int maxSide = Math.max(bounds.outWidth, bounds.outHeight);
            int sample = 1;
            while (maxSide / sample > 1440) sample *= 2;
            android.graphics.BitmapFactory.Options opts =
                    new android.graphics.BitmapFactory.Options();
            opts.inSampleSize = sample;
            android.graphics.Bitmap bmp;
            try (java.io.InputStream in = getContentResolver().openInputStream(uri)) {
                bmp = android.graphics.BitmapFactory.decodeStream(in, null, opts);
            }
            if (bmp == null) return false;
            File out = new File(getFilesDir(), "custom_wallpaper.jpg");
            try (FileOutputStream fos = new FileOutputStream(out)) {
                bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 88, fos);
            }
            bmp.recycle();
            return true;
        } catch (Exception e) {
            Log.i(TAG, "save custom wallpaper failed: " + e);
            return false;
        }
    }

    // ---- v2.0 APEX: About + device info + self-check --------------------------

    private void setupAboutRows() {
        binding.aboutVersion.setText(getString(R.string.version_format, BuildConfig.VERSION_NAME));
        // v2.2.1: the About version row is the update notice now (the
        // header chip is gone) — tap it to open the releases page when
        // an update is available.
        binding.aboutVersion.setOnClickListener(v -> {
            if (updateAvailable) openUrl("https://github.com/primemonir/PrimeRoot/releases");
        });
        binding.aboutAbi.setText(android.os.Build.SUPPORTED_ABIS.length > 0
                ? android.os.Build.SUPPORTED_ABIS[0] : "—");
        binding.rowAboutWebsite.setOnClickListener(v -> openUrl("https://prime-web.netlify.app/"));
        binding.rowAboutWhatsapp.setOnClickListener(v ->
                openUrl("https://chat.whatsapp.com/G3fj286qXSH084ImYzkT5U?s=cl&p=a&iam=2"));
        binding.rowAboutChangelog.setOnClickListener(v ->
                showAboutDialog(R.string.about_changelog, R.string.about_changelog_body));
        binding.rowAboutCredits.setOnClickListener(v ->
                showAboutDialog(R.string.about_credits, R.string.about_credits_body));
    }

    private void showAboutDialog(int titleRes, int bodyRes) {
        SheetDialog.showText(this, getString(titleRes), getString(bodyRes),
                getString(R.string.ok));
    }

    /** Device Info sheet (dialog), A to Z: everything the public Android
     *  APIs can say about this phone — identity, system, CPU, memory,
     *  storage, battery, display and sensors. Safe public APIs only
     *  (Build, ActivityManager, StatFs, BatteryManager, DisplayMetrics,
     *  SensorManager, /proc/cpuinfo + /proc/version); NO new permissions,
     *  no serial/IMEI (those need a permission). A value that cannot be
     *  read shows "—" instead of crashing or inventing data. The rows live
     *  in a ScrollView, so the full list scrolls on small screens. */
    private void showDeviceInfoSheet() {
        float md = getResources().getDisplayMetrics().density;
        android.widget.LinearLayout box = new android.widget.LinearLayout(this);
        box.setOrientation(android.widget.LinearLayout.VERTICAL);
        box.setPadding((int) (20 * md), (int) (8 * md), (int) (20 * md), (int) (8 * md));
        java.util.List<String[]> rows = new java.util.ArrayList<>();
        rows.add(new String[]{"§", getString(R.string.device_section_device)});
        rows.add(new String[]{getString(R.string.device_brand), dash(android.os.Build.BRAND)});
        rows.add(new String[]{getString(R.string.device_manufacturer),
                dash(android.os.Build.MANUFACTURER)});
        rows.add(new String[]{getString(R.string.device_model), dash(android.os.Build.MODEL)});
        rows.add(new String[]{getString(R.string.device_device), dash(android.os.Build.DEVICE)});
        rows.add(new String[]{getString(R.string.device_product), dash(android.os.Build.PRODUCT)});
        rows.add(new String[]{getString(R.string.device_hardware), dash(android.os.Build.HARDWARE)});
        rows.add(new String[]{getString(R.string.device_board), dash(android.os.Build.BOARD)});
        rows.add(new String[]{getString(R.string.device_bootloader),
                dash(android.os.Build.BOOTLOADER)});
        rows.add(new String[]{"§FP", dash(android.os.Build.FINGERPRINT)});
        rows.add(new String[]{getString(R.string.device_build_id), dash(android.os.Build.ID)});
        rows.add(new String[]{"§", getString(R.string.device_section_system)});
        rows.add(new String[]{getString(R.string.device_android_version),
                "Android " + dash(android.os.Build.VERSION.RELEASE)
                        + " (API " + android.os.Build.VERSION.SDK_INT + ")"});
        rows.add(new String[]{getString(R.string.device_codename),
                dash(android.os.Build.VERSION.CODENAME)});
        rows.add(new String[]{getString(R.string.device_security_patch),
                dash(android.os.Build.VERSION.SECURITY_PATCH)});
        rows.add(new String[]{getString(R.string.device_kernel_version),
                dash(readKernelVersion())});
        rows.add(new String[]{getString(R.string.device_supported_abis),
                android.os.Build.SUPPORTED_ABIS.length > 0
                        ? android.text.TextUtils.join(", ", android.os.Build.SUPPORTED_ABIS)
                        : "—"});
        rows.add(new String[]{getString(R.string.device_slot_label), readSlot()});
        rows.add(new String[]{getString(R.string.device_uptime),
                formatUptime(android.os.SystemClock.elapsedRealtime())});
        rows.add(new String[]{"§", getString(R.string.device_section_cpu)});
        rows.add(new String[]{getString(R.string.device_cpu), readCpuModel()});
        rows.add(new String[]{getString(R.string.device_cores),
                String.valueOf(Runtime.getRuntime().availableProcessors())});
        rows.add(new String[]{getString(R.string.device_ram_total), readTotalRam()});
        rows.add(new String[]{getString(R.string.device_ram_free), readFreeRam()});
        rows.add(new String[]{"§", getString(R.string.device_section_storage)});
        rows.add(new String[]{getString(R.string.device_storage_total), readStorageTotal(true)});
        rows.add(new String[]{getString(R.string.device_storage_free), readStorageFree(true)});
        rows.add(new String[]{getString(R.string.device_storage_shared_total),
                readStorageTotal(false)});
        rows.add(new String[]{getString(R.string.device_storage_shared_free),
                readStorageFree(false)});
        rows.add(new String[]{"§", getString(R.string.device_section_battery)});
        rows.add(new String[]{getString(R.string.device_battery_level), readBatteryLevel()});
        rows.add(new String[]{getString(R.string.device_battery_status), readBatteryStatus()});
        rows.add(new String[]{getString(R.string.device_battery_health), readBatteryHealth()});
        rows.add(new String[]{getString(R.string.device_battery_temp), readBatteryTemp()});
        rows.add(new String[]{getString(R.string.device_battery_voltage), readBatteryVoltage()});
        rows.add(new String[]{getString(R.string.device_battery_tech), readBatteryTech()});
        rows.add(new String[]{"§", getString(R.string.device_section_display)});
        rows.add(new String[]{getString(R.string.device_display), readDisplaySize()});
        rows.add(new String[]{getString(R.string.device_density), readDisplayDensity()});
        rows.add(new String[]{getString(R.string.device_refresh), readRefreshRate()});
        rows.add(new String[]{"§", getString(R.string.device_section_sensors)});
        rows.add(new String[]{getString(R.string.device_sensors), readSensors()});
        for (int i = 0; i < rows.size(); i++) {
            String[] r = rows.get(i);
            if ("§".equals(r[0])) {
                box.addView(infoSectionText(r[1], md, i == 0), infoSectionLp(md, i == 0));
            } else if ("§FP".equals(r[0])) {
                box.addView(fingerprintCard(r[1], md));
            } else {
                box.addView(odinRowText(r[0], r[1]), odinRowLp(md));
            }
            if (i < rows.size() - 1) {
                box.addView(odinSep(md), odinSepLp(md));
            }
        }
        // v3.0: bottom sheet — the title is a header row above the
        // content, so it can never overlap the first rows again.
        SheetDialog.show(this, getString(R.string.device_info_title), box,
                getString(R.string.ok), null, null);
    }

    /** v5.0 §3a: the fingerprint used to render as an orphan line with no
     *  label (screenshot 67079) — the long unbroken value pushed its label
     *  out of the row. It now gets a proper "Build Fingerprint" label over
     *  a styled monospace pill card that wraps. */
    private android.widget.LinearLayout fingerprintCard(String fp, float md) {
        android.widget.LinearLayout card = new android.widget.LinearLayout(this);
        card.setOrientation(android.widget.LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_chip);
        int pad = (int) (12 * md);
        card.setPadding(pad, pad, pad, pad);
        TextView label = new TextView(this);
        label.setText(R.string.device_fingerprint);
        label.setTextColor(getColor(R.color.prime_text_muted));
        label.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 12);
        label.setTypeface(label.getTypeface(), android.graphics.Typeface.BOLD);
        card.addView(label);
        TextView value = new TextView(this);
        value.setText(fp);
        value.setTypeface(android.graphics.Typeface.MONOSPACE);
        value.setTextColor(getColor(R.color.prime_text_primary));
        value.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 12);
        value.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_SIMPLE);
        android.widget.LinearLayout.LayoutParams vlp =
                new android.widget.LinearLayout.LayoutParams(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                        android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        vlp.topMargin = (int) (6 * md);
        card.addView(value, vlp);
        return card;
    }

    /** A section header inside the Device Info sheet: small caps, muted. */
    private android.widget.TextView infoSectionText(String text, float md, boolean first) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(getColor(R.color.prime_text_muted));
        t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 12);
        t.setTypeface(t.getTypeface(), android.graphics.Typeface.BOLD);
        t.setLetterSpacing(0.08f);
        t.setAllCaps(true);
        return t;
    }

    private android.widget.LinearLayout.LayoutParams infoSectionLp(float md, boolean first) {
        android.widget.LinearLayout.LayoutParams lp =
                new android.widget.LinearLayout.LayoutParams(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                        android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = first ? 0 : (int) (14 * md);
        lp.bottomMargin = (int) (2 * md);
        return lp;
    }

    /** Empty or null reads as "—": a missing value is shown as missing,
     *  never invented. */
    private static String dash(String v) {
        return (v == null || v.isEmpty()) ? "—" : v;
    }

    /** One safe read: any throw becomes "—" instead of losing the sheet. */
    private static String safe(java.util.function.Supplier<String> read) {
        try {
            return dash(read.get());
        } catch (Exception e) {
            return "—";
        }
    }

    private static String formatBytes(long bytes) {
        if (bytes <= 0) return "—";
        double v = bytes;
        String[] units = {"B", "KB", "MB", "GB", "TB"};
        int i = 0;
        while (v >= 1024 && i < units.length - 1) {
            v /= 1024;
            i++;
        }
        return i == 0
                ? String.format(Locale.ROOT, "%d %s", (long) v, units[i])
                : String.format(Locale.ROOT, "%.1f %s", v, units[i]);
    }

    private static String formatUptime(long ms) {
        long m = ms / 60000;
        long d = m / 1440;
        long h = (m % 1440) / 60;
        long mm = m % 60;
        if (d > 0) return d + "d " + h + "h";
        if (h > 0) return h + "h " + mm + "m";
        return mm + "m";
    }

    /** CPU model: the v3.0 multi-source detector (see SocDetector) —
     *  Build.SOC_MODEL → getprop → /proc/cpuinfo → Build.HARDWARE.
     *  Never "—": the v2.2.2 "—" on Prime's TECNO KM5 was a
     *  single-source reader giving up on a cpuinfo with no usable line. */
    private static String readCpuModel() {
        return SocDetector.socModel();
    }

    private String readTotalRam() {
        return safe(() -> {
            android.app.ActivityManager am = (android.app.ActivityManager)
                    getSystemService(Context.ACTIVITY_SERVICE);
            android.app.ActivityManager.MemoryInfo mi =
                    new android.app.ActivityManager.MemoryInfo();
            am.getMemoryInfo(mi);
            return formatBytes(mi.totalMem);
        });
    }

    private String readFreeRam() {
        return safe(() -> {
            android.app.ActivityManager am = (android.app.ActivityManager)
                    getSystemService(Context.ACTIVITY_SERVICE);
            android.app.ActivityManager.MemoryInfo mi =
                    new android.app.ActivityManager.MemoryInfo();
            am.getMemoryInfo(mi);
            return formatBytes(mi.availMem);
        });
    }

    /** Storage totals via StatFs (no permission needed for stats).
     *  @param internal true = app data partition, false = shared storage. */
    private static String readStorageTotal(boolean internal) {
        return safe(() -> {
            java.io.File path = internal
                    ? android.os.Environment.getDataDirectory()
                    : android.os.Environment.getExternalStorageDirectory();
            android.os.StatFs sf = new android.os.StatFs(path.getPath());
            return formatBytes(sf.getBlockSizeLong() * sf.getBlockCountLong());
        });
    }

    private static String readStorageFree(boolean internal) {
        return safe(() -> {
            java.io.File path = internal
                    ? android.os.Environment.getDataDirectory()
                    : android.os.Environment.getExternalStorageDirectory();
            android.os.StatFs sf = new android.os.StatFs(path.getPath());
            return formatBytes(sf.getBlockSizeLong() * sf.getAvailableBlocksLong());
        });
    }

    /** The sticky battery broadcast: level, status, health, temperature,
     *  voltage and chemistry, with no permission and no receiver held. */
    private android.content.Intent batteryIntent() {
        try {
            return registerReceiver(null, new android.content.IntentFilter(
                    android.content.Intent.ACTION_BATTERY_CHANGED));
        } catch (Exception e) {
            return null;
        }
    }

    private String readBatteryLevel() {
        android.content.Intent b = batteryIntent();
        if (b == null) return "—";
        int level = b.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1);
        int scale = b.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, 100);
        if (level < 0 || scale <= 0) return "—";
        return Math.round(level * 100f / scale) + "%";
    }

    private String readBatteryStatus() {
        android.content.Intent b = batteryIntent();
        if (b == null) return "—";
        int status = b.getIntExtra(android.os.BatteryManager.EXTRA_STATUS, -1);
        String name;
        switch (status) {
            case android.os.BatteryManager.BATTERY_STATUS_CHARGING:
                name = "Charging";
                break;
            case android.os.BatteryManager.BATTERY_STATUS_DISCHARGING:
                name = "Discharging";
                break;
            case android.os.BatteryManager.BATTERY_STATUS_FULL:
                name = "Full";
                break;
            case android.os.BatteryManager.BATTERY_STATUS_NOT_CHARGING:
                name = "Not charging";
                break;
            default:
                return "Unknown";
        }
        if (status == android.os.BatteryManager.BATTERY_STATUS_CHARGING) {
            int plugged = b.getIntExtra(android.os.BatteryManager.EXTRA_PLUGGED, 0);
            if (plugged == android.os.BatteryManager.BATTERY_PLUGGED_AC) name += " (AC)";
            else if (plugged == android.os.BatteryManager.BATTERY_PLUGGED_USB) name += " (USB)";
            else if (plugged == android.os.BatteryManager.BATTERY_PLUGGED_WIRELESS) {
                name += " (Wireless)";
            }
        }
        return name;
    }

    private String readBatteryHealth() {
        android.content.Intent b = batteryIntent();
        if (b == null) return "—";
        switch (b.getIntExtra(android.os.BatteryManager.EXTRA_HEALTH, -1)) {
            case android.os.BatteryManager.BATTERY_HEALTH_GOOD:
                return "Good";
            case android.os.BatteryManager.BATTERY_HEALTH_OVERHEAT:
                return "Overheat";
            case android.os.BatteryManager.BATTERY_HEALTH_DEAD:
                return "Dead";
            case android.os.BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE:
                return "Over voltage";
            case android.os.BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE:
                return "Failure";
            case android.os.BatteryManager.BATTERY_HEALTH_COLD:
                return "Cold";
            default:
                return "Unknown";
        }
    }

    private String readBatteryTemp() {
        android.content.Intent b = batteryIntent();
        if (b == null) return "—";
        int t = b.getIntExtra(android.os.BatteryManager.EXTRA_TEMPERATURE, -1);
        if (t < 0) return "—";
        return String.format(Locale.ROOT, "%.1f °C", t / 10f);
    }

    private String readBatteryVoltage() {
        android.content.Intent b = batteryIntent();
        if (b == null) return "—";
        int mv = b.getIntExtra(android.os.BatteryManager.EXTRA_VOLTAGE, -1);
        if (mv <= 0) return "—";
        return String.format(Locale.ROOT, "%.2f V", mv / 1000f);
    }

    private String readBatteryTech() {
        android.content.Intent b = batteryIntent();
        if (b == null) return "—";
        return dash(b.getStringExtra(android.os.BatteryManager.EXTRA_TECHNOLOGY));
    }

    private String readDisplaySize() {
        return safe(() -> {
            android.util.DisplayMetrics m = getResources().getDisplayMetrics();
            return m.widthPixels + " × " + m.heightPixels + " px";
        });
    }

    private String readDisplayDensity() {
        return safe(() -> {
            android.util.DisplayMetrics m = getResources().getDisplayMetrics();
            return m.densityDpi + " dpi (×" + m.density + ")";
        });
    }

    private String readRefreshRate() {
        return safe(() -> {
            float hz = getDisplay().getRefreshRate();
            if (hz <= 0) return null;
            return (hz == Math.round(hz))
                    ? Math.round(hz) + " Hz"
                    : String.format(Locale.ROOT, "%.1f Hz", hz);
        });
    }

    /** Sensor count + names (first 8, deduplicated, then "+N more"). */
    private String readSensors() {
        return safe(() -> {
            android.hardware.SensorManager sm = (android.hardware.SensorManager)
                    getSystemService(Context.SENSOR_SERVICE);
            java.util.List<android.hardware.Sensor> all =
                    sm.getSensorList(android.hardware.Sensor.TYPE_ALL);
            if (all.isEmpty()) return "None";
            java.util.LinkedHashSet<String> names = new java.util.LinkedHashSet<>();
            for (android.hardware.Sensor s : all) names.add(s.getName());
            java.util.List<String> list = new java.util.ArrayList<>(names);
            StringBuilder sb = new StringBuilder();
            sb.append(all.size()).append(" sensors — ");
            int show = Math.min(8, list.size());
            for (int i = 0; i < show; i++) {
                if (i > 0) sb.append(", ");
                sb.append(list.get(i));
            }
            if (list.size() > show) sb.append(", +").append(list.size() - show).append(" more");
            return sb.toString();
        });
    }

    /** A/B slot from the boot properties (empty when the device has none). */
    private static String readSlot() {
        try {
            Class<?> sp = Class.forName("android.os.SystemProperties");
            java.lang.reflect.Method get = sp.getMethod("get", String.class, String.class);
            String slot = (String) get.invoke(null, "ro.boot.slot_suffix", "");
            return slot.isEmpty() ? "—" : slot;
        } catch (Exception e) {
            return "—";
        }
    }

    /** SU / environment self-check: one dialog with the facts that decide
     *  whether a run can work — RootState, su on the path, the chosen
     *  manager, and the kernel. Read-only; nothing here changes state. */
    /** SELinux enforcing state: /sys/fs/selinux/enforce is 1/0, or
     *  absent when there is no SELinux fs to read. */
    private String readSelinuxState() {
        try {
            String v = new String(java.nio.file.Files.readAllBytes(
                    java.nio.file.Paths.get("/sys/fs/selinux/enforce")),
                    java.nio.charset.StandardCharsets.UTF_8).trim();
            if ("1".equals(v)) return getString(R.string.selfcheck_enforcing);
            if ("0".equals(v)) return getString(R.string.selfcheck_permissive);
        } catch (Exception e) {
            // No SELinux fs (or unreadable): unknown, not an error.
        }
        return "\u2014";
    }

    /** v5.1 Part 2c: the 5-row animated diagnostic — SU Binary, Active
     *  Manager Package, SELinux State, Kernel Release, Active A/B Slot.
     *  Each row slides in 80ms after the previous one, with an
     *  emerald / amber result pill. */
    private void buildSelfCheckRows(android.widget.LinearLayout rows) {
        rows.removeAllViews();
        float md = getResources().getDisplayMetrics().density;
        boolean su = D2Writer.suPresent();
        String selinux = readSelinuxState();
        String slot = readSlot();
        String[][] data = {
                {getString(R.string.selfcheck_su), su ? "su present" : "no su",
                        String.valueOf(su)},
                {getString(R.string.selfcheck_manager),
                        suManagerPkg != null ? suManagerPkg : getString(R.string.manager_none),
                        String.valueOf(suManagerPkg != null)},
                {getString(R.string.selfcheck_selinux), selinux,
                        String.valueOf(getString(R.string.selfcheck_enforcing).equals(selinux))},
                {getString(R.string.selfcheck_kernel), readKernelVersion(), "true"},
                {getString(R.string.selfcheck_slot), slot,
                        String.valueOf(!"\u2014".equals(slot))},
        };
        boolean reduced = MotionPrefs.reducedMotion(this);
        for (int i = 0; i < data.length; i++) {
            android.widget.LinearLayout row = new android.widget.LinearLayout(this);
            row.setOrientation(android.widget.LinearLayout.HORIZONTAL);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            row.setMinimumHeight((int) (46 * md));
            TextView label = new TextView(this);
            label.setText(data[i][0]);
            label.setTextColor(getColor(R.color.prime_text_secondary));
            label.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 15);
            row.addView(label, new android.widget.LinearLayout.LayoutParams(
                    0, android.view.ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView pill = new TextView(this);
            pill.setText(data[i][1]);
            pill.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 11);
            pill.setTypeface(pill.getTypeface(), android.graphics.Typeface.BOLD);
            pill.setBackgroundResource(R.drawable.bg_chip);
            pill.setPadding((int) (8 * md), (int) (4 * md), (int) (8 * md), (int) (4 * md));
            pill.setTextColor(getColor(Boolean.parseBoolean(data[i][2])
                    ? R.color.prime_success : R.color.prime_warning));
            row.addView(pill);
            row.setAlpha(reduced ? 1f : 0f);
            if (!reduced) row.setTranslationY(6 * md);
            rows.addView(row, odinRowLp(md));
            if (i < data.length - 1) {
                rows.addView(odinSep(md), odinSepLp(md));
            }
            if (!reduced) {
                final android.view.View r = row;
                r.postDelayed(() -> r.animate().alpha(1f).translationY(0f)
                        .setDuration(160).start(), i * 80L);
            }
        }
    }

    private void showSelfCheck() {
        float md = getResources().getDisplayMetrics().density;
        android.widget.LinearLayout box = new android.widget.LinearLayout(this);
        box.setOrientation(android.widget.LinearLayout.VERTICAL);
        box.setPadding((int) (20 * md), (int) (8 * md), (int) (20 * md), (int) (8 * md));
        RootState.State state = RootState.state();
        android.widget.LinearLayout rows = new android.widget.LinearLayout(this);
        rows.setOrientation(android.widget.LinearLayout.VERTICAL);
        box.addView(rows, new android.widget.LinearLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT));
        buildSelfCheckRows(rows);
        // Re-check pill: re-runs the cascade in place.
        TextView recheck = new TextView(this);
        recheck.setText(R.string.selfcheck_recheck);
        recheck.setTextColor(AccentManager.accentTextColor(this));
        recheck.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 13);
        recheck.setTypeface(recheck.getTypeface(), android.graphics.Typeface.BOLD);
        recheck.setBackgroundResource(R.drawable.bg_chip_selected);
        recheck.setGravity(android.view.Gravity.CENTER);
        recheck.setPadding((int) (18 * md), (int) (10 * md), (int) (18 * md), (int) (10 * md));
        recheck.setClickable(true);
        recheck.setFocusable(true);
        android.widget.LinearLayout.LayoutParams reLp =
                new android.widget.LinearLayout.LayoutParams(
                        android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
                        android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        reLp.topMargin = (int) (12 * md);
        recheck.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.CONTEXT_CLICK);
            buildSelfCheckRows(rows);
        });
        box.addView(recheck, reLp);
        // v5.0: one-line live result under the Tools row, so the row
        // itself reports the verdict (emerald when su is present).
        String summary = (D2Writer.suPresent() ? "su present" : "no su")
                + " · " + (suManagerLabel != null ? suManagerLabel.toString() : "no manager")
                + " · " + state.name();
        binding.selfCheckState.setText(summary);
        binding.selfCheckState.setTextColor(getColor(D2Writer.suPresent()
                ? R.color.prime_success : R.color.prime_warning));
        SheetDialog.show(this, getString(R.string.self_check), box,
                getString(R.string.ok), null, null);
    }

    /** A dialog row with a plain string label (odinRow takes a string res). */
    private android.widget.LinearLayout odinRowText(String label, String value) {
        float md = getResources().getDisplayMetrics().density;
        android.widget.LinearLayout row = new android.widget.LinearLayout(this);
        row.setOrientation(android.widget.LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL | android.view.Gravity.START);
        row.setMinimumHeight((int) (46 * md));
        TextView name = new TextView(this);
        name.setText(label);
        name.setTextColor(getColor(R.color.prime_text_secondary));
        name.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 15);
        row.addView(name, new android.widget.LinearLayout.LayoutParams(
                0, android.view.ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView state = new TextView(this);
        state.setText(value);
        state.setTextColor(getColor(R.color.prime_text_primary));
        state.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 15);
        row.addView(state, new android.widget.LinearLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT));
        return row;
    }

    /** Back: a sheet/page first, then Home, then out. The nav pill's page
     *  is the unit of back navigation — the user never leaves the app from
     *  a Tools/Logs/Settings page by accident. */
    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        if (currentPage != PAGE_HOME) {
            showPage(PAGE_HOME, true);
            return;
        }
        super.onBackPressed();
    }

    // ---- SU manager picker --------------------------------------------------

    /** One candidate: an app that actually ships libksud.so. */
    private static final class SuManagerEntry {
        final String packageName;
        final CharSequence label;

        SuManagerEntry(String pkg, CharSequence label) {
            this.packageName = pkg;
            this.label = label;
        }
    }

    /** Every installed app carrying libksud.so in its native lib dir - exactly
     *  the set ExploitRunner.stageAssets() can use, so anything listed here is
     *  guaranteed to pass the runtime check too. */
    private List<SuManagerEntry> scanSuManagers() {
        List<SuManagerEntry> out = new ArrayList<>();
        PackageManager pm = getPackageManager();
        for (ApplicationInfo ai : pm.getInstalledApplications(0)) {
            if (ai.packageName.equals(getPackageName())) continue;
            if (ai.nativeLibraryDir == null) continue;
            if (!new File(ai.nativeLibraryDir, "libksud.so").exists()) continue;
            out.add(new SuManagerEntry(ai.packageName, pm.getApplicationLabel(ai)));
        }
        out.sort((a, b) -> a.label.toString().compareToIgnoreCase(b.label.toString()));
        return out;
    }

    /** Restores the saved selection, dropping it if that app is gone or no
     *  longer ships libksud.so. */
    private void loadSuManagerPref() {
        SharedPreferences sp = mDeCtx.getSharedPreferences("primerroot", MODE_PRIVATE);
        String saved = sp.getString("su_manager", null);
        suManagerPkg = null;
        suManagerLabel = null;
        if (saved != null) {
            for (SuManagerEntry e : scanSuManagers()) {
                if (e.packageName.equals(saved)) {
                    suManagerPkg = e.packageName;
                    suManagerLabel = e.label;
                    break;
                }
            }
            if (suManagerPkg == null) sp.edit().remove("su_manager").apply();
        }
        // v3.0: the duplicate Home card is gone — the selection surfaces
        // in the About chip (fillAboutHardware) and the manager sheet.
        fillAboutHardware();
        refreshManagerRow();
    }

    /** v3.0 — the Root Manager bottom sheet: 28dp top corners, drag
     *  pill, one option card per app that ships libksud.so — icon badge
     *  + name + monospace package + Installed/Active pill + animated
     *  checkmark. Bound to the same ViewModel state (suManagerPkg) the
     *  old dialog used. */
    private void showSuManagerPopup() {
        float md = getResources().getDisplayMetrics().density;
        List<SuManagerEntry> apps = scanSuManagers();

        android.widget.LinearLayout box = new android.widget.LinearLayout(this);
        box.setOrientation(android.widget.LinearLayout.VERTICAL);

        if (apps.isEmpty()) {
            TextView none = new TextView(this);
            none.setText(R.string.su_manager_not_found);
            none.setTextColor(getColor(R.color.prime_text_muted));
            none.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 15);
            none.setPadding(0, (int) (12 * md), 0, (int) (12 * md));
            box.addView(none);
            SheetDialog.show(this, getString(R.string.manager_picker_title), box,
                    getString(R.string.ok), null, null);
            return;
        }

        final android.app.Dialog[] dlgRef = {null};
        for (SuManagerEntry e : apps) {
            boolean selected = e.packageName.equals(suManagerPkg);

            android.widget.LinearLayout card = new android.widget.LinearLayout(this);
            card.setOrientation(android.widget.LinearLayout.VERTICAL);
            card.setBackgroundResource(R.drawable.bg_card);
            int pad = (int) (14 * md);
            card.setPadding(pad, pad, pad, pad);

            android.widget.LinearLayout top = new android.widget.LinearLayout(this);
            top.setOrientation(android.widget.LinearLayout.HORIZONTAL);
            top.setGravity(android.view.Gravity.CENTER_VERTICAL);

            android.widget.FrameLayout badge = new android.widget.FrameLayout(this);
            android.graphics.drawable.GradientDrawable badgeBg =
                    new android.graphics.drawable.GradientDrawable();
            badgeBg.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            badgeBg.setColor(AccentManager.accentColor(this));
            badge.setBackground(badgeBg);
            android.widget.ImageView badgeIcon = new android.widget.ImageView(this);
            badgeIcon.setImageResource(R.drawable.ic_shield);
            badgeIcon.setColorFilter(AccentManager.onAccentColor(this));
            int iconPx = (int) (20 * md);
            badge.addView(badgeIcon, new android.widget.FrameLayout.LayoutParams(
                    iconPx, iconPx, android.view.Gravity.CENTER));
            int badgePx = (int) (40 * md);
            top.addView(badge, new android.widget.LinearLayout.LayoutParams(badgePx, badgePx));

            TextView name = new TextView(this);
            name.setText(e.label);
            name.setTextColor(getColor(R.color.prime_text_primary));
            name.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 16);
            name.setTypeface(name.getTypeface(), android.graphics.Typeface.BOLD);
            android.widget.LinearLayout.LayoutParams nameLp =
                    new android.widget.LinearLayout.LayoutParams(
                            0, android.view.ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            nameLp.setMarginStart((int) (12 * md));
            top.addView(name, nameLp);

            TextView pill = new TextView(this);
            pill.setText(selected ? R.string.manager_active : R.string.manager_installed);
            pill.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 11);
            pill.setTypeface(pill.getTypeface(), android.graphics.Typeface.BOLD);
            pill.setBackgroundResource(R.drawable.bg_chip);
            pill.setPadding((int) (8 * md), (int) (4 * md), (int) (8 * md), (int) (4 * md));
            pill.setTextColor(selected
                    ? AccentManager.accentTextColor(this)
                    : getColor(R.color.prime_text_secondary));
            top.addView(pill);

            android.widget.ImageView check = new android.widget.ImageView(this);
            check.setImageResource(R.drawable.ic_check);
            check.setColorFilter(AccentManager.accentColor(this));
            int checkPx = (int) (20 * md);
            android.widget.LinearLayout.LayoutParams checkLp =
                    new android.widget.LinearLayout.LayoutParams(checkPx, checkPx);
            checkLp.setMarginStart((int) (8 * md));
            check.setVisibility(selected
                    ? View.VISIBLE : View.INVISIBLE);
            top.addView(check, checkLp);

            // v5.1 Part 2d: 34dp Open button per row — launches that
            // manager immediately (a clickable child consumes the tap,
            // so the card's select action does not fire).
            android.widget.ImageButton openBtn = new android.widget.ImageButton(this);
            openBtn.setImageResource(R.drawable.ic_open);
            openBtn.setBackgroundResource(R.drawable.bg_chip);
            openBtn.setColorFilter(getColor(R.color.prime_text_secondary));
            openBtn.setContentDescription(getString(R.string.manager_open));
            int openPx = (int) (34 * md);
            android.widget.LinearLayout.LayoutParams openLp =
                    new android.widget.LinearLayout.LayoutParams(openPx, openPx);
            openLp.setMarginStart((int) (8 * md));
            openBtn.setOnClickListener(v3 -> {
                MotionPrefs.haptic(v3, HapticFeedbackConstants.KEYBOARD_TAP);
                Intent launch = getPackageManager().getLaunchIntentForPackage(e.packageName);
                if (launch == null) {
                    hapticReject();
                    android.widget.Toast.makeText(this, R.string.manager_not_installed,
                            android.widget.Toast.LENGTH_LONG).show();
                    return;
                }
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(launch);
            });
            top.addView(openBtn, openLp);
            card.addView(top);

            TextView pkg = new TextView(this);
            pkg.setText(e.packageName);
            pkg.setTypeface(android.graphics.Typeface.MONOSPACE);
            pkg.setTextColor(getColor(R.color.prime_text_muted));
            pkg.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 12);
            android.widget.LinearLayout.LayoutParams pkgLp =
                    new android.widget.LinearLayout.LayoutParams(
                            android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                            android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
            pkgLp.topMargin = (int) (8 * md);
            card.addView(pkg, pkgLp);

            card.setOnClickListener(v2 -> {
                MotionPrefs.haptic(v2, HapticFeedbackConstants.KEYBOARD_TAP);
                selectSuManager(e);
                if (dlgRef[0] != null) dlgRef[0].dismiss();
            });
            MotionKit.attachPress(card);
            android.widget.LinearLayout.LayoutParams cardLp =
                    new android.widget.LinearLayout.LayoutParams(
                            android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                            android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
            cardLp.bottomMargin = (int) (10 * md);
            box.addView(card, cardLp);
        }

        dlgRef[0] = SheetDialog.show(this, getString(R.string.manager_picker_title),
                box, null, null, null);
    }

    /** Writes the DE pref that bootstrap.c reads as su_manager, then unlocks Run. */
    private void selectSuManager(SuManagerEntry e) {
        mDeCtx.getSharedPreferences("primerroot", MODE_PRIVATE)
                .edit().putString("su_manager", e.packageName).apply();
        suManagerPkg = e.packageName;
        suManagerLabel = e.label;
        binding.aboutChipManager.setText(shortManagerLabel());
        updateRunButton();
        refreshManagerRow();
    }

    /**
     * Run needs a manager selected, no failed-run lock, and a boot that has not been hooked yet.
     * The last clause is not a courtesy: the shellcode wins /dev/df with O_CREAT|O_EXCL (libcxx.S)
     * and returns without running its payload on every later hit of the hook, so while that node
     * exists a second run can only poll for progress that is never going to come. Retrying inside
     * the same boot is out of reach by design, not by our choice - offering it would be a button
     * that cannot do anything except cost the user the tap. See RootState.
     */
    private boolean canRun() {
        return suManagerPkg != null && !failedRun && !RootState.hooked();
    }

    /** Single place that decides the Run button's look and enabled state. */
    private void updateRunButton() {
        if (running) return;
        switch (RootState.state()) {
            case ROOTED:
                setRootedState(true);
                return;
            case HOOKED_NO_ROOT:
                // Hooked without root: the button says so and stays locked, because the one-shot mutex
                // in the shellcode makes a retry this boot pointless rather than merely unlikely.
                setHookedNoRootState();
                return;
            default:
                break;
        }
        if (failedRun) {
            setFailedState();
            return;
        }
        boolean ok = suManagerPkg != null;
        binding.btnRun.setEnabled(ok);
        binding.btnRun.setText(R.string.run_exploit);
        setBtnRunIcon(R.drawable.ic_play);
        setRunButtonStyle(ok);
        updateHeroState();
        refreshRebootChip();
    }

    /** v5.0 wiring: Reboot quick chip + Tools Reboot row + manager row +
     *  success-banner Stay pill. Called once from onCreate. */
    private void setupV5() {
        binding.btnRebootChip.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.KEYBOARD_TAP);
            confirmReboot();
        });
        MotionKit.attachPress(binding.btnRebootChip);
        binding.rowRootManager.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.KEYBOARD_TAP);
            showSuManagerPopup();
        });
        MotionKit.attachPress(binding.rowRootManager);
        binding.rowRebootDevice.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.KEYBOARD_TAP);
            confirmReboot();
        });
        MotionKit.attachPress(binding.rowRebootDevice);
        binding.btnStayHere.setOnClickListener(v -> {
            MotionPrefs.haptic(v, HapticFeedbackConstants.KEYBOARD_TAP);
            hideRootSuccessBanner();
        });
        refreshManagerRow();
        refreshRebootChip();
    }

    private void hideAllScrollbars() {
        binding.scrollHome.setVerticalScrollBarEnabled(false);
        binding.scrollTools.setVerticalScrollBarEnabled(false);
        binding.scroll.setVerticalScrollBarEnabled(false);
        binding.scrollSettings.setVerticalScrollBarEnabled(false);
        binding.scrollAbout.setVerticalScrollBarEnabled(false);
    }

    /** v5.0 §5C: status/nav bar icon polarity follows the effective theme
     *  (dark icons on light surfaces, light icons on dark). */
    private void applySystemBarPolarity() {
        try {
            android.view.WindowInsetsController c = getWindow().getInsetsController();
            if (c == null) return;
            int app = android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                    | android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
            if (isDarkEffective()) {
                c.setSystemBarsAppearance(0, app);
            } else {
                c.setSystemBarsAppearance(app, app);
            }
        } catch (Exception e) {
            Log.i(TAG, "system bar polarity: " + e);
        }
    }

    /** v5.0: the post-patch Reboot chip shows exactly when a reboot is the
     *  way back — rooted, hooked without root, or a failed run. */
    private void refreshRebootChip() {
        // v5.1: the Reboot chip now lives in the hero action row beside
        // the Open <Manager> pill — one place decides both pills + the row.
        refreshHeroActionRow();
    }

    /** v5.0: the Tools Root Manager row — Active pill + monospace package. */
    private void refreshManagerRow() {
        refreshManagerDisplays();
        if (suManagerPkg == null) {
            binding.managerBadge.setText(R.string.manager_none);
            binding.managerPkgText.setText(R.string.manager_row_desc);
            binding.managerBadge.setTextColor(getColor(R.color.prime_text_secondary));
            binding.settingsManagerName.setText(R.string.manager_none);
        } else {
            binding.managerBadge.setText(R.string.manager_active);
            binding.managerPkgText.setText(suManagerPkg);
            binding.managerBadge.setTextColor(AccentManager.accentTextColor(this));
            binding.settingsManagerName.setText(
                    suManagerLabel != null ? suManagerLabel.toString() : suManagerPkg);
        }
    }

    /** v5.0 §1: emerald success banner at the top of the Logs console —
     *  "✓ Root Active — Launching <Manager>…" with a 1.2s countdown bar
     *  and a Stay cancel pill. On finish, the selected Root Manager
     *  auto-launches. Never crashes: a missing package or null intent
     *  becomes an inline status toast. */
    private void onRootSuccess() {
        activityStep = 4;
        updateLogStepper(4);
        updateHeaderStatus();
        showRootSuccessBanner();
    }

    private void showRootSuccessBanner() {
        String label = suManagerLabel != null ? suManagerLabel.toString()
                : getString(R.string.manager_none);
        binding.rootSuccessText.setText(getString(R.string.root_success_banner, label));
        binding.rootSuccessBanner.setVisibility(View.VISIBLE);
        binding.rootSuccessBanner.setAlpha(0f);
        binding.rootSuccessBanner.animate().alpha(1f).setDuration(200).start();
        if (rootBannerAnimator != null) rootBannerAnimator.cancel();
        rootBannerCancelled = false;
        binding.rootSuccessProgress.setProgress(100);
        if (MotionPrefs.reducedMotion(this)) {
            hideRootSuccessBanner();
            if (autoOpenManager()) launchManagerWithToast();
            return;
        }
        rootBannerAnimator = android.animation.ValueAnimator.ofInt(100, 0);
        rootBannerAnimator.setDuration(1200);
        rootBannerAnimator.addUpdateListener(a ->
                binding.rootSuccessProgress.setProgress((int) a.getAnimatedValue()));
        rootBannerAnimator.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                if (rootBannerCancelled) return;
                hideRootSuccessBanner();
                if (autoOpenManager()) launchManagerWithToast();
            }
        });
        rootBannerAnimator.start();
    }

    private void hideRootSuccessBanner() {
        rootBannerCancelled = true;
        if (rootBannerAnimator != null) rootBannerAnimator.cancel();
        rootBannerAnimator = null;
        binding.rootSuccessBanner.setVisibility(View.GONE);
    }

    /** Auto-launch the selected Root Manager. Missing package or null
     *  intent -> clean inline toast, NEVER a crash. */
    private void launchManagerWithToast() {
        if (suManagerPkg == null) {
            android.widget.Toast.makeText(this, R.string.su_manager_required,
                    android.widget.Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            Intent launch = getPackageManager().getLaunchIntentForPackage(suManagerPkg);
            if (launch == null) {
                hapticReject();
                android.widget.Toast.makeText(this, R.string.manager_not_installed,
                        android.widget.Toast.LENGTH_LONG).show();
                return;
            }
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(launch);
        } catch (Exception e) {
            Log.i(TAG, "launch manager failed: " + e);
            hapticReject();
            android.widget.Toast.makeText(this, R.string.manager_launch_failed,
                    android.widget.Toast.LENGTH_LONG).show();
        }
    }

    /** v5.0: morphing Run label — "Running", "Running.", "Running..",
     *  "Running..." cycling every 400ms while the exploit runs. */
    private void startRunLabelTicker() {
        stopRunLabelTicker();
        runDots = 0;
        runLabelTicker = new Runnable() {
            @Override
            public void run() {
                if (!running) return;
                runDots = (runDots + 1) % 4;
                String dots = runDots == 1 ? "." : runDots == 2 ? ".." : runDots == 3 ? "..." : "";
                binding.btnRun.setText(getString(R.string.running) + dots);
                mMain.postDelayed(this, 400);
            }
        };
        mMain.post(runLabelTicker);
    }

    private void stopRunLabelTicker() {
        if (runLabelTicker != null) mMain.removeCallbacks(runLabelTicker);
        runLabelTicker = null;
    }

    /** v5.0: elapsed run timer in the Logs stepper strip (mm:ss). */
    private void startRunClock() {
        stopRunClock();
        runClockTicker = new Runnable() {
            @Override
            public void run() {
                if (!running) return;
                long secs = (android.os.SystemClock.elapsedRealtime() - runStartMs) / 1000;
                binding.logStepTimer.setText(String.format(Locale.ROOT,
                        "%02d:%02d", secs / 60, secs % 60));
                mMain.postDelayed(this, 500);
            }
        };
        mMain.post(runClockTicker);
    }

    private void stopRunClock() {
        if (runClockTicker != null) mMain.removeCallbacks(runClockTicker);
        runClockTicker = null;
    }

    private void updateActivityStep(int step) {
        activityStep = step;
        updateLogStepper(step);
        updateHeaderStatus();
    }

    /** v1.0.0 §3: the connected animated pipeline stepper — a continuous
     *  2dp track joins all 4 nodes (dimmed #242B3D pending, glowing
     *  accent fill animating node to node). Pending nodes are refined
     *  dark recessed 26dp glass circles (1dp #334155, muted number);
     *  the active node gets a glowing accent ring + pulse halo;
     *  completed nodes are solid emerald with a crisp checkmark. */
    private void updateLogStepper(int active) {
        TextView[] nodes = {binding.stepNode1, binding.stepNode2,
                binding.stepNode3, binding.stepNode4};
        TextView[] labels = {binding.stepLabel1, binding.stepLabel2,
                binding.stepLabel3, binding.stepLabel4};
        int accent = AccentManager.accentColor(this);
        int muted = getColor(R.color.prime_text_muted);
        if (stepPulse != null) stepPulse.cancel();
        stepPulse = null;
        for (int i = 0; i < 4; i++) {
            int step = i + 1;
            android.graphics.drawable.GradientDrawable bg =
                    new android.graphics.drawable.GradientDrawable();
            bg.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            if (active > 0 && step < active) {
                nodes[i].setText("✓");
                bg.setColor(0xFF10B981);
                nodes[i].setTextColor(0xFFFFFFFF);
                labels[i].setTextColor(AccentManager.accentTextColor(this));
            } else if (step == active) {
                nodes[i].setText(String.valueOf(step));
                bg.setColor((accent & 0x00FFFFFF) | (0x40 << 24));
                bg.setStroke(dp(2), accent);
                nodes[i].setTextColor(AccentManager.accentTextColor(this));
                labels[i].setTextColor(AccentManager.accentTextColor(this));
                if (!MotionPrefs.reducedMotion(this)) {
                    stepPulse = MotionKit.startBreathing(nodes[i]);
                }
            } else {
                nodes[i].setText(String.valueOf(step));
                bg.setColor(0xFF1A2233);
                bg.setStroke(dp(1), 0xFF334155);
                nodes[i].setTextColor(0xFF94A3B8);
                labels[i].setTextColor(muted);
            }
            nodes[i].setBackground(bg);
        }
        // The fill runs from node to node: (active-1)/3 of the track,
        // emerald once the pipeline is complete.
        animateStepTrack(active);
        int stateRes = active == 4 ? R.string.root_active
                : active == 3 ? R.string.header_activity_verify
                : active == 2 ? R.string.header_activity_patch
                : active == 1 ? R.string.header_activity_init
                : R.string.header_status_idle;
        binding.logStepState.setText(stateRes);
    }

    /** v1.0.0: dp -> px, used by the stepper + strip painters. */
    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    /** v1.0.0 §3: the stepper track fill animates 240ms toward the
     *  active node — 0% idle, 1/3 at Patch, 2/3 at Verify SU, full at
     *  Launch. The fill is the accent while running, emerald at done. */
    private void animateStepTrack(int active) {
        binding.stepTrackBg.post(() -> {
            int full = binding.stepTrackBg.getWidth();
            if (full <= 0) return;
            int target = active <= 0 ? 0 : full * (active - 1) / 3;
            int from = binding.stepTrackFill.getLayoutParams().width;
            if (from < 0) from = 0;
            binding.stepTrackFill.setBackgroundColor(active >= 4
                    ? 0xFF10B981 : AccentManager.accentColor(this));
            if (stepTrackAnim != null) stepTrackAnim.cancel();
            if (MotionPrefs.reducedMotion(this) || from == target) {
                android.view.ViewGroup.LayoutParams lp =
                        binding.stepTrackFill.getLayoutParams();
                lp.width = target;
                binding.stepTrackFill.setLayoutParams(lp);
                return;
            }
            stepTrackAnim = android.animation.ValueAnimator.ofInt(from, target);
            stepTrackAnim.setDuration(240);
            stepTrackAnim.setInterpolator(MotionKit.FAST_OUT_SLOW_IN);
            stepTrackAnim.addUpdateListener(a -> {
                android.view.ViewGroup.LayoutParams lp =
                        binding.stepTrackFill.getLayoutParams();
                lp.width = (int) a.getAnimatedValue();
                binding.stepTrackFill.setLayoutParams(lp);
            });
            stepTrackAnim.start();
        });
    }

    /** v1.0.0 §3: the auto-scroll pill — selected = accent fill + ink,
     *  unselected = quiet chip + muted text. */
    private void setLogAutoscroll(boolean on) {
        logAutoscroll = on;
        updateAutoscrollPill();
        if (on) binding.scroll.post(() -> binding.scroll.fullScroll(View.FOCUS_DOWN));
    }

    private void updateAutoscrollPill() {
        if (logAutoscroll) {
            binding.logAutoscrollPill.setBackgroundResource(R.drawable.bg_chip_selected);
            AccentManager.tintSelected(this, binding.logAutoscrollPill);
            binding.logAutoscrollPill.setTextColor(AccentManager.onAccentColor(this));
        } else {
            binding.logAutoscrollPill.setBackgroundResource(R.drawable.bg_chip);
            binding.logAutoscrollPill.setTextColor(getColor(R.color.prime_text_secondary));
        }
    }

    /** v5.0: live severity counts on the filter chips + terminal header
     *  (line count + selected manager name). */
    private void updateLogCounts() {
        int info = 0, ok = 0, warn = 0, err = 0;
        for (String line : logLines) {
            String up = line.toUpperCase(Locale.ROOT);
            if (up.contains("ERROR") || up.contains("FAILED") || up.contains("EXCEPTION")) err++;
            else if (up.contains("WARN")) warn++;
            else if (up.contains("OK") || up.contains("SUCCESS") || up.contains("VERIFIED")) ok++;
            else if (!isHeader(line)) info++;
        }
        binding.chipFilterAll.setText(getString(R.string.log_filter_all) + " · " + logLines.size());
        binding.chipFilterInfo.setText(getString(R.string.log_filter_info) + " · " + info);
        binding.chipFilterOk.setText(getString(R.string.log_filter_ok) + " · " + ok);
        binding.chipFilterWarn.setText(getString(R.string.log_filter_warn) + " · " + warn);
        binding.chipFilterErr.setText(getString(R.string.log_filter_err) + " · " + err);
        binding.logLineCount.setText(getString(R.string.log_lines_format, logLines.size()));
        binding.logManagerName.setText(suManagerLabel != null ? suManagerLabel.toString() : "");
    }

    /** v5.0 §3e: "DEVICE · BOARD" without the TECNO-KM5 · TECNO-KM5
     *  duplication (screenshot 67083) — when DEVICE == BOARD, show
     *  DEVICE · ABI instead. */
    private String deviceBoardLine() {
        String device = dash(android.os.Build.DEVICE);
        String board = dash(android.os.Build.BOARD);
        String abi = android.os.Build.SUPPORTED_ABIS.length > 0
                ? android.os.Build.SUPPORTED_ABIS[0] : "arm64";
        return device.equalsIgnoreCase(board) ? device + " · " + abi : device + " · " + board;
    }

    /** v5.0 §3e: short manager label — "KernelSU-Next" truncates to
     *  "KernelSU-..." in the 1/3-width chip (screenshot 67083). */
    private String shortManagerLabel() {
        if (suManagerLabel == null) return getString(R.string.su_manager_required);
        String label = suManagerLabel.toString();
        if (label.contains("KernelSU")) return "KSU-Next";
        return label;
    }

    /** v1.0.0 FINAL (§1.3): the ONE reactive selected-manager state.
     *  Every manager display in the app reads from here — Home hero
     *  version line, SU caption, bento badge, hero Open pill, Tools row,
     *  Settings row, Logs header, About chip — so the screens can never
     *  disagree again (screenshot 67109: "KernelSU-Next" everywhere
     *  while Prime Patch was the selected manager). Call it whenever
     *  the selection changes; refreshManagerRow() calls it too. */
    private void refreshManagerDisplays() {
        String full = suManagerLabel != null ? suManagerLabel.toString()
                : getString(R.string.manager_none);
        // Hero version line: "Version 1.0.0 · Prime Patch" — never
        // truncated, never a stale manager.
        binding.heroVersionLine.setText(
                getString(R.string.version_format, BuildConfig.VERSION_NAME)
                        + " · " + full);
        binding.bentoManagerBadge.setText(shortManagerLabel());
        binding.logManagerName.setText(suManagerLabel != null
                ? suManagerLabel.toString() : "");
        binding.aboutChipManager.setText(shortManagerLabel());
        binding.settingsManagerName.setText(full);
    }

    /** The Run/Reboot pill's two looks (v2.2.0 replica CTA). Enabled: pure
     *  white pill, dark text — always, whatever the accent is (white text
     *  on the white pill would vanish for the cobalt accent). Disabled:
     *  quiet surface, muted text. */
    private void setRunButtonStyle(boolean enabled) {
        // v1.0.0 §1c: the primary Run pill is ALWAYS luminous pure white
        // #F8FAFC with #090C12 bold text/icon — in BOTH themes. Dark gray
        // text on a dark gray fill is forbidden; the disabled state is
        // quiet surface + muted text, never dark-on-dark.
        if (enabled) {
            binding.btnRun.setTextColor(0xFF090C12);
            binding.btnRun.setBackgroundTintList(
                    ColorStateList.valueOf(0xFFF8FAFC));
            binding.btnRun.setStrokeColor(
                    ColorStateList.valueOf(0x00000000));
        } else {
            binding.btnRun.setTextColor(getColor(R.color.prime_text_muted));
            binding.btnRun.setBackgroundTintList(
                    ColorStateList.valueOf(getColor(R.color.prime_surface2)));
            binding.btnRun.setStrokeColor(
                    ColorStateList.valueOf(getColor(R.color.prime_hairline)));
        }
        tintRunIcon(enabled);
    }

    /** The Run pill's leading icon is tinted explicitly: ic_play's
     *  triangle is white-filled and ic_bolt/ic_reboot are black, so an
     *  untinted drawable is invisible on the white pill. */
    private void tintRunIcon(boolean enabled) {
        android.graphics.drawable.Drawable[] ds = binding.btnRun.getCompoundDrawables();
        if (ds[0] != null) {
            ds[0].setTint(enabled ? 0xFF090C12 : getColor(R.color.prime_text_muted));
        }
    }

    /** The pill's leading icon (18dp): play for Run, reboot for Reboot.
     *  Tint it here too — the drawable is replaced after
     *  setRunButtonStyle in the click handler, so tint-at-swap is what
     *  keeps the icon visible in every order. */
    private void setBtnRunIcon(int resId) {
        android.graphics.drawable.Drawable d = getDrawable(resId);
        if (d == null) return;
        float density = getResources().getDisplayMetrics().density;
        int px = (int) (18 * density + 0.5f);
        d.setBounds(0, 0, px, px);
        d.setTint(binding.btnRun.isEnabled() ? 0xFF090C12
                : getColor(R.color.prime_text_muted));
        binding.btnRun.setCompoundDrawables(d, null, null, null);
    }

    /** Hero captions + strip subtitle, derived from the live root state.
     *  One place, so the hero can never disagree with the button. */
    private void updateHeroState() {
        RootState.State st = RootState.state();
        if (running) {
            binding.heroCapPatch.setText(R.string.hero_cap_patch_idle);
            binding.heroCapSu.setText(R.string.hero_cap_su_idle);
            binding.stripSub.setText(R.string.strip_sub_running);
        } else if (st == RootState.State.ROOTED) {
            binding.heroCapPatch.setText(R.string.hero_cap_patch_landed);
            binding.heroCapSu.setText(shortManagerLabel());
            binding.stripSub.setText(R.string.strip_sub_rooted);
        } else if (st == RootState.State.HOOKED_NO_ROOT || failedRun) {
            binding.heroCapPatch.setText(failedRun && st != RootState.State.HOOKED_NO_ROOT
                    ? R.string.hero_cap_patch_failed : R.string.hero_cap_patch_landed);
            binding.heroCapSu.setText(R.string.hero_cap_su_reboot);
            binding.stripSub.setText(failedRun && st != RootState.State.HOOKED_NO_ROOT
                    ? R.string.strip_sub_failed : R.string.strip_sub_patch);
        } else {
            binding.heroCapPatch.setText(R.string.hero_cap_patch_idle);
            binding.heroCapSu.setText(R.string.hero_cap_su_idle);
            binding.stripSub.setText(R.string.strip_sub_idle);
        }
        applyHeroVisualState();
        refreshHeroActionRow();
    }

    /** Reboot, with confirmation: the white pill is the Reboot action
     *  once the patch has landed. Reboot runs through su (the only
     *  programmatic reboot this app can reach — Android offers no
     *  reboot without root or the signature REBOOT permission, which
     *  this app does not hold). No su grant: say so plainly instead of
     *  pretending the reboot happened. */
    private void confirmReboot() {
        SheetDialog.showConfirm(this, getString(R.string.reboot_confirm_title),
                getString(R.string.reboot_confirm_body),
                getString(R.string.progress_reboot),
                d -> { d.dismiss(); doReboot(); },
                getString(R.string.cancel));
    }

    private void doReboot() {
        binding.btnRun.setEnabled(false);
        binding.btnRun.setText(R.string.rebooting);
        setBtnRunIcon(R.drawable.ic_reboot);
        mExec.execute(() -> {
            boolean ok = false;
            Process p = null;
            try {
                p = new ProcessBuilder("su", "-c", "reboot").start();
                ok = p.waitFor(10, java.util.concurrent.TimeUnit.SECONDS)
                        && p.exitValue() == 0;
            } catch (Exception e) {
                Log.i(TAG, "reboot via su failed: " + e);
            } finally {
                if (!ok && p != null) p.destroy();
            }
            if (!ok) {
                mMain.post(() -> {
                    hapticReject();
                    android.widget.Toast.makeText(this, R.string.reboot_failed,
                            android.widget.Toast.LENGTH_LONG).show();
                    updateRunButton();
                });
            }
        });
    }

    /** The update notice: accent text on the About version row (the
     *  header version chip is gone in v2.2.1), and tapping that row
     *  opens the releases page. */
    private void showUpdateAvailable() {
        if (updateAvailable) return;
        updateAvailable = true;
        binding.aboutVersion.setText(R.string.update);
        binding.aboutVersion.setTextColor(AccentManager.accentTextColor(this));
    }

    /** GitHub release check: the version chip turns gold when the latest
     *  published release tag differs from this build's versionName. Silent on
     *  offline / rate-limit / API hiccups. */
    private void checkForAppUpdate() {
        try {
            java.net.HttpURLConnection conn = (java.net.HttpURLConnection)
                    new java.net.URL("https://api.github.com/repos/primemonir/PrimeRoot/releases/latest")
                            .openConnection();
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(8000);
            conn.setRequestProperty("Accept", "application/vnd.github+json");
            conn.setRequestProperty("User-Agent", "PrimeRoot");
            if (conn.getResponseCode() != 200) return;
            java.io.BufferedReader reader = new java.io.BufferedReader(
                    new java.io.InputStreamReader(conn.getInputStream()));
            StringBuilder body = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) body.append(line);
            reader.close();
            String tag = new org.json.JSONObject(body.toString()).optString("tag_name", "");
            if (tag.isEmpty()) {
                Log.i(TAG, "update check: empty tag_name");
                return;
            }
            String latest = tag.replaceFirst("^[vV]", "").trim();
            String mine;
            try {
                mine = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
            } catch (Exception e) {
                return;
            }
            if (latest.equalsIgnoreCase(mine)) return;
            Log.i(TAG, "update check: update available (latest=" + latest + ")");
            mMain.post(this::showUpdateAvailable);
        } catch (Exception e) {
            Log.i(TAG, "update check failed: " + e);
        }
    }

    /**
     * Paints the recovery dot from the best answer available. The vault itself wins when a su
     * grant let D2Writer read it: those three bytes are exactly what the bootloader weighs
     * before it starts Odin or prints the D2 error, so the dot stops being an estimate.
     * Otherwise the dot falls back to the rootless reading in D2Status - green when download
     * mode is not gated, red when the firmware will answer with the D2 error, grey when this
     * device does not gate download mode at all, which is also what a non-Samsung device gets,
     * so the control never vanishes on a Galaxy for no visible reason.
     *
     * <p>Runs on the background executor. Probing the Settings provider is a binder round trip
     * per key, and reading the vault is a su call - which a root manager may answer with a
     * prompt - so the vault is only reached here when it has answered before or the owner has
     * switched recovery mode on. Both readings land in logcat under this tag as well as in the
     * dialog, so a dot the owner disagrees with is traceable to the facts that produced it
     * rather than being a mystery, which is how the vault-reading attempt at this feature
     * stayed undiagnosable.
     */
    private void refreshRecovery() {
        D2Status.Result r = D2Status.read(this);
        SharedPreferences sp = d2Prefs();
        dropStaleVault(sp);
        boolean armed = sp.getBoolean(PREF_D2_ARMED, false);
        // Whether the byte survives a reboot is something to measure, not to assume. Measured on
        // this S25 (SM-S931B, patch 2026-10-05): eighteen minutes into the boot that followed a
        // write, the vault still answered at_command=1; in the boot after that it answered 0. So
        // the vendor does clear it, just not on the schedule its own service implies. The vault
        // is the only thing that can know, so if there is a su on the path, ask - whatever the
        // saved want says, and especially after a reboot, which is when the saved want is worth
        // least.
        // A su on the path is only worth spending where there is a vault to ask. The harness talks
        // to Samsung's vaultkeeper service, and on firmware that never gated download mode there is
        // no such service and no record - so asking costs the owner an approval prompt for an answer
        // this reading already knows, which is the same mistake the write path refuses to make.
        boolean canAsk = D2Writer.suPresent() && r.supported;
        D2Writer.Vault vault = canAsk ? D2Writer.status(this) : loadVault(sp);
        // The "Autorun Writer" want, honoured here as well as at boot. BootReceiver is the place
        // the byte matters most - a flash is done in the boot the write happens in - but honouring
        // it there takes three things to line up: the receiver switched on, the exploit succeeding
        // unattended, and the boot broadcast reaching this app at all. The last one is not ours to
        // guarantee. On the S25 that developed this feature the boot never did: the boot log holds
        // no "boot:" line from the receiver and no process start for a broadcast, while One UI's
        // own broadcast allowlist complains in the same minutes. So the same want is honoured again
        // against a root that is already in front of us, which is the half the app does control.
        D2Writer.Vault answered = autorunAtRoot(sp, canAsk, vault);
        if (canAsk) saveVault(sp, vault);
        if (answered != vault) saveVault(sp, answered);
        final D2Writer.Vault v = answered;
        mMain.post(() -> {
            mOdin = r;
            mVault = v;
            Log.i(TAG, "recovery: " + r.detail + (v == null ? "" : " | vault: " + v.state));
            applyRecoveryDot(r, v, armed);
        });
    }

    /**
     * The write the "Autorun Writer" switch asks for, run against a root that is already there.
     *
     * <p>Four things have to be true before a byte is written nobody pressed for: there is a vault
     * to ask (a su on the path and firmware that gates download mode), the owner switched the want
     * on, Expert Mode armed the switch that wrote it, and the byte is not already what it should
     * be. A vault that already answers authorised costs one round trip and no write, which is the
     * common case on a boot where the boot path did its job.
     *
     * <p>One attempt per root, not one per refresh: an su that is refused or left unanswered is a
     * state to report, and re-asking a root manager that has just said no is how an unattended
     * feature becomes a prompt loop. The attempt flag is cleared by startRootWatch when su leaves
     * the path, so the next root - which is what a reboot produces - gets its own attempt.
     */
    private D2Writer.Vault autorunAtRoot(SharedPreferences sp, boolean canAsk, D2Writer.Vault v) {
        if (!canAsk || mAutorunTried) return v;
        // Expert Mode is read from prefs rather than from the expertMode field, which is loaded
        // later in onCreate than the first refresh is queued: a background read that started while
        // the activity was still being built would otherwise see the flag as unset and skip a write
        // the owner did ask for.
        if (!sp.getBoolean("expert_mode", false) || !sp.getBoolean(PREF_D2_AUTO, false)) return v;
        if (v != null && v.ok && v.atCommand == 1) return v;
        mAutorunTried = true;
        // Both sinks, the way a press does it. The run log is the artifact the owner can read back
        // and share; until now this write existed only in logcat, so a byte that appeared without a
        // press left no trace in the one place a person looks. Posted because this runs on the vault
        // executor and appendLog draws into the log view; the attempt goes in before the su leaves,
        // so a hung or refused grant still has a line above its absence.
        mMain.post(() -> appendLog(
                "recovery: autorun writer - this root has no authorisation byte, writing it"));
        D2Writer.Vault written = D2Writer.authorize(this);
        Log.i(TAG, "recovery: autorun writer asked the vault: "
                + (written == null ? "no answer" : written.state));
        // The same verdict wording a press prints, so one phrase means one fact whichever of the
        // two paths produced it. The line above is what says nobody pressed.
        if (written != null) mMain.post(() -> appendLog("recovery: " + verdictLine(true, written)));
        return written != null ? written : v;
    }

    /** Whether the boot path exists: the Autorun switch is what enables the receiver. */
    private boolean bootPathEnabled() {
        return getPackageManager().getComponentEnabledSetting(
                new ComponentName(this, BootReceiver.class))
                == PackageManager.COMPONENT_ENABLED_STATE_ENABLED;
    }

    /**
     * The dot's colour, from whichever of the two readings is the better one. Kept apart from
     * refreshRecovery so the startup read and a tap paint it exactly the same way.
     */
    private void applyRecoveryDot(D2Status.Result r, D2Writer.Vault v, boolean armed) {
        final int ok = getColor(R.color.prime_success);
        final int red = getColor(R.color.prime_danger);
        final int grey = getColor(R.color.prime_text_muted);
        final int amber = AccentManager.accentColor(this);

        int dot;
        if (v != null && v.ok) {
            // Measured, from the vault's own three bytes: the bootloader refuses Odin on
            // [lock=1, maintenance=0, at_command=0].
            dot = v.gated() ? red : ok;
        } else if (armed) {
            // A write was asked for on this boot and no su has answered it yet.
            dot = amber;
        } else {
            // Not asked, not answered: nothing to indicate. The public-API reading cannot see
            // byte 2 and byte 2 is the thing that decides this, so painting the estimate would
            // be painting a guess - which is what made this dot green on a device whose vault
            // said not-authorized.
            dot = grey;
        }
        binding.recoveryDot.setImageTintList(ColorStateList.valueOf(dot));
        binding.recoveryState.setText(dlRecoveryLabel(r, v));
    }

    /**
     * Ask the vault for the byte the button asked for, then say out loud what the vault says
     * afterwards and hand that answer back to whatever the press came from.
     *
     * <p>Byte 2 is Samsung's own service escape hatch - AT+SUDDLMOD / AT+FUS set it, and the
     * vendor clears it again on its own schedule, which is measured to be no later than the boot
     * after the one in which it was set - so "on" is a per-boot thing rather than forever, and
     * the want is kept in prefs only so the dialog can say what it intends while a write is
     * still in flight. Nothing here ever puts a vault back as it was: the one byte is all that
     * changes, and the other 31 bytes always go back exactly as they were read.
     *
     * <p>A root manager that has never been asked answers the first press with its own prompt,
     * so a press is exactly one attempt rather than a retry loop: a refused or unanswered su is
     * reported as the state it is, not retried until somebody presses again.
     */
    private void writeDmcFlag(boolean toOn,
                              java.util.function.Consumer<D2Writer.Vault> onDone) {
        if (mOdin != null && !mOdin.supported) {
            // A device whose firmware never gates download mode has no byte worth writing. The
            // switch that could ask for one is inert there and labelled "(no gate)", so this is the
            // same rule approached from the other side: should a press arrive anyway, it is answered
            // with what the card already says rather than with an su grant spent finding out.
            Log.i(TAG, "recovery: firmware does not gate download mode - no byte to write");
            onDone.accept(mVault);
            return;
        }
        SharedPreferences sp = d2Prefs();
        sp.edit().putBoolean(PREF_D2_ARMED, toOn).apply();
        mExec.execute(() -> {
            D2Writer.Vault v = toOn ? D2Writer.authorize(this) : D2Writer.clear(this);
            saveVault(sp, v);
            mMain.post(() -> {
                mVault = v;
                applyRecoveryDot(mOdin, v, toOn);
                String verdict = verdictLine(toOn, v);
                Log.i(TAG, "recovery: " + verdict + " | " + v.detail);
                appendLog("recovery: " + verdict);
                onDone.accept(v);
            });
        });
    }

    /**
     * The one line a flip answers with, written to the run log and nowhere else: the dialog the
     * press came from is still open in front of the owner and carries the same facts in the rows
     * the write can change, so a popup at the bottom of the screen would only repeat them and
     * cover the switch that is about to be pressed again. A state that is not the one asked
     * for is named as itself: the service refused, or the record was not a shape the harness
     * writes.
     */
    private static String verdictLine(boolean armed, D2Writer.Vault v) {
        if (!v.ok) {
            return (armed ? "could not switch on: " : "could not clear: ") + v.state;
        }
        if (armed) {
            return v.atCommand == 1
                    ? "recovery mode on - download mode authorised"
                    : "not authorised (" + v.state + ")";
        }
        return v.atCommand == 0
                ? "recovery mode off - authorisation cleared"
                : "still authorised (" + v.state + ")";
    }

    // ---- what the recovery-mode dialog remembers ---------------------------------
    // Device-protected prefs, the same file bootstrap.c reads out of
    // /data/user_de/0/com.primemonir.primerroot/.
    //
    // Boot-scoped on purpose, because neither half of this survives a reboot. The byte is
    // cleared at the end of every boot by the vendor's own design, and PrimeRoot's root is a
    // page-cache patch, so after a reboot there is no su at all until the exploit has run again
    // - measured on an S25 four minutes into a fresh boot: "su: inaccessible or not found". An
    // answer saved on an earlier boot is a rumour, not an answer, and the app used to show it as
    // one: the dot sat amber and the row said "On" after a reboot while nothing on the device
    // agreed. d2_vault_mono is elapsedRealtime() at the moment of the answer. That counter
    // restarts at boot and never runs backwards inside one, so an answer stamped at a point the
    // counter has not reached can only belong to a boot that is over. A wall-clock stamp would
    // have been the wrong tool: NTP steps the clock mid-boot, which would have thrown away
    // answers that were honest.

    /** What the owner asked byte 2 to be, valid for this boot only. */
    private static final String PREF_D2_ARMED = "d2_at_command";
    /** The opt-in behind the "Autorun Writer" row: ask for the same write again at boot. Read by
     *  BootReceiver, which is the only thing at boot that can supply the root the write needs.
     *  This one is meant to outlive a reboot - everything else here is not. The key keeps the older
     *  name; the row it comes from was "Re-arm after boot" until the card put the writer first. */
    private static final String PREF_D2_AUTO = "d2_auto";
    private static final String PREF_D2_OK = "d2_vault_ok";
    private static final String PREF_D2_STATE = "d2_vault_state";
    private static final String PREF_D2_AT = "d2_at_command_value";
    private static final String PREF_D2_LOCK = "d2_lock";
    private static final String PREF_D2_MAINT = "d2_maintenance";
    private static final String PREF_D2_DETAIL = "d2_vault_detail";
    private static final String PREF_D2_MONO = "d2_vault_mono";

    private SharedPreferences d2Prefs() {
        return mDeCtx.getSharedPreferences("primerroot", MODE_PRIVATE);
    }

    private void saveVault(SharedPreferences sp, D2Writer.Vault v) {
        sp.edit()
                .putBoolean(PREF_D2_OK, v.ok)
                .putString(PREF_D2_STATE, v.state)
                .putInt(PREF_D2_AT, v.atCommand)
                .putInt(PREF_D2_LOCK, v.lock)
                .putInt(PREF_D2_MAINT, v.maintenance)
                .putString(PREF_D2_DETAIL, v.detail)
                .putLong(PREF_D2_MONO, android.os.SystemClock.elapsedRealtime())
                .apply();
    }

    /** The answer kept from the last attempt, or null when the vault was never read on a boot
     *  that is still happening. */
    private static D2Writer.Vault loadVault(SharedPreferences sp) {
        if (!vaultIsFresh(sp)) return null;
        return new D2Writer.Vault(sp.getBoolean(PREF_D2_OK, false),
                sp.getString(PREF_D2_STATE, ""),
                sp.getInt(PREF_D2_AT, -1),
                sp.getInt(PREF_D2_LOCK, -1),
                sp.getInt(PREF_D2_MAINT, -1),
                sp.getString(PREF_D2_DETAIL, ""));
    }

    /** True when an answer is on file and belongs to the boot this process is in. */
    private static boolean vaultIsFresh(SharedPreferences sp) {
        long stamp = sp.getLong(PREF_D2_MONO, -1L);
        return stamp >= 0 && stamp <= android.os.SystemClock.elapsedRealtime();
    }

    /**
     * Forgets the want and the answer when they came from a boot that is over, and logs it once.
     * Left alone they read as the current state: the want survives a reboot, the byte and the
     * root that wrote it do not. The automation opt-in is not dropped - it is the only thing in
     * this block meant to outlive one.
     */
    private void dropStaleVault(SharedPreferences sp) {
        if (vaultIsFresh(sp)) return;
        if (!sp.getBoolean(PREF_D2_ARMED, false) && !sp.contains(PREF_D2_STATE)) return;
        sp.edit().remove(PREF_D2_ARMED)
                .remove(PREF_D2_STATE).remove(PREF_D2_OK).remove(PREF_D2_AT)
                .remove(PREF_D2_LOCK).remove(PREF_D2_MAINT).remove(PREF_D2_DETAIL)
                .remove(PREF_D2_MONO).apply();
        Log.i(TAG, "recovery: want and vault answer from an earlier boot dropped - neither the "
                + "byte nor the root that wrote it survives reboot");
    }

    /**
     * The recovery dialog: the verdict the bootloader will reach for a
     * download-mode request, the public inputs that verdict is built from, the
     * device reading that says whether any of this applies here, and the two
     * settings that can be moved from the dialog.
     *
     * <p>Below the rows sit the two things that can be set from here: the write itself, and the
     * automation that asks for it again on the next boot ("Autorun Writer"). Both are switches,
     * on the dialog whether or not Expert Mode is on, inert and labelled "(Expert)" until
     * it is, and inert and labelled "(no gate)" on firmware that never gated download mode - so a
     * control is visible before it is armed and says which kind of not-live it is. The writer's
     * thumb is the measured state of the byte, and it is the vault's answer rather than the request
     * that leaves it where it ends up. That is also why the row opens this dialog instead of
     * acting: nothing here changes Samsung's vault unless the owner has Expert Mode on, the
     * firmware has a gate to write behind, and a switch that says what it will do has been moved.
     *
     * <p>Nothing here answers with a toast. The rows a write can change are on the dialog, so
     * a popup at the bottom of the screen would only repeat what the dialog already says and cover
     * the switch that is about to be pressed again.
     *
     * <p>Everything above them describes this boot and nothing else. The byte is cleared at the
     * end of every boot, and the root that writes it is a page-cache patch a reboot erases, so an
     * answer from a finished boot is dropped rather than displayed - the alternative is a dialog
     * that says "Yes" about a device that has already forgotten it.
     */
    private void showRecoveryPopup() {
        D2Status.Result r = mOdin;
        if (r == null) {
            // The first press beat the background read. Reading here costs three
            // binder round trips on a press, which is the one moment that is free.
            r = D2Status.read(this);
            mOdin = r;
        }
        float md = getResources().getDisplayMetrics().density;
        final D2Status.Result shown = r;
        final SharedPreferences sp = d2Prefs();
        dropStaleVault(sp);
        final D2Writer.Vault vault = mVault;

        // One row for what the bootloader will answer a download-mode request with, instead of one
        // row per byte behind that answer. The bootloader weighs the whole record and the write
        // moves the authorisation byte inside it, so the verdict is the thing that can be acted on;
        // the byte the switch controls is already on the dialog as the thumb's position. Its value
        // cell is kept because a write has to repaint the dialog it was asked from rather than leave
        // it describing the vault as it was before the press.
        final android.widget.TextView[] verdictValue = new android.widget.TextView[1];

        android.widget.LinearLayout box = new android.widget.LinearLayout(this);
        box.setOrientation(android.widget.LinearLayout.VERTICAL);
        box.setPadding((int) (20 * md), (int) (8 * md), (int) (20 * md), (int) (8 * md));

        box.addView(odinRow(R.string.recovery_download, dlRecoveryLabel(shown, vault), verdictValue),
                odinRowLp(md));
        box.addView(odinSep(md), odinSepLp(md));
        box.addView(odinRow(R.string.recovery_lockscreen,
                getString(shown.lockscreen ? R.string.recovery_yes : R.string.recovery_no)), odinRowLp(md));
        box.addView(odinSep(md), odinSepLp(md));
        box.addView(odinRow(R.string.recovery_maintenance,
                getString(shown.maintenance ? R.string.recovery_on : R.string.recovery_off)), odinRowLp(md));
        box.addView(odinSep(md), odinSepLp(md));
        box.addView(odinRow(R.string.recovery_device,
                getString(shown.supported ? R.string.recovery_supported : R.string.recovery_unsupported)),
                odinRowLp(md));

        // Whether either switch below can be moved at all. Expert Mode arms them; the firmware has
        // to have something for them to do. A device whose firmware never gates download mode has
        // no byte to write and no boot to re-arm it for, so both are inert there - and the reason
        // they are inert is said on the row rather than left to a dimmer colour.
        final boolean writerLive = expertMode && shown.supported;

        // The write is a switch, which makes the thumb's position the state of the byte: right
        // means the vault answered at_command=1, measured on this boot. That is also why the answer
        // and not the request is what the switch is left showing - if the service refused, the thumb
        // slides back on its own and the verdict row above changes with it. Inert and labelled
        // "(Expert)" until Expert Mode is armed, inert and labelled "(no gate)" on firmware that
        // never gates download mode, never hidden: a control that only appears once the dangerous
        // setting is armed has to be hunted for again later.
        box.addView(odinSep(md), odinSepLp(md));
        final android.widget.Switch[] writeSw = new android.widget.Switch[1];
        final TextView[] writeName = new TextView[1];
        box.addView(odinToggleRow(switchName(R.string.recovery_writer, writerLive, shown.supported),
                vault != null && vault.ok && vault.atCommand == 1, writerLive,
                writeSw, writeName), odinRowLp(md));
        if (writerLive) {
            writeSw[0].setOnCheckedChangeListener((view, want) -> {
                // One attempt per flip, and the switch is inert while that attempt is in flight:
                // a root manager that is not answering must not be flippable into a loop of su
                // calls. Its answer is the only thing allowed to move the thumb again.
                writeSw[0].setEnabled(false);
                writeName[0].setText(want ? R.string.recovery_writing : R.string.recovery_clearing);
                writeDmcFlag(want, answered -> {
                    verdictValue[0].setText(dlRecoveryLabel(shown, answered));
                    writeName[0].setText(switchName(R.string.recovery_writer, writerLive, shown.supported));
                    // What the vault answered, not what was asked for. The firmware-that-does-not
                    // -gate path hands back the vault as it was, which before a read is no vault
                    // at all - in which case the honest position is off.
                    writeSw[0].setChecked(answered != null && answered.ok
                            && answered.atCommand == 1);
                    writeSw[0].setEnabled(writerLive);
                });
            });
        }

        // Under the write sits the one setting here meant to outlive a reboot: it asks for the same
        // write again on the next boot, which is the only boot where the byte can matter. Both
        // halves of this are per boot - the vendor clears the byte, the reboot erases the root - so
        // wanting it on has to be a step that runs after the exploit does. BootReceiver.armD2Vault
        // performs it; this row only sets the flag in the same device-protected prefs file, and the
        // switch that arms that run is the one that arms the autorun it depends on.
        //
        // A want the boot path would refuse is worse than a want never set, so this switch is inert
        // on firmware that never gates download mode as well as without Expert Mode: what it would
        // ask for is a write nothing on that device can perform. A want stored earlier is left in
        // prefs rather than quietly dropped - the security patch that decides this is only a proxy
        // for the firmware generation, and a proxy that turns out wrong should not have cost the
        // owner a setting they had to opt into in the first place.
        box.addView(odinSep(md), odinSepLp(md));
        final android.widget.Switch[] autoSw = new android.widget.Switch[1];
        // Where the re-arm will actually come from. The boot path is the Autorun switch, and
        // One UI withholds the boot broadcast from background apps whatever that switch says - on
        // the S25 that developed this feature it never arrived at all. Saying which of the two the
        // owner has costs one suffix on a row they are already reading, and saves them finding out
        // by rebooting.
        final boolean wantAuto = sp.getBoolean(PREF_D2_AUTO, false);
        String autoName = switchName(R.string.recovery_autorun_writer, writerLive, shown.supported);
        if (wantAuto && writerLive && !bootPathEnabled()) {
            autoName = getString(R.string.recovery_at_reroot, autoName);
        }
        box.addView(odinToggleRow(autoName,
                wantAuto, writerLive, autoSw, null), odinRowLp(md));
        autoSw[0].setOnCheckedChangeListener((view, checked) ->
                sp.edit().putBoolean(PREF_D2_AUTO, checked).apply());

        SheetDialog.show(this, getString(R.string.recovery), box,
                getString(R.string.ok), null, null);
    }

    /**
     * One row of the recovery dialog: label left, value right. The label takes
     * the secondary colour and the value the primary, so the half of the pair
     * that can only be read is the dimmer one and the answer is what the eye
     * lands on.
     */
    private android.widget.LinearLayout odinRow(int labelRes, String value) {
        return odinRow(labelRes, value, null);
    }

    /**
     * odinRow again, with the value cell handed back through slot[0]. The rows a write
     * can change need that: the answer has to be painted into the dialog that is already open,
     * not left describing the vault as it was before the press.
     */
    private android.widget.LinearLayout odinRow(int labelRes, String value,
                                                android.widget.TextView[] slot) {
        float md = getResources().getDisplayMetrics().density;
        android.widget.LinearLayout row = new android.widget.LinearLayout(this);
        row.setOrientation(android.widget.LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL | android.view.Gravity.START);
        row.setPadding(0, 0, 0, 0);
        row.setMinimumHeight((int) (46 * md));

        TextView name = new TextView(this);
        name.setText(labelRes);
        name.setTextColor(getColor(R.color.prime_text_secondary));
        name.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 15);
        row.addView(name, new android.widget.LinearLayout.LayoutParams(
                0, android.view.ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView state = new TextView(this);
        state.setText(value);
        state.setTextColor(getColor(R.color.prime_text_primary));
        state.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 15);
        row.addView(state, new android.widget.LinearLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT));
        if (slot != null) slot[0] = state;
        return row;
    }

    /**
     * A dialog row whose right-hand half is a switch instead of a word: the label asks
     * the question, the thumb answers it. The whole row is the touch target - the switch itself
     * is small next to a 46dp row, and rows have always taken a tap anywhere along them and
     * flipped the switch at their end.
     *
     * <p>{@code enabled} is Expert Mode. An inert switch is drawn dimmed with "(Expert)" on its
     * label instead of being left off the dialog, so the control is visible before it is armed.
     * The switch handles its own click, so the row has to route the tap to it; when the switch
     * is disabled that route ends at a performClick that refuses, which is the whole of the
     * gating - there is no second copy of the Expert Mode check to fall out of step.
     */
    private android.widget.LinearLayout odinToggleRow(String label, boolean checked,
                                                      boolean enabled,
                                                      android.widget.Switch[] switchSlot,
                                                      android.widget.TextView[] labelSlot) {
        float md = getResources().getDisplayMetrics().density;
        android.widget.LinearLayout row = new android.widget.LinearLayout(this);
        row.setOrientation(android.widget.LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL | android.view.Gravity.START);
        row.setPadding(0, 0, 0, 0);

        TextView name = new TextView(this);
        name.setText(label);
        // The same grey the label half of a value row is drawn in, dimmed further when the
        // switch cannot be moved: the row is still readable, it is just not live.
        name.setTextColor(getColor(enabled
                ? R.color.prime_text_secondary : R.color.prime_text_muted));
        name.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 15);
        row.addView(name, new android.widget.LinearLayout.LayoutParams(
                0, android.view.ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        android.widget.Switch sw = new android.widget.Switch(this);
        sw.setChecked(checked);
        sw.setEnabled(enabled);
        tintSwitch(sw);
        if (!enabled) sw.setAlpha(0.4f);
        row.addView(sw, new android.widget.LinearLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT));

        row.setOnClickListener(v -> sw.performClick());
        if (switchSlot != null) switchSlot[0] = sw;
        if (labelSlot != null) labelSlot[0] = name;
        return row;
    }

    /** The dialog's row height, so the two dialogs are cut from one cloth. */
    /** v3.0: rows wrap their content (min 46dp) — the old fixed 46dp
     *  height clipped multi-line values like the sensors list. */
    private static android.widget.LinearLayout.LayoutParams odinRowLp(float md) {
        return new android.widget.LinearLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    /** The hairline between two rows of the recovery dialog. */
    private android.view.View odinSep(float md) {
        android.view.View sep = new android.view.View(this);
        sep.setBackgroundColor(getColor(R.color.prime_hairline));
        return sep;
    }

    /** That hairline, inset 20dp from the dialog's edges exactly like the menu's. */
    private static android.widget.LinearLayout.LayoutParams odinSepLp(float md) {
        android.widget.LinearLayout.LayoutParams lp =
                new android.widget.LinearLayout.LayoutParams(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                        Math.max(1, (int) md));
        lp.setMargins((int) (20 * md), 0, (int) (20 * md), 0);
        return lp;
    }

    /**
     * The dialog's one verdict row: what the bootloader will answer a download-mode request with,
     * which is also what having recovery mode on or off amounts to for this firmware. Only the
     * vault's own three bytes can answer it - the bootloader weighs [lock, maintenance, at_command]
     * and refuses Odin on [1, 0, 0] - so the row says "Unknown" whenever they have not been read,
     * and the public-API reading has no part in the wording: it is missing the one byte that
     * decides the answer in both directions. A device whose firmware never gated download mode at
     * all gets that said out loud, because "Unknown" there would promise a reading that can never
     * arrive - and that is said ahead of any answer cached from earlier in the boot, so the dialog
     * cannot show a verdict for a firmware that has no gate able to produce one. The byte the
     * writer switch controls is not given a row of its own any more; its thumb is that byte, on the
     * same dialog.
     */
    private String dlRecoveryLabel(D2Status.Result est, D2Writer.Vault v) {
        if (!est.supported) return getString(R.string.recovery_not_gated);
        if (v != null && v.ok) {
            return getString(v.gated() ? R.string.recovery_blocked : R.string.recovery_allowed);
        }
        return getString(R.string.recovery_unknown);
    }

    /**
     * What a toggle row is called: bare when the switch can be moved, "(Expert)" when the arming
     * switch is off, "(no gate)" when this firmware has nothing for the switch to do. Two different
     * reasons for being inert should not offer the same excuse, and the difference between "not
     * armed yet" and "will never be live here" is the difference between coming back later and
     * coming back never.
     */
    private String switchName(int nameRes, boolean live, boolean supported) {
        String base = getString(nameRes);
        if (!supported) return getString(R.string.recovery_no_gate, base);
        return live ? base : getString(R.string.recovery_expert, base);
    }

    /** Failure presentation: left bar label "Failure", right label "Reboot",
     *  bars + labels red, run button greyed out like the Running/Rooted state.
     *  The button stays disabled because the vendor patch is page-cache only:
     *  retrying without rebooting would fail the same way. */
    private void setFailedState() {
        failedRun = true;
        binding.progress.setFailed(true);
        setSeg1(seg1);
        setSeg2(1f, R.string.progress_reboot, 0xFFE57373);
        binding.btnRun.setEnabled(false);
        binding.btnRun.setText(R.string.run_exploit);
        setBtnRunIcon(R.drawable.ic_play);
        setRunButtonStyle(false);
        setStatus(false, false);
        binding.statusSub.setText(R.string.home_diagnosis_failed);
        binding.telemetrySu.setText(R.string.progress_no_su);
        updateLifecycle(seg1 >= 1f, false);
        updateHeroState();
        stopStatusPulse();
        refreshRebootChip();
    }

    /**
     * The hook is in, the payload ran, and no su binary turned up. The bar is allowed to say the two
     * stages went differently, so it does: the patch stage really did reach 100% - winning the
     * /dev/df mutex is the proof of that - while the stage that brings root up never arrived.
     *
     * <p>The white pill no longer offers a second run: that mutex is
     * one-shot (see RootState), so a second run has nothing left to do
     * but poll until it times out. What the pill offers instead is
     * Reboot — the way back. Nothing here calls the device broken,
     * either - a manager that binds su outside {@code D2Writer.SU_PATHS}
     * reads exactly the same from here, and "reboot" is the right advice
     * for that device too.
     */
    private void setHookedNoRootState() {
        failedRun = true;
        binding.progress.setFailed(false);
        setSeg1(1f);
        setSeg2(1f, R.string.progress_no_su, 0xFFE57373);
        // v2.2.0: the patch landed, so the white pill offers Reboot (the
        // one-shot mutex makes a second run this boot pointless, but a
        // reboot is exactly the way back). The old comment below still
        // holds for a second RUN — the pill no longer offers one.
        // v5.0: the pill is a locked status ("Patch Landed") — the
        // one-shot mutex makes a second run pointless, and Reboot now
        // lives in Tools + the Home quick chip.
        binding.btnRun.setEnabled(false);
        binding.btnRun.setText(R.string.patch_landed);
        setBtnRunIcon(R.drawable.ic_bolt);
        setRunButtonStyle(false);
        setStatus(false, false);
        binding.statusSub.setText(R.string.home_diagnosis_hooked);
        binding.telemetrySu.setText(R.string.progress_no_su);
        updateLifecycle(true, false);
        updateHeroState();
        stopStatusPulse();
        refreshRebootChip();
    }

    /** The status card's two states. Rooted: gold dot, "Rooted", verified chip,
     *  and the "Open root manager" button. Anything else: muted dot, "Not
     *  rooted", no chip, no manager button. */
    private void setStatus(boolean rooted, boolean verified) {
        binding.statusDot.setBackgroundTintList(ColorStateList.valueOf(getColor(
                rooted ? R.color.prime_success : R.color.prime_text_muted)));
        binding.statusTitle.setText(rooted ? R.string.status_rooted : R.string.status_not_rooted);
        // v5.1: the hero state pill (verifiedChip slot) is owned by
        // applyHeroVisualState now — Patch Landed / Root Active — not here.
        // v1.0.0 FINAL: the full-width "Open root manager" button is
        // DELETED — the hero action row's "Open <Manager>" is the only
        // manager button. Nothing to show/hide here any more.
        updateHeaderStatus();
    }

    private void setRootedState(boolean rooted) {
        runArmed = false;
        // Not rooted does not mean runnable: the manager still has to be picked
        // and a failed run locks the button until reboot.
        // v5.0: rooted is a status, not a Reboot action — the pill reads
        // "✓ Root Active" and tapping it opens the manager; Reboot lives
        // in Tools + the Home quick chip (refreshRebootChip).
        boolean ok = rooted || (!rooted && canRun());
        binding.btnRun.setEnabled(ok);
        binding.btnRun.setText(rooted ? R.string.root_active : R.string.run_exploit);
        setBtnRunIcon(rooted ? R.drawable.ic_bolt : R.drawable.ic_play);
        setRunButtonStyle(ok);
        setStatus(rooted, rooted);
        if (rooted) {
            binding.statusSub.setText(R.string.home_diagnosis_rooted);
            binding.telemetrySu.setText(R.string.progress_verified);
            updateLifecycle(true, true);
            startStatusPulse();
        } else if (!failedRun && !RootState.hooked()) {
            binding.statusSub.setText(suManagerPkg == null
                    ? R.string.home_diagnosis_no_manager
                    : R.string.home_diagnosis_not_rooted);
            binding.telemetrySu.setText(R.string.progress_no_su);
            updateLifecycle(false, false);
            stopStatusPulse();
        }
        updateHeroState();
        refreshRebootChip();
    }

    /** Opens the SU manager that is actually selected - pre-3.2 this walked a
     *  hardcoded package list that no longer matches reality. */
    /** v5.1: true when the manager actually launched. */
    private boolean openKsu() {
        if (suManagerPkg == null) {
            // Nothing to say: the manager button only shows once a manager is
            // picked, so getting here is a no-op rather than an error.
            return false;
        }
        Intent launch = getPackageManager().getLaunchIntentForPackage(suManagerPkg);
        if (launch == null) {
            Log.i(TAG, "no launch intent for " + suManagerPkg);
            return false;
        }
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(launch);
        return true;
    }

    /** Saves the current log to Downloads and opens the Downloads screen. */
    private void shareLog() {
        String log = logBuffer.length() > 0 ? logBuffer.toString() : readLastLog();
        if (log.trim().isEmpty()) {
            return;
        }
        try {
            ContentValues values = new ContentValues();
            values.put(MediaStore.Downloads.DISPLAY_NAME, "primerroot_log.txt");
            values.put(MediaStore.Downloads.MIME_TYPE, "text/plain");
            Uri uri = getContentResolver().insert(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
            if (uri != null) {
                try (java.io.OutputStream out = getContentResolver().openOutputStream(uri)) {
                    out.write(log.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "save log failed", e);
        }
        try {
            startActivity(new Intent(android.app.DownloadManager.ACTION_VIEW_DOWNLOADS));
        } catch (Exception e) {
            Log.e(TAG, "open downloads failed", e);
        }
    }

    private void runExploit() {
        // bootstrap.c reads soft_reboot straight out of the DE prefs, so mirror
        // the Autorun card's choice into the key it reads right before launch.
        SharedPreferences sp = mDeCtx.getSharedPreferences("primerroot", MODE_PRIVATE);
        boolean autoSoftReboot = sp.getBoolean("auto_soft_reboot", false);
        sp.edit().putBoolean("soft_reboot", autoSoftReboot).apply();
        lastFailReason = null;
        // 0 ok, 1 ksud/bootstrap error, 2 poll timeout or bad setup, 3 failed to patch files
        // (see exp.c markers[]). Hoisted out of the try because the button in the finally block has to
        // weigh this verdict against what the boot itself can prove.
        int rc = 2;
        try {
            rc = ExploitRunner.run(mDeCtx, this);
            if (rc != 0) {
                String why = lastFailReason != null ? lastFailReason
                        : rc == 1 ? "ksud nonzero exit"
                        : rc == 2 ? "check logcat & dmesg"
                        : "failed to patch files";
                report("\n=== exploit failed: " + why + " ===\n");
            }
            mDeCtx.getSharedPreferences("primerroot", MODE_PRIVATE)
                    .edit().putBoolean("last_run_success", rc == 0).apply();
        } catch (Exception e) {
            Log.e(TAG, "exploit exception", e);
            report("\nexception: " + e + "\n");
        } finally {
            // What the run was told (runRc) and what this boot can prove (RootState) are different
            // evidence, and the button has to weigh both: rc 0 is the only thing showing that ksud
            // reported success, while /dev/df on its own shows only that the hook won its mutex.
            final int runRc = rc;
            mMain.post(() -> {
                running = false;
                stopRunLabelTicker();
                stopRunClock();
                boolean rooted = runRc == 0 || RootState.state() == RootState.State.ROOTED;
                if (rooted) {
                    setRootedState(true);
                    setSeg2(1f, R.string.progress_verified, 0xFFFFFFFF);
                    onRootSuccess();
                } else if (RootState.hooked()) {
                    // The hook is in and the payload ran; whatever stopped the chain sits downstream
                    // of the mutex - which is also why the button asks for a reboot instead of offering
                    // a second tap that could only poll.
                    setHookedNoRootState();
                    report("the hook fired but no su appeared: a second run this boot cannot work,\n"
                            + "the shellcode's mutex is already taken. Reboot to try again.\n");
                } else {
                    setFailedState();
                    setRootedState(false);
                }
                if (!rooted) {
                    activityStep = 0;
                    updateLogStepper(0);
                }
                updateLogVisibility();
                // The root this screen just put there is the fastest chance there is to read the
                // vault behind it, and the download-mode verdict is that read. The root watch sees
                // the same transition a beat later; asking now is what keeps the dot from
                // describing a boot that ended minutes ago.
                if (rooted) mExec.execute(MainActivity.this::refreshRecovery);
            });
        }
    }

    private void openUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            Log.i(TAG, "no browser for " + url);
        }
    }

}
