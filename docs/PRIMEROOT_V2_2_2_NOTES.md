# PrimeRoot v2.2.2 — Critical Fix Notes

Date: 2026-12-09. Base: `primemonir/PrimeRoot` @ `7987448` (v2.2.1, code 6).
Applies to: v2.2.2 (code 7). Never installed/run on a phone here — the
fix is proven by code inspection, aapt2 resource linking and javac
compilation plus green CI, not by running the app. Prime's
install-and-look test on his phone (after uninstalling the old build)
is still the final proof.

## 1. What the v2.2.1 live test proved (from BLANKSCREEN_V221_DIAGNOSIS.md)

Prime installed v2.2.1 and sent two screenshots (09:05 + 09:17 Asia/Dhaka,
2026-12-09). Three of v2.2.1's four fixes LANDED:

- Dark mode works (`#101318` canvas — dark default + stored
  "system"→"dark" migration).
- Clean header works (30dp gold P logo + "PrimeRoot" only).
- No "loading…" text anywhere (fallback gate deletion).

But the dashboard STILL contributes zero pixels: hero card, Patch/SU
bars, 4 toggles, action strip, bento grid — the middle band is
uniformly `#101318` (17,551/17,700 sampled pixels). The weight
removal is CONFIRMED in the pushed source (`pageHost` gone, shell is
a `RelativeLayout`, zero weight on the launch path) — and the symptom
is IDENTICAL. **The weight-chain hypothesis is DEAD.** Two completely
different shells, same blank. The cause is something the shells
share (ScrollView + child subtree, activity/window, or this device's
framework), and static reading has ruled out inflation failure, code
hiding `scrollHome`, opaque overlays, binding mix-ups, setup-method
exceptions, and off-screen positioning. It can no longer be found
without numbers from the phone.

Two more field facts: first paint is non-deterministic (search pill
present 09:05, missing 09:17), and two filtered logcat dumps returned
EMPTY — cause unestablished (the app was possibly not launched
between clear and dump; the tag `primerroot` and `Log.i` level are
source-verified, and proguard strips no Log calls). Prime will run NO
more manual diagnostics — no more logcat, no more tap tests. This
build must therefore diagnose ITSELF, from a screenshot alone.

## 2. What the fix does

1. **FLAT hierarchy — the shell is gone.** `activity_main.xml`:
   the `RelativeLayout` wrapper is deleted. The root `FrameLayout`
   now holds a FIXED-HEIGHT top bar (100dp: ~65dp content + status-bar
   inset, with slack) and ONE `ScrollView` (`match_parent`, fixed
   100dp top margin) with literal children — NO RelativeLayout, NO
   below/align rules, NO weight, NO `fillViewport` dependence on the
   launch path. The four other pages are direct root children with
   the same fixed 100dp top margin. Remaining `layout_weight` uses
   in the file are interior only (horizontal, inside fixed-height
   rows: hero title, metric bars, toggles, bento cards, search
   input) — none of them sits on a vertical shell measurement chain.
2. **Canaries.** A plain TextView sits at the TOP of the ScrollView
   child (`@+id/canaryScroll`, "CANARY-SCROLL v2.2.2", 11sp muted)
   and one as a DIRECT root child mid-screen (`@+id/canaryRoot`,
   "CANARY-ROOT v2.2.2", 11sp muted, `layout_gravity="center"`).
   Reading the next screenshot:
   - canaryScroll visible → the ScrollView child HAS height; a
     blank (if any) is inside the dashboard content.
   - canaryRoot visible + canaryScroll missing → ScrollView child
     has no height / is not drawn (H2/H3).
   - both missing → nothing below the header draws at all
     (shell/window level).
   - both visible → the ScrollView works.
3. **On-screen diagnostic (the essential part).**
   `MainActivity.showOnScreenDiagnosticIfBlank()` posts a 1s
   delayed check: if `scrollHome` height is 0 or its child height
   is ≤ 0, it logs `geometry [diag-blank]` and appends a small
   TextView to the root (topmost z-order, amber `#FFB020` on
   `#CC000000`, 12sp, just below the header) showing
   `home=WxH childH=… page=… theme=… card=… kids=…`. When the
   dashboard is healthy nothing is shown. Prime only has to send a
   screenshot — nothing else to run.
4. **`logGeometry` extended** (`MainActivity.java`): all 5 pages
   (WxH/vis/alpha), root shell size, Home child count, hero
   `statusCard` WxH, search pill, overlay visibility, theme. The
   shell string now reads `shell=flat (v2.2.2 root FrameLayout,
   100dp header, no RelativeLayout/weight/pageHost)`.
5. **v2.2.1 fixes KEPT:** dark default + migration, clean header,
   no loading gate, z-order (pill hidden while modal open, scrim +
   elevation, dark modal). Backend / exploit / kernel module /
   manifest / permissions / signing untouched. Logo assets untouched.

## 3. NOT changed — next A/B candidate

The ScaleFix 300dpi density lock (`ScaleFix.java`, the app-specific
context wrapper) is UNCHANGED in this build. It is the one remaining
app-specific suspect, but density scaling cannot zero heights by any
known mechanism, so it stays an A/B-test candidate ONLY if the flat
hierarchy still blanks AND the on-screen diagnostic numbers point
that way. Do not A/B it blind.

## 4. Verification (local, before push)

- `validate-v222.sh` (adapted from `validate-v221.sh`): aapt2
  compile + link OK, javac over all sources OK, `aapt2 dump
  badging` shows package `com.primemonir.primerroot`, versionCode 7,
  versionName 2.2.2.
- In-APK proof (checked on the CI artifact after download):
  `canary_scroll` / `canary_root` / `diag_title` / `diag_body`
  strings present; `shell=flat (v2.2.2` log string present in dex;
  no `layout_below` / `layout_alignParent` attributes remain in
  `activity_main.xml`; no `pageHost` view exists.
- CI is authoritative (local Gradle is blocked on this VM: Java
  localhost TCP reset). Do not weaken lint / R8 / signing.

## 5. Install note — uninstall first

CI builds this APK with a fresh throwaway keystore on every run (no
`KEYSTORE` secret is set on the repo yet), so v2.2.2 cannot install
as an update over any older PrimeRoot — Android rejects it with
`INSTALL_FAILED_UPDATE_INCOMPATIBLE`. Uninstall any older PrimeRoot
first, then install v2.2.2.
