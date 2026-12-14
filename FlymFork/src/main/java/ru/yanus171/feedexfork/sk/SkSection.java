package ru.yanus171.feedexfork.sk;

import android.content.Context;
import android.preference.Preference;
import android.preference.PreferenceGroup;
import android.util.AttributeSet;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

import ru.yanus171.feedexfork.R;

/**
 * 白い熊: a top-level section of the UI page — a folding accordion entry (black-yellow-theme "Every
 * UI page — a folding accordion with a draggable chip index"). The heading carries the section's
 * icon in the section's colour and › folded / ⌄ open; a tap folds or unfolds its rows. The rows
 * of a folded section are taken out of the hierarchy and kept here, with their order.
 */
public class SkSection extends PreferenceGroup {
    public interface Host { void onSectionTapped(SkSection section); }

    private final List<Preference> mRows = new ArrayList<>();
    private boolean mOpen = true;
    private int mIcon = 0;
    private SkRole mColor = SkRole.SEC_BASE;
    private Host mHost;

    public SkSection(Context context, AttributeSet attrs) {
        // A plain group, not a PreferenceCategory: a category refuses a category inside it, and
        // the sub-headings of a section ("Body text", "Colours") are categories.
        super(context, attrs, 0);
        setLayoutResource(R.layout.sk_section_heading);
        setPersistent(false);
    }

    public String id() { return getKey() == null ? "" : getKey().replaceFirst("^sec_", ""); }

    public void setLook(int icon, SkRole color, Host host) {
        mIcon = icon;
        mColor = color;
        mHost = host;
    }

    public int icon() { return mIcon; }
    public SkRole color() { return mColor; }
    public boolean isOpen() { return mOpen; }

    /** Every row of the section, open or folded, in its order. */
    public List<Preference> rows() {
        if (mOpen) {
            final List<Preference> list = new ArrayList<>();
            for (int i = 0; i < getPreferenceCount(); i++)
                list.add(getPreference(i));
            return list;
        }
        return mRows;
    }

    /** A row added in code: it joins the hierarchy now, or the kept rows of a folded section. */
    public void addRow(Preference p) {
        if (mOpen)
            addPreference(p);
        else
            mRows.add(p);
    }

    public void setOpen(boolean open) {
        if (open == mOpen)
            return;
        if (open) {
            mOpen = true;
            for (Preference p : mRows)
                addPreference(p);
            mRows.clear();
        } else {
            mRows.clear();
            for (int i = 0; i < getPreferenceCount(); i++)
                mRows.add(getPreference(i));
            mOpen = false;
            removeAll();
        }
        notifyChanged();
    }

    /** Shows or hides one row of the section (the legacy framework has no setVisible). */
    public void setRowShown(Preference row, int order, boolean shown) {
        row.setOrder(order);
        if (mOpen) {
            if (shown)
                addPreference(row);
            else
                removePreference(row);
        } else {
            mRows.remove(row);
            if (shown) {
                int at = 0;
                while (at < mRows.size() && mRows.get(at).getOrder() < order)
                    at++;
                mRows.add(at, row);
            }
        }
    }

    @Override
    protected void onClick() {
        if (mHost != null)
            mHost.onSectionTapped(this);
    }

    @Override
    protected void onBindView(View view) {
        super.onBindView(view);
        final View divider = view.findViewById(R.id.sk_section_divider);
        if (divider != null)
            divider.setBackgroundColor(SkRoles.get(SkRole.DIVIDER));
        final TextView title = view.findViewById(android.R.id.title);
        if (title != null) {
            title.setTextColor(SkRoles.get(SkRole.SET_HEADING));
            SkUi.underline(title);
        }
        final ImageView icon = view.findViewById(R.id.sk_section_icon);
        if (icon != null && mIcon != 0) {
            icon.setImageDrawable(SkUi.icon(getContext(), mIcon, SkRoles.get(mColor)));
            if (title != null) {
                final int side = SkUi.iconSize(title);
                icon.getLayoutParams().width = side;
                icon.getLayoutParams().height = side;
            }
        }
        final TextView chevron = view.findViewById(R.id.sk_section_chevron);
        if (chevron != null) {
            chevron.setText(mOpen ? "⌄" : "›");
            chevron.setTextColor(SkRoles.get(SkRole.SET_HEADING));
        }
        final View head = view.findViewById(R.id.sk_section_head);
        if (head != null) {
            head.setTag(R.id.sk_section_id, id());
        }
    }
}
