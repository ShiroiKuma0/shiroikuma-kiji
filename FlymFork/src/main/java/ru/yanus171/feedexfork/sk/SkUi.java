package ru.yanus171.feedexfork.sk;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

/** 白い熊: the small drawing helpers of the UI page. Every colour comes in as a role's value. */
public final class SkUi {
    private SkUi() {}

    public static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    /** A glyph tinted with a role's colour. */
    public static Drawable icon(Context c, int drawableRes, int color) {
        final Drawable d = ContextCompat.getDrawable(c, drawableRes);
        if (d == null)
            return null;
        final Drawable m = d.mutate();
        m.setTint(color);
        return m;
    }

    /** The side of a row icon: as tall as the label's text line, 18 dp at least. */
    public static int iconSize(TextView label) {
        return Math.max(dp(label.getContext(), 18), Math.round(label.getTextSize() * 1.25f));
    }

    /** An outlined pill, never filled: 3 dp frame for a main action, 1.25 dp otherwise. */
    public static Drawable pill(Context c, int frameColor, boolean main) {
        final float radius = dp(c, 100);
        final GradientDrawable frame = new GradientDrawable();
        frame.setColor(Color.TRANSPARENT);
        frame.setCornerRadius(radius);
        frame.setStroke(Math.max(1, Math.round((main ? 3f : 1.25f) * c.getResources().getDisplayMetrics().density)), frameColor);
        final GradientDrawable mask = new GradientDrawable();
        mask.setColor(Color.WHITE);
        mask.setCornerRadius(radius);
        // Without a frame it still answers the finger.
        final int press = frameColor == 0 ? SkRoles.get(SkRole.TAB_FRAME) : frameColor;
        return new RippleDrawable(ColorStateList.valueOf(SkRoles.ripple(press)), frame, mask);
    }

    /** A thin rounded frame around a box (the language list, the hit list). */
    public static Drawable box(Context c, int frameColor, int ground) {
        final GradientDrawable d = new GradientDrawable();
        d.setColor(ground);
        d.setCornerRadius(dp(c, 8));
        d.setStroke(Math.max(1, dp(c, 1.25f)), frameColor);
        return d;
    }

    public static TextView text(Context c, CharSequence text, float sp, int color, boolean bold) {
        final TextView t = new TextView(c);
        t.setText(text);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        if (bold)
            t.setTypeface(t.getTypeface(), Typeface.BOLD);
        return t;
    }

    public static void underline(TextView t) {
        t.setPaintFlags(t.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
    }

    /**
     * A pill that hugs its label, with an icon at its left and › at its right when it opens
     * something. Returns the pill view (the touch target); the label is its second child.
     */
    public static LinearLayout pillButton(Context c, CharSequence label, int iconRes, int iconColor,
                                          int color, boolean main, boolean opens) {
        final LinearLayout pill = new LinearLayout(c);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setPadding(dp(c, 14), dp(c, 9), dp(c, 16), dp(c, 9));
        pill.setBackground(pill(c, color, main));
        pill.setClickable(true);
        pill.setFocusable(true);
        final TextView t = text(c, label, 16, color, main);
        if (iconRes != 0) {
            final android.widget.ImageView iv = new android.widget.ImageView(c);
            final int side = iconSize(t);
            final LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(side, side);
            lp.setMarginEnd(dp(c, 8));
            iv.setImageDrawable(icon(c, iconRes, iconColor));
            pill.addView(iv, lp);
        }
        pill.addView(t, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        if (opens) {
            final TextView chevron = text(c, "›", 22, color, main);
            chevron.setIncludeFontPadding(false);
            final LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMarginStart(dp(c, 10));
            pill.addView(chevron, lp);
        }
        return pill;
    }

    public static View divider(Context c) {
        final View v = new View(c);
        v.setBackgroundColor(SkRoles.get(SkRole.DIVIDER));
        v.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1));
        return v;
    }

    /**
     * Puts a row's icon into its label as a compound drawable, for a row built in code, and moves
     * the label back by the icon's width so that it stays on its step of the indent ladder.
     */
    public static void labelIcon(TextView label, Drawable icon) {
        if (icon == null)
            return;
        final Context c = label.getContext();
        final int side = iconSize(label), gap = dp(c, 8);
        icon.setBounds(0, 0, side, side);
        label.setCompoundDrawablesRelative(icon, null, null, null);
        label.setCompoundDrawablePadding(gap);
        if (label.getLayoutParams() instanceof LinearLayout.LayoutParams)
            ((LinearLayout.LayoutParams) label.getLayoutParams()).setMarginStart(-(side + gap));
    }
}
