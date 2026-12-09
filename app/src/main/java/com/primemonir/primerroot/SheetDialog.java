package com.primemonir.primerroot;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * v3.0 — the ONLY way any sheet or dialog appears in PrimeRoot.
 *
 * <p>Every former stock system dialog (manager picker, recovery,
 * self-check, device info, about dialogs, expert lock, reboot confirm)
 * now opens as a spring slide-up modal bottom sheet: 28dp top corners,
 * drag pill, surface fill, 0.55 dim scrim, 280ms slide-up window
 * animation + a spring settle on the sheet content. ZERO stock
 * stock dialogs remain — the title can never overlap the content again,
 * because the title is a header row above the content, not a dialog
 * title fighting a {@code setView} scroll view for the same space.
 *
 * <p>Framework {@link Dialog} only — no Material library, no androidx.
 */
public final class SheetDialog {

    public interface OnPositive {
        void run(Dialog dialog);
    }

    private SheetDialog() {
    }

    /** Full control: title + arbitrary content + optional buttons. */
    public static Dialog show(Context ctx, CharSequence title, View content,
                              CharSequence positiveLabel, OnPositive onPositive,
                              CharSequence negativeLabel) {
        float d = ctx.getResources().getDisplayMetrics().density;
        Dialog dialog = new Dialog(ctx, R.style.Theme_PrimeRoot_Sheet);

        // v5.0: the sheet is TWO parts — a STICKY header (drag pill + bold
        // title + 32dp close button + hairline divider) that NEVER scrolls,
        // and a ScrollView below it holding ONLY the body. The rounded-top
        // background lives on the OUTER sheet with clipToOutline, so the top
        // corners can never flatten while the body scrolls (screenshots
        // 67079/67080: the whole sheet used to scroll, title and all).
        LinearLayout sheet = new LinearLayout(ctx);
        sheet.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.RECTANGLE);
        bg.setColor(ctx.getResources().getColor(R.color.prime_surface, ctx.getTheme()));
        float[] radii = new float[]{28 * d, 28 * d, 28 * d, 28 * d, 0, 0, 0, 0};
        bg.setCornerRadii(radii);
        sheet.setBackground(bg);
        sheet.setClipToOutline(true);
        int padH = (int) (20 * d + 0.5f);

        // --- Sticky header (never scrolls) ---
        LinearLayout header = new LinearLayout(ctx);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(padH, (int) (10 * d + 0.5f), padH, 0);

        // Drag pill (36dp x 4dp, centred).
        View pill = new View(ctx);
        GradientDrawable pillBg = new GradientDrawable();
        pillBg.setShape(GradientDrawable.RECTANGLE);
        pillBg.setCornerRadius(2 * d);
        pillBg.setColor(ctx.getResources().getColor(R.color.prime_text_muted, ctx.getTheme()));
        pill.setBackground(pillBg);
        pill.setAlpha(0.5f);
        LinearLayout.LayoutParams pillLp = new LinearLayout.LayoutParams(
                (int) (36 * d + 0.5f), (int) (4 * d + 0.5f));
        pillLp.gravity = Gravity.CENTER_HORIZONTAL;
        pillLp.bottomMargin = (int) (12 * d + 0.5f);
        header.addView(pill, pillLp);

        // Title row: bold title + 32dp circular close button.
        if (title != null && title.length() > 0) {
            LinearLayout titleRow = new LinearLayout(ctx);
            titleRow.setOrientation(LinearLayout.HORIZONTAL);
            titleRow.setGravity(Gravity.CENTER_VERTICAL);
            TextView titleView = new TextView(ctx);
            titleView.setText(title);
            titleView.setTextColor(ctx.getResources().getColor(
                    R.color.prime_text_primary, ctx.getTheme()));
            titleView.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 18);
            titleView.setTypeface(titleView.getTypeface(), android.graphics.Typeface.BOLD);
            titleRow.addView(titleView, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            android.widget.ImageButton close = new android.widget.ImageButton(ctx);
            close.setImageResource(R.drawable.ic_close);
            close.setBackgroundResource(R.drawable.bg_back_circle);
            close.setColorFilter(ctx.getResources().getColor(
                    R.color.prime_text_primary, ctx.getTheme()));
            int closePx = (int) (32 * d + 0.5f);
            LinearLayout.LayoutParams closeLp = new LinearLayout.LayoutParams(closePx, closePx);
            closeLp.setMarginStart((int) (12 * d + 0.5f));
            titleRow.addView(close, closeLp);
            close.setOnClickListener(v -> dialog.dismiss());
            titleRow.setPadding(0, 0, 0, (int) (10 * d + 0.5f));
            header.addView(titleRow);
        }

        // Hairline divider — fades in once the body scrolls.
        View divider = new View(ctx);
        divider.setBackgroundColor(ctx.getResources().getColor(
                R.color.prime_hairline, ctx.getTheme()));
        divider.setAlpha(0f);
        header.addView(divider, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, (int) d)));
        sheet.addView(header);

        // --- Scrollable body (content + actions only) ---
        LinearLayout body = new LinearLayout(ctx);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(padH, (int) (8 * d + 0.5f), padH, (int) (20 * d + 0.5f));
        if (content != null) {
            body.addView(content, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));
        }

        // Action row: ghost Cancel left, accent primary right.
        if (positiveLabel != null || negativeLabel != null) {
            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.END);
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            rowLp.topMargin = (int) (16 * d + 0.5f);
            if (negativeLabel != null) {
                TextView neg = new TextView(ctx);
                neg.setText(negativeLabel);
                neg.setTextColor(ctx.getResources().getColor(
                        R.color.prime_text_secondary, ctx.getTheme()));
                neg.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 15);
                neg.setTypeface(neg.getTypeface(), android.graphics.Typeface.BOLD);
                neg.setPadding((int) (16 * d), (int) (10 * d),
                        (int) (16 * d), (int) (10 * d));
                neg.setOnClickListener(v -> dialog.dismiss());
                row.addView(neg);
            }
            if (positiveLabel != null) {
                PillButton pos = new PillButton(ctx, null);
                pos.setText(positiveLabel);
                pos.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 15);
                pos.setTypeface(pos.getTypeface(), android.graphics.Typeface.BOLD);
                pos.setPadding((int) (20 * d), 0, (int) (20 * d), 0);
                LinearLayout.LayoutParams posLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, (int) (44 * d + 0.5f));
                posLp.setMarginStart((int) (8 * d + 0.5f));
                pos.setBackgroundTintList(android.content.res.ColorStateList
                        .valueOf(AccentManager.accentColor(ctx)));
                pos.setTextColor(AccentManager.onAccentColor(ctx));
                pos.setCornerRadiusPx(22 * d);
                pos.setOnClickListener(v -> {
                    if (onPositive != null) onPositive.run(dialog);
                    else dialog.dismiss();
                });
                row.addView(pos, posLp);
            }
            body.addView(row, rowLp);
        }

        // The body scrolls under the STICKY header above it; the header
        // (drag pill, title, close, divider) never moves. The divider
        // fades in as soon as the body scrolls, so the seam stays visible.
        android.widget.ScrollView scroll = new android.widget.ScrollView(ctx);
        scroll.setFillViewport(false);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(body);
        scroll.getViewTreeObserver().addOnScrollChangedListener(() -> {
            boolean scrolled = scroll.getScrollY() > 0;
            float target = scrolled ? 1f : 0f;
            if (divider.getAlpha() != target) {
                divider.animate().alpha(target).setDuration(160).start();
            }
        });
        sheet.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        dialog.setContentView(sheet);

        Window w = dialog.getWindow();
        if (w != null) {
            w.setGravity(Gravity.BOTTOM);
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            WindowManager.LayoutParams lp = w.getAttributes();
            lp.dimAmount = 0.55f;
            w.setAttributes(lp);
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            // Slide-up + scrim fade, 280ms (see styles.xml SheetAnim).
            w.setWindowAnimations(R.style.SheetAnim);
        }
        dialog.setCanceledOnTouchOutside(true);
        dialog.setCancelable(true);
        dialog.show();
        // Spring settle on the sheet content (skipped under reduced motion).
        if (!MotionPrefs.reducedMotion(ctx)) {
            sheet.setTranslationY(24 * d);
            sheet.setAlpha(0f);
            SpringAnimator sheetSpring = SpringAnimator.sheet(ctx);
            sheetSpring.animateTo(0f, 1f, new SpringAnimator.Listener() {
                @Override
                public void onUpdate(float value) {
                    sheet.setTranslationY((1f - value) * 24 * d);
                    sheet.setAlpha(value);
                }

                @Override
                public void onEnd() {
                    sheet.setTranslationY(0f);
                    sheet.setAlpha(1f);
                }
            });
        }
        return dialog;
    }

    /** Simple message sheet: title + body text + one button. */
    public static Dialog showText(Context ctx, CharSequence title, CharSequence body,
                                  CharSequence positiveLabel) {
        float d = ctx.getResources().getDisplayMetrics().density;
        TextView bodyView = new TextView(ctx);
        bodyView.setText(body);
        bodyView.setTextColor(ctx.getResources().getColor(
                R.color.prime_text_secondary, ctx.getTheme()));
        bodyView.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 15);
        bodyView.setLineSpacing(0, 1.25f);
        bodyView.setPadding(0, 0, 0, (int) (4 * d + 0.5f));
        return show(ctx, title, bodyView, positiveLabel, null, null);
    }

    /** Message sheet with a primary action (e.g. Reboot) + Cancel. */
    public static Dialog showConfirm(Context ctx, CharSequence title, CharSequence body,
                                     CharSequence positiveLabel, OnPositive onPositive,
                                     CharSequence negativeLabel) {
        float d = ctx.getResources().getDisplayMetrics().density;
        TextView bodyView = new TextView(ctx);
        bodyView.setText(body);
        bodyView.setTextColor(ctx.getResources().getColor(
                R.color.prime_text_secondary, ctx.getTheme()));
        bodyView.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 15);
        bodyView.setLineSpacing(0, 1.25f);
        bodyView.setPadding(0, 0, 0, (int) (4 * d + 0.5f));
        return show(ctx, title, bodyView, positiveLabel, onPositive, negativeLabel);
    }
}
