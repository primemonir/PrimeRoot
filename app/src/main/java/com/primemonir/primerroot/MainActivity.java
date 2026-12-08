package com.primemonir.primerroot;

import android.app.Activity;
import android.app.AlertDialog;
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
    private boolean advancedLog;
    private boolean expertMode;
    private String exploitPhase = "";
    private int cleanupSteps;
    private float seg1;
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
            binding.scroll.post(() -> binding.scroll.fullScroll(View.FOCUS_DOWN));
        });
    }

    private void appendLog(String line) {
        binding.logText.append(styleLogLine(line));
        binding.logText.append("\n");
        logBuffer.append(line).append('\n');
        saveLog();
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
                setSeg1(0.05f);
                break;
            case "=== exploit (patching files) ===":
                exploitPhase = "exploit";
                setSeg1(0.15f);
                break;
            case "=== init  ===":
                // The run bar is nearly done; the verification bar stays EMPTY until the
                // module is actually in and the exploit bar has read 100%.
                exploitPhase = "init";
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
        }
        if (exploitPhase.equals("cleanup") && t.startsWith("restoring")) {
            cleanupSteps++;
        }
    }

    private void setSeg1(float p) {
        seg1 = p;
        binding.progress.setSeg1(p, getString(R.string.progress_percent, Math.round(p * 100)));
    }

    private void setSeg2(float p, int labelRes, int color) {
        binding.progress.setSeg2(p, labelRes, color);
    }

    /** Turn the advanced log on or off from anywhere - the switch, or the
     *  saved setting at startup. */
    private void setAdvancedLog(boolean on) {
        advancedLog = on;
        binding.switchAdvancedLog.setChecked(on);
        createDeviceProtectedStorageContext()
                .getSharedPreferences("primerroot", MODE_PRIVATE)
                .edit().putBoolean("advanced_log", on).apply();
        updateLogVisibility();
    }

    /** Visibility of the log card, composed from the advanced-log setting and
     *  whether any run data exists. During a run the log shows only when the
     *  advanced log is on; once a run has finished, the finished log (and its
     *  share button) is always reachable, switch or not — a finished run can
     *  always be saved. */
    private void updateLogVisibility() {
        boolean hasRun = logBuffer.length() > 0
                || (lastLogFile != null && lastLogFile.exists());
        boolean show = hasRun && (advancedLog || !running);
        fadeLog(show);
        // Share button: any FINISHED run, advanced log on or off. Hidden while
        // a run is in flight (the log is being written) and shown for a saved
        // log from a previous boot, which is finished by definition.
        setShareButtonVisible(hasRun && !running);
    }

    /** Ease the log card in or away. It moves on one alpha, and a log that is
     *  fading out only leaves the layout once there is nothing left of it to
     *  see. */
    private void fadeLog(boolean show) {
        final View box = binding.logCard;
        boolean visible = box.getVisibility() == View.VISIBLE;
        float target = show ? 1f : 0f;
        if (visible == show && box.getAlpha() == target) return;
        box.animate().cancel();
        if (show) box.setVisibility(View.VISIBLE);
        box.animate().alpha(target).setDuration(LOG_FADE_MS)
                .withEndAction(() -> {
                    if (box.getAlpha() <= 0f) box.setVisibility(View.GONE);
                })
                .start();
    }

    private static final long LOG_FADE_MS = 180L;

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

    private CharSequence styleLogLine(String line) {
        SpannableString ss = new SpannableString(line);
        if (isHeader(line)) {
            ss.setSpan(new StyleSpan(Typeface.BOLD), 0, ss.length(), 0);
            ss.setSpan(new RelativeSizeSpan(1.3f), 0, ss.length(), 0);
            ss.setSpan(new ForegroundColorSpan(0xFFFFFFFF), 0, ss.length(), 0);
        } else {
            ss.setSpan(new ForegroundColorSpan(0xFFB3B3B3), 0, ss.length(), 0);
        }
        return ss;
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
        mDeCtx = createDeviceProtectedStorageContext();
        currentThemeMode = ThemeManager.getThemeMode(this);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Log.i(TAG, "version " + BuildConfig.VERSION_NAME);

        // Header: version chip, and the settings gear.
        binding.versionChip.setText(
                getString(R.string.version_format, BuildConfig.VERSION_NAME));
        binding.versionChip.setOnClickListener(v -> {
            if (updateAvailable) openUrl("https://github.com/primemonir/PrimeRoot/releases");
        });
        binding.btnSettings.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            startActivity(new Intent(this, SettingsActivity.class));
        });
        binding.footer.setText(getString(R.string.version_format, BuildConfig.VERSION_NAME)
                + " — Temporary root by Prime Monir.\nBuilt on DirtyFrag (GPL-2.0). "
                + "Root lasts until reboot.");

        // Update check: when GitHub has a newer release, the version chip
        // turns gold and reads "Update available"; tapping it opens the
        // releases page. No newer release, no change — the header stays plain.
        mExec.execute(this::checkForAppUpdate);

        // Recovery / download mode: the row in the Options card. Tapping it
        // opens the dialog of facts behind the dot — the verdict the
        // bootloader will reach for a download-mode request, and the readings
        // that verdict is built from. See showRecoveryPopup.
        binding.rowRecovery.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            showRecoveryPopup();
        });
        mExec.execute(this::refreshRecovery);

        // SU Manager: upstream 3.2 deleted the bundled assets/ksud, so the
        // exploit stages libksud.so out of the chosen manager's
        // nativeLibraryDir and refuses to run without one. Only apps that
        // actually ship that library are offered.
        loadSuManagerPref();
        binding.rowSuManager.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            showSuManagerPopup();
        });
        binding.btnManager.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            showSuManagerPopup();
        });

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
            btn.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            applyModuleState(on);
        });

        // Autorun (BootReceiver component) and Auto reboot (soft_reboot pref).
        // Both are gated by Expert Mode, which lives in Settings now.
        ComponentName bootReceiver = new ComponentName(this, BootReceiver.class);
        int state = getPackageManager().getComponentEnabledSetting(bootReceiver);
        boolean bootEnabled = state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED;
        binding.switchAutorun.setChecked(bootEnabled);
        binding.switchAutorun.setOnCheckedChangeListener((btn, checked) -> {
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
        binding.switchAutoReboot.setOnCheckedChangeListener((btn, checked) ->
            createDeviceProtectedStorageContext()
                    .getSharedPreferences("primerroot", MODE_PRIVATE)
                    .edit().putBoolean("auto_soft_reboot", checked).apply());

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

        // Advanced log toggle: full log vs. simple status (progress bar only).
        advancedLog = createDeviceProtectedStorageContext()
                .getSharedPreferences("primerroot", MODE_PRIVATE)
                .getBoolean("advanced_log", false);
        binding.switchAdvancedLog.setChecked(advancedLog);
        binding.switchAdvancedLog.setOnCheckedChangeListener(
                (btn, checked) -> setAdvancedLog(checked));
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
            binding.progress.setSeg1(1f, getString(R.string.progress_percent, 100));
            binding.progress.setSeg2(1f, R.string.progress_no_su, 0xFFE57373);
        } else if (rootedNow || lastSuccess) {
            binding.progress.setSeg1(1f, getString(R.string.progress_percent, 100));
            binding.progress.setSeg2(1f, R.string.progress_verified, 0xFFFFFFFF);
        } else if (lastFailed) {
            setFailedState();
        }

        binding.btnRun.setOnClickListener(v -> {
            if (running) return;
            // Two-tap confirmation: first tap arms ("Are you sure"), second runs.
            if (!runArmed) {
                runArmed = true;
                v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                binding.btnRun.setText(R.string.run_confirm);
                return;
            }
            runArmed = false;
            v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            running = true;
            binding.btnRun.setEnabled(false);
            binding.btnRun.setText(R.string.running);
            setRunButtonStyle(false);
            binding.logText.setText("");
            logBuffer.setLength(0);
            if (lastLogFile.exists()) lastLogFile.delete();
            createDeviceProtectedStorageContext()
                    .getSharedPreferences("primerroot", MODE_PRIVATE)
                    .edit().putBoolean("last_run_success", false).apply();
            appendLog(LOG_HEADER);
            binding.progress.reset();
            updateLogVisibility();
            mExec.execute(this::runExploit);
        });

        binding.btnOpenManager.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            openKsu();
        });

        // Subtle push-in + keyboard-tap haptic on the run button.
        binding.btnRun.setOnTouchListener((v, ev) -> {
            switch (ev.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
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

        binding.btnShareLog.setOnClickListener(v -> shareLog());

        // Run stays locked until an SU manager is selected (and, after a failed
        // run, until the device has been rebooted).
        updateRunButton();
    }

    /** Expert mode off: the autorun rows are inaccessible - greyed text and
     *  disabled toggles, titles suffixed with (Expert). */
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
    }

    /** Re-read the SU manager selection when returning to the app: the user may
     *  have installed or uninstalled a manager while we were in the background,
     *  and the Run button has to reflect that immediately. A theme change in
     *  Settings recreates the activity; a wallpaper change just redraws. */
    @Override
    protected void onResume() {
        super.onResume();
        if (!ThemeManager.getThemeMode(this).equals(currentThemeMode)) {
            recreate();
            return;
        }
        binding.wallpaper.refresh();
        expertMode = createDeviceProtectedStorageContext()
                .getSharedPreferences("primerroot", MODE_PRIVATE)
                .getBoolean("expert_mode", false);
        applyExpertMode();
        loadSuManagerPref();
        updateRunButton();
        startRootWatch();
    }

    @Override
    protected void onPause() {
        stopRootWatch();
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
        binding.managerState.setText(suManagerPkg == null
                ? getString(R.string.su_manager_required)
                : getString(R.string.su_manager_selected, suManagerLabel, suManagerPkg));
        binding.managerState.setTextColor(getColor(suManagerPkg == null
                ? R.color.prime_danger : R.color.prime_text_secondary));
    }

    /** The manager picker, as a dialog: one row per app that ships libksud.so,
     *  label over package name, a gold dot on the selected one. */
    private void showSuManagerPopup() {
        float md = getResources().getDisplayMetrics().density;
        List<SuManagerEntry> apps = scanSuManagers();

        android.widget.LinearLayout box = new android.widget.LinearLayout(this);
        box.setOrientation(android.widget.LinearLayout.VERTICAL);
        box.setPadding((int) (20 * md), (int) (12 * md), (int) (20 * md), (int) (12 * md));

        if (apps.isEmpty()) {
            TextView none = new TextView(this);
            none.setText(R.string.su_manager_not_found);
            none.setTextColor(getColor(R.color.prime_text_muted));
            none.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 15);
            none.setPadding(0, (int) (12 * md), 0, (int) (12 * md));
            box.addView(none);
        }

        final AlertDialog[] dlgRef = {null};
        for (SuManagerEntry e : apps) {
            android.widget.LinearLayout col = new android.widget.LinearLayout(this);
            col.setOrientation(android.widget.LinearLayout.VERTICAL);
            col.setGravity(android.view.Gravity.CENTER_VERTICAL | android.view.Gravity.START);
            col.setBackgroundResource(android.R.drawable.list_selector_background);
            col.setPadding(0, (int) (8 * md), 0, (int) (8 * md));

            android.widget.LinearLayout line = new android.widget.LinearLayout(this);
            line.setOrientation(android.widget.LinearLayout.HORIZONTAL);
            line.setGravity(android.view.Gravity.CENTER_VERTICAL | android.view.Gravity.START);
            TextView t = new TextView(this);
            t.setText(e.label);
            t.setTextColor(getColor(R.color.prime_text_primary));
            t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 15);
            line.addView(t, new android.widget.LinearLayout.LayoutParams(
                    0, android.view.ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            if (e.packageName.equals(suManagerPkg)) {
                android.view.View dot = new android.view.View(this);
                dot.setBackgroundResource(R.drawable.bg_dot);
                dot.setBackgroundTintList(ColorStateList.valueOf(getColor(R.color.prime_gold)));
                android.widget.LinearLayout.LayoutParams dotLp =
                        new android.widget.LinearLayout.LayoutParams(
                                (int) (8 * md), (int) (8 * md));
                dotLp.setMargins((int) (8 * md), 0, 0, 0);
                line.addView(dot, dotLp);
            }
            col.addView(line, new android.widget.LinearLayout.LayoutParams(
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    android.view.ViewGroup.LayoutParams.WRAP_CONTENT));

            TextView sub = new TextView(this);
            sub.setText(e.packageName);
            sub.setTextColor(getColor(R.color.prime_text_muted));
            sub.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 12);
            col.addView(sub);

            col.setOnClickListener(v2 -> {
                v2.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                selectSuManager(e);
                if (dlgRef[0] != null) dlgRef[0].dismiss();
            });
            box.addView(col, new android.widget.LinearLayout.LayoutParams(
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    android.view.ViewGroup.LayoutParams.WRAP_CONTENT));
        }

        AlertDialog dlg = new AlertDialog.Builder(this, R.style.Theme_PrimeRoot_Dialog)
                .setTitle(R.string.manager_picker_title)
                .setView(box)
                .create();
        dlgRef[0] = dlg;
        dlg.show();
    }

    /** Writes the DE pref that bootstrap.c reads as su_manager, then unlocks Run. */
    private void selectSuManager(SuManagerEntry e) {
        mDeCtx.getSharedPreferences("primerroot", MODE_PRIVATE)
                .edit().putString("su_manager", e.packageName).apply();
        suManagerPkg = e.packageName;
        suManagerLabel = e.label;
        binding.managerState.setText(getString(R.string.su_manager_selected, e.label, e.packageName));
        binding.managerState.setTextColor(getColor(R.color.prime_text_secondary));
        updateRunButton();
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
        setRunButtonStyle(ok);
    }

    /** The Run button's two looks. Enabled: gold fill, ink text. Disabled:
     *  quiet surface, muted text. */
    private void setRunButtonStyle(boolean enabled) {
        if (enabled) {
            binding.btnRun.setTextColor(getColor(R.color.prime_ink));
            binding.btnRun.setBackgroundTintList(
                    ColorStateList.valueOf(getColor(R.color.prime_gold)));
            binding.btnRun.setStrokeColor(
                    ColorStateList.valueOf(getColor(R.color.prime_gold)));
        } else {
            binding.btnRun.setTextColor(getColor(R.color.prime_text_muted));
            binding.btnRun.setBackgroundTintList(
                    ColorStateList.valueOf(getColor(R.color.prime_surface2)));
            binding.btnRun.setStrokeColor(
                    ColorStateList.valueOf(getColor(R.color.prime_hairline)));
        }
    }

    /** The update chip: gold text, and tapping it opens the releases page. */
    private void showUpdateAvailable() {
        if (updateAvailable) return;
        updateAvailable = true;
        binding.versionChip.setText(R.string.update);
        binding.versionChip.setTextColor(getColor(R.color.prime_gold_deep));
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
        final int amber = getColor(R.color.prime_gold);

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
        binding.recoveryDot.setBackgroundTintList(ColorStateList.valueOf(dot));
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

        new AlertDialog.Builder(this, R.style.Theme_PrimeRoot_Dialog)
                .setTitle(R.string.recovery)
                .setView(box)
                .setPositiveButton(R.string.ok, null)
                .show();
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
        sw.setThumbTintList(getColorStateList(R.color.switch_thumb));
        sw.setTrackTintList(getColorStateList(R.color.switch_track));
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
    private static android.widget.LinearLayout.LayoutParams odinRowLp(float md) {
        return new android.widget.LinearLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT, (int) (46 * md));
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
        binding.progress.setSeg1(seg1, getString(R.string.progress_failure));
        binding.progress.setSeg2(1f, R.string.progress_reboot, 0xFFE57373);
        binding.btnRun.setEnabled(false);
        binding.btnRun.setText(R.string.run_exploit);
        setRunButtonStyle(false);
        setStatus(false, false);
        binding.statusSub.setText("The exploit failed. Reboot and try again.");
    }

    /**
     * The hook is in, the payload ran, and no su binary turned up. The bar is allowed to say the two
     * stages went differently, so it does: the patch stage really did reach 100% - winning the
     * /dev/df mutex is the proof of that - while the stage that brings root up never arrived.
     *
     * <p>The button stays locked for the rest of the boot and {@code failedRun} records it: not as a
     * penalty for a run that went wrong, but because that mutex is one-shot (see RootState), so a
     * second run has nothing left to do but poll until it times out. Nothing here calls the device
     * broken, either - a manager that binds su outside {@code D2Writer.SU_PATHS} reads exactly the
     * same from here, and "reboot" is the right advice for that device too.
     */
    private void setHookedNoRootState() {
        failedRun = true;
        binding.progress.setFailed(false);
        binding.progress.setSeg1(1f, getString(R.string.progress_percent, 100));
        binding.progress.setSeg2(1f, R.string.progress_no_su, 0xFFE57373);
        binding.btnRun.setEnabled(false);
        binding.btnRun.setText(R.string.progress_reboot);
        setRunButtonStyle(false);
        setStatus(false, false);
        binding.statusSub.setText(
                "The patch landed but no root appeared. Reboot and try again.");
    }

    /** The status card's two states. Rooted: gold dot, "Rooted", verified chip,
     *  and the "Open root manager" button. Anything else: muted dot, "Not
     *  rooted", no chip, no manager button. */
    private void setStatus(boolean rooted, boolean verified) {
        binding.statusDot.setBackgroundTintList(ColorStateList.valueOf(getColor(
                rooted ? R.color.prime_success : R.color.prime_text_muted)));
        binding.statusTitle.setText(rooted ? R.string.status_rooted : R.string.status_not_rooted);
        binding.verifiedChip.setVisibility(verified ? View.VISIBLE : View.GONE);
        binding.btnOpenManager.setVisibility(rooted ? View.VISIBLE : View.GONE);
    }

    private void setRootedState(boolean rooted) {
        runArmed = false;
        // Not rooted does not mean runnable: the manager still has to be picked
        // and a failed run locks the button until reboot.
        boolean ok = !rooted && canRun();
        binding.btnRun.setEnabled(ok);
        binding.btnRun.setText(rooted ? R.string.rooted : R.string.run_exploit);
        setRunButtonStyle(ok);
        setStatus(rooted, rooted);
        if (rooted) {
            binding.statusSub.setText(R.string.status_sub_rooted);
        } else if (!failedRun && !RootState.hooked()) {
            binding.statusSub.setText(R.string.status_sub_not_rooted);
        }
    }

    /** Opens the SU manager that is actually selected - pre-3.2 this walked a
     *  hardcoded package list that no longer matches reality. */
    private void openKsu() {
        if (suManagerPkg == null) {
            // Nothing to say: the manager button only shows once a manager is
            // picked, so getting here is a no-op rather than an error.
            return;
        }
        Intent launch = getPackageManager().getLaunchIntentForPackage(suManagerPkg);
        if (launch == null) {
            Log.i(TAG, "no launch intent for " + suManagerPkg);
            return;
        }
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(launch);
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
                boolean rooted = runRc == 0 || RootState.state() == RootState.State.ROOTED;
                if (rooted) {
                    setRootedState(true);
                    binding.progress.setSeg2(1f, R.string.progress_verified, 0xFFFFFFFF);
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
