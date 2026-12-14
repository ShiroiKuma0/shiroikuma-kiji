package ru.yanus171.feedexfork.sk;

import android.content.Context;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * 白い熊: the root of a row of the UI page. Its layout carries no colour; this paints the label,
 * the explanation and the sub-heading from their roles when the row is inflated, sizes the icon by
 * the label (1.25 × its text size, 18 dp at least) and centres it on the label's first line.
 */
public class SkRowLayout extends LinearLayout {
    public SkRowLayout(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected void onFinishInflate() {
        super.onFinishInflate();
        final TextView title = findViewById(android.R.id.title);
        final TextView summary = findViewById(android.R.id.summary);
        if (title != null) {
            if ("sk_subhead".equals(title.getTag())) {
                title.setTextColor(SkRoles.get(SkRole.SET_HEADING));
                SkUi.underline(title);
            } else
                title.setTextColor(SkRoles.get(SkRole.SET_LABEL));
        }
        if (summary != null)
            summary.setTextColor(SkRoles.get(SkRole.DIM));
        final View icon = findViewById(android.R.id.icon);
        if (icon instanceof ImageView && title != null) {
            final int side = SkUi.iconSize(title);
            final ViewGroup.LayoutParams lp = icon.getLayoutParams();
            lp.width = side;
            lp.height = side;
            if (lp instanceof LinearLayout.LayoutParams) {
                // Centred on the label's first line, not on the whole (possibly tall) row.
                ((LinearLayout.LayoutParams) lp).gravity = Gravity.TOP;
                ((LinearLayout.LayoutParams) lp).topMargin = Math.max(0, (title.getLineHeight() - side) / 2);
            }
            icon.setLayoutParams(lp);
        }
    }
}
