# PrimeRoot v2.0 APEX — Phase 0 Audit (read-only forensics)

Date: 2026-12-08. Base: `primemonir/PrimeRoot` @ `28cbb09` ("PrimeRoot 1.0.0").
Method: read-only inspection (repo tree, Gradle, workflow, manifest, Java, resources).
No code was executed, built, or modified for this audit.

## 1. Exact stack (detected, not assumed)

- **Native Android, Java + XML layouts + framework widgets only.**
  No Kotlin, no Jetpack Compose, no Material library, no androidx at all.
  `app/build.gradle.kts` declares **zero dependencies** ("Deliberately empty").
- **Custom views (the whole UI kit):** `PillButton`, `TwoStepProgressView`,
  `WallpaperView` — all in `com.primemonir.primerroot`.
- **Hand-written view binding:** `ActivityMainBinding.java` (no viewbinding
  feature, `viewBinding = false`, `buildConfig = true`).
- **Activities:** `MainActivity` (single scrolling column) + `SettingsActivity`.
  No fragments, no Navigation component, no ViewModel, no LiveData/Flow.
  All state lives in `MainActivity` fields + `SharedPreferences`.
- **Theme:** `ThemeManager` — Light / Dark / System via `uiMode` override in
  `attachBaseContext` + activity `recreate()`. UI prefs live in a separate
  credential-protected file (`primerroot_ui`), NOT the device-protected
  `primerroot` file the exploit reads. `ScaleFix` locks font scale / zoom.
- **Wallpaper:** `WallpaperView` + `ThemeManager` modes `none / grid / rings / dots`.
- **Build:** AGP 9.4.0, Gradle 9.7.1, JDK 21, `compileSdk = 36`,
  `minSdk = 31`, `targetSdk = 36`, `versionCode = 1`, `versionName = "1.0.0"`,
  `arm64-v8a` only, R8 `minifyEnabled + shrinkResources`, signing with
  `app/keystore.jks` (alias `primerroot`, password `primerroot`, gitignored).
  Output file is always `primerroot.apk`. `lint.checkReleaseBuilds = false`.
  `externalNativeBuild` via `app/src/main/jni/CMakeLists.txt`.
- **CI (`.github/workflows/build.yml`):** triggers on push to `master`/`main`,
  tags `v*`, PRs to `master`/`main`, and `workflow_dispatch`.
  Jobs: `ko-select-tests` (cc test of `tests/ko_select_test.c`),
  `build-lkms` (8× matrix: android12-5.10, android13-5.10, android13-5.15,
  android14-5.15, android14-6.1, android15-6.6, android16-6.12, android17-6.18,
  DDK containers), `build-primerroot` (needs `build-lkms`; KEYSTORE secret or
  throwaway keystore; `./gradlew :app:assembleRelease`, `assembleDebug` on PR;
  artifact name `PrimeRoot`, path `primerroot.apk`; tag pushes create a
  GitHub Release from the matching `CHANGELOG.md` section).
  **Branch that triggers APK builds: `master` (and `main`).**
- **Manifest:** `MainActivity` launcher, portrait; `SettingsActivity`;
  `BootReceiver` (disabled, directBootAware). Permissions: `INTERNET`,
  `RECEIVE_BOOT_COMPLETED`, `WAKE_LOCK`, `QUERY_ALL_PACKAGES`.
- **Fonts (bundled, real TTFs):** Manrope VF, Fraunces VF, JetBrains Mono
  (`res/font/`). **Plus Jakarta Sans is NOT bundled** — the v2 build must
  either download it (curl works through the proxy; Gradle cannot) or keep
  Manrope as the UI font (documented substitution). Noto Sans Bengali is NOT
  bundled; Bengali falls back to system fonts.
- **v1.0 palette (for reference):** light is warm paper `#F7F5F0`, gold
  `#C9A227`, ink `#0E1B2E`; dark paper `#0B1524`, surface `#16233A`,
  gold_deep `#D4AF37`. v2 replaces the light side with cool porcelain
  `#F3F5F9` and adopts Champagne Gold `#D4AF37` as the accent (deliberate
  brand shift per the prompt; see design notes).
- **Local toolchain (VM, reusable):** Temurin JDK 17+21, Android SDK platform
  36, build-tools 35+36, NDK r27c+r28c, Gradle 9.7.1, curl-populated local
  Maven repo `~/workspace/gradle-local-repo` wired via
  `~/.gradle/init.d/local-repo.init.gradle.kts`. Java HTTP cannot tunnel the
  egress proxy — Gradle cannot download deps directly; CI is unaffected.

## 2. UI surface today (what v2 replaces)

`MainActivity` is one `ScrollView` column: header (mark + wordmark +
version chip + settings gear), status card (dot, title, sub, verified chip),
two-step progress view, Run button + Open-Manager button, setup card (SU
manager row), options card (modules switch, autorun, auto reboot, advanced
log, recovery row), log card (log text + share), footer. `SettingsActivity`
holds theme segmented control, wallpaper segmented control, expert-mode
switch, and About links.

### Binding IDs the v2 rework must rebind (`ActivityMainBinding`)
`root, wallpaper, scroll, mark, wordmark, versionChip, btnSettings,
statusCard, statusDot, statusTitle, statusSub, verifiedChip, progress,
btnRun, btnOpenManager, setupCard, rowSuManager, managerState, btnManager,
optionsCard, modulesSubtitle, switchModules, rowAutorun, tvAutorunTitle,
tvAutorunDesc, switchAutorun, rowAutoReboot, tvRebootTitle, tvRebootDesc,
switchAutoReboot, switchAdvancedLog, rowRecovery, recoveryDot, recoveryState,
logCard, btnShareLog, logText, footer`.

### State & callbacks the new pages must rebind to (unchanged behaviour)
- `IReporter.report(String)` → `driveProgress()` (seg1 exploit / seg2
  verification, strictly linear) + `appendLog()` (filtered, styled) →
  `logBuffer` + `last_run.log` in DE `filesDir` (boot-count invalidated).
  Log header is `SYSTEM`; headers render bold/white, body dimmed.
- `RootState.state()` → `ROOTED / HOOKED_NO_ROOT / other`; 2s root watch
  (`D2Writer.suPresent()`); `setRootedState / setHookedNoRootState /
  setFailedState / updateRunButton / canRun` (run needs a manager selected,
  no failed-run lock, no hook yet).
- SU manager: `scanSuManagers()` (apps shipping `libksud.so`) +
  `su_manager` DE pref; picker dialog; `selectSuManager()`.
- Modules: `disable_modules` DE pref (bootstrap.c reads it); Autorun =
  `BootReceiver` component enable; Auto reboot = `auto_soft_reboot` DE pref;
  both gated by `expert_mode` DE pref.
- Advanced log: `advanced_log` DE pref; `updateLogVisibility()` (finished
  log always reachable; share button only for finished runs).
- Recovery: `refreshRecovery()` → `D2Status.read()` + `D2Writer` vault;
  `applyRecoveryDot()`; `showRecoveryPopup()`.
- Update check: GitHub releases API; version chip turns gold on newer tag.
- `checkForAppUpdate`, `openKsu()`, `shareLog()`, `saveLog()`.

## 3. FROZEN — backend / core / system files (DO NOT MODIFY)

- `app/src/main/java/com/primemonir/primerroot/ExploitRunner.java`
- `app/src/main/java/com/primemonir/primerroot/BootReceiver.java`
- `app/src/main/java/com/primemonir/primerroot/RootState.java`
- `app/src/main/java/com/primemonir/primerroot/D2Status.java`
- `app/src/main/java/com/primemonir/primerroot/D2Writer.java`
- `app/src/main/java/com/primemonir/primerroot/d2/Diagnostics.java`
- `app/src/main/java/com/primemonir/primerroot/d2/DmcRecord.java`
- `app/src/main/java/com/primemonir/primerroot/d2/Harness.java`
- `app/src/main/java/com/primemonir/primerroot/IReporter.java`
- `app/src/main/jni/**` (all C, `CMakeLists.txt`, `ko/*.ko`, `ko_select.h`,
  `libcxx.S`, `splicehelper.c`, `exp.c`, `bootstrap.c`, `d2_launch.c`,
  `elf_parser.c`, `aes256.h`, `include.inc`)
- `lkm/**` (`dfroot.c`, `Makefile`)
- `d2/**` (`build.sh`, `run.sh`), `docs/d2-download-mode-writer.md`
- `tests/ko_select_test.c`, `tools/d2-probe.sh`, `Makefile`
- `app/src/main/AndroidManifest.xml` (package ID, permissions, components)
- `app/build.gradle.kts` signing config (keystore alias/password/file);
  **version bump to `2.0.0` / `versionCode 2` is release metadata, not a
  signing change, and is the only allowed edit in this file.**
- `app/proguard-rules.pro`, `gradle/**`, `gradle.properties`,
  `settings.gradle.kts` (except nothing), root `build.gradle.kts`.

## 4. UI / presentation files (MAY change, presentation only)

- `MainActivity.java` — restructure into a 4-page host; keep every backend
  call listed in §2 identical in behaviour.
- `SettingsActivity.java` — keep as a legacy entry; the new Settings page
  lives in `MainActivity` (see design notes).
- `ThemeManager.java` — add accent persistence (`accent_key` in
  `primerroot_ui`) + custom-wallpaper prefs; keep the `wrap()` contract.
- `ActivityMainBinding.java` — rebind to the new page layouts.
- `PillButton.java`, `TwoStepProgressView.java`, `WallpaperView.java` —
  extend (accent tint, telemetry arc, ambient canvases, custom photo layer).
- `res/layout/activity_main.xml` (+ new `page_home/tools/logs/settings.xml`),
  `res/layout/activity_settings.xml` (legacy, keep working).
- `res/values/*`, `res/values-night/*` (new token sheet), `res/drawable/*`
  (new logo, nav pill, chips), `res/font/*` (add Plus Jakarta Sans if
  downloadable; else keep Manrope), `res/mipmap-anydpi-v26/*`,
  `res/xml/locales_config.xml` (keep `en` only).
- `docs/PRIMEROOT_V2_AUDIT.md`, `docs/PRIMEROOT_V2_DESIGN_NOTES.md` (new).
- `CHANGELOG.md` — add `## 2.0.0` (required: the release-notes job scrapes
  it by tag).

## 5. Prompt-to-stack adaptations (known before coding)

The prompt's idioms are Compose-flavoured; the stack is zero-dependency
Java + Views. Each mapping is a deliberate, documented choice:
- `statusBarsPadding()` → `View.OnApplyWindowInsetsListener` + top padding
  from `WindowInsets.getInsets(Type.statusBars())`, with
  `decorFitsSystemWindows(false)` for edge-to-edge.
- Spring `dampingRatio/stiffness` → no `androidx.dynamicanimation`
  (would add androidx deps); implement a small damped-harmonic-oscillator
  spring integrator in Java, driven by `Choreographer`.
- Floating morphing pill nav → custom bottom-anchored `LinearLayout` with a
  rounded `surface3` background, hairline border, elevation shadow; tab
  expand/contract via the spring integrator; haptic `CLOCK_TICK`.
- Bottom sheets → custom `Dialog` with slide-up window animation + dim
  (no Material `BottomSheetDialog` available).
- Photo Picker `PickVisualMedia` (androidx.activity) → `ACTION_OPEN_DOCUMENT`
  / `ACTION_GET_CONTENT` via `startActivityForResult` (deprecated but works
  on API 31+); downsample to ≤1440px, copy to `filesDir/custom_wallpaper.jpg`.
- `RenderEffect` blur is framework API 31+ — available; pre-blurred bitmap
  fallback below API 31 (moot: minSdk is 31, but keep the fallback path).
- 4 accent swatches → runtime accent resolution (small `AccentManager`
  mapping accent key → color ints in `primerroot_ui`); resources stay
  theme-based, accent-tinted views are tinted programmatically.
- Logs page → read-only ring-buffer adapter over the existing `logBuffer` /
  `last_run.log` (severity parsed from text markers); `report()` filtering
  is untouched.

## 6. Risks / open items for the build

1. **Push-triggered CI did not fire on v1.0** (manual `workflow_dispatch`
   was needed). Watch the first v2 push; dispatch manually if no run
   appears within ~5 minutes.
2. **No `KEYSTORE` secret** — CI APK uses a throwaway keystore and will NOT
   install as an update over a future release-signed build. Prime should add
   the `KEYSTORE` secret (base64 `keystore.jks`, alias/password
   `primerroot`) for stable release signatures.
3. **Never installed/run on a phone** — build + static verification only.
4. Plus Jakarta Sans TTF must be fetched (curl) or Manrope stays as the UI
   font; builds must never fail on a missing font file.
5. `aapt2` vector paths for the new Root-P logo must be closed and
   `aapt2`-safe (v1.0 already ships `ic_launcher_foreground.xml` with the
   gold P + bolt; v2 refines the geometry per the prompt's coordinates).
