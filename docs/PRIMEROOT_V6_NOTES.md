# PrimeRoot v6.0 — SOVEREIGN

Prime's order, 2026-12-09. The flagship overhaul of v5.1.0: System
theme by default, living hero, pro Logs terminal, executive Settings,
Hardware Passport About — with the backend, exploit, signing and
auto-incrementing versionCode untouched.

- `versionName` 6.0.0, `versionCode` = 8 + `GITHUB_RUN_NUMBER`
  (unchanged logic — only the name bumped).
- applicationId `com.primemonir.primerroot`, manifest permissions,
  root/patch logic, Run → Live Logs → Auto-Launch (1.2s countdown +
  Stay pill) preserved exactly. The auto-launch is now gated by the
  **Auto-Open Manager on Success** toggle (Settings §4 S2), default
  ON, so v5.0 behaviour is the default.
- Permanent signing live: the 4 `PRIMEROOT_*` GitHub Secrets are set
  (verified 2026-12-09). The v6.0 APK installs as an in-place update
  over the permanently-signed v5.1.0 (code 20). Signer cert SHA-256:
  `B9DA9F1F37677E838F57B71A01ACC59C7F36F4804165FD4DE60F32790330B24E`.

## What changed (by spec section)

### §1 Critical bug fixes
- **§1a Home bleed:** `showPage()` already showed only the active
  tab — but `secondChanceFirstPaint()` forced `scrollHome` VISIBLE on
  every resume, painting Home behind Settings/Tools/Logs. It now
  settles only `pages[currentPage]`. The root canvas is the opaque
  themed surface (`#07090E` dark / `#F2F5FA` light).
- **§1b Slim home-only header:** the status-bar inset was applied
  twice (window-insets listener padding `topBar` AND
  `applyHeroSafeArea` padding `topBarContent`). The listener no
  longer pads the top bar. Header is a 44dp content row; pages sit at
  statusBar + 44dp + 8dp (was 48dp + 10dp). `updateTopBarForPage()`
  shows the PrimeRoot brand group (26dp squircle logo, 18sp
  wordmark, live status pill, 32dp "i" button) ONLY on Home;
  Tools/Logs/Settings get a 22sp bold title + one contextual action
  (Self-Check / Export / Reset via `pageAction`); About keeps its
  own compact 44dp bar.
- **§1c Contrast / truncation / double-dot:**
  - "Not Rooted" / "Root Active" is on its own top row (`maxLines=1`);
    the Patch Landed badge moved into the metadata row beside the
    version line — it can never truncate the title again.
  - Middle strip: "Patch landed — tap Run or reboot to activate."
  - Run pill: always `#F8FAFC` fill / `#090C12` text+icon, both
    themes. Root cause of the invisible icon: `ic_play`'s triangle
    is white-filled and `ic_bolt`/`ic_reboot` are black, so the
    drawable swapped in by `setBtnRunIcon()` was untinted on the
    white pill. Both `setRunButtonStyle()` and `setBtnRunIcon()` now
    tint the icon explicitly (`#090C12` enabled, muted disabled).
  - Reboot Device pill: bordered dark-glass in dark mode (`#171C28`,
    1dp `#2A3244`, `#E2E8F0` icon/text), same treatment on the Tools
    Reboot tile (`setupV6()`).
  - Logs: `log_live_stream` no longer carries its own "●" — only
    `logLiveDot` pulses next to LIVE STREAM.

### §2 Luxury background + live animated Home Hero
- Dark: Obsidian Atelier — base `#07090E` (was `#07090D`) + a
  `#111B33` 38% top radial aura fading to transparent by 45% height,
  built in `WallpaperView.buildAura()` and drawn even in Plain mode.
  Light: Porcelain Studio — `#F2F5FA` + 70% white zenith glow.
- `HeroAmbientView` (new): 3 drifting orbs (sapphire `#1D4ED8`,
  gold `#D4AF37` / emerald `#10B981` when rooted, 18–26% alpha),
  14s/11s/9s sine cycles off one 14s animator, cached radial
  bitmaps + 4% dot grid + diagonal specular sweep. Frozen at phase
  0.35 under reduced motion; runs only while Home is current
  (`updateAmbientRunning()`, driven from `showPage`/`onResume`/
  `onPause`).
- Telemetry bars carry travelling light pulses (`updateBarPulses`,
  1800ms loop, hidden at 0%).
- Quick toggles: 52dp glass wells in 60dp frames with an active
  accent glow halo (`bg_halo_ring`), 0.93f→1.0f spring press
  (`MotionKit.attachPressScale`), 180° icon morph on the Theme
  toggle (`toggleIcon()` now navigates the new frame).
- Light mode frames the hero as a Deep Titanium-Sapphire Jewel
  (1.5dp inner highlight, 16dp soft elevation shadow) in
  `applyHeroVisualState()`; the ambient view turns gold/emerald
  when rooted.

### §3 Logs console redesign (High-Craft Pro Terminal)
- Connected stepper: `stepTrackBg` (`#242B3D`, 2dp) + animated
  `stepTrackFill` (accent, emerald at done, 240ms node-to-node,
  `(active-1)/3` of the track). Nodes are 26dp: pending recessed
  `#1A2233` + 1dp `#334155` + `#94A3B8` number; active = 25% accent
  fill + 2dp accent ring + breathing pulse; completed = solid
  emerald `#10B981` + ✓. Elapsed timer in JetBrains Mono top-right
  (unchanged).
- Filter pills: one 34dp horizontally scrollable bar. Search is a
  compact 🔍 icon button that expands `logSearchBox` (fade + focus +
  keyboard) on tap. Auto-scroll is a pill (`logAutoscrollPill`,
  `setLogAutoscroll()`), the Switch is deleted.
- Terminal card: `#0B0F18` surface with a visible 1dp top-lit border
  (`#2A354D`→`#161D2C`, `drawable-night/bg_log_panel.xml`), `#101624`
  header strip (`bg_terminal_header.xml`), single pulsing dot,
  11.5sp monospace lines, blinking cursor (`logEmptyCursor`, 530ms)
  in the empty state.

### §4 Settings redesign (Executive Apple/Linear/Nothing OS)
- The LIVE PREVIEW box is **deleted** (layout + binding +
  `refreshThemePreview()`/`updatePreviewMeta()`). Its place: a
  compact 56dp Accent & Surface Swatch Strip (`updateAccentStrip()`:
  live canvas / card / accent tiles + mono "Theme · Accent ·
  Wallpaper" line) + live feedback across the actual screen.
- Theme Mode: 3 bare segments + sliding `segIndicator`
  (`layoutSegIndicator`, 240ms, accent-tinted), System default.
- Accent swatches: 50dp circle + 3dp crisp ring (was 2.5dp).
- Custom Wallpaper panel (`wallpaperCustomPanel`) shows ONLY when
  Custom Photo is selected; 6dp sliders (`bg_slider_track`) with
  right-aligned mono value badges (`sliderBlurValue` /
  `sliderScrimValue`, live on drag).
- New rows (`setupV6()`): Default Root Manager (opens the manager
  sheet), Auto-Open Manager on Success (default ON), Tactile
  Haptics + Reduced Motion (`MotionPrefs`: user pref OR animator
  scale 0; Reduced Motion recreates to re-evaluate animators),
  About Device row (opens About). Settings Reset restores
  System/Cobalt/Plain/blur 0/scrim 45% (`resetAppearance()`).
- `MotionPrefs` rewritten: `reducedMotion()`, `userReducedMotion()`,
  `hapticsOn()`, single gate `haptic(View, int)`. All
  `performHapticFeedback` calls route through it (61 in
  MainActivity + MotionKit + FloatingNavView).

### §5 About Device Hero Card (Hardware Passport)
- `bg_about_passport.xml`: `#0D121E→#131B2E` diagonal, 26dp radius,
  gold rim `#66D4AF37` + top highlight. `RadarRingsView` (new): 3
  breathing concentric rings + orbiting gold blip, 12s loop, frozen
  under reduced motion, runs only while About is current.
- Eyebrow "PRIMEROOT • HARDWARE PASSPORT" + v6.0 metallic pill;
  28sp model; mono spec line (DEVICE · ABI · Android version);
  56dp emblem; 3 single-line frosted pills (Android 15, KSU-Next,
  Prime Monir — `maxLines=1` + ellipsize; note: `android:softWrap`
  is not a real attribute and was removed after the local link
  check caught it).
- Header: 44dp bar, 34dp back + compact Copy icon-pill
  (`btnCopyReport` is now an `ImageButton`). Bento grid, A–Z
  telemetry, Founder Showcase and Spotlight Card unchanged.

### §6 Performance & animation discipline
- All custom Canvas work uses cached bitmaps/brushes (built once per
  size change, never per frame): `HeroAmbientView`, `RadarRingsView`,
  `WallpaperView` aura.
- Ambient views are page-gated + reduced-motion frozen; tab
  transitions 240ms (`MotionKit.animatePageIn`); theme transitions
  300ms live (accent/wallpaper need no `recreate()`).
- `MotionKit.attachPressScale(v, downScale)` added; `attachPress`
  now delegates to it with the standard 0.96f.

## Files changed
- `app/build.gradle.kts` — `versionName` 5.1.0 → 6.0.0 only.
- `app/src/main/java/.../ThemeManager.java` — default `SYSTEM`;
  v2.2.1/v3.0 system→dark migrations deleted.
- `app/src/main/java/.../MotionPrefs.java` — rewritten (reduced
  motion, haptics gate).
- `app/src/main/java/.../MotionKit.java` — 240ms page-in,
  `attachPressScale`.
- `app/src/main/java/.../WallpaperView.java` — top radial aura.
- `app/src/main/java/.../FloatingNavView.java` — border contrast,
  weights, label ellipsize.
- `app/src/main/java/.../HeroAmbientView.java` — NEW.
- `app/src/main/java/.../RadarRingsView.java` — NEW.
- `app/src/main/java/.../ActivityMainBinding.java` — all v6.0 ids.
- `app/src/main/java/.../MainActivity.java` — §1–§6 wiring.
- Layouts: `activity_main.xml` (44dp header, hero ambient, pulses,
  toggles), `page_logs.xml` (stepper track, 34dp filters, search
  toggle, pill, cursor), `page_settings.xml` (grouped sections,
  sliding indicator, strip, wallpaper panel, v6 rows),
  `page_about.xml` (passport hero, rings, 56dp emblem).
- Drawables (new): `bg_about_passport`, `bg_terminal_header`,
  `bg_logo_squircle`, `bg_slider_track`, `bg_hero_pulse`,
  `bg_halo_ring`, `drawable-night/bg_log_panel`.
- Values: `prime_paper` `#F2F5FA` / `#07090E`, `text_log` 11.5sp,
  v6.0 strings, `CHANGELOG.md`, this file.
- `.github/workflows/build.yml` — "Stage v6.0 release APK" naming.

## §7 Verification gate — evidence
- [x] Default theme is `ThemeMode.SYSTEM` (ThemeManager default +
  migrations deleted; fresh install resolves SYSTEM; explicit
  Light/Dark override respected via `setThemeMode`).
- [x] Zero ghost bleed: only the active ScrollView is VISIBLE;
  `secondChanceFirstPaint` settles the current page only; opaque
  themed canvas under the active screen.
- [x] Brand header ONLY on Home (44dp, single inset); Tools/Logs/
  Settings get title + one action; About keeps its own bar.
- [x] Hero: live procedural motion (orbs + pulses + sweep), title on
  its own row (never truncated), complete middle-strip copy,
  high-contrast Run (`#F8FAFC`/`#090C12`) + Reboot dark-glass pill
  in both themes.
- [x] Logs: visible terminal borders in dark, single green dot,
  connected animated stepper, compact toolbar (34dp filters,
  collapsible search, autoscroll pill).
- [x] Settings: zero LIVE PREVIEW box; clean grouped executive
  sections + 56dp swatch strip.
- [x] About: Obsidian-Titanium Hardware Passport hero card.
- Local checks (2026-12-09): aapt2 compile (117 files) + link clean
  (R.java generated); javac over all sources clean (UTF-8). Two
  defects caught and fixed locally: `android:softWrap` is not a
  valid attribute (removed from the 3 About chips); a duplicate
  `toggleIcon()` definition (original updated to the new frame).
- CI: build + 8 LKM jobs must be green; APK verified by badging +
  apksigner against the permanent cert SHA-256 above.

## Caveats (honest)
- Never installed or run on a phone here: on-device behaviour
  (hero motion, tab bleed, theme follow, nav hide/show, haptics)
  still needs Prime's on-phone test.
- Installs as an in-place update over permanently-signed v5.1.0
  (code 20). A throwaway-signed PrimeRoot must be uninstalled first.
