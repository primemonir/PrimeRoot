# PrimeRoot v2.2.0 — Pixel-Exact Replica Rebuild Notes

Date: 2026-12-08. Base: `primemonir/PrimeRoot` @ `f65b5db` (v2.1.0, code 3).
Applies to: v2.2.0 (code 5). Never installed/run on a phone here — the
rebuild is proven by code inspection, aapt2 resource linking and javac
compilation plus green CI, not by running the app. Prime's
install-and-look test on his phone is still the final proof.

## 1. What was rebuilt (per screen)

### Screen 1 — Main Dashboard (replica of 65047.jpg)
- Top header row: 30dp PrimeRoot logo + "PrimeRoot" 30sp Bold + version
  chip; theme + device-info buttons kept on the right.
- Hero Status & Quick-Toggle Card: diagonal navy gradient (#0E234E →
  #0C152A → #0A0E17) + blue hairline + faint rotated arc ribbons
  lower-right. Tap → Screen 2. Top row: 56dp logo tile, live root title
  (Not rooted / Rooted), subtitle "PrimeRoot v2.2.0 · KernelSU-Next",
  chevron. Middle row: dual metric bars — Patch (telemetryPct + 6dp
  #6E9BFF bar + "Patch landed" caption) and SU Status (telemetrySu +
  bar + "Reboot to apply" / "KernelSU-Next" caption), driven from the
  same setSeg1/setSeg2 state as before. Bottom row: 4 circular quick
  toggles (Modules, Autorun, Dark theme, Auto reboot) wired to the real
  controls; Autorun / Auto reboot show the Expert-lock dialog when
  Expert mode is off.
- Middle Action Strip (REMIXER replica): midnight-blue gradient,
  "PRIMEROOT" tracked title, dynamic subtitle, pure white pill CTA —
  "Run Root" when idle (two-tap arm, as before), "Reboot" once the
  patch has landed (rooted or hooked-no-root), with a confirmation
  dialog and a "Rebooting…" state while executing.
- 2×2 tinted bento grid (~176dp each): Root Manager (Ocean Cobalt,
  "KSU-Next" pill, 4-bar signal graphic → manager picker), Live Logs
  (Royal Indigo, dots + list bars → log console), Appearance (Ocean
  Teal, slider tracks → Theme Studio & wallpaper), Recovery & Expert
  (Royal Violet, 3×2 dot grid → Tools page).
- Floating Bottom Search Pill: jet-black capsule #050608, 54dp, blue
  magnifier + "Search PrimeRoot"; tap opens an inline quick-jump
  overlay filtering all tools, logs, toggles and settings instantly.
- The root-manager row (Select) is kept as a slim card under the grid.

### Screen 2 — About & Hardware (replica of 65046.jpg)
- Top bar: 44dp circular back button + "About device" 22sp.
- Cobalt radial hero (#0B2C66 → #1C5BC0) with 3 concentric rings and
  the PrimeRoot mark, "PRIMEROOT" eyebrow, device model (Build.MODEL,
  32sp), "Build.DEVICE · Build.BOARD" subtitle, 3 frosted chips
  (Android version, active root manager, Prime Monir).
- Hardware bento grid (2-column, #1A1E26, 24dp): Processor (SoC +
  cores + max freq), Memory (total RAM), Storage (total + slim blue
  used bar + X GB used), Display (diagonal inches + refresh +
  resolution), Battery (level % + status), Kernel (version + ABI).
  All values come from the same public-API readers the Device Info
  sheet uses; unreadable reads as "—".
- Developer & Community section: Prime Monir (Moniruzzaman Monir),
  Website (prime-web.netlify.app), Official Community (AINCRAD MODS
  WhatsApp group). No licence text in-app.

### Sub-screens (same visual language)
- Live Logs: dark terminal #0A0D13, filter chips ALL/INFO/OK/WARN/ERR,
  search, pause, Copy All, Share .txt — unchanged behaviour.
- Appearance: Light/Dark/System pills, wallpaper patterns + Photo
  Picker custom background + Blur/Scrim sliders + Reset — unchanged.
- Recovery & Expert: Expert switch, Autorun & Auto-reboot, Recovery
  row — unchanged.

## 2. Blank-proof shell (diagnosis §6, applied in full)

1. Home inlined into `activity_main.xml` — literal children, no
   `<include>`, no `FrameLayout` host. The host is a plain vertical
   `LinearLayout` holding the Home ScrollView directly. The old
   `page_home.xml` is deleted. Other pages stay as includes (only Home
   is on the launch path).
2. Second-chance post after `setContentView`: Home VISIBLE + alpha 1 +
   translation 0, then `root.requestLayout()` + decor `invalidate()`,
   once.
3. Last-resort fallback: a plain framework `TextView`
   ("PrimeRoot — loading…", no custom view/drawable/font/elevation)
   added as the last child of the root, VISIBLE only if Home is still
   height 0 at 2s.
4. Launch-time geometry logging under tag `primerroot` on every launch
   (`geometry [verify|second-chance|fallback-shown]`: pageHost, Home
   W×H/visibility/alpha/child height, search pill W×H/visibility/
   alpha) plus the version line. The watchdog now checks the search
   pill instead of the removed nav pill and hides the fallback on a
   healthy paint.
5. No new assert-visibility patch: the v2.1.0 watchdog stays as the
   first layer; the rebuild removes the fragile pieces it was guarding.

## 3. Behaviour notes (deliberate, honest)

- **Reboot action:** there was no manual reboot path in the app before
  v2.2.0. The pill now offers Reboot once the patch has landed and runs
  `su -c reboot` (10s timeout). Android offers no programmatic reboot
  without root or the signature REBOOT permission, which the app does
  not hold — if no su grant is available the app toasts "Could not
  reboot from the app — hold the power button to reboot" instead of
  pretending. This is documented in code and in the changelog, not
  hidden.
- **Hooked-no-root pill:** the pill is now ENABLED as Reboot in this
  state (it used to be disabled). A second RUN is still impossible
  this boot (one-shot mutex) — the pill no longer offers one.
- **Run pill:** always the white replica CTA now (enabled: white fill
  + dark text regardless of accent; disabled: quiet surface). The
  Theme Studio preview pill keeps the accent.
- **Accent default:** fresh installs now default to Cobalt #6E9BFF
  (the replica blue); a stored accent choice is honoured.
- **Light mode:** the canvas mirrors to porcelain #F3F5F9 with light
  cards for Tools/Logs/Settings; the hero/strip/bento/About-hero
  cards stay fixed dark tints (like the log console), so the replica
  look survives Light mode.
- **Nav pill removed:** `FloatingNavView.java` stays in the tree
  (unused, compiles) — deleting it is a cleanup for later, not part
  of this rebuild. Back gesture: search overlay → Home page → exit.

## 4. Install note (signing)

CI still mints a fresh throwaway keystore every run (no `KEYSTORE`
secret). **v2.2.0 must be installed UNINSTALL-FIRST** — it cannot
update over v2.1.0/v2.0.0. This is in the CHANGELOG and must be told
to Prime with the APK. Do NOT set GitHub secrets from here.

## 5. What was verified for v2.2.0

- `aapt2 link` over the full resource tree (new layouts, drawables,
  icons, values, fonts, manifest) — links clean.
- `javac` over all Java sources against platform-36 `android.jar`
  with the aapt2-generated `R.java` + `BuildConfig` (code 5 / 2.2.0)
  — compiles clean.
- CI (`build-primerroot` + LKM matrix + ko-select-tests) green;
  release APK verified (package, versionCode 5, versionName 2.2.0,
  apksigner + signing-cert fingerprint recorded in the delivery
  report).
- Honest caveat: never installed/run on a phone here. Prime's
  install-and-look test (after uninstalling the old build) is the
  final proof; if the screen is ever blank again, `adb logcat -s
  primerroot` now carries the geometry lines.
