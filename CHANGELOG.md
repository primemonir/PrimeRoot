# Changelog

## 1.0.0

PrimeRoot 1.0.0 — FINAL (Production Release, Prime's order, 2026-12-09).
`versionName` 1.0.0, `versionCode` continues 8 + `GITHUB_RUN_NUMBER`
(next run → 22). Backend / exploit / kernel module / manifest /
permissions / package ID untouched — v6.0.0's Run→Logs→Launch, liquid
dock, signing and sticky sheets are preserved exactly; this release is
the flagship visual + interaction overhaul on top of them. Full notes:
`docs/PRIMEROOT_V1_NOTES.md`.

### Install note — in-place update over v6.0.0
The 4 `PRIMEROOT_*` release secrets are set on the repo, so CI signs
this APK with the permanent key — **v1.0.0 installs as an in-place
update over the permanently-signed v6.0.0 (code 21)**. If a
throwaway-signed PrimeRoot is still installed, uninstall it first
(Android rejects a signer change with
`INSTALL_FAILED_UPDATE_INCOMPATIBLE`).

### What changed
- **§1.1 Header thickening P0 FIXED:** edge-to-edge is now asserted
  once in `onCreate` (`setDecorFitsSystemWindows(false)`) and
  re-asserted on every resume; the status-bar inset is applied exactly
  once on the top header wrapper (44dp content height). The header
  height never changes by 1dp across repeated System↔Light↔Dark
  toggles and the Hero Card is never clipped at the top.
- **§1.2 Real kernel version:** zero-fail reader (`Os.uname().release`
  → `os.version` → `/proc/version`) — the Kernel bento on About
  Device, the Home Hero telemetry pill ("Android <ver> · Kernel
  <shortVer> · v1.0.0") and Full A–Z Telemetry all show the real
  kernel now, never "—".
- **§1.3 Manager desync FIXED:** one reactive `selectedManager`
  state drives the Home Hero SU subtitle, bento badge, Open pill,
  Tools, Logs header, Settings row and About chip — Prime Patch shows
  Prime Patch everywhere. The redundant full-width "Open root
  manager" button is deleted; the Reboot Device pill is
  high-contrast (#F1F5F9) in Dark Mode; "Version 1.0.0" never
  truncates; the Dark toggle's red ring is gone.
- **§1.4 Settings visibility:** the selected theme segment carries
  its own solid accent fill + high-contrast onAccent text ("Light"
  is legible now); the selected accent swatch always shows a 2.5dp
  outer ring + centred checkmark. Tactile Haptics → vibration icon,
  Reduced Motion → motion/spark icon, Tools Recovery → shield icon.
- **§1.5 Duplicate Developer card deleted;** the About spotlight is
  the one unified Developer & Brand card. The Passport eyebrow is
  now concise tracked "PRIMEROOT • DEVICE PASSPORT" + v1.0.0 badge,
  zero clipping, and About Device keeps a proper sticky top bar
  (← About Device + Copy) while scrolling.
- **§2 Sub-1-second cold-start screen:** 780ms procedural boot
  (counter-rotating radar arcs, pulsing core, telemetry ripple,
  "P R I M E R O O T" wordmark, live boot line, 140×2dp filament
  bar) — ZERO logo, ZERO banner, once per cold process only,
  150ms quick fade under Reduced Motion, over the already-rendered
  Home so the app is responsive the instant it fades.
- **§3 Cyber-Kernel Live Hero:** 26dp clipped glass frame, deep
  obsidian-slate → emerald-obsidian when rooted; circuit-matrix
  grid, 7 pulsing data-stream bars, a 4.5s laser telemetry scanline
  and a top-lit specular rim — all GPU-cached, zero per-frame
  allocation. Ambient wallpaper is now Stealth Cyber Matrix-Lite
  (falling micro-bars + glowing telemetry nodes, 5–8% opacity).
  About Passport carries the same craft: radar rings + horizontal
  scan beam.
- **Audit deltas:** bottom padding raised to 144dp (dock + 32dp
  clearance) on every scrollable page; the Official Community
  WhatsApp link is the new group URL everywhere.

## 6.0.0

PrimeRoot 6.0.0 — SOVEREIGN (Prime's order, 2026-12-09). `versionName`
6.0.0, `versionCode` continues 8 + `GITHUB_RUN_NUMBER`. Backend /
exploit / kernel module / manifest / permissions / package ID
untouched — v5.0/v5.1's Run→Logs→Launch, liquid dock, signing and
sticky sheets are preserved exactly; this release is the flagship
visual + interaction overhaul on top of them. Full notes:
`docs/PRIMEROOT_V6_NOTES.md`.

### Install note — in-place update over v5.1.0
The 4 `PRIMEROOT_*` release secrets are set on the repo (verified
2026-12-09), so CI signs this APK with the permanent key — **v6.0.0
installs as an in-place update over the permanently-signed v5.1.0
(code 20)**. If a throwaway-signed PrimeRoot is still installed,
uninstall it first (Android rejects a signer change with
`INSTALL_FAILED_UPDATE_INCOMPATIBLE`).

### What changed
- **Default theme is now SYSTEM** (`ThemeManager.getThemeMode` default
  `dark` → `system`; the v2.2.1/v3.0 migrations that rewrote a stored
  "system" to "dark" are deleted). Fresh installs mirror the OS
  Dark/Light; an explicit Light/Dark override in Settings is still
  respected.
- **§1a Home bleed fixed:** only the active tab is ever VISIBLE
  (others GONE) and the second-chance first-paint pass now settles
  the *current* page — the old code forced Home visible on every
  resume, which painted Home behind Settings/Tools/Logs. The root
  canvas is the opaque themed `#07090E` / `#F2F5FA` surface.
- **§1b Slim home-only header:** the status-bar inset is measured
  ONCE (`applyHeroSafeArea`); the header is a 44dp content row and
  pages sit at statusBar + 44dp + 8dp (was 48dp + 10dp + a second
  inset padding). The PrimeRoot brand header (26dp squircle logo +
  18sp wordmark, live status pill, 32dp "i" button) shows ONLY on
  Home; Tools / Live Logs / Settings get a minimal 22sp bold title +
  one contextual action (Self-Check / Export / Reset); About keeps
  its own compact 44dp bar.
- **§1c Contrast / truncation / double-dot:** "Not Rooted" / "Root
  Active" sits on its own top row (maxLines=1) with the Patch Landed
  badge in the metadata row; the middle strip now reads in full
  "Patch landed — tap Run or reboot to activate." The Run pill is
  always luminous white `#F8FAFC` with `#090C12` text/icon in BOTH
  themes (the icon is tinted explicitly — `ic_play`'s triangle is
  white-filled and `ic_bolt`/`ic_reboot` are black, so an untinted
  drawable was invisible on the white pill). The Reboot Device pill
  is a bordered dark-glass pill in dark mode (`#171C28`, 1dp
  `#2A3244`, `#E2E8F0` icon/text) — same treatment on the Tools
  Reboot tile. Logs has ONE pulsing emerald dot next to LIVE STREAM
  (the bullet in `log_live_stream` is gone).
- **§2 Luxury background + living hero:** dark canvas is Obsidian
  Atelier (`#07090E` + a `#111B33` 38% top radial aura fading by 45%
  height, drawn by `WallpaperView` even in Plain mode); light canvas
  is Porcelain Studio (`#F2F5FA` + 70% white zenith glow, white cards
  with 1dp `#E2E8F0` borders). The Hero Card is alive:
  `HeroAmbientView` (3 drifting orbs — sapphire `#1D4ED8`, gold
  `#D4AF37` / emerald `#10B981` when rooted — 14s/11s/9s sine cycles,
  cached radial bitmaps, 4% dot grid, diagonal specular sweep;
  frozen under reduced motion, runs only while Home is current) +
  travelling light pulses on the Patch/SU bars + 52dp glass quick
  toggles with 0.93f→1.0f spring press, active accent glow halo and
  a 180° morph on the Theme toggle. Light mode frames the hero as a
  Deep Titanium-Sapphire Jewel (1.5dp inner highlight, 16dp soft
  shadow).
- **§3 Logs pro terminal:** connected animated pipeline stepper
  (Init — Patch — Verify SU — Launch) on a continuous 2dp track with
  an animated accent fill (emerald at done), recessed 26dp pending
  nodes (`#1A2233`, 1dp `#334155`, `#94A3B8`), glowing active node
  with pulse halo, emerald ✓ for completed, JetBrains Mono elapsed
  timer. Filter pills are one 34dp horizontally scrollable bar; the
  big Search box is a compact 🔍 icon that expands the field on tap;
  Auto-scroll is a pill (the Switch is gone). The terminal card is
  `#0B0F18` with a visible 1dp top-lit border (`#2A354D`→`#161D2C`)
  in dark mode, a `#101624` header strip, single pulsing dot, and a
  blinking terminal cursor in the empty state.
- **§4 Settings executive rebuild:** the broken empty LIVE PREVIEW
  box is DELETED — replaced by a compact 56dp Accent & Surface
  Swatch Strip (live canvas / card / accent tiles + mono
  "Theme · Accent · Wallpaper" line) plus live feedback across the
  actual screen. Four grouped sections (11sp tracked labels outside
  20dp cards, hairline dividers, 20dp tinted icon badges): APPEARANCE
  (3-segment sliding pill selector with animated indicator, System
  default; 4 accent swatches, 50dp circle + 3dp ring; 3×2 wallpaper
  grid; Custom Wallpaper panel only when Custom Photo is selected,
  with 6dp sliders + mono value badges), ROOT & EXECUTION (Default
  Root Manager row opening the manager sheet, Auto-Open Manager on
  Success toggle — default ON, preserves the v5.0 auto-launch —
  Expert Mode with lock/unlock icon), EXPERIENCE & HAPTICS (Tactile
  Haptics, Reduced Motion — manual override alongside the system
  animator scale), ABOUT & BRAND (PrimeRoot v6.0, Lead Developer:
  Prime Monir, About Device / Website / Community / What's New rows).
- **§5 About Device Hardware Passport:** the flat blue card is gone —
  a sculpted Obsidian-Titanium card (`#0D121E→#131B2E`, 26dp radius,
  gold specular top rim) with live animated concentric radar rings
  (`RadarRingsView`, 12s loop, orbiting gold blip), PRIMEROOT •
  HARDWARE PASSPORT eyebrow + v6.0 metallic pill, 28sp model, mono
  spec line (DEVICE · ABI · Android version), 56dp emblem, and 3
  single-line frosted pills (Android 15, KSU-Next, Prime Monir).
- **§6 Performance discipline:** every custom Canvas animation uses
  cached bitmaps/brushes (drawn once per size change, never per
  frame); ambient views run only on their page and freeze under
  reduced motion; 240ms shared-axis tab transitions; 300ms reactive
  theme transitions (no `Activity.recreate()` for accent/wallpaper).
- **Haptics:** all `performHapticFeedback` calls now route through
  `MotionPrefs.haptic()` — the Tactile Haptics toggle genuinely
  silences them; `MotionPrefs` also carries the Reduced Motion user
  preference (user pref OR animator scale 0).

### Verification (§7 gate)
- Local: aapt2 resource compile + link clean (R.java generated);
  javac over all sources clean (UTF-8). Caught and fixed locally:
  `android:softWrap` is not a real attribute (removed — the chips
  already had maxLines=1 + ellipsize), and a duplicate `toggleIcon()`.
- CI: build + all 8 LKM jobs must go green; APK verified by
  `aapt2 dump badging` (6.0.0, code 8 + run number) and `apksigner
  verify --print-certs` against the permanent cert SHA-256
  `B9DA9F1F37677E838F57B71A01ACC59C7F36F4804165FD4DE60F32790330B24E`.

## 5.1.0

PrimeRoot 5.1.0 — TITANIUM POLISH (Prime's order, 2026-12-09, Phase 2
delta on top of 5.0.0). `versionName` 5.1.0, `versionCode` continues
8 + `GITHUB_RUN_NUMBER`. Backend / exploit / kernel module / manifest /
permissions / package ID untouched — v5.0's Run→Logs→Launch, liquid
dock, signing and sticky sheets are preserved exactly; this release
only polishes on top of them. Full notes:
`docs/PRIMEROOT_V5_1_NOTES.md`.

### ⚠️ Install note — uninstall first (until the release secrets exist)
Same as 5.0.0: no `PRIMEROOT_*` release secrets are set on the repo
yet, so CI signs this APK with a throwaway keystore — **v5.1.0 cannot
install as an update over any older PrimeRoot** (Android rejects it
with `INSTALL_FAILED_UPDATE_INCOMPATIBLE`). **Uninstall any older
PrimeRoot first, then install v5.1.0.** Once Prime generates the
permanent 25-year keystore (`scripts/generate-keystore.sh`) and pastes
the 4 `PRIMEROOT_*` GitHub Secrets, later builds will update in place.

### What changed
- Home hero clears the slim header on every device: top margin =
  status bar + 48dp header + 10dp gap, set in code (`applyHeroSafeArea`);
  the header row itself is pushed below the status bar (it used to sit
  half under it — the real cause of the clipped hero in the v3.0 shots).
  About Device keeps only the status-bar top margin for its own header.
- Settings wallpaper chips are a 3×2 equal-width grid (no scroll, no
  wrap, no clip): Plain, Dots, Grid / Rings, Ambient, Custom Photo.
  "Ambient Wave" is now labelled "Ambient".
- Theme Studio Live Preview is genuinely live: a mini rounded canvas
  renders the real wallpaper / photo + blur + scrim via a second
  `WallpaperView`, and a mono meta line names the live theme, accent,
  wallpaper, blur and dim values on every pick.
- Developer & Brand Spotlight Card in About Device (below Hardware,
  above the existing Developer & Community section, which is kept):
  Prime Monir / Moniruzzaman Monir, "Lead Developer & Architect" pill,
  "Temporary root, engineered cleanly.", rows for Official Website,
  AINCRAD MODS Community WhatsApp Group (existing URL), What's New
  v5.1 (sheet) and Open-Source & Credits (sheet, DirtyFrag / DFRoot,
  GPL-2.0). The page's 120dp bottom padding gives it >=32dp clearance.
- Dynamic Activity Pill in the slim header: pulsing dot (emerald when
  rooted, amber otherwise) + live state text (Ready / Init… /
  Patching… / Verifying SU… / Root Active); tapping it jumps to Live Logs.
- State-Reactive Hero Card, 450ms crossfade: idle cobalt gradient
  #0E234E→#0A0E17; Patch Landed amber rim (#F59E0B at 28%) + amber
  "Patch Landed" pill; Root Active emerald gradient #072E24→#091216 +
  emerald rim (#10B981 at 35%) + instant "Open <Manager>" pill that
  launches the selected manager. The secondary Reboot chip moved into
  the hero action row beside Run.
- Animated SU Self-Check cascade in Tools: 5 rows (SU Binary, Active
  Manager Package, SELinux State, Kernel Release, Active A/B Slot),
  80ms stagger, emerald / amber result pills, Re-check pill that
  re-runs the cascade in place. The v5.0 one-line Tools verdict is kept.
- Root Manager sheet upgrade: every row has a 34dp ↗ Open button that
  launches that manager (null intent → toast + REJECT haptic, never a
  crash); Active / Installed pills and checkmark unchanged.
- Haptic choreography: CLOCK_TICK for tabs (already) and sliders (on
  release) and the header pill; CONTEXT_CLICK for toggles, theme
  segments / swatches, wallpaper chips, pick / reset, Pause and
  Re-check; CONFIRM for Run / success / Open <Manager>; REJECT for
  locked / failed actions (manager launch failure, reboot failure).
- Zero-flash cold start: the night theme's window background is the
  literal #07090D.
- Copy Report now shows a small "Report copied" pill banner that
  auto-dismisses after 1.8s, instead of a toast.

## 5.0.0

PrimeRoot 5.0.0 — APEX (Prime's order, 2026-12-09, from his 7 screenshots
of v3.0.0 on his TECNO KM5, 67076–67083). `versionName` 5.0.0,
`versionCode` = 8 + `GITHUB_RUN_NUMBER` (auto-increment, so every CI
build installs as an update over the previous one). Backend / exploit /
kernel module / manifest / permissions / package ID untouched — UI +
motion + Run→Logs→Launch orchestration + CI signing config only.
Full notes: `docs/PRIMEROOT_V5_NOTES.md`.

### ⚠️ Install note — uninstall first (until the release secrets exist)
No `PRIMEROOT_*` release secrets are set on the repo yet, so CI signs
this APK with a throwaway keystore — **v5.0.0 cannot install as an
update over any older PrimeRoot** (Android rejects it with
`INSTALL_FAILED_UPDATE_INCOMPATIBLE`). **Uninstall any older PrimeRoot
first, then install v5.0.0.** Once Prime generates the permanent
25-year keystore (`scripts/generate-keystore.sh`) and pastes the 4
`PRIMEROOT_*` GitHub Secrets, later builds will update in place.

### What the 7 screenshots proved (v3.0.0 on TECNO KM5)
The SoC detector WORKED (Processor MT6769, 8 cores up to 1.70 GHz).
The bugs, all confirmed in the shots: nav labels wrapped to 2–3 lines
("Ho/me", "To/ols", "Lo/gs", "S/ett/ina"); tab 4 showed a SUN, not a
gear (the old `ic_settings` vector was a circle + 8 rays); the header
"Patch landed" pill was white-on-white in light mode; the Device Info
sheet's top corners flattened while scrolling and its title scrolled
away, leaving the fingerprint as an orphan line with no label; About
showed "TECNO-KM5 · TECNO-KM5" twice and a truncated "KernelSU-..."
pill, with the nav dock overlapping the Storage card; Tools was one
flat white box with a vague "Not gated here" Recovery row; Logs was a
plain black box; the Settings wallpaper chips clipped "Ambier".

### What changed
- **Run → Live Logs → Launch (§1):** the Home pill is Run-only (metallic
  white, bolt icon, spring press 0.95 + CONFIRM haptic, morphing
  "Running… " label). On Run it auto-switches to the Live Logs tab
  (260ms slide, auto-scroll ON). On success an emerald banner
  ("✓ Root Active — Launching <Manager>…", 1.2s countdown, Stay pill)
  appears and the selected Root Manager auto-launches via
  `getLaunchIntentForPackage` + `FLAG_ACTIVITY_NEW_TASK`; a missing
  package or null intent is a toast, never a crash. Reboot moved to a
  Tools row + a post-patch Home quick chip. Rooted pill now reads
  "✓ Root Active" (tap opens the manager); hooked pill is a locked
  "Patch Landed" status.
- **Persistent release signing + auto-increment (§2):** `release`
  signing config reads `PRIMEROOT_KEYSTORE_PATH/PASSWORD/ALIAS/
  KEY_PASSWORD` (CI decodes `PRIMEROOT_KEYSTORE_BASE64`), with a local
  `keystore.properties` fallback, then the legacy throwaway keystore.
  Workflow verifies the signature with `apksigner verify` and uploads
  `PrimeRoot-v5.0-release.apk`. No `PRIMEROOT_*` secrets exist yet —
  `scripts/generate-keystore.sh` + the 4-line instructions generate the
  permanent 25-year RSA 4096-bit keystore. No private key or password
  is committed (`.gitignore` covers the keystore + properties).
- **Screenshot-bug fixes (§3):** sheets keep 28dp rounded top corners
  with a sticky header (drag handle, bold title, 32dp close, divider
  that fades in on scroll) — only the body scrolls; fingerprint gets a
  labelled monospace pill card. About Device hides the main Top App Bar
  and the dock entirely (single 48dp slim header, 36dp glass back,
  Copy pill), dedupes TECNO-KM5 · TECNO-KM5 to DEVICE · ABI, shortens
  the manager chip to "KSU-Next" at 12sp, and frames the logo in a
  rounded-squircle bezel. Slim header: 48dp content, transparent at
  scroll 0 → frosted 0.88 on scroll, 19sp wordmark, high-contrast
  status pill (#FEF3C7/#92400E light, #29200D/#FBBF24 dark). Tab 4 is
  a real gear; every tab label is single-line with dynamic 1.9x/0.95x
  width distribution.
- **Scroll-aware liquid dock (§4):** hides on scroll down (+110dp,
  alpha 0, scale 0.94, spring 0.80/360), returns on scroll up or at an
  edge; tab switches always reset it visible. 58dp, 14dp above the nav
  bar, frosted obsidian #141925 (94%) / white #FFFFFF (96%).
- **Logs & Tools overhaul + motion (§5):** 4-stage Live Execution
  Stepper (Init → Patch → Verify SU → Launch) with elapsed timer;
  severity chips with live counts; terminal viewport with LIVE STREAM
  header (pulsing dot, line count, manager name), syntax-highlighted
  JetBrains Mono rows (dimmed timestamp, [OK]/[INFO]/[WARN]/[ERR]
  tags), animated empty state + Run Now pill. Tools split into 3
  sculptural luxe bento cards (Root Manager & Modules with active
  badge + monospace package; Expert Automation with lock state pill;
  System Utilities 2-column mini bento with Reboot Device, Recovery
  now "Standard recovery access", SU Self-Check live result, Device
  Info). Obsidian Luxe dark #07090D / Ceramic Luxe light #F4F6FA,
  320ms theme-switch fade, status/nav bar icon polarity, no system
  scrollbars, directional 260ms tab transitions, 40ms card stagger,
  reduced-motion respected throughout.

## 3.0.0

PrimeRoot 3.0.0 — ULTIMATE OVERHAUL & ANIMATION (Prime's order,
2026-12-09, from his 9 screenshots of v2.2.2 on his TECNO KM5).
`versionCode` 8, `versionName` 3.0.0, package
`com.primemonir.primerroot`. Backend / exploit / kernel module /
manifest / permissions / signing untouched — UI + motion only.
Full notes: `docs/PRIMEROOT_V3_NOTES.md`.

### ⚠️ Install note — uninstall first
CI builds this APK with a fresh throwaway keystore on every run (no
`KEYSTORE` secret is set on the repo yet), so **v3.0.0 cannot install as
an update over any older PrimeRoot** — Android rejects it with
`INSTALL_FAILED_UPDATE_INCOMPATIBLE`. **Uninstall any older PrimeRoot
first, then install v3.0.0.**

### What v2.2.2 proved (from the 9 screenshots)
The dashboard RENDERS — hero, toggles, action strip, bento grid all
visible. The flat hierarchy FIXED the blank screen. The DIAG line
(`home=0x0 childH=0 page=3 theme=system`) was a FALSE POSITIVE: it
measured the Home ScrollView while page 3 was current, when Home is
hidden (GONE) so 0x0 is expected; both canaries were VISIBLE, proving
the ScrollView draws. The screenshots also showed: theme `system` with
a LIGHT UI (Prime re-picked System; his system theme is light), the
gold wallpaper making header text unreadable, the accent ring
overlapping "System Emerald", clipped wallpaper chips, a broken
KernelSU Modules row, the stock "Choose a root manager" dialog, a
tiny Logs box with colliding version text, and Processor "—".

### Step 1 — Deleted
100% of debug/canary overlays (DIAG, CANARY-ROOT, CANARY-SCROLL,
helper methods, call sites); the bottom "Search PrimeRoot" bar +
search modal entirely; the duplicate white "Root manager / Select"
card below the Home bento grid.

### Step 2 — Theme
Default True Obsidian Dark `#0C0F14` on fresh install, plus a second
one-time stored-"system"→"dark" migration (v3.0 flag) for phones that
drifted back to System. Custom wallpaper gets a contrast scrim and the
slim header is a frosted translucent bar with `#F8FAFC` text. Every
accent element (sliders, toggles, nav pill, buttons) binds to the
selected accent swatch live.

### Step 3 — Nav
The search bar is replaced by a detached hovering Floating Morphing
Pill Bottom Nav (16dp above the nav bar, 64dp, 32dp capsule, frosted
obsidian `#161B26` / white, hairline border, drop shadow). 4 tabs:
Home · Tools · Logs · Settings. Active tab springs open
(dampingRatio 0.72, stiffness 380) with icon bounce + label,
CLOCK_TICK haptic; ≥108dp bottom padding on every page.

### Step 4 — Motion (View stack, no Compose)
Page transitions (crossfade + 18dp slide + 0.97→1.0 scale, 260ms
FastOutSlowIn); staggered card entrance (24dp→0, 45ms stagger);
animated hero bars (0→live, 700ms decelerate); status-dot breathing
glow (2200ms infinite reverse); slow-drifting hero sheen; spring
press 0.96 (dampingRatio 0.65, stiffness 450) + haptics on every
interactive element; moon/sun 180° rotation on theme toggle; ALL
sheets/dialogs as spring slide-up modal bottom sheets (280ms) — zero
stock AlertDialogs. All motion respects Animator Duration Scale = 0.

### Step 5 — Surgical fixes
SLIM professional sticky header (28dp logo + "PrimeRoot" + live
status pill + About icon, single row, 88dp); hero 28dp radius with
"PrimeRoot v3.0 · KernelSU-Next" line + dual animated bars; action
strip 26dp; bento 26dp, minHeight 178dp, wrapContentHeight (zero text
clips); Root Manager bottom sheet (option cards with icon badge,
name, monospace package, Installed/Active pill, checkmark); About
Device full-screen with 44dp back + Copy Report, single-line frosted
pills, multi-source SoC detector (never "—"), expandable Full A–Z
Telemetry grouped cards; Tools KernelSU Modules row fixed (title
16sp maxLines=1, pill below title, switch alone on the right); Logs
full-height terminal (`#080B10`, 20dp radius, ">_ Waiting for root &
system logs…"), frosted filter bar, floating version text removed;
Settings accent ring only around the 44dp circle, wallpaper chips in
a horizontal scroll (zero wrap/clip), single "Pick Photo" button +
thumbnail, accent-tinted sliders.

### Step 6 — Verified
Repo-wide grep: zero `CANARY-ROOT` / `CANARY-SCROLL` /
`PRIMEROOT DIAG` / `Search PrimeRoot`. CI green; APK verified
(package, versionCode 8, versionName 3.0.0, apksigner).

## 2.2.2

PrimeRoot 2.2.2 — CRITICAL FIX, second attempt at the blank dashboard
Prime reported from his phone (v2.2.1 live test, screenshots 09:05 +
09:17 on 2026-12-09): dark mode, clean header and the deleted loading
gate all WORK, but the dashboard (hero card, Patch/SU bars, toggles,
action strip, bento grid) still contributes ZERO pixels — the middle
is uniformly `#101318`.
`versionCode` 7, `versionName` 2.2.2, package
`com.primemonir.primerroot`. Backend / exploit / kernel module /
manifest / permissions / signing untouched — UI shell + diagnostics only.
Full forensics: `BLANKSCREEN_V221_DIAGNOSIS.md`,
`docs/PRIMEROOT_V2_2_2_NOTES.md`.

### ⚠️ Install note — uninstall first
CI builds this APK with a fresh throwaway keystore on every run (no
`KEYSTORE` secret is set on the repo yet), so **v2.2.2 cannot install as
an update over any older PrimeRoot** — Android rejects it with
`INSTALL_FAILED_UPDATE_INCOMPATIBLE`. **Uninstall any older PrimeRoot
first, then install v2.2.2.**

### What v2.2.1 proved (the weight hypothesis is DEAD)
v2.2.1 removed the weight chain completely (`pageHost` 0dp + weight 1
deleted, `RelativeLayout` shell, zero weight on the launch path) — and
the dashboard stayed blank in EXACTLY the same way. Two completely
different shells, identical symptom. The weight chain was NOT the
cause. Static reading has ruled out inflation failure, code hiding
`scrollHome`, opaque overlays, binding mix-ups, and setup-method
exceptions — the cause is something the shells share (the ScrollView +
child subtree, the activity/window, or this device's framework), and
it can no longer be found without numbers from the phone.

### What changed in 2.2.2
- **FLAT hierarchy (the shell is gone).** The root `FrameLayout` now
  holds a FIXED-HEIGHT (100dp) top bar and ONE `ScrollView`
  (`match_parent`, fixed 100dp top margin) with literal children —
  NO `RelativeLayout`, NO below/align rules, NO weight, NO
  `fillViewport` dependence on the launch path. The other pages are
  direct root children with the same fixed top margin.
- **SELF-DIAGNOSIS — no logcat needed.** A "canary" TextView sits at
  the top of the ScrollView child (`CANARY-SCROLL v2.2.2`) and as a
  direct root child mid-screen (`CANARY-ROOT v2.2.2`), so the next
  screenshot alone discriminates ScrollView vs everything-below-
  header. And if the Home child height is still 0 after 1s, a
  diagnostic line is drawn ON the screen
  (`home=WxH childH=… page=… theme=… card=… kids=…`). Just send a
  screenshot — nothing else to run.
- **`logGeometry` extended** to all 5 pages + root shell size +
  hero `statusCard` size + Home child count.
- v2.2.1 fixes KEPT: dark default + stored-"system"→"dark"
  migration, clean header (logo + "PrimeRoot" only), no loading
  gate, z-order (pill hidden while modal open, scrim + elevation,
  dark modal).
- NOT changed (next A/B candidate only if the flat hierarchy still
  blanks and the on-screen numbers point that way): the ScaleFix
  300dpi density lock.

## 2.2.1

PrimeRoot 2.2.1 — CRITICAL FIX for the v2.2.0 blank screen Prime
reported from his phone on 2026-12-08 (screenshots 65162/65163/65164):
the dashboard never mounted, the app booted white, and
"PrimeRoot — loading…" bled over the search modal.
`versionCode` 6, `versionName` 2.2.1, package
`com.primemonir.primerroot`. Backend / exploit / kernel module /
manifest / permissions / signing untouched — UI shell + theme only.
Full forensics: `BLANKSCREEN_V22_DIAGNOSIS.md`,
`docs/PRIMEROOT_V2_2_1_NOTES.md`.

### ⚠️ Install note — uninstall first
CI builds this APK with a fresh throwaway keystore on every run (no
`KEYSTORE` secret is set on the repo yet), so **v2.2.1 cannot install as
an update over any older PrimeRoot** — Android rejects it with
`INSTALL_FAILED_UPDATE_INCOMPATIBLE`. **Uninstall any older PrimeRoot
first, then install v2.2.1.**

### Exact root cause (what was wrong in v2.2.0)
- **Stuck "PrimeRoot — loading…" + bleed over the modal (PROVEN).**
  `MainActivity.setupFallbackView()` added a plain TextView
  (`R.string.fallback_loading`) via `binding.root.addView(tv, lp)` —
  the LAST child of the root FrameLayout, i.e. the TOPMOST z-order,
  above the search overlay. A 2s check showed it when
  `scrollHome.getHeight() == 0 && currentPage == PAGE_HOME`.
  `hideFallbackView()` was called ONLY from `verifyFirstPaint()`,
  which runs via `root.post()` once at launch — BEFORE the 2s check.
  So once shown at 2s, nothing ever hid it while foregrounded: it
  drew over everything opened afterwards, including the search modal
  (screenshot 65163, text overlapping "Recovery &amp; Expert").
- **Light-mode boot (PROVEN).** `ThemeManager.getThemeMode()` defaulted
  to `THEME_SYSTEM`; Prime's phone system theme is light, so white
  `prime_paper` resolved. The dark `#101318` canvas existed in
  `values-night` and was never selected.
- **Old top bar (PROVEN).** `activity_main.xml` still had `versionChip`
  ("Version 2.2.0") + `btnTheme` (moon) + `btnDeviceInfo` (phone),
  wired in `onCreate`. The replica header was never applied.
- **Dashboard never mounts / Home height 0 (LEADING HYPOTHESIS).**
  The fallback firing proves `getHeight() == 0` at 2s. The ONLY view
  that never rendered in v2.0/v2.1.0/v2.2.0 is the weight-sized one —
  `pageHost` (`0dp` + `layout_weight="1"`) → `scrollHome`. Every
  fixed/wrap_content view rendered. v2.2.0's "blank-proof" rebuild
  never actually removed the weight chain. The framework-level
  mechanism on this HiOS/Android 16 build is unproven from static
  reading — the weight chain is the best fit for all the evidence.

### What changed
- **Fallback / loading gate DELETED completely** — `fallbackView`,
  `setupFallbackView()`, `hideFallbackView()`, the 2s check and
  `R.string.fallback_loading` are gone. The dashboard paints on
  frame 1 with safe defaults (status "Not rooted", Patch 0%, SU
  "Checking…", manager "KernelSU-Next") and hydrates asynchronously,
  one probe at a time, each in try/catch — a failed probe shows a
  compact inline "—" inside its own card and can never block or
  crash the UI. Nothing may ever draw a "loading…" label over the
  UI again.
- **Weight-free shell.** The shell is now a `RelativeLayout`:
  `topBar` `alignParentTop`, every page `layout_below="@id/topBar"` +
  `alignParentBottom` — ZERO `layout_weight` on the launch path. The
  `pageHost` weight-1 `LinearLayout` is deleted. (The only weights
  left in the file are horizontal ones inside fixed-height rows and
  spacers inside fixed-176dp bento cards — none of them can zero a
  height.)
- **Z-order fixed.** Layer 0: dark canvas (root background =
  `prime_paper`, `#101318` in Dark). Layer 1: pages. Layer 2:
  floating jet-black `#050608` search pill — HIDDEN while the search
  modal is open. Layer 3 (topmost): search modal / sheets with an
  `rgba(0,0,0,0.6)` scrim and 16dp elevation. Zero background text
  can bleed through. In Dark the modal card is `#1A1E26` surface /
  `#F2F4F8` text via the night resources.
- **Dark by default + one-time migration.** Fresh installs default to
  Dark. Phones that already stored `"system"` (Prime's included)
  migrate stored `"system"` → `"dark"` exactly once on the first
  v2.2.1 launch (flag `migrated_to_dark_default_v221`); a later
  EXPLICIT System choice in Theme Studio is respected.
- **Clean header (per 65047.jpg).** ONLY the 30dp PrimeRoot icon +
  bold "PrimeRoot" title. `versionChip` / `btnTheme` / `btnDeviceInfo`
  and their wiring are removed (`updateThemeIcon()` goes with them;
  the hero Dark toggle keeps working via `toggleTheme()`).
  Version stays reachable in About (`aboutVersion` — which now also
  carries the "Update available" notice; tapping it opens the
  releases page), theme via the hero toggle, device info via the
  hero chevron / About page.
- **Diagnostics kept + extended.** `logGeometry()` on launch/resume
  now logs the theme mode, effective-dark, `shellWeight=none`, pill
  geometry and overlay visibility — so the next field report comes
  with numbers (`adb logcat -s primerroot`).

## 2.2.0

PrimeRoot 2.2.0 — the pixel-exact replica rebuild: the whole UI is rebuilt
to match the two reference screens (Main Dashboard + About & Hardware),
and the shell is rebuilt blank-proof per the v2.1.0 diagnosis.
`versionCode` 5, `versionName` 2.2.0, package
`com.primemonir.primerroot`. The exploit chain, kernel module, SELinux handling,
ksud staging, Autorun / Auto reboot / Modules logic, the recovery (D2) writer
and every backend behaviour are byte-identical to 2.1.0; only the interface
changed. No backend, service, system, manifest, permission or signing change.

### ⚠️ Install note — uninstall first
CI builds this APK with a fresh throwaway keystore on every run (no
`KEYSTORE` secret is set on the repo yet), so **v2.2.0 cannot install as
an update over any older PrimeRoot** — Android rejects it with
`INSTALL_FAILED_UPDATE_INCOMPATIBLE`. **Uninstall any older PrimeRoot
first, then install v2.2.0.** The signing key rotates every CI run, so
the same uninstall-first rule applies to every new CI APK until a
stable `KEYSTORE` secret exists. (Diagnosis:
`BLANKSCREEN_V21_DIAGNOSIS.md` §2 — the v2.1.0 APK was signed with a
different key than v2.0.0 for exactly this reason.)

### What changed

- **Screen 1 — Main Dashboard (replica).** Dark navy hero card with live
  root state, dual Patch / SU Status progress bars, 4 circular quick
  toggles (Modules, Autorun, Dark theme, Auto reboot — all wired to the
  real controls; Autorun / Auto reboot prompt for Expert unlock when
  locked), REMIXER-style action strip with a pure white pill CTA
  ("Run Root" when idle, "Reboot" once the patch has landed, with a
  confirmation dialog; reboot runs through `su -c reboot` and says so
  plainly if no su grant is available), and the 2×2 tinted bento grid
  (Root Manager → manager picker, Live Logs → log console,
  Appearance → Theme Studio & wallpaper, Recovery & Expert → Tools).
  Floating jet-black bottom search pill opens an inline quick-jump
  overlay filtering every tool, log, toggle and setting.
- **Screen 2 — About & Hardware (replica).** Tapping the hero card opens
  it: cobalt radial hero with concentric rings + device model, frosted
  chips (Android version, active root manager, Prime Monir), and a
  2-column Hardware bento grid with live values (Processor, Memory,
  Storage with used bar, Display, Battery, Kernel) plus the Developer &
  Community section (Prime Monir, prime-web.netlify.app, AINCRAD MODS
  WhatsApp group). No licence text in-app, as before.
- **Blank-proof shell (diagnosis §6).** The Home page is INLINED into
  `activity_main.xml` as literal children — no `<include>` for Home, no
  `FrameLayout` host, just a plain vertical `LinearLayout` holding the
  Home ScrollView directly. Plus a second-chance post (new
  measure/layout pass + decor invalidate), a last-resort plain-framework
  fallback TextView that appears if Home is still height 0 at 2s, and
  launch-time geometry logging to logcat (page/scroll/search-pill
  width/height/alpha + Home child height) so the next field report
  comes with numbers. The floating nav pill is gone; pages are reached
  from the bento cards, the hero chevron and search.
- **Design system.** Canvas #101318 (deep charcoal-slate), accent blue
  #6E9BFF (fresh installs now default to the Cobalt accent; a stored
  accent choice is honoured), Plus Jakarta Sans, muted subtitles
  #9AA6B8, 28dp/26dp card radii, safe-area insets on both screens.
  The hero/strip/bento cards are fixed dark tints in both themes (like
  the log console), so the replica look survives Light mode on a clean
  porcelain canvas.
- **Sub-screens.** Live Logs keeps its terminal + filter chips + search
  + pause + Copy All + export; Appearance keeps Light/Dark/System +
  photo-picker wallpaper + Blur/Scrim sliders; Recovery & Expert keeps
  the expert switch + Autorun + Auto reboot + Recovery row — all now on
  the #101318 canvas.

## 2.1.0

PrimeRoot 2.1.0 — the blank-screen fix, the new logo, a premium About, and a
full Device Info A–Z sheet. `versionCode` 3, `versionName` 2.1.0, package
`com.primemonir.primerroot`. The exploit chain, kernel module, SELinux handling,
ksud staging, Autorun / Auto reboot / Modules logic, the recovery (D2) writer
and every backend behaviour are byte-identical to 2.0.0; only the interface
changed. No backend, service, system, manifest, permission or signing change.

### What changed

- **P0 — blank screen fixed.** On 2.0.0 Prime's phone showed only the top bar:
  no Home page, no hero card, no floating nav — the whole screen below the top
  bar was bare window background (proven by pixel analysis of his screenshot:
  zero non-background pixels below y≈320). Root cause, structural: the four
  pages existed only as bare `<include>` tags with no layout params of their
  own, and `showPage()` no-op'd for a page that already reported VISIBLE, so
  a stalled first paint had no repair path and failed silently. Fixed three
  ways: every `<include>` now carries explicit layout params + visibility;
  `showPage()` unconditionally asserts the selected page (VISIBLE, opaque,
  unshifted, stale animations cancelled) and re-asserts the nav pill; and a
  `verifyFirstPaint()` watchdog runs after launch and on every resume —
  if the page, the nav or the splash is ever wrong, the shell is forced
  visible again and the failure is written to logcat. The splash overlay
  also has a hard 1500ms fallback that forces it GONE even if its animator
  chain ever stalls. Full trace in `docs/PRIMEROOT_V2_1_NOTES.md`.
- **New logo.** Prime's golden-P + Android robot logo replaces the old Root-P
  vector everywhere: launcher adaptive icon (new raster foreground on the
  obsidian background, redrawn monochrome P + bolt silhouette), in-app header
  mark, splash (112dp) and the About badge. The old `prime_mark.xml` and
  `ic_launcher_foreground.xml` are deleted; the background stays solid
  obsidian `#080A0F` (a colour, not art).
- **Premium About, no licence in-app.** The Executive About is rewritten:
  logo badge in a gold-ring frame, developer showcase for Prime Monir
  (Moniruzzaman Monir — Founder & Developer, Bangladesh Prime Company of
  Industry), new intro copy, correct row icons (globe / chat / terminal /
  info) and right-pointing chevrons. No licence text is shown anywhere in
  the app any more — the licence lives only in the repo README.
- **Device Info A–Z.** The top-bar device icon (and the Tools row) now open a
  scrolling sheet with everything the public Android APIs can say: brand,
  manufacturer, model, device, product, hardware, board, bootloader,
  fingerprint, build ID, Android version + codename + security patch, kernel,
  all supported ABIs, A/B slot, uptime, CPU model + cores, RAM total/free,
  internal + shared storage total/free, battery level/status/health/
  temperature/voltage/technology, display size/density/refresh rate, and the
  full sensor list. Safe public APIs only, no new permissions; an unreadable
  value shows "—".
- **Polish.** Header mark 32dp, hero + setup + About cards lift 2dp off the
  canvas, device telemetry chips ellipsize on one line instead of wrapping,
  primary CTA with a touch of tracking. Same tokens, same accents, no AI
  slop; every polished view keeps its theme colours, non-zero size and real
  attachment — the watchdog proves it on every launch.

## 2.0.0

PrimeRoot 2.0.0 APEX — the flagship UI/UX redesign. `versionCode` 2, `versionName` 2.0.0,
package `com.primemonir.primerroot`. The exploit chain, kernel module, SELinux handling, ksud
staging, Autorun / Auto reboot / Modules logic, the recovery (D2) writer and the FAQ behaviour are
byte-identical to 1.0.0; only the interface changed. No backend, service, system, manifest,
permission or signing change.

### What changed

- **Four pages, one shell.** The single-scroll column is gone. A sticky scroll-aware Top App
  Bar (status-bar padded, theme toggle, Device & Kernel Info sheet) sits over a 4-page host —
  Home (Command Center), Tools (Kernel & Root Lab), Logs (Live Diagnostic Console), Settings
  (Theme Studio, Wallpaper Engine, Executive About) — switched by a detached floating morphing
  pill nav (64dp capsule, 16dp above the gesture bar, spring dampingRatio 0.72 / stiffness 380,
  CLOCK_TICK haptic, 220ms cross-fade + 8dp slide). Back goes to Home first, then out.
- **Root-P identity.** The launcher icon and in-app mark are the prompt's Root-P geometry
  (gold 5dp stroke P + bolt + 3 root-node circles, no rings/disc), on a solid obsidian
  background; the monochrome themed icon is the same paths in black. Crash-proof splash:
  dark `#080A0F` window background (no white cold-start flash) + 650ms Root-P reveal.
- **Design tokens.** Obsidian Pro dark (`#080A0F` / `#10141D` / `#171C28` / `#1E2433`) and
  Ceramic Studio light (`#F3F5F9` / `#FFFFFF` / `#EAEEF5`); 4 pro accents (Gold `#D4AF37`,
  Emerald `#10B981`, Cobalt `#3B82F6`, Crimson `#EF4444`) resolved at runtime with WCAG AA
  on-accent text; Plus Jakarta Sans (variable, bundled) for the UI with Noto Sans Bengali
  fallback, JetBrains Mono for telemetry/log; radii 20/12/28/32dp; >=108dp bottom padding.
- **Home Command Center.** Hero Root State Reactor Card with breathing status dot, 3-Step
  Lifecycle Strip (Patch → Reboot → SU Active), dual-channel telemetry (progress % | SU state,
  JetBrains Mono), and a 1–2 line diagnosis with the next action. The 54dp primary CTA stays
  "Run exploit" with its two-tap confirm (there is no reboot action in the app to rename it
  to); the manager + device telemetry chips sit in the setup strip below it.
- **Tools Kernel & Root Lab.** Grouped cards — Core Setup (KernelSU Modules + live-state
  pill), Expert Automation (Autorun / Auto reboot, locked behind an Expert badge + Unlock
  button until Expert Mode is on in Settings), System Utilities (Recovery row, SU /
  Environment Self-Check dialog, Device Info sheet).
- **Logs Live Diagnostic Console.** The log is always on now (the advanced-log toggle is
  gone); filter chips (ALL / INFO / OK / WARN / ERR), search, pause/resume, auto-scroll,
  copy-all to clipboard, export to Downloads. The keyboard hides the pill nav.
- **Settings Theme Studio + Wallpaper Engine.** Live Mini-Preview card, Light / Dark /
  System segmented control, 4 accent swatches with a selection ring (live, no recreation).
  Wallpaper engine: 5 ambient canvases (none / dots / grid / rings / wave — static draws,
  no animation loop) plus a custom photo picker (ACTION_OPEN_DOCUMENT, downsampled to
  ≤1440px, saved to filesDir/custom_wallpaper.jpg, blur + contrast scrim sliders, Reset).
  Executive About: version + ABI, Developer Card (Prime Monir), Website / WhatsApp / Changelog
  / Credits rows. Expert Mode lives here now, not in a separate activity.
- **Motion & access.** Cubic-bezier `0.2,0,0,1`; enter 220ms / exit 160ms; every animation
  respects reduced motion (springs jump to target, pulse becomes static, splash is instant).
  TalkBack labels on the nav tabs and icon buttons; 360dp + 1.3x font scale layout holds.
- **Docs.** `docs/PRIMEROOT_V2_AUDIT.md` (Phase 0 forensics) and
  `docs/PRIMEROOT_V2_DESIGN_NOTES.md` (senior-architect decisions) ship in the repo.

## 1.0.0

PrimeRoot 1.0.0 — the DirtyFrag 1.18 fork, rebranded. `versionCode` 1, `versionName` 1.0.0,
package `com.primemonir.primerroot`. The exploit chain, kernel module, SELinux handling, ksud
staging, Autorun / Auto reboot / Modules logic, the recovery (D2) writer and the FAQ behaviour are
byte-identical to upstream 1.18; only the interface, the themes and the branding changed.

### What changed

- **New brand.** App name PrimeRoot, package `df.root` → `com.primemonir.primerroot`, new gold
  "P + bolt in double rings" mark (from the Prime-Patch design language: deep navy ink, brass
  gold, pale cool surfaces) replacing the grenade everywhere — launcher icon, in-app mark,
  monochrome themed icon. The old grenade source (`tools/icon-source.png`) is gone.
- **New screen.** One scrolling column — header, status, run, setup, options, log — instead of
  the One UI-inspired card stack. No draggable cards, no hide badges, no toolbar pills, no KSU
  morph: pick a manager → run the exploit → rooted status. The overflow menu is gone; its Expert
  Mode switch lives in Settings, and the GitHub link lives in About.
- **Premium themes, no AI slop.** Light and dark themes that follow the system, with a Light /
  Dark / System switch in Settings (no appcompat — the night mode is applied by overriding
  `uiMode` in `attachBaseContext`). Manrope for the UI, Fraunces for the wordmark and status
  words, JetBrains Mono for the log. Deep navy `#0E1B2E` + brass gold `#C9A227` on warm paper
  `#F7F5F0` (light) / ink navy `#0B1524` (dark). No purple, no blue gradients, no neon.
- **Wallpapers.** Subtle grid / rings / dots patterns drawn behind the main screen
  (`WallpaperView`), or plain. Theme + wallpaper apply across the whole app.
- **Settings > About.** Developer Prime Monir (Moniruzzaman Monir), his websites
  (prime-web.netlify.app, prime-monir.netlify.app), the AINCRAD MODE WhatsApp group, Telegram
  (@Primemonir), YouTube (@pm-tech01), the source link, and the DirtyFrag / DFRoot credit.
- **Log.** Dark console panel in both themes, JetBrains Mono, same line filtering and headers.
  The finished log (and its share button) is always reachable once a run has finished; the
  advanced-log switch still gates the live view during a run.
- **Recovery.** The Odin pill is now a Recovery row in Options with the same dot and verdict;
  tapping it opens the same dialog (four verdict rows + Recovery Writer + Autorun Writer).
- **Update check.** The version line under the wordmark turns gold and reads "Update" when a
  newer PrimeRoot release exists; it points at this repo's releases.
- **Build.** GitHub Actions builds the release APK on every push/tag (`build-primerroot` job);
  R8 stays on (`minifyEnabled`, `shrinkResources`, proguard keeps for the app package and the
  `d2` harness). If no `KEYSTORE` secret is set, the workflow generates a throwaway keystore so
  the build still succeeds — add the secret for a stable release signature.
- **SDK.** `compileSdk` / `targetSdk` 37 → 36: the API 37 platform is not published in the
  public SDK repository yet (verified 2026-12-08), so neither a local build nor the Actions
  build can fetch it. Nothing in the app calls an API above 31. Bump both lines to 37 when
  Google publishes the platform.
- **Removed.** Simplified Chinese strings (the `values-b+zh+Hans` translation described the old
  strings, so it is dropped rather than shipped stale), the One UI custom views
  (`CardStackLayout`, `DraggableCardView`, `CardLayoutStore`, `OneUiSwitch`, `BottomFadeView`),
  the Inter font.

## 1.18

Based on upstream DFRoot 4.6 - 4.7, plus one commit cherry-picked from upstream master (`7a6513a6`,
PR #185). `versionCode` 35, `versionName` 1.18.

### Simplified Chinese joins, and every UI string had to move for it
PR #145 (`@edgeval`), restored after the branch behind it was deleted - the commits were still reachable
from the PR's own ref, so the change came back whole. It adds `res/values/strings.xml`, the file this app
never had, with `values-b+zh+Hans/strings.xml` beside it: every `android:text` and `contentDescription` in
`activity_main.xml`, and every literal `MainActivity` used to paint with, now resolves through `R.string`.
`res/xml/locales_config.xml` plus `android:localeConfig` names the two locales the app answers in. The
app's own word stays put through it: `android:label` reads `@string/app_name`, marked
`translatable="false"`, so the headline the update pill sizes itself against is the same word in either
locale.

The advanced log is translated at display rather than at source. `ExploitRunner`'s lines are the parse
keys - `"=== SETUP ==="`, `"app version: "` - and the UI reads back what the chain wrote, so translating
where a line is produced leaves the parser staring at text it no longer matches. `localizeLogLine()` runs
inside `styleLogLine()` instead: `logBuffer` and the file `saveLog()` writes stay English, the screen
reads Chinese. Three case-foldings on that path gained `Locale.ROOT` along the way - folding `init`
through a Turkish locale gives `İNİT`, which `isHeader()` no longer matches, and rewriting an older run's
`=== EXPLOIT FAILED ===` marker gives a dotless `ı` the next normalising pass cannot find.

Honest limits. The wording is the contributor's and stays unproofread here. What has been watched since
is the matching itself: on an SM-S931B under One UI 9, putting Simplified Chinese above English in the
system language list brought up Chinese headlines, card titles, switches and log panel on the next launch,
and taking it back out returned English. On this vendor that list is the only lever - One UI 9 offers no
per-app language switch for DirtyFrag, and `android:localeConfig` registers nothing there. The same
matching is what carries Chinese at API 31 and 32, where `localeConfig` (API 33) does not exist and the
app simply follows the system locale. The saved log is the part not re-measured: `saveLog()` writes
`logBuffer`, which the display-time translation never touches, so a Chinese session still saves English.
The three boolean-label helpers in `D2Status` died with the change - yes/no, on/off and
supported/unsupported are chosen from resources now, where the row is built.

### Android 12 can install: `minSdk` 32 -> 31
The floor of 32 came down with upstream's initial commit rather than from anything this fork needs, and
nothing in the app calls an API above 31 - so it kept every Android 12 phone out at install time for no
reason. `IpSecManager` and `UdpEncapsulationSocket` are API 28, the device-protected storage context the
bootstrap reads is 24, and both splash-screen theme attributes arrived in API 31. The only place the old
floor had actually been load-bearing was `readLastLog()`, which 1.17 moved off the API 34 `Matcher`
overloads onto the ones carried since the first API level.

Widening who can *install* is not the same as widening who can root, and this is where the honest limit
sits. The embedded module table still bottoms out at `dfroot-android12-5.10.ko`, and that token is the
kernel's GKI level, not the Android version the user sees: an Android 12 phone on a 4.19 or 5.4 kernel
now installs, runs the chain and stops at `Unsupported kernel 5.4 android 11` in the log - the same
stop issue #113 reports today from the far side of the install gate. The failure is better, not fixed:
it explains itself instead of refusing the APK. The kernel floor is its own problem (#113, #132, #138)
and this does not touch it.

### Falls back to `libbase.so` when the `libc++` hook target is unusable
Cherry-picked from upstream (`7a6513a6`, PR #185) and it applied cleanly, because this fork's `exp.c`
never touched `patch_hook`, `struct PatchRestore` or the tail of `exploit()`. When the hook target's
offsets cannot be located, `patch_hook` returns 1 and the run stopped there; it now retries the same
shellcode against `android::base::LogMessage::~LogMessage()` in `libbase.so`, a destructor that also
runs when `init` reaps an orphan and often sits in a stretch with more executable slack than the
`libc++` ostream constructor. Nothing else in this tree had to follow it: `patch_hook` returns 1 from
`find_hook_target` before it records anything on the `PatchRestore`, and `cleanup()` unwinds whichever
library `g_libcxx_r` ended up holding, so the fallback restores with no second record - and a run
where both targets fail restores nothing at all, `valid` never having been set, which is correct
because nothing was written. `patch_ko` and `helper.c` are untouched by the hunk. It compiles in the
arm64-v8a native build that picked it up; it has not been watched firing on a device that needed it.

### Disabling modules no longer costs the root on a device that has none
`disable_modules()` aborted the bootstrap when `opendir("/data/adb/modules")` failed. A manager that
has never had a module installed has no such directory - the ordinary state of a fresh KernelSU - and
the abort was not a warning: `main()` touched `/dev/dfme1` and returned before ksud was ever started,
so the run ended with no root at all. That made the Modules card's OFF switch unusable on exactly the
devices that reach for it, since disabling modules is what someone whose module is bootlooping the
phone asks for first. ENOENT now reads as "there was nothing to disable", which is what the switch
wants anyway, and the chain continues to ksud; any other errno is still a real failure (permission,
I/O) and still aborts with `dfme1`. The fix says nothing out loud: bootstrap has no stdout channel,
its only voice is the dfm and dfme nodes `exp.c` polls, and a step that succeeded quietly has nothing
to report.

### "Hooked" stopped being reported as "rooted"
`/dev/df` is not a root marker. The shellcode creates it with `O_CREAT|O_EXCL` (`libcxx.S`) as a
one-shot mutex and returns without running its payload on every later hit of the hook, so the node
proves the payload started and says nothing about the stages behind it - module load, bootstrap, ksud,
the su bind - any of which can fail on a boot where the node exists. Such a boot was described as
rooted: `ExploitRunner.run()` returned 0 the moment it saw the node, which wrote `last_run_success`,
which put "Verified" on the two-step bar. `canRun()` blocked the same boot on the same node with no
explanation, so the pill read as "try again" for a retry that cannot work - an unprivileged app cannot
unlink a node in root-owned devtmpfs, and nothing in this tree unlinks it.

`RootState` is now the single reader of the node and states the boot as ROOTED, HOOKED_NO_ROOT or
NOT_HOOKED, and the UI stops collapsing the middle one into either neighbour: the bar draws patch 100%
with root "No su" instead of an empty strip or a false Verified, the Run pill reads Reboot and stays
locked with the reason in the log, and the verdict after a run weighs the return code from `exp.c`
against what the boot can prove instead of trusting one of the two. `BootReceiver` says which half of
"already hooked" it is before spending a wakelock on a payload that will not run.

The reading has a floor worth naming: su presence is checked at the three bind points `D2Writer`
already uses, so a manager that binds su somewhere else reads as HOOKED_NO_ROOT. That is why nothing
in the wording claims the device failed, and why reboot is the right advice under either reading.

### Carries the 1.18 identity

`versionCode` 35, `versionName` 1.18, bumped in `app/build.gradle.kts` and read from there by the version
pill, the `app version:` line `ExploitRunner` writes into every log and the rest of the UI through
`BuildConfig` - so that one file is where the identity lives. What had to change was how a build of this
tree identifies itself: `master` already carried every entry in this section, and the only builds of it
anyone could install were the `DFRoot` artifacts of the `Build` workflow, which up to then announced
themselves as 1.17 and so were tellable apart from the installed release only by their `minSdk`.

Renaming this section from `Unreleased` to `## 1.18` is the release step, and it is load-bearing rather
than cosmetic: the workflow scrapes release notes by matching the heading against the tag (`v1.18` ->
`## 1.18`), which is why the same section could feed the pre-release builds and then the release notes
without being rewritten twice.

## 1.17

Based on upstream DFRoot 4.6 - 4.7, merged into this fork. `versionCode` 34, `versionName` 1.17.

### D2 - the download-mode authorisation byte, read and written from the phone
- The DL/Recovery row is now read from the vault instead of assumed. The record is
  `[lock, maintenance, at_command]`, and the row says **D2 Blocked** on exactly `[1, 0, 0]` - the one
  triple the bootloader refuses Odin on - and **Allowed** otherwise. `Unknown` until the vault answers,
  **Not gated here** where the firmware never gated download mode.
- Byte 2 can be authorised or cleared from the app, behind Expert Mode. Every call is one
  read-modify-verify: read the `DMC` vault, refuse a record whose first three bytes are not each 0 or 1,
  change only byte 2, write it back, re-read it, and report `written` only when it stuck.
  `already-authorized`, `write-failed`, `verify-failed` and `unsupported` stay separate outcomes, and
  nothing retries a blind second time.
- The writer is a one-shot process, not a daemon: a 5.5 kB launcher `execve`s `app_process64` with this
  app's own installed `base.apk` on the classpath, and the harness drops itself to uid 1000. Nothing is
  copied to disk, nothing is injected into `system_server`, no sepolicy rule is added, and nothing stays
  resident - `ps -A` after a run holds none of it. Measured on the SM-S931B. Not watched end to end:
  booting patched firmware into Odin and seeing it accepted. The full write-up, including that gap, is
  [docs/d2-download-mode-writer.md](https://github.com/mitschud/DirtyFrag/blob/v1.17/docs/d2-download-mode-writer.md).

### Autorun Writer honours its word while the app is running
- A reboot clears the vendor byte, and DirtyFrag's root is a page-cache patch, so with the switch on and
  Expert Mode armed the app re-reads the vault and writes the byte again at each reroot - once per root,
  because a refused `su` is a state and not a retry cue. The boot path stays, but on this vendor it
  cannot be the only one.
- A write the switch makes on its own is reported in the run log, not only in logcat.
- The recovery reading now follows root: the card repaints when `su` appears or leaves the path, instead
  of going on showing the answer it computed before a reboot.

### UI
- One verdict row, **DL/Recovery**, replaces "Download Mode", "Recovery Mode" and "Last Check"; the
  writer switch's thumb *is* the authorisation byte, so that byte has no row of its own; the recovery
  card is two switches at one fixed width; and switches are only offered where there is a gate to write
  behind.
- The app carries no androidx at all, and the pill paints its own fill - which also brings the share
  circle back on screen, where it had been laid out past the left edge.

### Engine - upstream 4.6 - 4.7
- The instruction patch stopped guessing prologues: it writes `BTI C`, `MOV x0, #0`, `RET` at the
  function entry instead of decoding preambles and picking `retaa`/`retab` per SoC.
- On kernels built without `CONFIG_SECURITY_SELINUX_DEVELOP`, the module reads `selinux_state` back and
  patches `avc_has_perm` and `avc_has_perm_noaudit` to return 0 (upstream #172).
- A Log buffer size of Off in Developer Options is now reported up front instead of turning up later as
  an unexplained timeout (upstream #173).

### Fixed - the Android version that picks the LKM (issue #73)
- The kernel's GKI level picks the module, read from `uname -r` and `ro.vendor.build.version.release`
  rather than the marketing version - which on an `android15-6.6` phone reports `17`. Where a level has
  no exact row the nearest one is taken, ties broken downward, and the run log says which module was
  guessed. Kernels with no row are still refused, not guessed at.

### Fixed - opening a saved log crashed below Android 14
- `readLastLog()` used `Matcher` overloads that only exist from API 34 while `minSdk` is 32, so Android
  12L and 13 threw `NoSuchMethodError` as soon as a log file was read. The overloads that have existed
  since the first API level do the same job.

### LKM - all eight modules ship in the APK
- The eight tracked `app/src/main/jni/ko/dfroot-<KMI>.ko` are rebuilt from the merged source of this
  tree, not the 1.16-era binaries.
- They reach a phone embedded in `lib/arm64-v8a/libdfroot.so` through the `.incbin` block in `exp.c`, so
  there is no `ko/` entry in the APK to look at. This release's APK was checked file by file: its
  `libdfroot.so` holds all eight byte for byte, 97,280 of its 124,568 bytes, and they are the tracked
  copies from this tree.

### Upstream
- Watching [chisewaguri/DFRoot](https://github.com/chisewaguri/DFRoot/tree/upstream-standalone), which
  drops the separate bootstrap binary and has the module exec the manager's own `libksud.so`. Worth
  taking once it is rebased onto upstream 4.5 and lands upstream.

## 1.16

Based on upstream DFRoot 4.5 (upstream 4.2 - 4.5 merged into this fork).

### Engine - vendor hardening is patched in place instead of removed (issue #21)
- The kernel module no longer runs `rmmod oplus_secure_harden`, `rmmod oplus_security_keventupload` and
  `rmmod oplus_security_guard`. Removing those modules on an Oppo/OnePlus kernel tripped the vendor
  security anti-tamper path and the device rebooted to a black screen on every run - reported on a OnePlus
  Ace6 (VT0X5AOWUU7U/ocloud-cn, N123, ColorOS 16.0.7.101).
- A new `patch_fn_ret_zero()` writes `mov w0, #0; ret` over the first two instructions of the handlers
  that were causing the trouble, so the modules stay loaded and their checks simply return allowed. It is
  applied to `oplus_exe_block_ret_handler` and `oplus_root_check_post_handler`, found through
  `module_kallsyms_lookup_name`, and to Samsung's `task_defex_enforce` and `task_defex_user_exec`, which
  in 1.15 were kprobes that rewrote `x0` on every hit. The patcher skips a `BTI`/`PACIASP`/`PACIBSP`
  preamble and emits `retaa`/`retab` only when the SoC really has pointer authentication.
- `call_usermodehelper_exec` is called with `UMH_WAIT_EXEC` instead of `UMH_WAIT_PROC`, so the module no
  longer waits for the helper's exit status. That wait is the other half of the MTK reboot, and the status
  it reported is what a Samsung saw as `returned 256` in 1.15 (issue #5). The helper command is now simply
  `touch /dev/dfm0; exec /data/user_de/0/df.root/bootstrap`, so the `exit 0` workaround from 1.15 is gone:
  there is no longer a failing command at the end of the chain to mask.
- Housekeeping around the module: it now fails its own init with `-ENODEV` to get itself unloaded, and
  bootstrap runs `rmmod dfroot` once late-load has finished and before a soft-reboot, rather than only at
  the very end where a reboot skipped it.
- The `.ko` keep their `.note.gnu.build-id` section. Upstream stopped stripping it, which is what kept a
  Galaxy A34 (SM-A346M, kernel 6.6.92) from loading the module at all.

### Engine - the payload gets a place to live on more devices
- The loader used to put the shellcode straight after the end of the executable `PT_LOAD` segment and give
  up if the remaining slack in that page was too small, with a bare `[-] Failed to find a suitable code
  cave`. It now scans the executable segment for a run of zero bytes - the alignment padding between
  functions - that is big enough, prints the offset it chose, and reports the largest run it found when
  there is none, so a log says something useful instead of nothing.
- The hook site preamble is now recognised properly: `PACIASP`, `PACIBSP`, `BTI`, `BTI c`, `BTI j` and
  `BTI jc`, up to two words deep, where before only `PACIASP` and one form of `BTI` were handled once.
- With the shellcode no longer always at the end of the segment, the branch back to the hook and the saved
  first instruction were being written into the wrong buffer, which produced a patch that crashed instead
  of hopping. Both are now written into the padded buffer that is actually placed in the cave.

### App
- The run banner in the advanced log opens with `app version:`, so a pasted log says which build produced
  it; it reads the same `BuildConfig.VERSION_NAME` the header used to carry.
- `run()` is `synchronized` and returns early when `/dev/df` already exists, so the boot autorun racing a
  manual tap no longer re-hooks over the first run and corrupts it.
- The manager check became a `hasKsud()` helper, which tests `nativeLibraryDir` for null first.
- The interface keeps its own scale. Every measurement in it belongs to one screen width in dp - the Run
  pill is 48% of its parent minus a fixed 66dp, the toolbar and the 54dp circles are fixed dp holding sp
  text - so a single One UI screen zoom step throws the pill allowance off and clips the title, and default
  zoom breaks it outright. `MainActivity` now wraps its base context through `ScaleFix`, which derives a
  density from the real pixel width so the app always lays out at 384dp, the width of a Galaxy S25 at
  450dpi, and pins `fontScale` to 1.0 because the Font size slider breaks those same containers on its own
  account. The correction is capped at 30% either side of what the device reports, and it returns the base
  context untouched at the calibration width, so a device already there pays nothing. Verified on a Galaxy
  S25 (SM-S931B): identical at every screen zoom and font size step. The price is that the system's own
  Screen zoom and Font size no longer apply inside the app.
- Wide screens are the known gap in that lock, not a solved case. The correction is capped at 30% either
  side of the density the device reports, and a foldable opened flat, or a tablet, needs more than that to
  reach 384dp from its pixel width, so there the canvas settles wider than the layout expects instead of
  exactly on it. Phone widths are what was measured and verified; a foldable or tablet runs, but the pill
  allowance and the toolbar alignment are not guaranteed to hold there.
- An **Odin** pill sits left of the menu button in the toolbar, cut from the same cloth as that button - the
  same 44dp height and the same #1C1C1C capsule - and its dot says whether this firmware will let the device
  into Odin. Galaxy firmwares from around April 2026 answer download mode with a D2 error while the device
  has a lock-screen credential, because `DmcService` in `system_server` writes `[lock, maintenance,
  at_command]` into a vaultkeeper trustlet in the TEE and the bootloader refuses Odin on `[1, 0, 0]`. That
  vault is behind a signature-or-privileged permission, and DirtyFrag is deliberately not a root client - it
  is the tool that gets you root, so it has to work on a device that has none - which is why reading the
  vault, as an earlier attempt at this feature did, could only ever answer "unsupported" on a real Galaxy.
  Instead it reads the two inputs the vault is built from, both public API: the lock-screen credential
  through `KeyguardManager`, and Samsung's maintenance mode through the Settings provider. Green means
  download mode is not gated, red means it is, and grey means this device does not gate download mode at all
  - which is also what a non-Samsung device now gets instead of a pill that vanished, so the control is
  always there to explain itself. Tapping it opens a submenu of the three facts behind the dot - Lockscreen
  Yes/No, Maintenance Mode On/Off, Device Supported/Unsupported - in the same card as the overflow menu,
  which beats a coloured dot you have to argue with by cable; the same line still goes to logcat.
  `at_command` is the one input an app cannot read; it is assumed cleared, which is what it is after every
  boot unless a service tool has just authorised the device, and that can only make the dot too pessimistic,
  never too optimistic.
- No more toasts. Nothing in this app should be announced over the bottom of the screen for a second and
  then vanish: resetting the layout, flipping the KSU modules switch, tapping a manager that cannot be
  launched. The modules switch already says what it did in its own subtitle, the reset is visible in the
  stack itself, and the two that looked like errors cannot strand the user - the manager launcher is only lit
  when there is something to launch, and a manager with no launchable activity goes to logcat.
- The version number is out of the header and the update announcement has taken its place. The header is the
  app's name, the **Odin** control and the menu button; when the release check comes back with something newer,
  a lime capsule wipes in from the left edge over the word **DirtyFrag** and reads **Update**, one tap from the
  release page. What it replaces is a small pill over the version digits, drawn inside the title's own text
  line: 10.8sp next to a 24sp word is not readable at arm's length, and it reserved its width from the first
  frame whether or not an update was flagged, which with the wider Odin pill beside it left the title ellipsized
  - "DirtyFrag…", version pill and all. A span cannot be the 44dp module everything else in the header is, so
  the announcement is a View now, with 24dp of air on each side of its word: 158.9dp measured on a Galaxy S25
  (SM-S931B), left edge on the headline's own, 54dp still clear of the Odin pill. An up to date header pays
  nothing for it - the pill does not exist until the check answers, and the title no longer shares its line with
  anything it has to make room for. The version is not lost, only relocated: `version <x>` to logcat on every
  start, `app version: <x>` in the run log.

### Managers
- zandatsu07's KernelSU-Next is no longer listed as a Samsung manager, following upstream: it only
  worked on S23 and below with kernel 5.15, so it is dropped from the list until it works on every
  Samsung device. diabl0w's KernelSU stays the Samsung manager and the non-Samsung list is unchanged.

### Fixed - unsafe getprop fallback
Upstream added a fallback for kernels that leave the Android version out of `uname -r`, reading
`ro.vendor.build.version.release`. It never checked the `popen()` result and rebuilt the version string
with `sprintf` into a 15 byte stack buffer from a 5 byte read, so a long or non-numeric property
overflowed it. The property is now read into a zero-initialised buffer and only a leading integer is
accepted, which is all the caller wants. The same hardening shipped in
[k10halifa/Dslice](https://github.com/k10halifa/Dslice).

### Built
- The eight embedded kernel modules are rebuilt by CI from this source and committed, so the APK carries
  exactly this engine.
- The bundled Inter variable font is subset down to the glyphs the app can render: 2,937 glyphs and 2,852
  codepoints become 829 and 427, 879,708 bytes become 239,308, and that takes **332,804 bytes out of the
  APK** - 2.26 MB down to 1.93 MB, about a seventh of the download. It is the same font: Inter carries no
  hinting tables at all, so a subset cannot change how a surviving glyph rasterises, and that was checked
  rather than assumed - both fonts were instantiated at the two weights `res/font/inter.xml` declares and
  every contour coordinate and advance width compared over 86 characters, which is every character the app
  can put on screen, at zero differences. Both variation axes and all nine named instances are kept, and the
  only OpenType features dropped are the ones that are off unless something asks for them (stylistic sets,
  `cv01`-`cv14`, `ss01`-`ss08`, `dlig`, `frac`, `aalt`, ...). What is left covers Basic Latin, Latin-1,
  combining marks, general punctuation, arrows, geometric shapes and dingbats. Anything outside that is not
  lost: Android falls back per character, so a Cyrillic module description renders in the system font the
  way emoji already did. `tools/subset_font.py` regenerates it, with `--latin-only` and `--wide` presets if
  the coverage needs to move either way.
- `android:debuggable="true"` is gone from the manifest, where upstream has carried it since its first
  commit. It is not free: a debuggable APK can be `run-as` and ptraced by anything that has adb, which for
  this app means readable preferences - the chosen SU manager, the module and autorun switches - and an
  injectable process sitting next to an exploit. Nothing in the app needs it and no code path reaches for a
  hidden API, so removing it changes no behaviour. Debug builds are still debuggable, because the debug
  build type does that on its own.

## 1.15

### Movable card UI
- The four cards are a stack you can rearrange. Hold one and it snaps under your finger, drop it where
  you want it and the rest settle around it. The order is kept, so it survives a reboot and a re-run
  of the exploit.
- Every card except SU Manager can be hidden with the minus chip on its edge - the SU Manager card
  refuses to be hidden so the stack can never be emptied by mistake - and **Menu -> Reset layout**
  brings the whole stack back.
- The advanced log belongs to the "Show advanced log" card: it hangs off that card's bottom edge,
  travels with it, and takes its room with it the moment the card is lifted or hidden.

### Engine - the run no longer dies at the verify stage (issue #5)
- The kernel module's usermodehelper command is a `sh -c` chain that ended in
  `rmmod oplus_security_guard`. Those three `rmmod` calls are Oppo/OnePlus only, so on every other
  kernel the last command failed, `sh -c` returned its exit code and `call_usermodehelper_exec`
  reported `returned 256` - the bootstrap never started and the run stopped at the verify stage. The
  chain now ends in `exit 0`. Found and verified by @BrokenByteOfCode on a Samsung A07 4G (SM-A075F,
  android16-6.12).
- The eight embedded kernel modules were rebuilt from this source for this release, so the fix reaches
  devices through the APK.

## 1.11

Based on upstream DFRoot 4.1 (upstream 3.0 - 4.1 merged into this fork).

### Engine - upstream DFRoot 4.0 merged
- OPPO/OnePlus bypasses added to the kernel module
- the OPPO security modules (`oplus_secure_harden`, `oplus_security_keventupload`,
  `oplus_security_guard`) are `rmmod`-ed before the bootstrap handoff
- unneeded kprobes removed from the module
- upstream v4.0 release work: compile cleanup, minified release build, smaller APK
### Engine - upstream DFRoot 4.1 merged
- soft reboot now works with every KernelSU derivative. `dfroot.ko` keeps its kprobes in static
  globals and gains a real `module_exit`, so the bootstrap can `rmmod dfroot` once late-load is
  done instead of the module self-unloading by failing its own init; the ksud `soft-reboot` is
  execed in the `u:r:ksu:s0` context only after the late-load process has exited
- the manager picker lists only apps that actually ship `libksud.so` - this fork already did that,
  so the behaviour is unchanged
- the eight embedded kernel modules were rebuilt from the 4.1 `lkm/dfroot.c` (one per KMI, built by
  this repo's CI), so the shipped modules match the marker table the app reads

### DirtyFrag
- Every run log starts with a device banner - manufacturer, model, Android version, security patch
  level and kernel version - so a pasted log can be triaged without asking follow-up questions
- The log header is a plain "SYSTEM" line instead of a firmware build token
- The launcher icon is a vector (adaptive foreground, background and monochrome) instead of five
  PNG densities: the APK is 2.24 MB instead of 2.91 MB
- The progress bar is strictly linear: the run bar reaches 100% when the module is in, and only
  then does the verification bar start moving
- Build moved to AGP 9.4.0 with compile/target SDK 37
- BakaSU is listed as a manager for non-Samsung devices
- zandatsu07's KernelSU-Next is listed as a manager for Samsung devices

### Samsung devices: which manager to install
Samsung firmware enforces its own KDP/DEFEX credential handling, so a stock KernelSU build cannot
take root there. Use one of the Samsung builds of KernelSU or KernelSU-Next instead:

- [diabl0w's KernelSU](https://github.com/diabl0w/KernelSU/releases/tag/samsung-v1.0)
- [zandatsu07's KernelSU-Next](https://github.com/zandatsu07/KernelSU-Next/releases/latest)

Install it, pick it in DirtyFrag, and turn on Auto reboot if you want the soft reboot.

### Not in this release: the BakaSU manager
During this cycle the Samsung KDP/DEFEX handling was ported into BakaSU (ex-ReSukiSU) so that
Samsung devices could use it as the manager. The port does not work yet: on the test device
(SM-S931B) the device breaks right after the grant, and a control build with the port compiled out
fails the same way, so the fault is not the port itself. It is not part of 1.11 and will be merged
later once it is fixed. Until then Samsung devices must use one of the Samsung builds linked
above.

## 1.10

Based on upstream DFRoot 3.3 (upstream 3.0 - 3.3 merged into this fork).

### Engine
- The exploit is no longer a JNI library: it runs as a staged executable and hands off to a
  bootstrap binary. The bootstrap reads the app's device-protected settings, adopts the zygote
  environment, sets partitions read-only, optionally disables all modules, and only then starts the
  SU daemon
- Runtime kallsyms resolution of `kern_path`, `invalidate_inode_pages2` and `path_put`, which fixes
  namespace violations on some Android 13 kernels
- `__nocfi` annotations on the kernel module - the upstream issue #68 class of crashes on kernels
  with control-flow integrity
- libc++ restore-ordering fix
- `ksud` is staged from the selected SU manager instead of being bundled with the app. The APK is
  2.9 MB instead of 6.5 MB

### DirtyFrag
- Pick your SU manager inside the app; Run stays disabled until one is selected
- KernelSU Modules and soft reboot now work without root
- Autorun keeps its Expert-mode gate and its failed-run interlock
- SU-manager launcher button: a circle while a run is in flight, opening into a "Manager" pill once
  root is verified
- Save the log to Downloads from the circle beside the run pill, available after any finished run
- Neutral grey press highlights throughout, and the Material purple tints are gone - including the
  purple flash for a moment on cold start
- The eight prebuilt kernel modules are committed so that a clone of this repository can build

## 1.08
- KernelSU Modules toggle
- Clearer status text and a refresh when returning to the app

## Earlier
See the release notes on the releases page.
