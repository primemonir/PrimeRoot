package com.primemonir.primerroot;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * The detached floating morphing pill navigation bar (v2.0 APEX).
 *
 * <p>v5.0: 58dp tall, hovers 14dp above the navigation bar, full 29dp
 * capsule, frosted obsidian glass (#141925, 94%) / crisp light (#FFFFFF,
 * 96%), 1dp top-lit specular border, soft ambient shadow. Four tabs:
 * Home · Tools · Logs · Settings — labels are single-line, never wrapped
 * (screenshots 67076/67077/67083: "Ho/me", "To/ols", "Lo/gs", "S/ett/ina"),
 * and the active tab takes 2.0x width vs 0.92x inactive.
 * <p>v1.0.0: border contrast polished in both themes (dark rim 0x38 white,
 * light rim 15% ink); the label also ellipsizes instead of ever wrapping.
 *
 * <p>Scroll-aware (v5.0 §4): scrolling down slides the dock off-screen
 * (translationY +110dp, alpha 0, scale 0.94) on a spring (dampingRatio
 * 0.80, stiffness 360); scrolling up or reaching an edge springs it back.
 * Switching tabs always resets it to visible.
 *
 * <p>Spring morphing: the inactive tabs show a crisp 24dp vector icon.
 * Selecting a tab expands it via a damped-harmonic spring (dampingRatio
 * 0.72, stiffness 380) into an accent-tinted inner pill capsule revealing
 * the animated icon + crisp label, while siblings smoothly contract.
 * Selection triggers a CLOCK_TICK haptic and the host cross-fades the page
 * (220ms + 8dp slide).
 *
 * <p>TalkBack: each tab is a single focusable item announcing its name and
 * selected state; the label is not a separate focus target.
 */
public class FloatingNavView extends LinearLayout {

    /** Tab indices, in display order. */
    public static final int TAB_HOME = 0;
    public static final int TAB_TOOLS = 1;
    public static final int TAB_LOGS = 2;
    public static final int TAB_SETTINGS = 3;

    public interface OnTabSelectedListener {
        void onTabSelected(int index);
    }

    private static final int[] TAB_ICONS = {
            R.drawable.ic_home, R.drawable.ic_lab,
            R.drawable.ic_terminal, R.drawable.ic_settings
    };
    private static final int[] TAB_LABELS = {
            R.string.nav_home, R.string.nav_tools,
            R.string.nav_logs, R.string.nav_settings
    };

    private final TabView[] tabs = new TabView[4];
    private int selected = TAB_HOME;
    private OnTabSelectedListener listener;

    public FloatingNavView(Context context) {
        super(context);
        init(context);
    }

    public FloatingNavView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    private void init(Context ctx) {
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        float d = getResources().getDisplayMetrics().density;
        int pad = (int) (6 * d + 0.5f);
        setPadding(pad, pad, pad, pad);
        // v5.0: frosted glass — obsidian #141925 at 94% in dark mode,
        // crisp white #FFFFFF at 96% in light mode; 1dp top-lit specular
        // border (white 16% on dark, hairline on light), soft shadow.
        boolean dark = (getResources().getConfiguration().uiMode
                & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.RECTANGLE);
        bg.setCornerRadius(29 * d);
        bg.setColor(dark ? 0xF0141925 : 0xF5FFFFFF);
        bg.setStroke(Math.max(1, (int) (d + 0.5f)),
                dark ? 0x38FFFFFF : 0x260B1120);
        setBackground(bg);
        setElevation(24 * d * 0.24f);
        for (int i = 0; i < 4; i++) {
            TabView tab = new TabView(ctx, i);
            LayoutParams lp = new LayoutParams(0, LayoutParams.MATCH_PARENT, 1f);
            addView(tab, lp);
            tabs[i] = tab;
        }
        setSelectedTab(TAB_HOME, false);
    }

    public void setOnTabSelectedListener(OnTabSelectedListener l) {
        listener = l;
    }

    public int getSelectedTab() {
        return selected;
    }

    // ---- v5.0 §4: scroll-aware auto-hide ---------------------------------
    private boolean dockHidden;
    private float dockProgress = 1f; // 1 = fully visible, 0 = off-screen
    private SpringAnimator dockSpring;

    public boolean isDockHidden() {
        return dockHidden;
    }

    /** Slide the dock off-screen (down-scroll) or spring it back (up-scroll
     *  / edge / tab switch). translationY +110dp, alpha 0, scale 0.94 when
     *  hidden; spring dampingRatio 0.80, stiffness 360. */
    public void setDockHidden(boolean hidden, boolean animate) {
        if (hidden == dockHidden && dockProgress == (hidden ? 0f : 1f)) return;
        dockHidden = hidden;
        float to = hidden ? 0f : 1f;
        if (!animate || MotionPrefs.reducedMotion(getContext())) {
            dockProgress = to;
            applyDockProgress(to);
            return;
        }
        if (dockSpring == null) dockSpring = SpringAnimator.dock(getContext());
        final float from = dockProgress;
        dockSpring.animateTo(from, to, new SpringAnimator.Listener() {
            @Override
            public void onUpdate(float value) {
                dockProgress = value;
                applyDockProgress(value);
            }

            @Override
            public void onEnd() {
                dockProgress = to;
                applyDockProgress(to);
            }
        });
    }

    private void applyDockProgress(float p) {
        float d = getResources().getDisplayMetrics().density;
        setTranslationY((1f - p) * 110f * d);
        setAlpha(p);
        float s = 0.94f + 0.06f * p;
        setScaleX(s);
        setScaleY(s);
    }

    // ---- v5.0 §3d: dynamic width distribution ---------------------------
    private final float[] tabWeights = {1f, 1f, 1f, 1f};
    private android.animation.ValueAnimator weightAnimator;

    /** Active tab 2.0x vs inactive 0.92x, animated (instant under reduced
     *  motion), so Home / Tools / Logs / Settings fit on ONE line even on
     *  360dp screens with generous padding. */
    private void morphWeights(int activeTab, boolean animate) {
        float[] target = new float[4];
        for (int i = 0; i < 4; i++) target[i] = (i == activeTab) ? 2.0f : 0.92f;
        if (!animate || MotionPrefs.reducedMotion(getContext())) {
            System.arraycopy(target, 0, tabWeights, 0, 4);
            applyWeights();
            return;
        }
        if (weightAnimator != null) weightAnimator.cancel();
        final float[] from = tabWeights.clone();
        weightAnimator = android.animation.ValueAnimator.ofFloat(0f, 1f);
        weightAnimator.setDuration(260);
        weightAnimator.setInterpolator(MotionKit.FAST_OUT_SLOW_IN);
        weightAnimator.addUpdateListener(a -> {
            float t = (float) a.getAnimatedValue();
            for (int i = 0; i < 4; i++) {
                tabWeights[i] = from[i] + (target[i] - from[i]) * t;
            }
            applyWeights();
        });
        weightAnimator.start();
    }

    private void applyWeights() {
        for (int i = 0; i < 4; i++) {
            LinearLayout.LayoutParams lp =
                    (LinearLayout.LayoutParams) tabs[i].getLayoutParams();
            if (lp.weight != tabWeights[i]) {
                lp.weight = tabWeights[i];
                tabs[i].setLayoutParams(lp);
            }
        }
    }

    /** Select a tab (with spring morph + haptic). No-op if already selected. */
    public void setSelectedTab(int index, boolean animate) {
        if (index < 0 || index > 3) return;
        if (index == selected && tabs[index].progress >= 0.99f) return;
        int prev = selected;
        selected = index;
        for (int i = 0; i < 4; i++) {
            tabs[i].setSelectedState(i == index, animate);
        }
        morphWeights(index, animate);
        if (animate && prev != index) {
            MotionPrefs.haptic(tabs[index], HapticFeedbackConstants.CLOCK_TICK);
            tabs[index].bounceIcon();
        }
        if (listener != null && prev != index) listener.onTabSelected(index);
    }

    /** Re-tint the selected pill + icons for a new accent (no animation). */
    public void refreshAccent() {
        for (TabView t : tabs) t.applyProgress(t.progress);
    }

    /** One tab: an inner pill (icon + optional label) centred in its cell. */
    private final class TabView extends FrameLayout {
        final int index;
        final LinearLayout pill;
        final ImageView icon;
        final TextView label;
        final GradientDrawable pillBg;
        float progress; // 0 = icon only, 1 = full accent pill + label
        SpringAnimator spring;

        TabView(Context ctx, int idx) {
            super(ctx);
            index = idx;
            float d = getResources().getDisplayMetrics().density;
            setClickable(true);
            setFocusable(true);
            setContentDescription(ctx.getString(TAB_LABELS[idx]));
            pill = new LinearLayout(ctx);
            pill.setOrientation(LinearLayout.HORIZONTAL);
            pill.setGravity(Gravity.CENTER_VERTICAL);
            pill.setDuplicateParentStateEnabled(true);
            pillBg = new GradientDrawable();
            pillBg.setShape(GradientDrawable.RECTANGLE);
            pillBg.setCornerRadius(24 * d);
            pillBg.setColor(0x00000000);
            pill.setBackground(pillBg);
            icon = new ImageView(ctx);
            icon.setImageResource(TAB_ICONS[idx]);
            icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            int iconPx = (int) (24 * d + 0.5f);
            pill.addView(icon, new LinearLayout.LayoutParams(iconPx, iconPx));
            label = new TextView(ctx);
            // v5.0 §3d: ONE line, never wrapped — "Ho/me", "To/ols",
            // "Lo/gs", "S/ett/ina" are gone. Overflow stays visible.
            // v1.0.0: ellipsize as the last-resort guard, so a label can
            // never wrap to a second line even if the pill is squeezed.
            label.setSingleLine(true);
            label.setMaxLines(1);
            label.setEllipsize(android.text.TextUtils.TruncateAt.END);
            label.setText(TAB_LABELS[idx]);
            label.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 13);
            label.setTypeface(label.getTypeface(), android.graphics.Typeface.BOLD);
            label.setVisibility(GONE);
            label.setAlpha(0f);
            LinearLayout.LayoutParams labelLp = new LinearLayout.LayoutParams(
                    LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
            labelLp.setMarginStart((int) (6 * d + 0.5f));
            pill.addView(label, labelLp);
            int pillH = (int) (48 * d + 0.5f);
            LayoutParams pillLp = new LayoutParams(
                    LayoutParams.WRAP_CONTENT, pillH, Gravity.CENTER);
            addView(pill, pillLp);
            setOnClickListener(v -> setSelectedTab(index, true));
        }

        /** Icon bounce on selection: scale 1.0→1.15→1.0. */
        void bounceIcon() {
            if (MotionPrefs.reducedMotion(getContext())) return;
            android.animation.ValueAnimator bounce =
                    android.animation.ValueAnimator.ofFloat(1f, 1.15f, 1f);
            bounce.setDuration(300);
            bounce.addUpdateListener(a -> {
                float s = (float) a.getAnimatedValue();
                icon.setScaleX(s);
                icon.setScaleY(s);
            });
            bounce.start();
        }

        void setSelectedState(boolean sel, boolean animate) {
            setSelected(sel);
            float to = sel ? 1f : 0f;
            if (!animate) {
                if (spring != null) spring.cancel();
                progress = to;
                applyProgress(to);
                return;
            }
            if (spring == null) spring = SpringAnimator.navMorph(getContext());
            final float from = progress;
            spring.animateTo(from, to, new SpringAnimator.Listener() {
                @Override
                public void onUpdate(float value) {
                    progress = value;
                    applyProgress(value);
                }

                @Override
                public void onEnd() {
                    progress = to;
                    applyProgress(to);
                }
            });
        }

        void applyProgress(float p) {
            Context ctx = getContext();
            float d = getResources().getDisplayMetrics().density;
            float clamped = Math.max(0f, Math.min(1f, p));
            // Inner pill: accent tint fades in (20% alpha at full selection).
            int accent = AccentManager.accentColor(ctx);
            int alpha = Math.round(0.20f * 255 * clamped);
            int fill = (accent & 0x00FFFFFF) | (alpha << 24);
            pillBg.setColor(fill);
            // Label fades + slides in with the spring; hidden when collapsed.
            if (clamped > 0.04f) {
                if (label.getVisibility() != VISIBLE) label.setVisibility(VISIBLE);
                label.setAlpha(clamped);
                label.setTranslationX((1f - clamped) * -6 * d);
            } else {
                label.setVisibility(GONE);
            }
            // Pill padding grows with selection (the "expand" half of the morph).
            // v1.0.0: 10dp + 4dp at full selection (was 12 + 6) — the label
            // gets the room the v5.1 screenshots proved it needed.
            int pad = (int) ((10 + 4 * clamped) * d + 0.5f);
            pill.setPadding(pad, 0, pad, 0);
            // Icon: muted when idle, accent-text when selected.
            int iconColor = clamped > 0.5f
                    ? AccentManager.accentTextColor(ctx)
                    : getResources().getColor(R.color.prime_text_muted, ctx.getTheme());
            icon.setImageTintList(ColorStateList.valueOf(iconColor));
            label.setTextColor(AccentManager.accentTextColor(ctx));
            // Icon scales subtly with the spring (0.92 -> 1.0).
            float s = 0.92f + 0.08f * clamped;
            icon.setScaleX(s);
            icon.setScaleY(s);
        }
    }
}
