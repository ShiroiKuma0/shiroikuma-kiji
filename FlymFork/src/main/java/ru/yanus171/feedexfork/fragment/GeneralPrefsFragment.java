/**
 * Flym
 * <p/>
 * Copyright (c) 2012-2015 Frederic Julian
 * <p/>
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 * <p/>
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 * <p/>
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 * <p/>
 * <p/>
 * Some parts of this software are based on "Sparse rss" under the MIT license (see
 * below). Please refers to the original project to identify which parts are under the
 * MIT license.
 * <p/>
 * Copyright (c) 2010-2012 Stefan Handschuh
 * <p/>
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 * <p/>
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 * <p/>
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 */

package ru.yanus171.feedexfork.fragment;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Process;
import android.preference.CheckBoxPreference;
import android.preference.DialogPreference;
import android.preference.EditTextPreference;
import android.preference.Preference;
import android.preference.PreferenceCategory;
import android.preference.PreferenceGroup;
import android.preference.PreferenceFragment;
import android.preference.PreferenceManager;
import android.preference.PreferenceScreen;
import android.text.TextUtils;

import ru.yanus171.feedexfork.MainApplication;
import ru.yanus171.feedexfork.R;
import ru.yanus171.feedexfork.activity.BaseActivity;
import ru.yanus171.feedexfork.activity.GeneralPrefsActivity;
import ru.yanus171.feedexfork.service.AutoWorker;
import ru.yanus171.feedexfork.utils.AutomationAuth;
import ru.yanus171.feedexfork.utils.Brightness;
import ru.yanus171.feedexfork.utils.Eximport;
import ru.yanus171.feedexfork.utils.FileUtils;
import ru.yanus171.feedexfork.utils.PrefUtils;
import ru.yanus171.feedexfork.utils.Theme;
import ru.yanus171.feedexfork.utils.UiUtils;
import ru.yanus171.feedexfork.view.ColorPreference;
import ru.yanus171.feedexfork.view.StartActivityPreference;

import static ru.yanus171.feedexfork.utils.PrefUtils.DATA_FOLDER;

public class GeneralPrefsFragment extends PreferenceFragment implements  PreferenceScreen.OnPreferenceClickListener {
    public static Boolean mSetupChanged = false;

    // Deep-link: open a nested PreferenceScreen directly when launched with EXTRA_OPEN_SCREEN.
    private String mOpenScreenKey = null;
    private boolean mOpenScreenHandled = false;

    private final Preference.OnPreferenceChangeListener mOnRefreshChangeListener = (preference, newValue) -> {
        Activity activity = getActivity();
        if (activity != null) {
            if (Build.VERSION.SDK_INT >= 21 )
                AutoWorker.Companion.init();
        }
        return true;
    };

    @SuppressLint("ApplySharedPref")
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if ( PrefUtils.getString( DATA_FOLDER, "" ).isEmpty() )
            PrefUtils.putString( DATA_FOLDER, FileUtils.INSTANCE.GetDefaultStoragePath().getAbsolutePath() );

        addPreferencesFromResource(R.xml.general_preferences);

        if ( getActivity() != null && getActivity().getIntent() != null )
            mOpenScreenKey = getActivity().getIntent().getStringExtra( GeneralPrefsActivity.EXTRA_OPEN_SCREEN );

        Preference preference = findPreference(PrefUtils.REFRESH_ENABLED);
        preference.setOnPreferenceChangeListener(mOnRefreshChangeListener);
        preference = findPreference(PrefUtils.REFRESH_INTERVAL);
        preference.setOnPreferenceChangeListener(mOnRefreshChangeListener);

        if ( Build.VERSION.SDK_INT > 28 )
            RemovePref( "prefs_advanced", "use_standard_file_manager" );
        if ( Build.VERSION.SDK_INT > 30 )
            RemovePref( "notificationScreen", "reading_notification" );
        if ( Build.VERSION.SDK_INT >= 26 )
            RemovePref(null, "notificationScreen");
        else {
            setRingtoneSummary();
            RemovePref(null, "show_notification_setup");
        }
        findPreference(PrefUtils.LANGUAGE).setOnPreferenceChangeListener((preference12, newValue) -> {
            PrefUtils.putString(PrefUtils.LANGUAGE, (String)newValue);
            PreferenceManager.getDefaultSharedPreferences(MainApplication.getContext()).edit().commit(); // to be sure all prefs are written
            Process.killProcess(Process.myPid()); // Restart the app
            // this return statement will never be reached
            return true;
        });


        if ( PrefUtils.getBoolean(PrefUtils.BRIGHTNESS_GESTURE_ENABLED, false ) )
            ApplyBrightness( getPreferenceScreen(), (BaseActivity) getActivity());

        // 白い熊: the UI page is an activity of its own; its row here opens it.
        Preference uiPage = findPreference( "prefs_ui_screen" );
        if ( uiPage != null )
            uiPage.setOnPreferenceClickListener( p -> {
                startActivity( new android.content.Intent( getActivity(), ru.yanus171.feedexfork.sk.SkUiActivity.class ) );
                return true;
            } );

        // 白い熊: every Settings sub-page in the look of the 白い熊 記事 UI page.
        ApplySkLook( getPreferenceScreen(), true );
    }

    // -------------------------------------------------------------------------
    // 白い熊: restyle the stock Settings sub-pages like the 白い熊 記事 UI page (black-yellow-theme
    // skill: kxkb indent ladder, minimal row padding, pressable rows as label-wide outlined pills)
    // without rewriting ~200 rows of general_preferences.xml. Only rows still on a platform layout
    // (or the stock preference_category / preference_items) are touched, so every row the XML
    // already styles on purpose — the whole curated UI page included — keeps its own layout.
    //  - section heading (PreferenceCategory) -> preference_font_topcat (36 dp, underlined);
    //    the first one on a page has no hairline above it
    //  - row (checkbox, list, text entry, colour, picker …) -> preference_indented (72 dp, 2 dp
    //    padding, no minimum height); checkboxes get the compact widget
    //  - a row that opens another page (nested PreferenceScreen, StartActivityPreference) ->
    //    preference_nav_pill, a thin outlined pill as wide as its label with ›
    //  - every dialog row (text entry, list) -> its dialog in the chrome colours with pill buttons
    // The root page (the icon list of sections) is left as it is.
    private void ApplySkLook( PreferenceGroup group, boolean isRoot ) {
        boolean firstCategory = true;
        for ( int i = 0; i < group.getPreferenceCount(); i++ ) {
            final Preference p = group.getPreference( i );
            if ( isRoot ) {
                TintRootIcon( p );
                if ( p instanceof PreferenceScreen && !"prefs_ui_screen".equals( p.getKey() ) )
                    ApplySkLook( (PreferenceGroup) p, false );
                continue;
            }
            if ( p instanceof PreferenceScreen ) {
                if ( IsStockLayout( p.getLayoutResource() ) )
                    p.setLayoutResource( R.layout.preference_nav_pill );
                if ( !"prefs_ui_screen".equals( p.getKey() ) )
                    ApplySkLook( (PreferenceGroup) p, false );
                continue;
            }
            if ( p instanceof PreferenceCategory ) {
                if ( IsStockLayout( p.getLayoutResource() ) )
                    p.setLayoutResource( firstCategory ? R.layout.preference_font_topcat_first : R.layout.preference_font_topcat );
                firstCategory = false;
                ApplySkLook( (PreferenceGroup) p, false );
                continue;
            }
            if ( IsStockLayout( p.getLayoutResource() ) )
                p.setLayoutResource( p instanceof StartActivityPreference ? R.layout.preference_nav_pill : R.layout.preference_indented );
            if ( p instanceof CheckBoxPreference )
                p.setWidgetLayoutResource( R.layout.preference_widget_checkbox_compact );
            if ( p instanceof DialogPreference )
                HookDialogStyle( p );
        }
    }

    // 白い熊: the icon of each row of the root page, coloured by what the row is about
    // (black-yellow-theme "Lists": every row of an action list has an icon coloured by role).
    private void TintRootIcon( Preference p ) {
        if ( p.getIcon() == null || p.getTitle() == null )
            return;
        final String title = p.getTitle().toString();
        ru.yanus171.feedexfork.sk.SkRole role = ru.yanus171.feedexfork.sk.SkRole.MENU_VIEW;
        if ( title.equals( getString( R.string.settings_language ) ) || title.equals( getString( R.string.settings_category_feed_list ) ) )
            role = ru.yanus171.feedexfork.sk.SkRole.MENU_CONTACT;
        else if ( title.equals( getString( R.string.settings_category_article_list ) ) || title.equals( getString( R.string.settings_category_article_text ) ) )
            role = ru.yanus171.feedexfork.sk.SkRole.MENU_MARK;
        else if ( title.equals( getString( R.string.settings_category_refresh ) ) || title.equals( getString( R.string.settings_category_operation ) ) )
            role = ru.yanus171.feedexfork.sk.SkRole.MENU_CONNECT;
        else if ( title.equals( getString( R.string.settings_category_notification ) ) )
            role = ru.yanus171.feedexfork.sk.SkRole.MENU_SHARE;
        final android.graphics.drawable.Drawable icon = p.getIcon().mutate();
        icon.setTintList( android.content.res.ColorStateList.valueOf( ru.yanus171.feedexfork.sk.SkRoles.get( role ) ) );
        p.setIcon( icon );
    }

    // A platform layout, or one of the two stock app layouts this restyle replaces.
    private boolean IsStockLayout( int layoutRes ) {
        if ( layoutRes == R.layout.preference_category || layoutRes == R.layout.preference_items )
            return true;
        try {
            return "android".equals( getResources().getResourcePackageName( layoutRes ) );
        } catch ( Exception e ) {
            return false;
        }
    }

    // DialogPreference.onClick() shows its dialog before the click listener runs, so the listener
    // finds it shown and can colour it; an existing listener is kept and still decides the result.
    public static void HookDialogStyle( final Preference p ) {
        final Preference.OnPreferenceClickListener previous = p.getOnPreferenceClickListener();
        p.setOnPreferenceClickListener( pref -> {
            StyleEntryDialog( (DialogPreference) pref );
            return previous != null && previous.onPreferenceClick( pref );
        } );
    }

    private static void StyleEntryDialog( DialogPreference pref ) {
        final android.app.Dialog dialog = pref.getDialog();
        if ( !( dialog instanceof android.app.AlertDialog ) )
            return;
        Theme.TintDialog( (android.app.AlertDialog) dialog );
        if ( pref instanceof EditTextPreference )
            Theme.StyleEntryField( ( (EditTextPreference) pref ).getEditText() );
    }

    // -------------------------------------------------------------------------
    private void RemovePref(String keyScreen, String keyPref) {
        PreferenceScreen screen;
        if (keyScreen == null) {
            screen = getPreferenceScreen();
        } else {
            screen = (PreferenceScreen) findPreference(keyScreen);
        }

        if (screen != null) {
            Preference pref = findPreference(keyPref);
            if (pref != null) {
                screen.removePreference(pref);
            }
        }
    }

    private static void ApplyBrightness(PreferenceScreen screen, final BaseActivity activity ) {
        for ( int i = 0; i < screen.getPreferenceCount(); i++ ) {
            if (screen.getPreference(i) instanceof PreferenceScreen ||
                    screen.getPreference(i) instanceof ColorPreference)
                screen.getPreference(i).setOnPreferenceClickListener(preference -> {
                    SetupBrightness(preference, activity);
                    return false;
                });
            if (screen.getPreference(i) instanceof PreferenceScreen)
                ApplyBrightness((PreferenceScreen) screen.getPreference(i), activity);
        }
    }


    @Override
    public void onDestroy() {
        SetupChanged();
        super.onDestroy();
    }

    public static void SetupChanged() {
        mSetupChanged = true;
        UiUtils.InvalidateTypeFace();
    }

    @Override
    public void onResume() {
        // The ringtone summary text should be updated using
        // OnSharedPreferenceChangeListener(), but I can't get it to work.
        // Updating in onResume is a very simple hack that seems to work, but is inefficient.
        setRingtoneSummary();

        super.onResume();

        // Query the export directory for the newest export whenever the page opens.
        Preference exim = findPreference( "eximport_open" );
        if ( exim != null && getActivity() != null )
            exim.setSummary( Eximport.pageSummary( getActivity() ) );

        if ( !mOpenScreenHandled && mOpenScreenKey != null ) {
            mOpenScreenHandled = true;
            OpenPreferenceScreenByKey( mOpenScreenKey );
        }
    }

    // Programmatically open a nested PreferenceScreen (legacy android.preference framework):
    // find it in the root adapter and dispatch its item-click, posting so the list is laid out.
    private void OpenPreferenceScreenByKey( String key ) {
        final PreferenceScreen root = getPreferenceScreen();
        final Preference target = findPreference( key );
        if ( root == null || !( target instanceof PreferenceScreen ) )
            return;
        final android.widget.ListAdapter adapter = root.getRootAdapter();
        for ( int i = 0; i < adapter.getCount(); i++ ) {
            if ( adapter.getItem( i ) == target ) {
                final int pos = i;
                if ( getView() != null )
                    getView().post( () -> root.onItemClick( null, null, pos, 0 ) );
                else
                    root.onItemClick( null, null, pos, 0 );
                break;
            }
        }
    }

    private void setRingtoneSummary() {
        if ( Build.VERSION.SDK_INT >= 26 )
            return;
        try {
            Preference ringtone_preference = findPreference(PrefUtils.NOTIFICATIONS_RINGTONE);
            Uri ringtoneUri = Uri.parse(PrefUtils.getString(PrefUtils.NOTIFICATIONS_RINGTONE, ""));
            if (TextUtils.isEmpty(ringtoneUri.toString())) {
                ringtone_preference.setSummary(R.string.settings_notifications_ringtone_none);
            } else {
                Ringtone ringtone = RingtoneManager.getRingtone(MainApplication.getContext(), ringtoneUri);
                if (ringtone == null) {
                    ringtone_preference.setSummary(R.string.settings_notifications_ringtone_none);
                } else {
                    ringtone_preference.setSummary(ringtone.getTitle(MainApplication.getContext()));
                }
            }
        } catch ( NullPointerException e ) {
            e.printStackTrace();
        }
    }

    @Override
    public boolean onPreferenceClick(Preference preference) {
        SetupBrightness(preference, getActivity());
        return true;
    }

    private static void SetupBrightness(Preference preference, Activity activity) {
        if ( preference instanceof PreferenceScreen) {
            PreferenceScreen screen = (PreferenceScreen) preference;
            Brightness br =  ((BaseActivity) activity ).mBrightness;
            if (screen.getDialog() != null) {
                Brightness.Companion.setBrightness(br.getMCurrentAlpha(), screen.getDialog().getWindow());
            }
        }
    }
}
