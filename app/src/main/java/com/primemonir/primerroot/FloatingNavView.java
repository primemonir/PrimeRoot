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
 * <p>Hovers 16dp above the bottom gesture bar; 64dp tall, full capsule
 * (32dp radius), surface3 fill, 1dp specular hairline border, elevation
 * shadow. Four tabs: Home · Tools · Logs · Settings.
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
        // The pill itself: surface3 fill, 1dp hairline, 32dp capsule.
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.RECTANGLE);
        bg.setCornerRadius(32 * d);
        bg.setColor(getResources().getColor(R.color.prime_surface3, ctx.getTheme()));
        bg.setStroke(Math.max(1, (int) (d + 0.5f)),
                getResources().getColor(R.color.prime_hairline, ctx.getTheme()));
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

    /** Select a tab (with spring morph + haptic). No-op if already selected. */
    public void setSelectedTab(int index, boolean animate) {
        if (index < 0 || index > 3) return;
        if (index == selected && tabs[index].progress >= 0.99f) return;
        int prev = selected;
        selected = index;
        for (int i = 0; i < 4; i++) {
            tabs[i].setSelectedState(i == index, animate);
        }
        if (animate && prev != index) {
            tabs[index].performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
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
            int pad = (int) ((12 + 6 * clamped) * d + 0.5f);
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
