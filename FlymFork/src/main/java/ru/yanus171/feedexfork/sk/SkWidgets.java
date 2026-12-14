package ru.yanus171.feedexfork.sk;

import android.content.res.ColorStateList;
import android.graphics.PorterDuff;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.SeekBar;

import androidx.core.widget.CompoundButtonCompat;

import ru.yanus171.feedexfork.R;
import ru.yanus171.feedexfork.utils.Theme;
import ru.yanus171.feedexfork.view.MenuPills;

/**
 * 白い熊: the one place every control of the app is dressed (black-yellow-theme skill, checklist B,
 * C, D): a button is an outlined pill, a check box is the outlined switch, a radio button is a
 * selection mark, a text field is the framed box, a slider takes its role. Reached from
 * {@link SkViewInflater} for everything a layout inflates, and from {@link #paintTree} for what
 * code builds with {@code new} (dialogs).
 */
public final class SkWidgets {
    private SkWidgets() {}

    /** Dresses one view by its kind; a view is dressed once. */
    public static void style(View v) {
        if (v == null || v.getTag(R.id.sk_styled) != null)
            return;
        if (v instanceof CheckBox)
            switchify((CheckBox) v);
        else if (v instanceof RadioButton)
            mark((RadioButton) v);
        else if (v instanceof CompoundButton)
            return;   // toggle buttons of upstream's own drawing
        else if (v instanceof Button)
            pill((Button) v);
        else if (v instanceof EditText)
            field((EditText) v);
        else if (v instanceof SeekBar)
            slider((SeekBar) v);
        else
            return;
        v.setTag(R.id.sk_styled, Boolean.TRUE);
    }

    /** Dresses every control under a root that code built without the inflater. */
    public static void paintTree(View root) {
        if (root == null)
            return;
        style(root);
        if (root instanceof ViewGroup) {
            final ViewGroup g = (ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++)
                paintTree(g.getChildAt(i));
        }
    }

    // A button: an outlined pill, never filled. The positive button of a dialog is its main
    // action (3 dp, bold) and takes the dialog button roles; a button that carries a background of
    // upstream's own drawing (the tap zones, the "refresh the list" bar) is left as it is.
    private static void pill(Button b) {
        final int id = b.getId();
        if (id == R.id.refreshListBtn)
            return;
        if (id == android.R.id.button1 || id == android.R.id.button2 || id == android.R.id.button3)
            Theme.Pill(b, id == android.R.id.button1, SkRoles.get(SkRole.DLG_BTN_TEXT), SkRoles.get(SkRole.DLG_BTN_FRAME));
        else
            Theme.Pill(b, false, SkRoles.get(SkRole.BTN_TEXT), SkRoles.get(SkRole.BTN_FRAME));
    }

    /** The main action of a block: 3 dp frame and a bold label. */
    public static void mainPill(Button b) {
        Theme.Pill(b, true, SkRoles.get(SkRole.BTN_TEXT), SkRoles.get(SkRole.BTN_FRAME));
        b.setTag(R.id.sk_styled, Boolean.TRUE);
    }

    /** A destructive action lends its red to frame and label, still unfilled. */
    public static void deletePill(Button b, boolean main) {
        Theme.Pill(b, main, SkRoles.get(SkRole.DELETE), SkRoles.get(SkRole.DELETE));
        b.setTag(R.id.sk_styled, Boolean.TRUE);
    }

    public static MenuPills.SwitchDrawable switchDrawable(View v) {
        final float d = v.getResources().getDisplayMetrics().density;
        return new MenuPills.SwitchDrawable(SkRoles.get(SkRole.SWITCH_ON), SkRoles.get(SkRole.SWITCH_OFF),
                Math.round(52 * d), Math.round(28 * d), Math.max(1, Math.round(2 * d)));
    }

    // A check box is a setting that is on or off: the outlined switch. The box of a settings row
    // (the widget of a CheckBoxPreference, no label of its own) carries the switch as its button;
    // a labelled check box of a layout keeps its label at the left and gets the switch at its end.
    // The check box of a menu row is drawn by PillMenuItemView and is not touched here.
    private static void switchify(CheckBox cb) {
        if (cb.getId() == androidx.appcompat.R.id.checkbox)
            return;
        final MenuPills.SwitchDrawable sw = switchDrawable(cb);
        if (cb.getId() == android.R.id.checkbox) {
            cb.setButtonDrawable(sw);
            cb.setBackground(null);
            // A check box is only as tall as a line of its (empty) text: give the switch its room.
            cb.setMinHeight(sw.getIntrinsicHeight());
            cb.setMinimumHeight(sw.getIntrinsicHeight());
            cb.setMinWidth(sw.getIntrinsicWidth());
            cb.setMinimumWidth(sw.getIntrinsicWidth());
            return;
        }
        cb.setButtonDrawable(null);
        cb.setCompoundDrawablesRelativeWithIntrinsicBounds(null, null, sw, null);
        cb.setCompoundDrawablePadding(Math.round(8 * cb.getResources().getDisplayMetrics().density));
        cb.setBackground(null);
    }

    // A radio button says which entry of a list is chosen: a selection mark, never a switch.
    private static void mark(RadioButton rb) {
        CompoundButtonCompat.setButtonTintList(rb, new ColorStateList(
                new int[][]{ { android.R.attr.state_checked }, { } },
                new int[]{ SkRoles.get(SkRole.MARK_ON), SkRoles.get(SkRole.MARK_OFF) }));
    }

    private static void field(EditText e) {
        // The search field of a toolbar draws itself; a multi-line log view is not a field.
        if (e.getClass().getName().contains("SearchAutoComplete") || !e.isEnabled() && !e.isFocusable())
            return;
        Theme.StyleEntryField(e);
    }

    private static void slider(SeekBar s) {
        final int c = SkRoles.get(SkRole.SLIDER);
        if (Build.VERSION.SDK_INT >= 21) {
            s.setThumbTintList(ColorStateList.valueOf(c));
            s.setProgressTintList(ColorStateList.valueOf(c));
            s.setProgressBackgroundTintList(ColorStateList.valueOf(SkRoles.get(SkRole.SWITCH_OFF)));
        } else {
            s.getProgressDrawable().setColorFilter(c, PorterDuff.Mode.SRC_IN);
        }
    }

    /** A progress bar in the accent. */
    public static void progress(ProgressBar p) {
        if (Build.VERSION.SDK_INT >= 21) {
            p.setIndeterminateTintList(ColorStateList.valueOf(SkRoles.get(SkRole.ACCENT)));
            p.setProgressTintList(ColorStateList.valueOf(SkRoles.get(SkRole.ACCENT)));
        }
    }
}
