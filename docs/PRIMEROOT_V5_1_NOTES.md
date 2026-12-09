# PrimeRoot 5.1.0 — TITANIUM POLISH (2026-12-09)

Delta-only Phase 2 on top of v5.0.0 (remote `a823f39f8374baf9414e132cff4709839ff86902`).
Nothing from v5.0 was undone or rewritten: Run→Logs→Launch, the liquid
dock, persistent release signing, sticky sheets, the slim header and the
Logs/Tools overhaul are all preserved; the checks in §4 prove it.

## 1. What changed (spec Part 1 + Part 2)

### Part 1a — Home hero safe-area clearance
`MainActivity.applyHeroSafeArea()` (onCreate, before the first
`showPage`): status-bar height from the `status_bar_height` resource
(24dp fallback), then topBar height = status bar + 48dp + 1px, the
header content pushed below the status bar (`topBarContent` padding),
and every main page's top margin = status bar + 48dp + 10dp. About
keeps only the status-bar margin for its own header (`showPage`).
Root cause of the v3.0 screenshot clip: the 48dp header row sat half
under the status bar, not the hero's 88dp margin.

### Part 1b — Wallpaper chips as a 3×2 grid
`page_settings.xml`: the `HorizontalScrollView` is gone; two rows of
three equal-width chips (weight 1, 40dp, 11sp, `maxLines=1`,
`singleLine=true`, `ellipsize=end` as a last-resort guard). Order:
Plain, Dots, Grid / Rings, Ambient, Custom Photo. The
`wallpaper_wave` label is now "Ambient" (the mode stays `wave`
internally). All six chip ids and `refreshWallpaperUI()` are unchanged.

### Part 1c — Live Preview, genuinely live
`page_settings.xml` adds a 132dp rounded canvas (`themePreviewCanvas`,
`clipToOutline`) holding a second `WallpaperView` (`themePreviewWallpaper`)
plus a mono meta line (`themePreviewMeta`). `refreshThemePreview()` /
`updatePreviewMeta()` repaint the canvas and the "Dark · Titanium
Cobalt · Ambient · Blur 0 · Dim 45" line on every accent, theme-mode,
wallpaper-mode and slider change (slider drags update the meta live;
the canvas repaints on release, so the photo is not re-decoded per
drag tick). Called from `refreshThemeStudio()`, `refreshWallpaperUI()`
and `setupV51()`.

### Part 1d — Developer & Brand Spotlight Card
`page_about.xml`: `spotlightCard` sits below Hardware, above the
existing Developer & Community section (kept untouched). Prime Monir /
Moniruzzaman Monir, "Lead Developer & Architect" pill, tagline
"Temporary root, engineered cleanly.", four rows: Official Website
(`https://prime-web.netlify.app/`), AINCRAD MODS Community WhatsApp
Group (the existing `https://chat.whatsapp.com/C3wJph9WCIa9FL1CTqMo1n`
URL — no new URL invented), What's New v5.1 (sheet from the CHANGELOG
bullets) and Open-Source & Credits (sheet crediting the DirtyFrag /
DFRoot base + GPL-2.0). Bottom clearance: the page's 120dp bottom
padding (≥32dp required).

### Part 2a — Dynamic Activity Pill
`activity_main.xml`: the header status TextView is now inside
`headerActivityPill` (clickable wrapper) with an 8dp
`headerActivityDot`. `updateHeaderStatus()` paints the pill background
on the wrapper, tints the dot emerald when rooted / amber otherwise,
and `updateActivityPulse()` breathes the dot (via
`MotionKit.startBreathing`, same as the hero status dot) while a run
is in flight or root is active — static otherwise and always under
reduced motion. Tapping the pill jumps to Live Logs (CLOCK_TICK).

### Part 2b — State-Reactive Hero Card
`applyHeroVisualState()` (called from `updateHeroState()` on every
state change): builds the target gradient + rim and crossfades with a
450ms `TransitionDrawable` (direct set on first paint and under
reduced motion). Idle: #0E234E→#0A0E17 + 1dp #386E9BFF rim (the
v5.0 `bg_hero_navy` look); Patch Landed: same gradient + 2dp
#F59E0B at 28% rim; Root Active: #072E24→#091216 + 2dp #10B981 at
35% rim. The hero's verified-chip slot is now the state pill
(amber "Patch Landed" / emerald "Root Active", tinted chip
backgrounds); `setStatus()` no longer touches it. `refreshHeroActionRow()`
owns the new row under the Run strip: "Open <Manager>" (emerald pill,
`hero_open_manager`, launches via `openKsu()`) when rooted with a
manager selected, and the Reboot chip (moved from its standalone spot
into the row) when a reboot is the way back. `refreshRebootChip()`
now delegates to it. `openKsu()` returns boolean so the pill can
toast + REJECT when the manager has no launch intent.

### Part 2c — Animated SU Self-Check cascade
`showSelfCheck()` now builds a 5-row diagnostic via
`buildSelfCheckRows()`: SU Binary (`D2Writer.suPresent()`), Active
Manager Package (`suManagerPkg`), SELinux State (new
`readSelinuxState()` — `/sys/fs/selinux/enforce`, Enforcing /
Permissive / —), Kernel Release (`readKernelVersion()`), Active A/B
Slot (existing `readSlot()`). Each row slides in 80ms after the
previous one with an emerald / amber result pill (instant under
reduced motion). A Re-check pill re-runs the cascade in place. The
v5.0 one-line Tools verdict (`selfCheckState`) is kept.

### Part 2d — Root Manager sheet Open button
`showSuManagerPopup()`: each row now has a 34dp `ImageButton`
(new `ic_open.xml` ↗ vector, `bg_chip` background) that launches
that manager directly (null intent → toast + REJECT, never a crash).
A clickable child consumes the tap, so the card's select action does
not fire. Active / Installed pills and the checkmark are unchanged.

### Part 2e — Haptic choreography
CLOCK_TICK: tabs (already in `FloatingNavView`), sliders (on release),
header activity pill. CONTEXT_CLICK: all five switches
(`switchModules`, `switchAutorun`, `switchAutoReboot` — the last two
had no haptic at all — `switchExpert`, `switchLogAutoscroll`),
`btnLogPause`, theme segments / swatches, wallpaper chips, Pick Photo,
Reset background, spotlight rows, Re-check. CONFIRM: Run execute and
rooted-open (already), hero Open <Manager> pill. REJECT (new
`hapticReject()` via the decor view): manager launch failure
(`launchManagerWithToast` + sheet Open + hero pill) and reboot
failure. Generic rows / cards / copy / export keep KEYBOARD_TAP.

### Part 2f — Zero-flash cold start
`values-night/themes.xml`: `android:windowBackground` is the literal
`#07090D` (same value as night `prime_paper`). Light theme untouched.

### Part 2g — Copy confirmation pill
`copyReport()` no longer toasts: `showCopyBanner()` shows the
`copyBanner` pill ("Report copied", `bg_success_banner`) in About
Device and auto-dismisses it after 1.8s.

## 2. Version / signing
`versionName` 5.1.0; `versionCode` still 8 + `GITHUB_RUN_NUMBER`.
Workflow "Stage v5.1 release APK" copies the release APK to
`PrimeRoot-v5.1-release.apk`. Signing config untouched from v5.0.

## 3. NOT changed
Backend / exploit / kernel modules / manifest / permissions / package
ID / manager handoff / Run→Logs→Launch flow / dock hide-show /
sticky sheets / Gold P + Android robot logo assets. The v5.0 Gradle
scoping fixes (top-level vals, plain-map `keystore.properties` parse)
are kept as-is.

## 4. Verification (local, 2026-12-09)
`validate-v51.sh`: AAPT2 LINK OK, JAVAC OK (only the pre-existing
MainActivity deprecation note), `aapt2 dump badging`:
`com.primemonir.primerroot`, versionCode 9 (local stub), versionName
5.1.0, minSdk 31, targetSdk 36. Greps: zero `AlertDialog` in Java,
`RelativeLayout` only in comments, no `HorizontalScrollView` in
`page_settings.xml`, all v5.1 ids / strings / methods present.
CI is authoritative for the Gradle build (local Gradle is blocked on
this VM, as in v5.0).
