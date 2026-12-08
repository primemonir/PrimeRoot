# PrimeRoot v2.0 APEX — Design Notes (senior-architect thinking)

Date: 2026-12-08. Base: PrimeRoot v1.0.0 (`28cbb09`).
Purpose: record what the best real apps do that the prompt misses, which of
those I adopted and why, and every prompt detail I deliberately changed.

## 1. What the best real apps do that the prompt misses

### 1.1 State-driven single source of truth (ADOPTED)
Linear / Nothing OS / Apple Pro apps never let four screens each poke the
same views. The prompt describes four pages but never says where state
lives. **Adopted:** a small `RootUiState` holder in `MainActivity` —
`rootState`, `progressSeg1/seg2`, `manager`, `modulesOn`, `expertOn`,
`logLines` — fed only by the existing callbacks (`report()`,
`driveProgress()`, the 2s root watch, `refreshRecovery()`). Each page is a
pure renderer of that state. The exploit, `RootState`, and `D2Writer` never
learn about pages; pages never call the exploit directly. This is what makes
the 4-page split safe instead of a four-way copy of the same logic.

### 1.2 Predictive back gesture (ADOPTED, framework form)
The prompt never mentions back behaviour. Real apps: back closes an open
sheet first, then returns to the Home tab, and only then exits.
**Adopted:** `onBackPressed()` override (plus
`enableOnBackInvokedCallback` on API 33+): sheet open → dismiss sheet;
else non-Home tab → animate back to Home; else Home → finish. No extra
dependency, no behaviour change to the exploit.

### 1.3 Edge-to-edge + gesture navigation (ADOPTED)
The prompt asks for `statusBarsPadding()` but never says the window must be
edge-to-edge. **Adopted:** `decorFitsSystemWindows(false)`; top bar pads
from status-bar insets; floating nav sits 16dp above
`navigationBarsPadding()`; content bottom padding ≥108dp. The prompt's
"never clipping under the status bar" bug is fixed at the window level,
not per-screen.

### 1.4 Per-page state restoration (ADOPTED)
The prompt never mentions rotation / process death. `MainActivity` is
portrait-locked, but the activity still recreates on theme change.
**Adopted:** `onSaveInstanceState` persists selected tab, each page's scroll
Y, the log filter/search text, and the wallpaper/accent selection, so a
theme-change recreate lands exactly where the user was.

### 1.5 Haptic hierarchy (ADOPTED)
One haptic for everything feels cheap. Real apps grade it.
**Adopted:** `CLOCK_TICK` for tab select (light, precise),
`KEYBOARD_TAP` for buttons/switches, `CONTEXT_CLICK` for the reboot
confirmation and destructive actions (reset wallpaper). No haptic on
passive state changes (progress ticks, log lines).

### 1.6 Empty / error / loading states for every page (ADOPTED)
The prompt only designs the happy path. **Adopted:** Logs empty state
("No log yet — run the exploit"); Tools locked state (Expert OFF);
Home idle state (no manager selected → Run disabled with the reason on the
button); Settings wallpaper empty state; a failed-run state that says
exactly why Run is locked until reboot. Every state has a one-line
diagnosis, never a blank screen.

### 1.7 TalkBack semantics (ADOPTED)
The prompt never mentions accessibility beyond contrast. **Adopted:**
`contentDescription` on every icon-only button; switches announce their
label + state; root-status changes are announced via
`announceForAccessibility` on the Home hero; the progress bar exposes its
percentage as text (not just a drawable). The log terminal is marked as a
single readable block, not 500 focusable lines.

### 1.8 Dynamic color / Material You (DELIBERATELY REJECTED)
Material You would recolor the app from the user's wallpaper. That is the
opposite of PrimeRoot's brand: a fixed obsidian/gold identity is the
product. The prompt's 4 curated accents are the controlled version of
personalisation. **Not adopted;** the accent system is the answer instead.

### 1.9 Large-screen / foldable posture (OUT OF SCOPE, NOTED)
`AndroidManifest` locks `screenOrientation="portrait"`, so foldable
posture and multi-window are out of scope by manifest. What I do verify:
360dp compact width and 1.3× system font scale with zero clipping
(`ScaleFix` already locks zoom; the layouts must still survive 1.3×).

### 1.10 Floating nav + keyboard / IME (ADOPTED)
The prompt never says what the pill does when the keyboard opens.
**Adopted:** when the IME is visible (log search focused), the pill slides
down out of view and returns when the keyboard closes — it never covers
input. This is the single most common floating-nav bug in real apps.

### 1.11 Reduced motion (ADOPTED, prompt-compatible)
The prompt asks for it; the architecture makes it cheap:
`Animator Duration Scale = 0` → spring integrator returns the end value
immediately, pulses become static dots, ambient canvases render one frozen
frame, page transitions become instant fades. One `MotionPrefs` check at
the top of every animation call site.

### 1.12 Offline-first, zero-network UI (ADOPTED, implicit)
The only network call in the app is the GitHub update check (silent on
failure). The v2 UI must never block on network: theme/accent/wallpaper
are all local prefs; the update chip degrades silently offline (v1.0
already does this — keep it).

## 2. Prompt details deliberately changed (with justification)

1. **Version 2.0.0, not 1.0.0.** The About pill, `versionName`, and
   `versionCode` (1 → 2) move to 2.0.0. The CI release-notes job scrapes
   `CHANGELOG.md` by tag, so a `## 2.0.0` section is added alongside.
2. **Plus Jakarta Sans is a try, not a guarantee.** It is not bundled in
   v1.0. The build attempts a curl fetch of the TTF; if unavailable, Manrope
   (already bundled, geometric sans, same spirit) stays the UI font and the
   fallback is platform sans-serif + `tnum` monospace. Builds never fail on
   a missing font file.
3. **Light palette is a brand shift, not a tweak.** v1.0 light is warm paper
   `#F7F5F0`; v2 adopts the prompt's cool porcelain `#F3F5F9` with zero
   cream tint. This is deliberate — the prompt's Ceramic Studio identity.
4. **Gold moves `#C9A227` → `#D4AF37`.** v1.0's gold is brass; v2's
   Champagne Gold `#D4AF37` is brighter and already exists as v1.0 dark
   `gold_deep`. One gold across both themes.
5. **Compose idioms are translated, not transplanted.** The stack is
   zero-dependency Java + Views (see audit §5): springs become a hand-rolled
   damped-harmonic-oscillator integrator; bottom sheets become custom
   dialogs; `PickVisualMedia` becomes `ACTION_OPEN_DOCUMENT`; the nav is a
   manual 4-page host, not a NavController. No androidx dependency is added
   — adding one would pull 40+ artifacts into a deliberately empty APK.
6. **SettingsActivity is kept, not deleted.** The manifest entry stays;
   the new Settings page lives in `MainActivity`. The gear button opens the
   Settings tab. The activity remains reachable and working (legacy path),
   so nothing that could deep-link it breaks.
7. **Accent is runtime-resolved, not theme-overlaid.** Full theme overlays
   would need a theme per accent × mode (8 themes). Instead an
   `AccentManager` maps the accent key to color ints and tints
   accent-bearing views programmatically. Same visible result, one theme.
8. **Logs bind read-only.** The Logs page never writes to `logBuffer` or
   `last_run.log`; it mirrors them through a ring-buffer adapter with
   severity parsed from text markers. `report()` filtering is untouched.
9. **Reboot keeps its confirmation.** The prompt's "clean confirmation
   bottom-sheet/dialog before rebooting" is kept as a dialog (not a sheet)
   because a reboot is destructive-adjacent and a dialog is unambiguous.
10. **The 650ms splash reveal is in-app only.** The system splash
    (`windowSplashScreenBackground`) stays a flat `#080A0F` with a
    transparent icon — no white cold-start flash in either theme. The
    vector reveal runs in `MainActivity` on first creation only.

## 3. Token / geometry decisions (final)

- Dark canvas `#080A0F`, light canvas `#F3F5F9` (see §2.3).
- Accents: Gold `#D4AF37` / Emerald `#10B981` / Cobalt `#3B82F6` /
  Crimson `#EF4444`, each with a light-mode `accentText` (`#8A6D00` /
  `#047857` / `#1D4ED8` / `#B91C1C`) and `onAccent` `#0B1120` (Gold/Emerald)
  or `#FFFFFF` (Cobalt/Crimson), all verified ≥4.5:1.
- Semantic telemetry is accent-independent: Ready `#10B981`, Pending
  `#F59E0B`, Error `#EF4444`, Idle `#94A3B8`.
- Typography: Display 30sp/700, Title 20sp/600, Section Label 11sp/700
  uppercase +0.8sp tracking, Body 14sp/500, Caption 12sp/400; telemetry
  JetBrains Mono 13sp/600 `tnum`.
- Radius: cards 20dp, tiles/chips 12dp, sheets 28dp top, nav pill 32dp.
- Motion: enter 220ms / exit 160ms, `cubic-bezier(0.2, 0, 0, 1)`; nav
  spring damping 0.72 / stiffness 380; toggle spring 0.8 / 500; sheet
  spring 0.85 / 300; press scale 0.97; breathing dot 2.4s.
- Icon set: one consistent 24dp uniform-stroke vector set; no emoji as
  icons; no cream dot-paper; no serif display headings; no neon gradients.

## 4. Build / release plan (for the executor)

- Phase 0 (this audit + these notes) → Phase 1 (shell, logo, splash, nav)
  → Phase 2 (4 pages) → Phase 3/4 (motion, a11y, CI gate).
- Commit per phase on `master`; push via PAT Git Data API if `push-files`
  cannot handle binaries/workflows (v1.0 precedent).
- If push-triggered CI does not fire within ~5 min, trigger
  `workflow_dispatch` manually and say so.
- Bump `versionName 1.0.0 → 2.0.0`, `versionCode 1 → 2`,
  `CHANGELOG.md` `## 2.0.0` section (CI release-notes job depends on it).
- Deliverable: green Actions run link + `primerroot-v2.0.0-apex.apk`
  (local path, size, SHA-256, package/version verified) under
  `~/workspace/prime-root-artifacts/`.
- Never installed/run on a phone unless the executor can verify more;
  report build + static verification only if that is all that is proven.
