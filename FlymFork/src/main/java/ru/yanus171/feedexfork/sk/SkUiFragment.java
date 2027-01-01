package ru.yanus171.feedexfork.sk;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.preference.DialogPreference;
import android.preference.Preference;
import android.preference.PreferenceCategory;
import android.preference.PreferenceFragment;
import android.preference.PreferenceScreen;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import ru.yanus171.feedexfork.R;
import ru.yanus171.feedexfork.activity.GeneralPrefsActivity;
import ru.yanus171.feedexfork.fragment.GeneralPrefsFragment;
import ru.yanus171.feedexfork.sk.file.SkFileDialog;
import ru.yanus171.feedexfork.sk.file.SkTagStore;
import ru.yanus171.feedexfork.utils.AutomationAuth;
import ru.yanus171.feedexfork.utils.Eximport;
import ru.yanus171.feedexfork.utils.Theme;
import ru.yanus171.feedexfork.utils.UiUtils;
import ru.yanus171.feedexfork.view.ArticleSaver;

/**
 * 白い熊: the 白い熊 記事 UI page (black-yellow-theme "Every UI page — a folding accordion with a
 * draggable chip index"). From the top: the pill to the app's own settings, the search field, the
 * chip index, the "About this app" block, then the folding sections — "App language" first. The
 * sections and their hand-written rows come from res/xml/sk_ui.xml; the rows of the colour roles
 * are added here from the role table, each in the section of its item.
 */
public class SkUiFragment extends PreferenceFragment implements SkSection.Host {

    // The look of each section: its icon and the one of the seven section colours it takes by
    // what it is. Heading and chip read both from here, so they cannot drift apart.
    private static final Object[][] LOOK = {
            { "language",    R.drawable.ic_sk_globe,      SkRole.SEC_WORDS },
            { "export",      R.drawable.ic_import_export, SkRole.SEC_OUT },
            { "foundation",  R.drawable.ic_sk_palette,    SkRole.SEC_BASE },
            { "text",        R.drawable.ic_format_size,   SkRole.SEC_WORDS },
            { "buttons",     R.drawable.ic_touch_app,     SkRole.SEC_CONTROLS },
            { "dialogs",     R.drawable.ic_sk_dialog,     SkRole.SEC_OUT },
            { "switches",    R.drawable.ic_sk_toggle,     SkRole.SEC_CONTROLS },
            { "menus",       R.drawable.ic_more_vert,     SkRole.SEC_OUT },
            { "lists",       R.drawable.ic_view_module,   SkRole.SEC_FRAME },
            { "reading",     R.drawable.ic_receipt,       SkRole.SEC_BASE },
            { "saving",      R.drawable.ic_sk_save,       SkRole.SEC_OUT },
            { "files",       R.drawable.sk_fd_directory,  SkRole.SEC_CONTROLS },
            { "bars",        R.drawable.ic_sk_bars,       SkRole.SEC_FRAME },
            { "pages",       R.drawable.ic_settings,      SkRole.SEC_BASE },
            { "filters",     R.drawable.sk_fl_layers,     SkRole.SEC_CONTROLS },
            { "toasts",      R.drawable.ic_sk_toast,      SkRole.SEC_FLASH },
            { "backup",      R.drawable.ic_sk_backup,     SkRole.SEC_OUT },
            { "secicons",    R.drawable.ic_style,         SkRole.SEC_BASE },
            { "diagnostics", R.drawable.ic_sk_bug,        SkRole.SEC_CONTROLS },
            { "maintenance", R.drawable.ic_sync_problem,  SkRole.SEC_WARN },
    };

    // The icon of each hand-written row and the role that colours it, by what the row does.
    private static final Object[][] ROW_ICONS = {
            { "sk_language",                  R.drawable.ic_sk_globe,       SkRole.MENU_VIEW },
            { "sk_open_behind",               R.drawable.ic_web_asset,      SkRole.TAB_ARTICLE },
            { "sk_new_tab_unread",            R.drawable.ic_cup,            SkRole.MENU_CONTACT },
            { "sk_new_tab_oldest",            R.drawable.ic_sort,           SkRole.MENU_VIEW },
            { "eximport_open",                R.drawable.ic_import_export,  SkRole.MENU_SHARE },
            { "automation_enabled",           R.drawable.ic_developer_mode, SkRole.MENU_CONNECT },
            { "automation_require_token",     R.drawable.ic_sk_key,         SkRole.MENU_BLOCK },
            { "automation_token_row",         R.drawable.ic_sk_key,         SkRole.MENU_BLOCK },
            { "customColors",                 R.drawable.ic_sk_palette,     SkRole.MENU_VIEW },
            { "autobackup.enabled",           R.drawable.ic_sk_backup,      SkRole.MENU_SHARE },
            { "autobackup.interval",          R.drawable.clock_white,       SkRole.MENU_CONNECT },
            { "autobackup.toast",             R.drawable.ic_sk_toast,       SkRole.MENU_VIEW },
            { "autobackup_requires_charging", R.drawable.ic_sync,           SkRole.MENU_CONNECT },
            { "sk_diag_crash",                R.drawable.ic_sk_bug,         SkRole.MENU_BLOCK },
            { "sk_diag_article",              R.drawable.ic_receipt,        SkRole.MENU_VIEW },
            { "sk_diag_loads",                R.drawable.ic_sync,           SkRole.MENU_CONNECT },
            { "sk_diag_stored",               R.drawable.ic_info_outline,   SkRole.MENU_VIEW },
            { "sk_diag_keep",                 R.drawable.clock_white,       SkRole.MENU_CONNECT },
            { "sk_diag_export",               R.drawable.ic_file_download,  SkRole.MENU_SHARE },
            { "sk_diag_share",                R.drawable.ic_share,          SkRole.MENU_SHARE },
            { "sk_diag_purge",                R.drawable.ic_delete,         SkRole.DELETE },
            { "sk_reset_order",               R.drawable.ic_sk_reorder,     SkRole.MENU_CONNECT },
            { "sk_ui_save_name_html",         R.drawable.ic_sk_html,        SkRole.MENU_SHARE },
            { "sk_ui_save_name_pdf",          R.drawable.ic_sk_pdf,         SkRole.MENU_SHARE },
            { "sk_save_html_to_pdf",          R.drawable.ic_sk_arrow_down,  SkRole.MENU_SHARE },
            { "sk_save_pdf_to_html",          R.drawable.ic_sk_arrow_up,    SkRole.MENU_SHARE },
            { "sk_save_help",                 R.drawable.ic_sk_help,        SkRole.MENU_VIEW },
            { "sk_file_access",               R.drawable.sk_fd_directory,   SkRole.FILE_ICON_DIRECTORY },
            { "sk_tag_list",                  R.drawable.sk_fd_tag,         SkRole.FILE_TAGS },
            { "sk_fl_reset_order",            R.drawable.ic_sk_reorder,     SkRole.MENU_CONNECT },
            { "sk_reset_colours",             R.drawable.ic_sk_palette,     SkRole.DELETE },
    };

    private final Map<String, SkSection> mSections = new LinkedHashMap<>();
    private final List<String> mDefaultOrder = new ArrayList<>();
    private final Map<String, Preference> mRows = new HashMap<>();
    private final Map<Preference, SkSection> mOwner = new HashMap<>();

    private ListView mList;
    private SkChipFlow mChips;
    private LinearLayout mHits;
    private EditText mSearch;
    private SkSearch mIndex;
    private Preference mTokenRow;
    private int mTokenRowOrder;

    // Where the page stood when a colour was changed: it is rebuilt, and comes back there.
    private static int sRestorePosition = -1, sRestoreTop = 0;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        addPreferencesFromResource(R.xml.sk_ui);
        final Context c = getActivity();
        final PreferenceScreen screen = getPreferenceScreen();

        // The sections, in the order of the XML: that is the default order.
        for (int i = 0; i < screen.getPreferenceCount(); i++)
            if (screen.getPreference(i) instanceof SkSection) {
                final SkSection section = (SkSection) screen.getPreference(i);
                mSections.put(section.id(), section);
                mDefaultOrder.add(section.id());
            }
        for (Object[] look : LOOK) {
            final SkSection section = mSections.get((String) look[0]);
            if (section != null)
                section.setLook((Integer) look[1], (SkRole) look[2], this);
        }

        // The colour roles, each in the section of its item. Under the sub-heading "Colours" where
        // the section has other rows too, one step deeper.
        for (SkSection section : mSections.values()) {
            final boolean mixed = (section.getPreferenceCount() > 0 && !"reading".equals(section.id())) || "filters".equals(section.id());
            boolean first = true;
            for (SkRole role : SkRole.values()) {
                if (!role.section.equals(section.id()))
                    continue;
                if (first && mixed) {
                    final PreferenceCategory sub = new PreferenceCategory(c);
                    sub.setLayoutResource(R.layout.preference_font_subhead);
                    sub.setTitle(R.string.sk_sub_colours);
                    section.addRow(sub);
                }
                first = false;
                final SkColorRow row = new SkColorRow(c, role, mixed, this::onColourChanged);
                row.setIcon(SkUi.icon(c, R.drawable.ic_sk_palette, glyphColour(role)));
                section.addRow(row);
            }
        }

        // The measures of the filter look, under their own sub-heading after its colours.
        final SkSection filters = mSections.get("filters");
        if (filters != null) {
            final PreferenceCategory sub = new PreferenceCategory(c);
            sub.setLayoutResource(R.layout.preference_font_subhead);
            sub.setTitle(R.string.sk_fl_sub_measures);
            filters.addRow(sub);
            for (ru.yanus171.feedexfork.sk.filter.FilterStyle.Measure m : ru.yanus171.feedexfork.sk.filter.FilterStyle.MEASURES) {
                final SkMeasureRow row = new SkMeasureRow(c, m, () -> { });
                row.setIcon(SkUi.icon(c, R.drawable.ic_format_size, SkRoles.get(SkRole.MENU_VIEW)));
                filters.addRow(row);
            }
        }

        // Every row by its key, and the section it lives in.
        for (SkSection section : mSections.values())
            for (Preference row : section.rows()) {
                mOwner.put(row, section);
                if (row.getKey() != null)
                    mRows.put(row.getKey(), row);
                if (row instanceof DialogPreference)
                    GeneralPrefsFragment.HookDialogStyle(row);
            }

        // Row icons, coloured by what the row does.
        for (Object[] icon : ROW_ICONS)
            setIcon((String) icon[0], (Integer) icon[1], (SkRole) icon[2]);
        for (Map.Entry<String, Preference> row : mRows.entrySet()) {
            final String key = row.getKey();
            if (key.startsWith("font_family_"))
                setIcon(key, R.drawable.ic_sk_font, SkRole.MENU_VIEW);
            else if (key.startsWith("font_weight_"))
                setIcon(key, R.drawable.ic_format_bold, SkRole.MENU_VIEW);
            else if (key.startsWith("font_size_"))
                setIcon(key, R.drawable.ic_format_size, SkRole.MENU_VIEW);
            else if (row.getValue() instanceof ru.yanus171.feedexfork.view.ColorPreference)
                setIcon(key, R.drawable.ic_sk_palette, SkRole.MENU_VIEW);
        }

        wireRows();

        // The stored order, then the stored fold state: every section is folded until opened.
        applyOrder();
        for (SkSection section : mSections.values())
            section.setOpen(SkPageState.isOpen(section.id()));
    }

    // The glyph of a colour row shows the role's own colour where that colour is one that carries
    // a meaning (the menu icon roles, the section colours); a ground or a plain yellow role gets
    // the accent, so that no glyph is black on black.
    private static int glyphColour(SkRole role) {
        final boolean plain = role.def == 0xFF000000 || role.def == 0xFFFFFF00;
        return plain ? SkRoles.get(SkRole.MENU_VIEW) : SkRoles.get(role);
    }

    private void setIcon(String key, int drawable, SkRole role) {
        final Preference row = mRows.get(key);
        if (row != null)
            row.setIcon(SkUi.icon(getActivity(), drawable, SkRoles.get(role)));
    }

    private void click(String key, Preference.OnPreferenceClickListener listener) {
        final Preference row = mRows.get(key);
        if (row != null)
            row.setOnPreferenceClickListener(listener);
    }

    // The two file names of saved articles: one takes the other's template.
    private void refreshFileAccess() {
        final Preference row = mRows.get("sk_file_access");
        if (row != null && getActivity() != null)
            row.setSummary(SkFileDialog.canUse(getActivity()) ? R.string.sk_file_access_on : R.string.sk_file_access_off);
    }

    private void refreshTagList() {
        final Preference row = mRows.get("sk_tag_list");
        final String path = SkTagStore.getPath();
        if (row != null)
            row.setSummary((path.isEmpty() ? getString(R.string.sk_tag_list_none) : path) + "\n" + getString(R.string.sk_tag_list_desc));
    }

    private boolean copySaveName(ArticleSaver.Kind from, ArticleSaver.Kind to, int question) {
        final AlertDialog.Builder builder = Theme.CreateDialog(getActivity());
        builder.setMessage(getString(question) + "\n\n" + from.template());
        builder.setNegativeButton(android.R.string.cancel, null);
        builder.setPositiveButton(R.string.sk_save_copy, (d, which) -> {
            SkSaveNameRow.store(to, from.template());
            final Preference row = mRows.get(to.key);
            if (row instanceof SkSaveNameRow)
                ((SkSaveNameRow) row).refresh();
        });
        Theme.TintDialog(builder.show());
        return true;
    }

    private void wireRows() {
        final Activity activity = getActivity();

        final Preference language = mRows.get("sk_language");
        if (language != null)
            language.setTitle(getString(R.string.sk_lang_row, SkLanguage.currentName(activity)));
        click("sk_language", p -> {
            SkLanguage.show(activity, () -> {
                // Every open screen is rebuilt in the chosen language when it comes back.
                SkRoles.invalidate();
                activity.recreate();
            });
            return true;
        });

        click("eximport_open", p -> {
            Eximport.show(activity);
            return true;
        });

        // 保存復元 v2: the token row is shown only while "Use authorization token?" is on.
        mTokenRow = mRows.get(AutomationAuth.PREF_TOKEN_ROW);
        if (mTokenRow != null) {
            mTokenRowOrder = mTokenRow.getOrder();
            showTokenRow(AutomationAuth.isTokenRequired());
            final Preference require = mRows.get(AutomationAuth.PREF_REQUIRE_TOKEN);
            if (require != null)
                // The listener runs BEFORE the value is persisted, so act on newValue.
                require.setOnPreferenceChangeListener((pref, newValue) -> {
                    showTokenRow(Boolean.TRUE.equals(newValue));
                    return true;
                });
        }

        // The backup interval follows its switch (in code: a folded section holds no rows a
        // declared dependency could be looked up in).
        final Preference interval = mRows.get("autobackup.interval");
        final Preference backup = mRows.get("autobackup.enabled");
        if (interval != null && backup != null) {
            interval.setEnabled(ru.yanus171.feedexfork.utils.PrefUtils.getBoolean("autobackup.enabled", true));
            backup.setOnPreferenceChangeListener((pref, newValue) -> {
                interval.setEnabled(Boolean.TRUE.equals(newValue));
                return true;
            });
        }

        wireDiagnostics();

        click("sk_save_html_to_pdf", p -> copySaveName(ArticleSaver.Kind.HTML, ArticleSaver.Kind.PDF, R.string.sk_save_html_to_pdf_ask));
        click("sk_save_pdf_to_html", p -> copySaveName(ArticleSaver.Kind.PDF, ArticleSaver.Kind.HTML, R.string.sk_save_pdf_to_html_ask));
        click("sk_save_help", p -> {
            SkSaveNameHelp.show(activity, null);
            return true;
        });

        refreshFileAccess();
        click("sk_file_access", p -> {
            if (Build.VERSION.SDK_INT < 30) {
                requestPermissions(new String[]{android.Manifest.permission.WRITE_EXTERNAL_STORAGE}, 0);
                return true;
            }
            SkFileAccess.openPage(activity);
            return true;
        });
        refreshTagList();
        click("sk_tag_list", p -> {
            final String now = SkTagStore.getPath();
            startActivityForResult(SkFileDialog.canUse(activity)
                    ? SkFileDialog.open(activity, R.string.sk_fd_what_tags, now.isEmpty() ? null : now, false, "org", "txt", "md")
                    : new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), REQUEST_TAG_LIST);
            return true;
        });

        click("sk_reset_order", p -> {
            SkPageState.resetOrder();
            applyOrder();
            rebuildChips();
            UiUtils.styledToast(activity, R.string.sk_reset_order_done, Toast.LENGTH_SHORT);
            return true;
        });

        click("sk_fl_reset_order", p -> {
            ru.yanus171.feedexfork.sk.filter.FilterLookPrefs.resetOrder(activity);
            UiUtils.styledToast(activity, R.string.sk_fl_reset_order_done, Toast.LENGTH_SHORT);
            return true;
        });

        click("sk_reset_colours", p -> {
            final AlertDialog.Builder builder = Theme.CreateDialog(activity);
            builder.setMessage(R.string.sk_reset_colours_ask);
            builder.setNegativeButton(android.R.string.cancel, null);
            builder.setPositiveButton(R.string.sk_reset, (d, which) -> {
                SkRoles.resetAll();
                UiUtils.styledToast(activity, R.string.sk_reset_colours_done, Toast.LENGTH_SHORT);
                onColourChanged();
            });
            final AlertDialog dialog = builder.show();
            Theme.TintDialog(dialog);
            // The dialog wipes: its main pill takes the delete red, still unfilled.
            SkWidgets.deletePill(dialog.getButton(AlertDialog.BUTTON_POSITIVE), true);
            return true;
        });
    }

    // ---- Diagnostics (sk/SkDiag) ---------------------------------------------------------------

    private static final int REQUEST_DIAG_EXPORT = 0x5D1A, REQUEST_TAG_LIST = 0x5D1B;
    private static final String[][] DIAG_SWITCHES = { { "sk_diag_crash", "CRASH" }, { "sk_diag_article", "ARTICLE" }, { "sk_diag_loads", "LOADS" } };

    private void wireDiagnostics() {
        final Activity activity = getActivity();
        for (String[] row : DIAG_SWITCHES) {
            final Preference p = mRows.get(row[0]);
            final SkDiag.Kind kind = SkDiag.Kind.valueOf(row[1]);
            if (p == null)
                continue;
            // The listener runs BEFORE the row shows the new value, so act on newValue.
            p.setOnPreferenceChangeListener((pref, newValue) -> {
                SkDiag.set(activity, kind, Boolean.TRUE.equals(newValue));
                refreshDiagStored();
                return true;
            });
        }
        refreshDiagSwitches();
        refreshDiagKeep();

        click("sk_diag_keep", p -> {
            showDiagKeepDialog();
            return true;
        });
        click("sk_diag_export", p -> {
            if (SkDiag.files(activity).isEmpty()) {
                UiUtils.styledToast(activity, R.string.sk_diag_nothing, Toast.LENGTH_SHORT);
                return true;
            }
            if (SkFileDialog.canUse(activity)) {
                startActivityForResult(SkFileDialog.directory(activity, R.string.sk_fd_what_diag, "/sdcard/tmp"), REQUEST_DIAG_EXPORT);
                return true;
            }
            final Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
            // First offered at /sdcard/tmp.
            if (android.os.Build.VERSION.SDK_INT >= 26)
                pick.putExtra(android.provider.DocumentsContract.EXTRA_INITIAL_URI,
                        android.provider.DocumentsContract.buildDocumentUri("com.android.externalstorage.documents", "primary:tmp"));
            try {
                startActivityForResult(pick, REQUEST_DIAG_EXPORT);
            } catch (Exception e) {
                UiUtils.styledToast(activity, getString(R.string.sk_diag_export_failed, String.valueOf(e.getMessage())), Toast.LENGTH_LONG);
            }
            return true;
        });
        click("sk_diag_share", p -> {
            final Intent share = SkDiag.shareIntent(activity);
            if (share == null)
                UiUtils.styledToast(activity, R.string.sk_diag_nothing, Toast.LENGTH_SHORT);
            else
                SkShare.show(activity, share);
            return true;
        });
        click("sk_diag_purge", p -> {
            showDiagPurgeDialog();
            return true;
        });
    }

    // The notification's "Turn all off" may have run while the page was away.
    private void refreshDiagSwitches() {
        for (String[] row : DIAG_SWITCHES) {
            final Preference p = mRows.get(row[0]);
            if (p instanceof android.preference.CheckBoxPreference)
                ((android.preference.CheckBoxPreference) p).setChecked(SkDiag.isOn(SkDiag.Kind.valueOf(row[1])));
        }
    }

    private String diagKeepText(int days) {
        return days <= 0 ? getString(R.string.sk_diag_keep_all) : getString(R.string.sk_diag_keep_days, days);
    }

    private void refreshDiagKeep() {
        final Preference keep = mRows.get("sk_diag_keep");
        if (keep != null && getActivity() != null)
            keep.setSummary(diagKeepText(SkDiag.getKeepDays(getActivity())) + "\n" + getString(R.string.sk_diag_keep_desc));
    }

    private static String diagSize(Context c, long bytes) {
        return android.text.format.Formatter.formatShortFileSize(c, bytes);
    }

    // Files, size and day span, counted off the main thread.
    private void refreshDiagStored() {
        final Preference stored = mRows.get("sk_diag_stored");
        final Activity activity = getActivity();
        if (stored == null || activity == null)
            return;
        final Context app = activity.getApplicationContext();
        new Thread(() -> {
            final SkDiag.Summary s = SkDiag.summarize(app);
            final String text;
            if (s.files == 0)
                text = app.getString(R.string.sk_diag_stored_none);
            else {
                final String first = s.days.isEmpty() ? "" : s.days.firstKey(), last = s.days.isEmpty() ? "" : s.days.lastKey();
                final String span = first.equals(last) ? first : app.getString(R.string.sk_diag_stored_span, first, last);
                text = app.getString(R.string.sk_diag_stored_value, s.files, diagSize(app, s.bytes), span);
            }
            UiUtils.RunOnGuiThread(() -> {
                if (isAdded())
                    stored.setSummary(text);
            });
        }, "sk-diag-count").start();
    }

    private void showDiagKeepDialog() {
        final Activity activity = getActivity();
        final int max = 30;
        final LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(SkUi.dp(activity, 24), SkUi.dp(activity, 12), SkUi.dp(activity, 24), 0);
        final TextView value = SkUi.text(activity, diagKeepText(SkDiag.getKeepDays(activity)), 20, SkRoles.get(SkRole.ACCENT), true);
        root.addView(value);
        final android.widget.SeekBar bar = new android.widget.SeekBar(activity);
        bar.setMax(max);
        bar.setProgress(Math.min(max, SkDiag.getKeepDays(activity)));
        root.addView(bar);
        bar.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(android.widget.SeekBar s, int progress, boolean fromUser) {
                value.setText(diagKeepText(progress));
            }
            @Override public void onStartTrackingTouch(android.widget.SeekBar s) { }
            @Override public void onStopTrackingTouch(android.widget.SeekBar s) { }
        });
        final AlertDialog.Builder builder = Theme.CreateDialog(activity);
        builder.setTitle(R.string.sk_diag_keep_title);
        builder.setView(root);
        builder.setNegativeButton(android.R.string.cancel, null);
        builder.setPositiveButton(android.R.string.ok, (d, which) -> {
            SkDiag.setKeepDays(activity, bar.getProgress());
            refreshDiagKeep();
        });
        Theme.TintDialog(builder.show());
    }

    // The warning states how many files, how big, and which days and time spans, per day and kind.
    private void showDiagPurgeDialog() {
        final Activity activity = getActivity();
        final Context app = activity.getApplicationContext();
        new Thread(() -> {
            final SkDiag.Summary s = SkDiag.summarize(app);
            UiUtils.RunOnGuiThread(() -> {
                if (!isAdded())
                    return;
                if (s.files == 0) {
                    UiUtils.styledToast(activity, R.string.sk_diag_nothing, Toast.LENGTH_SHORT);
                    return;
                }
                final java.text.SimpleDateFormat clock = new java.text.SimpleDateFormat("HH:mm", java.util.Locale.US);
                final StringBuilder text = new StringBuilder(getString(R.string.sk_diag_purge_ask, s.files, diagSize(activity, s.bytes)));
                for (Map.Entry<String, java.util.TreeMap<String, long[]>> day : s.days.entrySet())
                    for (Map.Entry<String, long[]> kind : day.getValue().entrySet()) {
                        String name = kind.getKey();
                        for (SkDiag.Kind k : SkDiag.Kind.values())
                            if (k.key.equals(name))
                                name = getString(k.titleRes);
                        final long[] v = kind.getValue();
                        text.append("\n").append(getString(R.string.sk_diag_purge_line, day.getKey(), name,
                                clock.format(new java.util.Date(v[0])), clock.format(new java.util.Date(v[1])), diagSize(activity, v[2])));
                    }
                final AlertDialog.Builder builder = Theme.CreateDialog(activity);
                builder.setTitle(R.string.sk_diag_purge);
                builder.setMessage(text);
                builder.setNegativeButton(android.R.string.cancel, null);
                builder.setPositiveButton(R.string.sk_diag_purge_yes, (d, which) -> {
                    final int n = SkDiag.purge(activity);
                    UiUtils.styledToast(activity, getString(R.string.sk_diag_purge_done, n), Toast.LENGTH_SHORT);
                    refreshDiagStored();
                });
                final AlertDialog dialog = builder.show();
                Theme.TintDialog(dialog);
                SkWidgets.deletePill(dialog.getButton(AlertDialog.BUTTON_POSITIVE), true);
            });
        }, "sk-diag-count").start();
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_TAG_LIST && resultCode == Activity.RESULT_OK && data != null && data.getData() != null) {
            // The tag list is read by its path: an address of Android's picker has none.
            final String path = SkFileDialog.pathOf(data.getData().toString());
            if (path != null)
                SkTagStore.setPath(path);
            else
                UiUtils.styledToast(getActivity(), R.string.sk_tag_list_needs_access, Toast.LENGTH_LONG);
            refreshTagList();
            return;
        }
        if (requestCode != REQUEST_DIAG_EXPORT || resultCode != Activity.RESULT_OK || data == null || data.getData() == null)
            return;
        final Context app = getActivity().getApplicationContext();
        final android.net.Uri tree = data.getData();
        new Thread(() -> {
            String message;
            try {
                message = app.getString(R.string.sk_diag_export_done, SkDiag.export(app, tree));
            } catch (Exception e) {
                message = app.getString(R.string.sk_diag_export_failed, String.valueOf(e.getMessage()));
            }
            final String shown = message;
            UiUtils.RunOnGuiThread(() -> UiUtils.styledToast(app, shown, Toast.LENGTH_LONG));
        }, "sk-diag-export").start();
    }

    @Override
    public void onPause() {
        super.onPause();
        // Leaving the page: the recordings older than the kept days go.
        final Context app = getActivity().getApplicationContext();
        new Thread(() -> SkDiag.cleanup(app), "sk-diag-cleanup").start();
    }

    private void showTokenRow(boolean show) {
        final SkSection section = mOwner.get(mTokenRow);
        if (section != null)
            section.setRowShown(mTokenRow, mTokenRowOrder, show);
    }

    // A colour changed: every surface is rebuilt from the roles, this page included, and the page
    // comes back where it stood.
    private void onColourChanged() {
        if (mList != null && mList.getChildCount() > 0) {
            sRestorePosition = mList.getFirstVisiblePosition();
            sRestoreTop = mList.getChildAt(0).getTop();
        }
        final Activity activity = getActivity();
        if (activity != null)
            activity.recreate();
    }

    private void applyOrder() {
        final List<String> order = SkPageState.order(mDefaultOrder);
        for (int i = 0; i < order.size(); i++) {
            final SkSection section = mSections.get(order.get(i));
            if (section != null)
                section.setOrder(i);
        }
    }

    @Override
    public void onSectionTapped(SkSection section) {
        final boolean open = !section.isOpen();
        section.setOpen(open);
        SkPageState.setOpen(section.id(), open);
    }

    private void open(SkSection section) {
        if (!section.isOpen()) {
            section.setOpen(true);
            SkPageState.setOpen(section.id(), true);
        }
    }

    // ---- the page ----------------------------------------------------------------------------

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        mList = view.findViewById(android.R.id.list);
        if (mList == null)
            return;
        mList.setPadding(0, 0, 0, SkUi.dp(getActivity(), 24));
        mList.setClipToPadding(false);
        mList.setDivider(null);
        mList.setSelector(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        mList.setItemsCanFocus(true);
        mList.setDescendantFocusability(ViewGroup.FOCUS_AFTER_DESCENDANTS);
        mList.addHeaderView(buildHeader(), null, false);
        if (sRestorePosition >= 0) {
            final int position = sRestorePosition, top = sRestoreTop;
            sRestorePosition = -1;
            mList.post(() -> mList.setSelectionFromTop(position, top));
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        final Preference exim = mRows.get("eximport_open");
        if (exim != null && getActivity() != null)
            exim.setSummary(Eximport.pageSummary(getActivity()));
        refreshDiagSwitches();
        refreshDiagStored();
        refreshFileAccess();
    }

    private View buildHeader() {
        final Context c = getActivity();
        final LinearLayout header = new LinearLayout(c);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(SkUi.dp(c, 16), SkUi.dp(c, 10), SkUi.dp(c, 16), 0);
        final int wrap = LinearLayout.LayoutParams.WRAP_CONTENT, match = LinearLayout.LayoutParams.MATCH_PARENT;

        // 1. The app's own settings: the thick pill with › .
        final LinearLayout settings = SkUi.pillButton(c, getString(R.string.sk_ui_app_settings), R.drawable.ic_settings,
                SkRoles.get(SkRole.MENU_VIEW), SkRoles.get(SkRole.SET_PILL), true, true);
        settings.setOnClickListener(v -> startActivity(new Intent(c, GeneralPrefsActivity.class)));
        header.addView(settings, new LinearLayout.LayoutParams(wrap, wrap));
        final TextView settingsNote = SkUi.text(c, getString(R.string.sk_ui_app_settings_desc), 13, SkRoles.get(SkRole.DIM), false);
        settingsNote.setPadding(SkUi.dp(c, 14), SkUi.dp(c, 3), 0, SkUi.dp(c, 10));
        header.addView(settingsNote);

        // 2. The search field, always visible; its hits directly beneath it.
        final LinearLayout searchRow = new LinearLayout(c);
        searchRow.setOrientation(LinearLayout.HORIZONTAL);
        searchRow.setGravity(Gravity.CENTER_VERTICAL);
        mSearch = new EditText(c);
        mSearch.setSingleLine(true);
        mSearch.setHint(R.string.sk_ui_search_hint);
        mSearch.setImeOptions(EditorInfo.IME_ACTION_SEARCH | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        Theme.StyleEntryField(mSearch);
        final android.graphics.drawable.Drawable glass = SkUi.icon(c, R.drawable.ic_search, SkRoles.get(SkRole.FIELD_TEXT));
        if (glass != null) {
            glass.setBounds(0, 0, SkUi.dp(c, 20), SkUi.dp(c, 20));
            mSearch.setCompoundDrawablesRelative(glass, null, null, null);
            mSearch.setCompoundDrawablePadding(SkUi.dp(c, 8));
        }
        searchRow.addView(mSearch, new LinearLayout.LayoutParams(0, wrap, 1f));
        final TextView clear = SkUi.text(c, "✕", 18, SkRoles.get(SkRole.FIELD_TEXT), true);
        clear.setContentDescription(getString(R.string.sk_ui_search_clear));
        clear.setPadding(SkUi.dp(c, 12), SkUi.dp(c, 6), SkUi.dp(c, 4), SkUi.dp(c, 6));
        clear.setVisibility(View.GONE);
        clear.setOnClickListener(v -> mSearch.setText(""));
        searchRow.addView(clear);
        header.addView(searchRow, new LinearLayout.LayoutParams(match, wrap));

        mHits = new LinearLayout(c);
        mHits.setOrientation(LinearLayout.VERTICAL);
        mHits.setVisibility(View.GONE);
        header.addView(mHits, new LinearLayout.LayoutParams(match, wrap));

        mSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override public void afterTextChanged(Editable s) {
                clear.setVisibility(s.length() > 0 ? View.VISIBLE : View.GONE);
                showHits(s.toString());
            }
        });
        // The text stays in the field after a hit was opened; a tap on the field brings the list back.
        mSearch.setOnClickListener(v -> showHits(mSearch.getText().toString()));
        mSearch.setOnEditorActionListener((v, action, event) -> {
            hideKeyboard();
            return true;
        });

        // 3. The chip index: one chip for every section, in the order of the page.
        mChips = new SkChipFlow(c);
        mChips.setPadding(0, SkUi.dp(c, 10), 0, SkUi.dp(c, 10));
        mChips.setOnReorder(ids -> {
            SkPageState.setOrder(ids);
            applyOrder();
        });
        header.addView(mChips, new LinearLayout.LayoutParams(match, wrap));
        rebuildChips();

        // 4. About this app, under a divider. Not a section: no chip, no place in the order.
        header.addView(SkUi.divider(c));
        header.addView(SkAbout.build(c));
        return header;
    }

    private void rebuildChips() {
        if (mChips == null)
            return;
        final Context c = getActivity();
        mChips.removeAllViews();
        for (String id : SkPageState.order(mDefaultOrder)) {
            final SkSection section = mSections.get(id);
            if (section == null)
                continue;
            final LinearLayout chip = new LinearLayout(c);
            chip.setOrientation(LinearLayout.HORIZONTAL);
            chip.setGravity(Gravity.CENTER_VERTICAL);
            chip.setPadding(SkUi.dp(c, 8), SkUi.dp(c, 5), SkUi.dp(c, 10), SkUi.dp(c, 5));
            chip.setBackground(SkUi.pill(c, SkRoles.get(SkRole.SET_PILL), false));
            chip.setTag(id);
            final TextView label = SkUi.text(c, section.getTitle(), 13, SkRoles.get(SkRole.SET_PILL), false);
            final ImageView icon = new ImageView(c);
            icon.setImageDrawable(SkUi.icon(c, section.icon(), SkRoles.get(section.color())));
            final int side = SkUi.iconSize(label);
            final LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(side, side);
            lp.setMarginEnd(SkUi.dp(c, 5));
            chip.addView(icon, lp);
            chip.addView(label);
            // A tap jumps, a long-press drags.
            chip.setOnClickListener(v -> {
                open(section);
                scrollTo(section, 0, false);
            });
            chip.setOnLongClickListener(v -> {
                mChips.startChipDrag(v);
                return true;
            });
            mChips.addView(chip, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
    }

    // ---- search ------------------------------------------------------------------------------

    private void showHits(String query) {
        final Context c = getActivity();
        if (c == null || mHits == null)
            return;
        mHits.removeAllViews();
        if (query.trim().isEmpty()) {
            mHits.setVisibility(View.GONE);
            return;
        }
        if (mIndex == null)
            mIndex = new SkSearch(c);
        mHits.setVisibility(View.VISIBLE);
        mHits.setPadding(0, SkUi.dp(c, 6), 0, 0);
        final List<SkSearch.Hit> hits = mIndex.find(query);
        if (hits.isEmpty()) {
            mHits.addView(SkUi.text(c, getString(R.string.sk_ui_search_none), 13, SkRoles.get(SkRole.DIM), false));
            return;
        }
        final int match = LinearLayout.LayoutParams.MATCH_PARENT, wrap = LinearLayout.LayoutParams.WRAP_CONTENT;
        int shown = 0;
        for (SkSearch.Hit hit : hits) {
            if (++shown > 40)
                break;
            final SkSearch.Entry e = hit.entry;
            final SkSection section = mSections.get(e.section);
            if (section == null)
                continue;
            String label = String.valueOf(section.getTitle());
            String item = null;
            if (!e.heading) {
                item = getString(e.label);
                if (e.group != 0)
                    item = getString(e.group) + " · " + item;
                label = label + " › " + item;
            }
            final LinearLayout pill = SkUi.pillButton(c, label, section.icon(), SkRoles.get(section.color()),
                    SkRoles.get(SkRole.SET_PILL), false, true);
            // The label takes the room between the icon and the › .
            final View text = pill.getChildAt(1);
            ((LinearLayout.LayoutParams) text.getLayoutParams()).width = 0;
            ((LinearLayout.LayoutParams) text.getLayoutParams()).weight = 1f;
            final LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(match, wrap);
            lp.topMargin = SkUi.dp(c, 3);
            mHits.addView(pill, lp);
            // Found in another language or in a description: say where.
            final String shownText = e.heading ? String.valueOf(section.getTitle()) : item;
            if (hit.note != null && !hit.note.isEmpty() && !hit.note.equals(shownText)) {
                final TextView note = SkUi.text(c, hit.note, 12, SkRoles.get(SkRole.DIM), false);
                note.setMaxLines(2);
                note.setPadding(SkUi.dp(c, 14), SkUi.dp(c, 1), 0, SkUi.dp(c, 2));
                mHits.addView(note);
            }
            pill.setOnClickListener(v -> {
                hideKeyboard();
                mHits.setVisibility(View.GONE);
                open(section);
                final Preference target = e.heading ? section : mRows.get(e.key);
                scrollTo(target == null ? section : target, SkUi.dp(c, 64), true);
            });
        }
    }

    private void hideKeyboard() {
        final Activity activity = getActivity();
        if (activity == null || mSearch == null)
            return;
        final InputMethodManager imm = (InputMethodManager) activity.getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null)
            imm.hideSoftInputFromWindow(mSearch.getWindowToken(), 0);
        mSearch.clearFocus();
    }

    // ---- scrolling to an item and flashing it --------------------------------------------------

    private int positionOf(Preference target) {
        final ListAdapter adapter = mList.getAdapter();
        if (adapter == null)
            return -1;
        for (int i = 0; i < adapter.getCount(); i++)
            if (adapter.getItem(i) == target)
                return i;
        return -1;
    }

    // The list learns of an unfolded section a moment later, and a first jump into rows not yet
    // measured lands short: so the scroll runs, and runs again.
    private void scrollTo(Preference target, int fromTop, boolean flash) {
        if (mList == null)
            return;
        mList.postDelayed(() -> {
            final int first = positionOf(target);
            if (first < 0)
                return;
            mList.setSelectionFromTop(first, fromTop);
            mList.postDelayed(() -> {
                final int position = positionOf(target);
                if (position < 0)
                    return;
                mList.setSelectionFromTop(position, fromTop);
                if (flash)
                    mList.postDelayed(() -> flash(position), 80);
            }, 200);
        }, 150);
    }

    // A long flash: the ground of the item pulses in the accent for about three seconds.
    private void flash(int position) {
        final View row = mList.getChildAt(position - mList.getFirstVisiblePosition());
        if (row == null)
            return;
        final ValueAnimator pulse = ValueAnimator.ofObject(new ArgbEvaluator(),
                Color.TRANSPARENT, SkRoles.alpha(SkRoles.get(SkRole.ACCENT), 0.45f));
        pulse.setDuration(500);
        pulse.setRepeatCount(5);
        pulse.setRepeatMode(ValueAnimator.REVERSE);
        pulse.addUpdateListener(a -> row.setBackgroundColor((Integer) a.getAnimatedValue()));
        pulse.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) { row.setBackground(null); }
        });
        pulse.start();
    }
}
