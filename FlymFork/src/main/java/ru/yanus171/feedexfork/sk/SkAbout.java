package ru.yanus171.feedexfork.sk;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Build;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import ru.yanus171.feedexfork.BuildConfig;
import ru.yanus171.feedexfork.R;
import ru.yanus171.feedexfork.utils.UiUtils;

/**
 * 白い熊: "About this app" — the folding block under the chip index of the UI page, headed by the
 * app's own launcher icon in its own colours. Not a section: no chip, no place in the order.
 * Package, versions and installation times are read from the installed package.
 */
public final class SkAbout {
    private SkAbout() {}

    private static final Pattern PIN = Pattern.compile("^(.*?)\\+(\\d{4}-\\d{2}-\\d{2})\\.(\\d{2})-(\\d{2})\\.g([0-9a-f]+)\\+\\d+$");

    public static View build(Context c) {
        final LinearLayout block = new LinearLayout(c);
        block.setOrientation(LinearLayout.VERTICAL);

        final LinearLayout head = new LinearLayout(c);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(0, SkUi.dp(c, 9), 0, SkUi.dp(c, 7));
        head.setClickable(true);
        final TextView title = SkUi.text(c, c.getApplicationInfo().loadLabel(c.getPackageManager()), 20, SkRoles.get(SkRole.SET_HEADING), true);
        SkUi.underline(title);
        final ImageView icon = new ImageView(c);
        // The launcher icon as the package carries it: never a glyph, never tinted.
        icon.setImageDrawable(c.getApplicationInfo().loadIcon(c.getPackageManager()));
        final int side = SkUi.iconSize(title);
        final LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(side, side);
        iconLp.setMarginEnd(SkUi.dp(c, 8));
        head.addView(icon, iconLp);
        head.addView(title, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        final TextView chevron = SkUi.text(c, "›", 24, SkRoles.get(SkRole.SET_HEADING), true);
        chevron.setIncludeFontPadding(false);
        head.addView(chevron);
        block.addView(head);

        final LinearLayout body = new LinearLayout(c);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(SkUi.dp(c, 8), 0, 0, SkUi.dp(c, 8));
        block.addView(body);

        final Runnable show = () -> {
            final boolean open = SkPageState.isOpen(SkPageState.ABOUT);
            chevron.setText(open ? "⌄" : "›");
            body.setVisibility(open ? View.VISIBLE : View.GONE);
            if (open && body.getChildCount() == 0)
                fill(c, body);
        };
        head.setOnClickListener(v -> {
            SkPageState.setOpen(SkPageState.ABOUT, !SkPageState.isOpen(SkPageState.ABOUT));
            show.run();
        });
        show.run();
        return block;
    }

    private static void fill(Context c, LinearLayout body) {
        final GridLayout table = new GridLayout(c);
        table.setColumnCount(2);
        final SimpleDateFormat stamp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT);
        try {
            final PackageInfo info = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            final String version = info.versionName == null ? "" : info.versionName;
            row(c, table, R.string.sk_about_package, c.getPackageName());
            row(c, table, R.string.sk_about_version, version);
            row(c, table, R.string.sk_about_version_code,
                    String.valueOf(Build.VERSION.SDK_INT >= 28 ? info.getLongVersionCode() : info.versionCode));
            final Matcher pin = PIN.matcher(version);
            if (pin.matches()) {
                row(c, table, R.string.sk_about_upstream_version, c.getString(R.string.sk_about_upstream_name) + " " + pin.group(1));
                row(c, table, R.string.sk_about_upstream_commit,
                        c.getString(R.string.sk_about_commit_value, pin.group(5), pin.group(2), pin.group(3) + ":" + pin.group(4)));
            }
            row(c, table, R.string.sk_about_build, BuildConfig.FLAVOR + " · " + BuildConfig.BUILD_TYPE);
            row(c, table, R.string.sk_about_first_installed, stamp.format(new Date(info.firstInstallTime)));
            row(c, table, R.string.sk_about_this_installed, stamp.format(new Date(info.lastUpdateTime)));
        } catch (Exception ignored) { }
        if (Build.VERSION.SDK_INT >= 24) {
            final long ran = SystemClock.elapsedRealtime() - android.os.Process.getStartElapsedRealtime();
            final long minutes = ran / 60000;
            row(c, table, R.string.sk_about_running_since, stamp.format(new Date(System.currentTimeMillis() - ran))
                    + " (" + c.getString(R.string.sk_about_running_for, minutes / 1440, (minutes / 60) % 24, minutes % 60) + ")");
        }
        row(c, table, R.string.sk_about_author, c.getString(R.string.sk_about_author_value));
        row(c, table, R.string.sk_about_based_on, c.getString(R.string.sk_about_based_on_value));
        row(c, table, R.string.sk_about_licence, c.getString(R.string.sk_about_licence_value));
        body.addView(table);

        final String address = c.getString(R.string.sk_about_repo);
        final LinearLayout pill = SkUi.pillButton(c, c.getString(R.string.sk_about_source), R.drawable.ic_open_in_browser,
                SkRoles.get(SkRole.MENU_VIEW), SkRoles.get(SkRole.SET_PILL), false, true);
        pill.setOnClickListener(v -> {
            try {
                c.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(address)));
            } catch (ActivityNotFoundException e) {
                UiUtils.styledToast(c, R.string.sk_about_no_browser, Toast.LENGTH_LONG);
            }
        });
        final LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = SkUi.dp(c, 8);
        body.addView(pill, lp);
        final TextView note = SkUi.text(c, address, 13, SkRoles.get(SkRole.DIM), false);
        note.setPadding(SkUi.dp(c, 14), SkUi.dp(c, 3), 0, 0);
        body.addView(note);
    }

    // The label column is as wide as its widest label; the value is selectable, to be copied.
    private static void row(Context c, GridLayout table, int label, String value) {
        if (value == null || value.isEmpty())
            return;
        final TextView l = SkUi.text(c, c.getString(label), 13, SkRoles.get(SkRole.DIM), false);
        l.setPadding(0, SkUi.dp(c, 2), SkUi.dp(c, 12), SkUi.dp(c, 2));
        table.addView(l);
        final TextView v = SkUi.text(c, value, 14, SkRoles.get(SkRole.ACCENT), false);
        v.setTextIsSelectable(true);
        final GridLayout.LayoutParams lp = new GridLayout.LayoutParams(GridLayout.spec(GridLayout.UNDEFINED), GridLayout.spec(GridLayout.UNDEFINED, 1f));
        lp.width = 0;
        table.addView(v, lp);
    }
}
