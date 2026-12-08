# PrimeRoot v2.1.0 — Blank-Screen Fix Notes (P0)

Date: 2026-12-08. Base: `primemonir/PrimeRoot` @ `2227450` (v2.0.0, code 2).
Applies to: v2.1.0 (code 3). Never installed/run on a phone here — the fix is
proven by code inspection, pixel forensics, APK decompilation and local
resource/compile validation, not by running the app.

## 1. The field report

Prime installed v2.0.0 on his Tecno Spark 40. Screenshot
`65119_19_3tew.png` (720x1600, LIGHT theme): ONLY the top bar renders
("PrimeRoot / Version 2.0.0", moon toggle, device icon). Everything below is
empty — no Home page, no hero card, no floating nav.

## 2. What was proven (not guessed)

1. **Pixel forensics.** Every pixel below y≈320 is one flat colour,
   (244,245,249) ≈ `#F4F5F9` — the light `windowBackground` (`prime_paper`
   `#F3F5F9`, JPEG noise aside). Zero white-card pixels, zero gold-button
   pixels, zero nav-pill pixels, zero shadow pixels. The Home page AND the
   floating nav contributed nothing at all. This rules out
   "white-on-white text": the views are absent (GONE / zero-size /
   zero-alpha / covered), not merely low-contrast.
2. **The shipped APK is the source.** `primerroot-v2.0.0-apex.apk` is
   versionCode 2 / versionName 2.0.0 (aapt2 badging). jadx decompile of its
   `MainActivity` matches the `2227450` source for `onCreate` and
   `showPage`; aapt2 `dump xmltree` of its compiled `activity_main`,
   `page_home`, `page_tools`, `page_logs`, `page_settings` matches the
   source layouts (ids, weights, visibilities). Phase 1/2 commits still
   said 1.0.0, so the 2.0.0 screenshot can only be the `2227450` build.
3. **Code-path trace (onCreate → first paint), all verified in source:**
   - `attachBaseContext` (ThemeManager/ScaleFix) → `setContentView` →
     header setup → insets listener → nav listener → `updateDeviceChips()`
     → `showSplash()` (first creation only) → `showPage(HOME, false)` →
     update check, recovery refresh, SU-manager load, switches, expert
     mode, root-state paint, last-log restore, `setup*()` ×5, `applyAccent()`,
     `updateLogVisibility()`, `updateRunButton()`.
   - No try/catch anywhere swallows page setup. No code path sets the Home
     page or the nav pill GONE/transparent after `showPage`, except the
     log-search focus listener (nav only, only while searching).
   - The splash overlay is `gone` in XML and its dismiss chain ends in
     `GONE`; the screenshot's LIGHT background rules out the dark
     (`#080A0F`) overlay still covering the screen.
   - Colours are correct per theme (light text `#0B1120` on `#F3F5F9`,
     cards white `#FFFFFF`); `pageHost` is `0dp` + `weight 1` inside a
     `match_parent` vertical LinearLayout, so its geometry is textbook.
4. **What could NOT be distinguished without a phone:** whether the stall
   was (a) LayoutInflater's `<include>` fallback leaving the Home
   ScrollView GONE/zero-size on this HiOS build, (b) a stuck alpha/
   translation from the page cross-fade, or (c) the splash animator chain
   stalling. All three share one structural defect (see §3), and the fix
   removes all three structurally instead of betting on one.

## 3. Root cause (structural)

The first paint had three single points of failure and no verification:

- **(a) Bare `<include>`s.** All four pages arrived only as
  `<include layout="..."/>` with no `layout_width`/`layout_height`, no id
  and (for Home) no visibility — the entire first paint depended on
  LayoutInflater's include fallback plus the initial XML visibility state.
- **(b) `showPage()` no-op.** For a page that already reported VISIBLE it
  did nothing: it never asserted visibility, alpha, translation or size.
  If inflation left Home GONE / zero-alpha / zero-size, nothing ever
  repaired it.
- **(c) Splash dismissal by animator chain only.** The opaque full-screen
  overlay was dismissed solely by a chained `ViewPropertyAnimator`
  sequence; a stall anywhere in the chain left no fallback.

Any one of (a)–(c) stalling produces exactly the observed screenshot:
top bar alive (it is laid out directly, not via the page host), everything
below it bare window background, no log line, no crash.

## 4. The fix (v2.1.0)

- `activity_main.xml`: every `<include>` now carries EXPLICIT
  `layout_width`/`layout_height` (`match_parent`) + visibility.
- `MainActivity.showPage()`: unconditional. The selected page is ALWAYS
  set VISIBLE + alpha 1 + translationY 0 (or the 220ms cross-fade when
  animating), stale animations are cancelled first, hidden pages are reset
  to opaque, and the nav pill is re-asserted VISIBLE.
- `MainActivity.verifyFirstPaint()`: after layout, on launch and on every
  resume — asserts selected page VISIBLE + height > 0 + alpha 1, nav pill
  VISIBLE + height > 0, splash overlay GONE. On any failure it forces the
  shell visible again and logs `primerroot first-paint watchdog: ...`
  to logcat. A healthy screen costs one cheap `post()` and returns.
- `MainActivity.showSplash()`: a hard 1500ms `postDelayed` fallback forces
  the overlay GONE + alpha reset even if the animator chain stalls.
- Nothing else in the first-paint path changed: no backend, binding,
  theme or behaviour change.

## 5. What was verified for v2.1.0

- `aapt2 link` over the full resource tree (layouts, drawables incl. the
  new raster logo + foreground PNG + monochrome vector, values, fonts,
  mipmap-anydpi-v26, manifest) — links clean.
- `javac` over all Java sources against platform-36 `android.jar` with
  the aapt2-generated `R.java` — compiles clean.
- CI (`build-primerroot` + LKM matrix + ko-select-tests) green; release
  APK verified (package, versionCode 3, versionName 2.1.0, apksigner).
- Honest caveat: the app was never installed or run on a phone here, so
  the fix is proven structurally (the blank state is now unreachable by
  construction + self-healing watchdog) rather than by an on-device
  screenshot. Prime's install-and-look test on his phone is still the
  final proof — if the watchdog ever fires, logcat will say so.
