package ru.yanus171.feedexfork.sk;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.preference.Preference;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import ru.yanus171.feedexfork.R;
import ru.yanus171.feedexfork.utils.ColorDialog;
import ru.yanus171.feedexfork.utils.ColorTB;
import ru.yanus171.feedexfork.utils.Theme;

/**
 * 白い熊: the row of one colour role on the UI page — a plain control row: icon, label, the value
 * and a swatch at the right. A tap opens the app's colour dialog; its "Default" button puts the
 * role back to its default.
 */
public class SkColorRow extends Preference {
    public interface OnChanged { void onRoleChanged(); }

    public final SkRole role;
    private final OnChanged mOnChanged;

    public SkColorRow(Context context, SkRole role, boolean deep, OnChanged onChanged) {
        super(context);
        this.role = role;
        mOnChanged = onChanged;
        setKey("sk_row_" + role.key);
        setPersistent(false);
        setLayoutResource(deep ? R.layout.sk_row_deep : R.layout.sk_row);
        setTitle(role.label);
    }

    @Override
    protected View onCreateView(ViewGroup parent) {
        final View view = super.onCreateView(parent);
        final ViewGroup frame = view.findViewById(android.R.id.widget_frame);
        if (frame != null) {
            final Context c = getContext();
            frame.setVisibility(View.VISIBLE);
            final LinearLayout box = new LinearLayout(c);
            box.setOrientation(LinearLayout.HORIZONTAL);
            box.setGravity(Gravity.CENTER_VERTICAL);
            final TextView hex = SkUi.text(c, "", 12, SkRoles.get(SkRole.DIM), false);
            hex.setTypeface(Typeface.MONOSPACE);
            hex.setId(R.id.sk_row_icon);
            box.addView(hex);
            final View swatch = new View(c);
            swatch.setId(R.id.sk_styled);
            final LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(SkUi.dp(c, 28), SkUi.dp(c, 28));
            lp.setMarginStart(SkUi.dp(c, 8));
            box.addView(swatch, lp);
            frame.addView(box);
        }
        return view;
    }

    @Override
    protected void onBindView(View view) {
        super.onBindView(view);
        final int color = SkRoles.get(role);
        final TextView hex = view.findViewById(R.id.sk_row_icon);
        if (hex != null)
            hex.setText(SkRoles.isDefault(role)
                    ? SkRoles.hex(color) + " · " + getContext().getString(R.string.sk_colour_is_default)
                    : SkRoles.hex(color));
        final View swatch = view.findViewById(R.id.sk_styled);
        if (swatch != null) {
            final GradientDrawable d = new GradientDrawable();
            d.setColor(color);
            d.setCornerRadius(SkUi.dp(getContext(), 6));
            d.setStroke(Math.max(1, SkUi.dp(getContext(), 1.25f)), SkRoles.get(SkRole.DIVIDER));
            swatch.setBackground(d);
        }
    }

    @Override
    protected void onClick() {
        final int now = SkRoles.get(role);
        final ColorDialog dialog = new ColorDialog(getContext(), ColorTB.Create(now, SkRoles.get(SkRole.WINDOW)),
                false, true, false, String.valueOf(getTitle()), "Aa", "Aa 白い熊");
        final AlertDialog.Builder builder = dialog.CreateBuilder();
        builder.setPositiveButton(android.R.string.ok, (d, which) -> {
            SkRoles.set(role, dialog.mColor.Text | 0xFF000000);
            mOnChanged.onRoleChanged();
        });
        builder.setNeutralButton(R.string.sk_colour_default, (d, which) -> {
            SkRoles.reset(role);
            mOnChanged.onRoleChanged();
        });
        Theme.TintDialog(builder.show());
    }
}
