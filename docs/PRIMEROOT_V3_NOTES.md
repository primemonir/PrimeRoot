# PrimeRoot v3.0 — ULTIMATE OVERHAUL & ANIMATION notes

Date: 2026-12-09. Base: `primemonir/PrimeRoot` @ `c58c625` (v2.2.2, code 7).
Applies to: v3.0.0 (code 8). Ordered by Prime 2026-12-09 09:52 Asia/Dhaka
(full v3.0 prompt + 9 screenshots + Bengali header instruction).
Never installed/run on a phone here — proven by code inspection, aapt2
resource linking, javac compilation, green CI and APK verification, not
by running the app. Prime's install-and-look test on his phone (after
uninstalling the old build) is still the final proof.

## 1. What the v2.2.2 screenshots proved

The dashboard RENDERS (hero, toggles, action strip, bento all visible)
— the flat hierarchy FIXED the blank screen. KEEP IT: root FrameLayout,
fixed 88dp header, pages as direct children with fixed top margin, no
RelativeLayout / weight / pageHost on the launch path.

The DIAG line was a FALSE POSITIVE: it measured the Home ScrollView
while page=3 was current, when Home is hidden (GONE) so 0x0 is expected;
BOTH canaries were VISIBLE, proving the ScrollView draws. The diag /
canary system did its job and is DELETED in this build (Step 1).

Theme finding: the screenshots read `theme=system` with a LIGHT UI.
The v2.2.1 migration exists and the fresh-install default is dark, but
Prime re-picked System in Theme Studio (screenshot 67062 shows System
selected) — his system theme is light, so the app booted white. v3.0
adds a second one-time stored-"system"→"dark" migration (new flag
`migrated_to_dark_default_v300`) so v3.0 launches dark even for a phone
that drifted back to System; an explicit System choice made AFTER that
pass is still respected. Fresh installs default to True Obsidian Dark
`#0C0F14` (night `prime_paper` was `#101318`, now `#0C0F14`).

## 2. What changed (Steps 1–6)

### Step 1 — Deleted
- `canaryScroll` / `canaryRoot` views + `diag_title` / `diag_body`
  strings + `showOnScreenDiagnosticIfBlank()` + `logGeometry()` +
  `verifyFirstPaint()`'s search-pill check.
- The bottom "Search PrimeRoot" bar + search modal entirely:
  `searchPill` / `searchOverlay` / `searchInput` / `searchResults` /
  `searchClose` views, `setupSearch()` / `showSearch()` /
  `hideSearch()` / `renderSearchResults()` / `runSearchAction()`,
  the insets-listener pill margin, the log-search focus listener,
  the back-press search branch.
- The duplicate white "Root manager / Select" card (`setupCard`) below
  the Home bento grid. Its state now surfaces in the About chip and
  the Root Manager bottom sheet; `loadSuManagerPref()` /
  `selectSuManager()` no longer touch it.

### Step 2 — Theme
- Night `prime_paper` `#0C0F14`; night `prime_surface3` `#161B26`
  (frosted obsidian floating nav); `prime_status_bar` `#0C0F14`.
- Slim header is frosted: `topBarBg` alpha 0.88 at rest, 0.95 scrolled
  (was 0 → only on scroll), so "PrimeRoot" stays razor-sharp over the
  gold custom wallpaper; header status pill text is always `#F8FAFC`.
- Accent binds live everywhere: `applyAccent()` now tints the Blur /
  Contrast SeekBars (`tintSeekBars()`), refreshes the nav
  (`floatingNav.refreshAccent()`), and repaints the header pill.
  `refreshWallpaperUI()` also re-tints the sliders.

### Step 3 — Nav
- `FloatingNavView` (existed since v2.0, unused in v2.2.x) is back as
  the bottom nav in `activity_main.xml`: 64dp, 16dp margins, bottom
  margin 16dp + navigation bar inset. 4 tabs Home · Tools · Logs ·
  Settings; spring morph (dampingRatio 0.72, stiffness 380),
  CLOCK_TICK haptic, icon bounce 1.0→1.15→1.0 (new `bounceIcon()`).
- `showPage()` syncs the nav (About has no tab, nav keeps last tab);
  the nav listener drives `showPage()`. `page_bottom_padding` stays
  108dp on every page.

### Step 4 — Motion (new `MotionKit.java`, View stack — no Compose)
- `animatePageIn`: crossfade + 18dp slide + 0.97→1.0 scale, 260ms,
  FastOutSlowIn (`PathInterpolator(0.4, 0, 0.2, 1)`).
- `staggerIn`: card entrance translationY 24dp→0, alpha 0→1, 45ms stagger.
- `animateBar`: hero bars 0→live value, 700ms, decelerate
  (`animateHeroBars()` on entering Home; `seg2v` stores seg2's value).
- `startBreathing`: status-dot glow 2200ms infinite reverse (alpha +
  scale 1→1.25); replaces the old 1600ms alpha-only pulse.
- `startSheen`: hero arc ribbons drift ±12dp, 4s, infinite reverse
  (ids `heroSheen1` / `heroSheen2`; restarted on resume, cancelled on pause).
- `attachPress`: spring press to 0.96 + spring back (dampingRatio 0.65,
  stiffness 450 via `SpringAnimator.press()`) + KEYBOARD_TAP haptic,
  on hero card, Run pill, toggles, bento cards, About button, Copy
  Report, telemetry row, manager sheet cards.
- `rotateIcon`: the Dark toggle's moon/sun spins 180° before the
  activity recreates; `updateQuickToggles()` swaps moon↔sun by mode.
- `SheetDialog.java`: ALL sheets/dialogs are spring slide-up modal
  bottom sheets — 28dp top corners, drag pill, 0.55 dim scrim, 280ms
  slide-up/down window animations (`res/anim/sheet_slide_up|down.xml`,
  `Theme.PrimeRoot.Sheet` / `SheetAnim` styles) + spring settle on the
  sheet content. ZERO stock AlertDialogs remain in `MainActivity`.

### Step 5 — Surgical fixes
- **Header (Prime's order — SLIM):** topBar 100dp → 88dp (56dp content
  + status inset); 28dp logo, "PrimeRoot" 22sp, live status pill
  (`headerStatusPill`, accent-tinted when rooted) + About icon
  (`btnHeaderAbout` → About page), single row.
- **Home:** hero keeps 28dp radius + navy gradient; new
  `heroVersionLine` ("Version 3.0.0 · KernelSU-Next", dynamic);
  strip 26dp; bento cards `wrap_content` + `minHeight="178dp"` (was
  fixed 176dp — the "export" clip is gone); pages marginTop 88dp.
- **Root Manager sheet:** option cards with 40dp accent icon badge,
  16sp bold name, monospace package, Installed/Active pill,
  animated checkmark; bound to the same `suManagerPkg` state.
- **About Device:** hero chips single-line + ellipsized, weight-shared
  so "Prime Monir" never wraps; 44dp back button + Copy Report pill
  (`copyReport()` — full report to clipboard); expandable Full A–Z
  Telemetry grouped cards (`aboutTelemetryRow` / `aboutTelemetryBox`,
  built from the same readers as the Device Info sheet).
- **Processor "—" FIX:** new `SocDetector.java` — `Build.SOC_MODEL`
  (API 31+) → getprop `ro.soc.model` / `ro.board.platform` /
  `ro.hardware.chipname` / `ro.mediatek.platform` (hidden
  SystemProperties by reflection, no permission) → /proc/cpuinfo →
  `Build.HARDWARE` → "ARM SoC". Never "—". Used by
  `fillAboutHardware()`, `readCpuModel()`, the Device Info sheet,
  telemetry and Copy Report.
- **Tools:** KernelSU Modules row rebuilt — title 16sp maxLines=1,
  status pill BELOW the title, subtitle under it, switch ALONE on the
  right ("KernelS / U Modul / es" is gone).
- **Logs:** filter chips in a frosted pill bar (`bg_frost_pill.xml`);
  terminal card `minHeight="320dp"`, log text `minHeight="240dp"`,
  20dp radius (`bg_log_panel`); empty state ">_ Waiting for root &
  system logs…"; floating version footer (`footer` view + string)
  deleted.
- **Settings:** accent ring only around the 44dp circle (54dp wrapper:
  4dp gap + 2.5dp stroke; label 11sp, 8dp gap, maxLines=2 — the ring
  no longer overlaps "System Emerald"); wallpaper chips in a
  `HorizontalScrollView` (40dp tall, maxLines=1, softWrap=false —
  "Amb/ient" / "Custom/Photo" gone); custom photo row has a 40dp
  thumbnail + a single "Pick Photo" button (no duplicate text);
  sliders tinted by the active accent.
- **Sheet rows:** `odinRowLp` is now wrap-content with 46dp min-height
  on the row views, so multi-line values (sensors list) no longer clip
  inside the Device Info sheet.

### Step 6 — Verify
- Repo-wide grep: zero `CANARY-ROOT` / `CANARY-SCROLL` /
  `PRIMEROOT DIAG` / `Search PrimeRoot` (also zero `AlertDialog` in
  `MainActivity`).
- `validate-v3.sh`: aapt2 compile + link OK, javac over all sources OK,
  `aapt2 dump badging` shows package `com.primemonir.primerroot`,
  versionCode 8, versionName 3.0.0.
- CI is authoritative (local Gradle is blocked on this VM: Java
  localhost TCP reset). Do not weaken lint / R8 / signing.

## 3. NOT changed

Backend / exploit / kernel module / manifest / permissions / signing /
package ID untouched. Gold P + Android robot logo assets untouched.
The flat hierarchy is KEPT (88dp header, fixed margins) — only the
header height changed, and every page's top margin changed with it.

## 4. Known honest limits

- Never installed/run on a phone here — Prime's on-phone test is the
  final proof (uninstall old PrimeRoot first: CI uses a throwaway
  keystore, so v3.0.0 cannot install as an update).
- The "About" page has no nav tab by design (it is a detail page);
  the nav keeps its last tab while About is open.
- The Device Info sheet's long sensors value wraps now instead of
  clipping; it is still one long row, not a chip list.
- The v2.2.2 "theme=system" reading is addressed by the v3.0
  migration, but if Prime explicitly re-picks System again, the app
  will follow his system theme (light on his phone) — that is his
  explicit choice, and the migration deliberately never runs twice.
