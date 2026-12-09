# PrimeRoot v5.0 — APEX notes

Date: 2026-12-09. Base: `primemonir/PrimeRoot` @ `83aad0a` (v3.0.0, code 8).
Applies to: v5.0.0 (versionCode = 8 + GITHUB_RUN_NUMBER). Ordered by Prime
2026-12-09 10:40 Asia/Dhaka ("হ্যাঁ, v5.0 বানাও").
Never installed/run on a phone here — proven by code inspection, aapt2
resource linking, javac compilation, green CI and APK verification, not
by running the app. Prime's install-and-look test on his phone (after
uninstalling the old build) is still the final proof.

## 1. What the 7 v3.0 screenshots proved (67076–67083, viewed 2026-12-09)

The SoC detector WORKED in v3.0 (Processor MT6769, 8 cores up to 1.70 GHz,
Memory 5.6 GB, Storage 105.8/51.9 GB, Battery 72%). The bugs, all confirmed
in the shots:

- Nav labels wrapped to 2–3 lines: "Ho/me" (67077), "To/ols" (67081),
  "Lo/gs" (67082/67083), "S/ett/ina" (67076). Tab 4 showed a SUN, not a
  gear — the old `ic_settings` vector was a circle + 8 rays, which reads
  as a sun at 24dp.
- Header "Patch landed" pill white-on-white in light mode (67082/67083).
- Device Info sheet: top corners flattened while scrolling, title
  scrolled away, fingerprint an orphan line with no label (67079/67080).
- About: "TECNO-KM5 · TECNO-KM5" twice, "KernelSU-..." truncated pill,
  nav dock overlapping the Storage card ("55.0 GB used" cut off) (67083).
- Tools: one flat white box; Recovery "Not gated here" (67081).
- Logs: plain black box, no stepper, no counts (67082).
- Settings: wallpaper chips clipped "Ambier" (67076).

## 2. What changed (§1–§6)

### §1 Run → Live Logs → Auto-Launch Root Manager
- Home pill is Run-only: white pill, bolt icon, spring press 0.95 +
  CONFIRM haptic, morphing "Running… " label (400ms dot cycle).
- On Run: auto-switches to the Live Logs tab (260ms directional slide,
  auto-scroll ON) and starts the elapsed timer + stepper.
- On success (SU verified / root active, no fatal error): emerald banner
  at the top of the Logs Console ("✓ Root Active — Launching <Manager>…",
  1.2s countdown progress bar, Stay cancel pill), then auto-launches the
  selected Root Manager via `getLaunchIntentForPackage(selectedPackageId)`
  + `FLAG_ACTIVITY_NEW_TASK`. Missing package / null intent / launch
  exception → inline status toast, NEVER a crash.
- Reboot moved out of the Home pill: Tools → System Utilities 2-column
  bento ("Reboot Device", clean confirmation sheet) + a post-patch
  quick-action chip on Home (visible when rooted / hooked / failed).
- Rooted pill reads "✓ Root Active" (tap opens the manager); hooked pill
  is a locked "Patch Landed" status. The existing root execution flow
  (`runExploit`, `ExploitRunner`, `RootState`) is untouched — the Run
  handler still binds to it.

### §2 Persistent release signing + auto-incrementing versionCode
- `app/build.gradle.kts`: `versionCode = 8 + GITHUB_RUN_NUMBER`
  (else 8), `versionName = "5.0.0"`. `signingConfigs.release` reads
  `PRIMEROOT_KEYSTORE_PATH/PASSWORD/ALIAS/KEY_PASSWORD` from the
  environment (CI decodes `PRIMEROOT_KEYSTORE_BASE64` to
  `app/primerroot-release.jks`), falls back to a local
  `keystore.properties`, then to the legacy throwaway `keystore.jks`.
- Workflow: PRIMEROOT_* secrets first, legacy `KEYSTORE` second,
  throwaway keystore third (CI stays green now). After the build it
  runs `apksigner verify` and uploads `PrimeRoot-v5.0-release.apk`.
- **GitHub Secrets check (2026-12-09, names only): NONE exist**
  (`GET /repos/primemonir/PrimeRoot/actions/secrets` → `total_count: 0`).
  So this build uses the throwaway keystore — uninstall-first applies.
- `scripts/generate-keystore.sh`: Prime generates the permanent 25-year
  RSA 4096-bit `primeroot-release.jks` once (interactive password
  prompts, nothing written to disk) and pastes the 4 secrets. No private
  key or password is committed (`.gitignore` covers the keystore +
  `keystore.properties`). Muse does NOT generate the production keystore.

### §3 Screenshot-bug fixes (from the 7 screenshots, not descriptions)
- **Sheets:** `SheetDialog` is now two parts — a STICKY header (36dp×4dp
  drag handle, bold title, 32dp circular × close, hairline divider that
  fades in on scroll) that never moves, and a ScrollView holding ONLY
  the body. The 28dp rounded-top background lives on the outer sheet
  with `clipToOutline`, so corners never flatten while scrolling.
  Fingerprint gets a labelled monospace pill card ("Build Fingerprint").
  Applies to Device Info — A to Z and all Modal Bottom Sheets.
- **Sub-screens:** on About Device the main Top App Bar and the floating
  dock hide completely; only the slim contextual header shows (48dp,
  36dp glass back, "About Device", compact Copy pill). About drops its
  88dp top margin while open.
- **Slim luxury header:** 48dp content, transparent at scroll 0 →
  frosted 0.88 + hairline on scroll; 28dp emblem, 19sp tight-tracked
  "PrimeRoot", high-contrast status pill (#FEF3C7/#92400E light,
  #29200D/#FBBF24 dark; emerald when Root Active), 34dp About button.
- **Nav labels:** tab 4 is a real cog gear (new `ic_settings.xml`);
  every tab label is `singleLine` + `maxLines=1`; dynamic width
  distribution (active 1.9x vs inactive 0.95x, animated) so all four
  tabs fit on one line on 360dp screens.
- **About clutter:** dock hidden (zero overlap); DEVICE==BOARD dedup
  ("TECNO-KM5 · arm64-v8a"); manager chip shortened to "KSU-Next" at
  12sp; logo framed in an 18dp rounded-squircle bezel (1dp white rim,
  soft shadow) in the hero rings.

### §4 Scroll-aware auto-hiding floating liquid dock
- `NestedScrollConnection` equivalent: each page's `OnScrollChangeListener`
  drives it — scroll down (dy > 12px) hides (translationY +110dp, alpha 0,
  scale 0.94, spring dampingRatio 0.80 / stiffness 360); scroll up
  (dy < -8px) or top/bottom springs it back; tab switches reset visible.
- 58dp, 14dp above the nav bar, 29dp capsule, frosted obsidian #141925
  (94%) / white #FFFFFF (96%), 1dp top-lit specular border, soft shadow.
  Active inner capsule glides on a spring (0.72/420), icon bounces
  1.0→1.15→1.0, label slides/fades in, CLOCK_TICK haptic.

### §5 Logs & Tools overhaul + global motion polish
- **Logs:** Live Execution Stepper Strip (Init → Patch → Verify SU →
  Launch, glowing active node, ✓ on completed steps, mm:ss elapsed timer
  in JetBrains Mono); severity chips with live count badges; collapsible
  inline Search pill (kept); Pause/Resume, Auto-Scroll, Copy, Export
  .txt controls; terminal viewport (deep #070A10, 22dp radius, top-lit
  specular border, macOS-style header: pulsing ● LIVE STREAM dot + line
  count + manager name); syntax-highlighted rows (dimmed timestamp,
  [OK]/[INFO]/[WARN]/[ERR] tags, #E2E8F0 message); animated empty state
  with Run Now pill (jumps Home and arms Run).
- **Tools:** three sculptural glass/bento cards (22dp radius, 14dp
  spacing, top-edge specular rim, spring press): Root Manager &
  Modules (interactive manager row: Active pill + monospace package +
  chevron → manager sheet; Modules animated state pill + toggle);
  Expert Automation (lock/unlock icon + Locked/Unlocked pill, dim/unlock
  animation preserved); System Utilities 2-column mini bento (Reboot
  Device with confirm sheet; Recovery now "Standard recovery access";
  SU Self-Check with live one-line result; Device Info A–Z sheet).
- **Global:** Obsidian Luxe dark #07090D / Ceramic Luxe light #F4F6FA;
  320ms theme-switch fade before recreate (ThemeManager still needs the
  recreate — theme resolves in `attachBaseContext`); status/nav bar icon
  polarity via `WindowInsetsController`; no system vertical scrollbars
  anywhere; directional shared-axis tab transitions (260ms, fade + 20dp
  slide + 0.98→1.0 zoom); 40ms card stagger; spring press 0.96 on cards,
  toggles, CTAs; reduced-motion (animator scale 0) respected everywhere.
- View/XML stack kept — no Compose rewrite, per the implementation note.

### §6 Verify
- Local: `validate-v5.sh` — aapt2 compile + link OK, javac over all
  sources OK, `aapt2 dump badging` shows package
  `com.primemonir.primerroot`, versionCode 9, versionName 5.0.0.
  (Local Gradle is blocked on this VM: Java localhost TCP reset.
  CI is authoritative. Lint / R8 / signing not weakened.)
- Repo-wide grep: zero `AlertDialog` in Java, zero `RelativeLayout`
  elements (only comments), zero `optionsCard` references.
- CI: build workflow on master (LKM matrix + APK build + apksigner
  verify + artifact upload), must be green before the APK is claimed.

## 2b. CI fix (same day — Gradle script scoping)
CI run 48232234324 failed in 12s at `Build PrimeRoot APK`: the
`autoVersionCode` val and the `java.util.Properties()` load were declared
inside the `android {}` lambda, which the nested `defaultConfig` /
`signingConfigs` lambdas cannot see (Kotlin DSL script compilation
error: `Unresolved reference 'autoVersionCode'`, `Unresolved reference
'util'`). Fix: all v5.0 inputs (`autoVersionCode`, the 4 `PRIMEROOT_*`
env reads, the `keystore.properties` load) moved to top-level vals in
`app/build.gradle.kts`, before `android {}`. Local aapt2/javac do not
cover Gradle script compilation — CI is the check for this file.

Second failure, CI run 48232991012: `java.util.Properties` does not
resolve even at the top level — the Kotlin DSL script scope shadows
`java` ("Unresolved reference 'util'"). Fix: `keystore.properties` is
parsed as a plain `Map<String, String>` (6-line key=value parse), no
`java.util` reference anywhere in the script.

## 3. NOT changed
Backend / exploit / kernel modules / JNI / manifest / permissions /
package ID (`com.primemonir.primerroot`) / Gold P + Android robot logo
assets untouched. Flat hierarchy kept (root FrameLayout, fixed 88dp
top bar + fixed page margins, no weight on the launch path) — About
only drops its margin while open, and restores it on exit via showPage.
`gradlew.bat` left uncommitted (pre-existing CRLF-only modification).

## 4. Known honest limits
- Never installed/run on a phone here — Prime's on-phone test is the
  final proof (uninstall old PrimeRoot first: CI uses a throwaway
  keystore until the 4 PRIMEROOT_* secrets exist).
- The 1.2s banner countdown auto-launches the manager with no extra tap;
  Stay cancels it. Under reduced motion the launch happens immediately
  (no countdown) — the banner is hidden first.
- The "slide-fade entrance per newly appended log line" is not literally
  animated (a TextView appends spans, not views); rows are
  syntax-highlighted instead, and the LIVE dot + empty state animate.
- The theme switch still recreates the activity (ThemeManager design);
  the 320ms fade removes the flash, it is not a zero-recreate switch.
- Filter-chip counts append " · N" to the chip text; on the narrowest
  screens the longest chip ("WARN · 12") is tight but fits at 12sp.
- The 2-column System Utilities bento keeps the four rows' ids and
  wiring; the tiles are compact (icon + title + 2-line sub) by design.
