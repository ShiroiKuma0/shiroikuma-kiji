package ru.yanus171.feedexfork.sk;

import android.app.Activity;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.widget.PopupWindow;
import android.widget.TextView;

import ru.yanus171.feedexfork.R;

/**
 * 白い熊: the hint a long-press shows on an icon. The platform draws its own from theme attributes
 * that are not public (white and black here), so every view that carries one hands its text to a
 * small popup in the colours of the toasts. The views come and go, so the window is looked through
 * after every layout pass. A view with a long-press of its own keeps it. After 白い熊 応用管理.
 */
public final class SkTooltips {
    private SkTooltips() {}

    private static final long SHOWN_MS = 2500;

    public static void watch(Activity activity) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O)
            return;
        final View decor = activity.getWindow().getDecorView();
        decor.getViewTreeObserver().addOnGlobalLayoutListener(() -> adopt(decor));
    }

    private static void adopt(View view) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O)
            return;
        final CharSequence text = view.getTooltipText();
        if (text != null) {
            view.setTooltipText(null); // switches the platform's own off
            final boolean ours = view.getTag(R.id.sk_tooltip_text) != null;
            if (ours || Build.VERSION.SDK_INT < Build.VERSION_CODES.R || !view.hasOnLongClickListeners())
                set(view, text);
        }
        if (view instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++)
                adopt(((ViewGroup) view).getChildAt(i));
    }

    public static void set(View view, CharSequence text) {
        final boolean ours = view.getTag(R.id.sk_tooltip_text) != null;
        view.setTag(R.id.sk_tooltip_text, text);
        if (!ours)
            view.setOnLongClickListener(v -> {
                show(v, (CharSequence) v.getTag(R.id.sk_tooltip_text));
                return true;
            });
    }

    private static void show(View anchor, CharSequence text) {
        final TextView hint = SkUi.text(anchor.getContext(), text, 14, SkRoles.get(SkRole.TOAST_TEXT), false);
        hint.setSingleLine(true);
        final int side = SkUi.dp(anchor.getContext(), 12), top = SkUi.dp(anchor.getContext(), 6);
        hint.setPadding(side, top, side, top);
        hint.setBackground(SkUi.box(anchor.getContext(), SkRoles.get(SkRole.TOAST_FRAME), SkRoles.get(SkRole.TOAST_GROUND)));
        hint.measure(0, 0);
        final PopupWindow popup = new PopupWindow(hint, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        popup.setTouchable(false);
        try {
            popup.showAsDropDown(anchor, (anchor.getWidth() - hint.getMeasuredWidth()) / 2, SkUi.dp(anchor.getContext(), 4));
        } catch (RuntimeException e) {
            return; // the window is going away
        }
        anchor.postDelayed(() -> {
            try {
                popup.dismiss();
            } catch (RuntimeException ignored) { }
        }, SHOWN_MS);
    }
}
