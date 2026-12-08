# PrimeRoot v2.2.1 — Critical Fix Notes

Date: 2026-12-08. Base: `primemonir/PrimeRoot` @ `33c2f5c` (v2.2.0, code 5).
Applies to: v2.2.1 (code 6). Never installed/run on a phone here — the
fix is proven by code inspection, aapt2 resource linking and javac
compilation plus green CI, not by running the app. Prime's
install-and-look test on his phone (after uninstalling the old build)
is still the final proof.

## 1. The bug, exactly (from BLANKSCREEN_V22_DIAGNOSIS.md)

Three proven causes + one leading hypothesis, all from Prime's three
live screenshots (65162/65163/65164, 21:20–21:21 Asia/Dhaka) against
the v2.2.0 code:

1. **"PrimeRoot — loading…" stuck + bleeding over the modal (PROVEN).**
   `MainActivity.setupFallbackView()` (`MainActivity.java`, v2.2.0)
   added the fallback TextView with `binding.root.addView(tv, lp)` —
   the LAST child of the root FrameLayout, i.e. the highest z-order,
   ABOVE `searchOverlay`. The 2s check showed it when
   `scrollHome.getHeight() == 0 && currentPage == PAGE_HOME`.
   `hideFallbackView()` ran ONLY from `verifyFirstPaint()`, which runs
   via `root.post()` once at launch — BEFORE the 2s check. Sequence:
   verify hides a still-GONE fallback → 2s check fires → fallback
   VISIBLE forever → draws over everything opened afterwards,
   including the search modal. Exactly screenshot 65163.
2. **Light-mode boot (PROVEN).** `ThemeManager.getThemeMode()` defaulted
   to `THEME_SYSTEM`; Prime's phone system theme is light, so white
   `prime_paper` resolved. Dark `#101318` existed in `values-night`
   and was never selected.
3. **Old top bar (PROVEN).** `activity_main.xml` topBar still had
   `versionChip` ("Version 2.2.0") + `btnTheme` + `btnDeviceInfo`,
   wired in `onCreate`. The replica header was never applied.
4. **Dashboard never mounts / Home height 0 (LEADING HYPOTHESIS:
   the weight chain).** The fallback firing proves `getHeight() == 0`
   at 2s. The ONLY view that never renders is the weight-sized one —
   `pageHost` (`0dp` + `layout_weight="1"`) → `scrollHome`. Every
   fixed/wrap_content view renders. This held across v2.0, v2.1.0 and
   v2.2.0 — and v2.2.0's "blank-proof" rebuild never actually removed
   the weight chain. The framework-level mechanism on this
   HiOS/Android 16 build is UNPROVEN from static reading; the weight
   chain is the best fit for all the evidence, not a proven cause.

## 2. What the fix does (all 5 items of the fix plan)

1. **Fallback / loading gate DELETED.** `fallbackView`,
   `setupFallbackView()`, `hideFallbackView()`, the 2s `postDelayed`
   and `R.string.fallback_loading` are gone. Grep for "loading" after
   the fix finds only the two unrelated exploit-log filters
   ("loading custom module", "loading app preferences file" — lines
   that drop internal native log noise, not a UI gate) plus comments.
   The dashboard paints on frame 1 with safe defaults from the XML
   (status "Not rooted", Patch 0%, SU "Checking…", manager
   "KernelSU-Next") and hydrates asynchronously: root watch,
   recovery, update check and hardware each guarded with try/catch
   (`fillAboutHardware()` / `updateDeviceChips()` now show a compact
   inline "—" inside their own card on failure; `checkForAppUpdate()`
   already had its own try/catch). A section error never blanks the
   screen or freezes on loading.
2. **Weight-free shell.** `activity_main.xml` shell is a
   `RelativeLayout`: `topBar` `alignParentTop`; `scrollHome` + the
   four page includes are direct children, each `layout_below="@id/
   topBar"` + `alignParentBottom="true"`, `match_parent` height. The
   `pageHost` weight-1 `LinearLayout` is deleted. Remaining
   `layout_weight` uses in the file are horizontal (inside
   fixed-height rows: hero title, metric bars, toggles, bento cards,
   search input) or spacers inside fixed-176dp bento cards — none of
   them sits on a vertical measurement chain that can zero the Home
   height. If the true height-0 cause stays elusive after this, the
   next step is the flat-hierarchy rebuild (one ScrollView, literal
   children, no includes, no custom containers) — not another
   fallback.
3. **Z-order.** Layer 0: root `android:background="@color/prime_paper"`
   (`#101318` in Dark). Layer 1: pages. Layer 2: search pill
   (elevation 8dp) — `showSearch()` now sets it GONE while the modal
   is open, `hideSearch()` restores it VISIBLE. Layer 3: search
   overlay, scrim `#99000000` = rgba(0,0,0,0.6), elevation 16dp,
   inner card elevation 16dp. In Dark the modal card resolves to
   `#1A1E26` surface / `#F2F4F8` text through the night resources
   (`bg_hardware_card` → `prime_surface`).
4. **Dark by default + migration.** `ThemeManager.getThemeMode()` now
   defaults to `THEME_DARK`. `wrap()` (called from `attachBaseContext`
   before any inflation) runs `migrateStoredSystemToDark()` first: a
   stored `"system"` becomes `"dark"` exactly once, flagged by
   `migrated_to_dark_default_v221`. A later EXPLICIT System choice in
   Theme Studio is respected (the flag is already set). The hero Dark
   toggle still works (`toggleTheme()` / `isDarkEffective()` kept);
   only the top-bar button + `updateThemeIcon()` are gone.
5. **Header + verification.** Header is ONLY the 30dp logo + bold
   "PrimeRoot" (wordmark container no longer needs its weight).
   Version lives in About (`aboutVersion`, set in `setupAboutRows`);
   the "Update available" notice moved there too (accent text +
   tap-to-open-releases). Theme via hero toggle, device info via hero
   chevron / About page. `logGeometry()` now logs theme mode,
   effective-dark, `shellWeight=none`, pill geometry and overlay
   visibility. The 5 Screen-1 parts (header, navy hero + toggles,
   PRIMEROOT strip + white Reboot pill, 2×2 bento grid, search pill),
   hero chevron → Screen 2, and search navigation are unchanged in
   wiring — only the shell, theme and z-order around them changed.

## 3. What was NOT touched (backend freeze)

No change to the exploit / root / JNI / kernel-module code, package
ID, manifest, permissions, signing config, or the Gold P + Android
robot logo assets. All existing state, Root Manager picker, KernelSU
Modules toggle, Autorun (Expert), Auto reboot (Expert), Recovery,
Reboot action and the log stream stay wired to the UI exactly as in
v2.2.0. `gradlew.bat` shows modified in git status — pre-existing
CRLF-only artifact, NOT committed (same as the v2.2.0 tree).

## 4. Install note (signing)

CI still mints a fresh throwaway keystore every run (no `KEYSTORE`
secret). **v2.2.1 must be installed UNINSTALL-FIRST** — it cannot
update over v2.2.0/v2.1.0/v2.0.0 (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`).
This is in the CHANGELOG and must be told to Prime with the APK.

## 5. What was verified for v2.2.1

- `aapt2 link` over the full resource tree — links clean.
- `javac` over all Java sources against platform-36 `android.jar`
  with the aapt2-generated `R.java` + `BuildConfig` (code 6 / 2.2.1)
  — compiles clean.
- CI (`build-primerroot` + LKM matrix + ko-select-tests) green;
  release APK verified (package, versionCode 6, versionName 2.2.1,
  apksigner + signing-cert fingerprint recorded in the delivery
  report).
- Honest caveat: never installed/run on a phone here. Prime's
  install-and-look test (after uninstalling the old build) is the
  final proof; if the screen is ever blank again, `adb logcat -s
  primerroot` now carries the geometry lines including the theme
  mode and the `shellWeight=none` marker.
