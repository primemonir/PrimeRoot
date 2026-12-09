# PrimeRoot 1.0.0 — FINAL (Production Release)

**Release:** 2026-12-09 · `versionName` 1.0.0 · `versionCode` = 8 + `GITHUB_RUN_NUMBER`
(next run → 22) · signed with the permanent key (`PRIMEROOT_*` secrets).
Built on top of v6.0.0 SOVEREIGN (commit 271e1d46).

Backend / exploit / kernel module / manifest / permissions / package ID
(`com.primemonir.primerroot`) untouched. Default theme stays SYSTEM.

## §1 — Critical bug fixes

### 1.1 Header thickening (P0)
- Root cause: the decor also fitted system windows, so after any
  recreate (theme toggle) the content started below the status bar AND
  the header added `statusBarPx` again — a ~48dp dead gap persisting
  until the next cold start.
- Fix: `Window.setDecorFitsSystemWindows(false)` once in `onCreate`
  and re-asserted on every `onResume`; one single inset path in
  `applyHeroSafeArea()` (top bar height = `statusBarPx` + 44dp,
  About scroll top margin = `statusBarPx` + 44dp + 8dp). Header height
  never changes by 1dp across repeated System↔Light↔Dark toggles;
  Hero Card never clipped at the top.
- Note: this app is a Views app (no Compose), so the fix uses the
  framework `Window` API, not `WindowCompat`.

### 1.2 Real kernel version
- New `KernelInfo.java`: `Os.uname().release` → `System.getProperty("os.version")`
  → first line of `/proc/version`, extracting the release token.
  Short form via regex `^(\d+\.\d+\.\d+(?:-android\d+)?)`; last resort
  `"unknown"` — never `"—"`, never empty.
- Displayed in: the Kernel bento on About Device, the Home Hero
  telemetry strip ("Android <ver> • Kernel <shortVer> • v1.0.0"),
  About model sub-line, and the full string in Full A–Z Telemetry.

### 1.3 Manager desync + duplicate buttons
- New `refreshManagerDisplays()`: the ONE reactive selected-manager
  state. Home hero version line ("Version 1.0.0 · Prime Patch"),
  SU caption, bento badge, hero Open pill, Tools row, Logs header,
  Settings row and About chip all read from it — Prime Patch shows
  Prime Patch everywhere, never a stale KernelSU-Next/KSU-Next.
- Deleted the redundant full-width "Open root manager" button.
  Kept: primary Run CTA (or "✓ Root Active") + compact 2-column row
  "Open <Active Manager>" (emerald pill when rooted) + "Reboot Device"
  (crisp bordered pill, #F1F5F9 icon & text in Dark Mode).
- "Version 1.0.0" never truncates (monospace 11sp, weight-1, no
  ellipsize). The red ring on the Dark theme circular toggle is gone
  (neutral 0x40FFFFFF halo).

### 1.4 Settings visibility & icons
- Theme segment: the selected segment carries its own solid accent
  fill (8dp rounded pill) + high-contrast onAccent text — the old
  sliding indicator measured its parent while Settings was GONE
  (width 0, never retried), leaving white "Light" text on bare
  light-gray. Indicator deleted entirely.
- Accent swatch: the selected circle always shows a crisp outer 2.5dp
  ring (tinted to the accent) + a centred high-contrast checkmark
  (`bg_swatch_ring.xml` + `ic_check`, toggled per swatch in code).
- Icons: Tactile Haptics → `ic_vibration.xml` (phone + waves),
  Reduced Motion → `ic_motion.xml` (speed streaks + spark),
  Tools Recovery → `ic_shield` (was a plain gray dot).

### 1.5 Duplicate Developer card + Passport truncation
- Deleted the second "Developer & Community" card from About Device;
  the spotlight card is the ONE unified Developer & Brand card
  (Prime Monir · Moniruzzaman Monir · Founder & Lead Developer,
  Website prime-web.netlify.app, Official Community AINCRAD MODS
  WhatsApp Group, What's New in v1.0.0, Open-Source & Credits).
- Passport eyebrow: concise tracked "PRIMEROOT • DEVICE PASSPORT" +
  v1.0.0 badge, zero clipping. About Device keeps a proper sticky top
  bar (← About Device + Copy icon) while scrolling — the bar now lives
  in `activity_main.xml` above the page container, not inside the
  scrolling content.

## §2 — Sub-1-second luxury cold-start loading screen
- New `BootSplashView.java`: 780ms total, overlay on the
  already-rendered Home (alpha 1f underneath), 200ms fade + subtle
  1.03f→1.0f settle. Process-scoped static flag — once per cold app
  process only, never on theme toggle or tab switch; 150ms quick fade
  under Reduced Motion; 1500ms hard fallback forces the overlay GONE.
- ZERO logo, ZERO banner — pure procedural vector geometry + precision
  typography: deep stealth canvas (#06080D dark / #F2F5FA light),
  radial ambient glow + 16dp technical dot grid (4% alpha),
  84dp centrepiece of two counter-rotating segmented radar arcs
  (accent + emerald ticks) around a pulsing core dot + one expanding
  telemetry ripple ring, wide-tracked "P R I M E R O O T" wordmark
  (16sp Bold, +4sp letter-spacing, Plus Jakarta Sans) + JetBrains
  Mono 11sp boot line stepping "INIT KERNEL ENV" → "VERIFYING SU" →
  "SYSTEM READY", 140×2dp filament progress bar with glowing tip.
- GPU contract: all paints/bitmaps/gradients cached per size, zero
  onDraw allocation; frozen finished frame under reduced motion.

## §3 — Cyber-Kernel Live Hero & zero-lag ambient (60–120 FPS)
- Hero Card: 26dp clipped glass frame (was 28dp), deep stealth
  obsidian-slate base (#080D18 → #0E172A) shifting to deep
  emerald-obsidian (#061B17 → #0A1418) when Root Active.
- `HeroAmbientView`: circuit-matrix grid (5% alpha, cached bitmap),
  7 softly pulsing data-stream vertical bars (6–11s phases, 8–14%
  opacity, accent / emerald), razor-thin 1dp laser telemetry scanline
  sweeping top-to-bottom every 4.5s with a cached 24dp trailing
  gradient fade, top-lit 1dp metallic specular rim (white 18% top →
  3% bottom). All cached on size change; zero per-frame allocation.
- `WallpaperView`: Ambient mode is now Stealth Cyber Matrix-Lite —
  18 falling precision micro-bars + 8 glowing telemetry nodes
  (5–8% opacity) on one slow 24s loop, positions precomputed per
  size, loop runs only while attached + Ambient mode + not reduced
  motion.
- `RadarRingsView`: gentle horizontal scan beam sweeping the passport
  top-to-bottom over the 12s ring loop (cached gradient band).
- Every card stays 100% crisp and readable in both Dark and Light.
  All ambient loops pause cleanly under Reduced Motion or Animator
  Duration Scale = 0.

## Audit deltas
- **(A) Bottom clearance:** `page_bottom_padding` 108dp → 144dp
  (dock 58dp + 14dp margin + ~20dp nav inset + 32dp clearance) on
  every scrollable page (Settings, Tools, Logs, About Device) — the
  last item now scrolls fully above the floating dock.
- **(B) WhatsApp group link:** OLD
  `https://chat.whatsapp.com/C3wJph9WCIa9FL1CTqMo1n` → NEW
  `https://chat.whatsapp.com/G3fj286qXSH084ImYzkT5U?s=cl&p=a&iam=2`
  everywhere (About spotlight, Settings row, all wiring). No other
  link changed.

## Version sweep
- `versionName` "1.0.0" everywhere; zero "6.0.0" / "5.1.0" /
  "SOVEREIGN" strings left in app source, Gradle or workflow
  (historical CHANGELOG.md entries and `docs/PRIMEROOT_V*_NOTES.md`
  archives intentionally keep their own version numbers as history).
- Workflow artifact renamed `PrimeRoot-v1.0.0-release.apk`.

## Verification (§4)
- Local: aapt2 compile + link clean, javac over all sources clean
  (Gradle is blocked on this VM — Java localhost TCP reset — CI is
  authoritative). Header-height stability, 780ms splash, kernel
  reading and manager sync verified by code inspection against the
  single-inset / single-state paths.
- Greps: old WhatsApp URL zero hits; "SOVEREIGN"/"6.0.0"/"5.1.0"
  zero hits in app source, Gradle, workflow.

## Honest caveats
- Never installed or run on a phone in this build environment —
  on-phone behaviour (header across toggles, loading-screen timing,
  kernel reading, manager sync) still needs Prime's on-device test.
