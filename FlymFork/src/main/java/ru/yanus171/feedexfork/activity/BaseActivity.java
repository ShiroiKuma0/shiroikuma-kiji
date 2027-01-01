package ru.yanus171.feedexfork.activity;

import static android.util.TypedValue.COMPLEX_UNIT_DIP;
import static ru.yanus171.feedexfork.MainApplication.getContext;
import static ru.yanus171.feedexfork.service.FetcherService.Status;
import static ru.yanus171.feedexfork.utils.PrefUtils.READING_NOTIFICATION;
import static ru.yanus171.feedexfork.utils.Theme.GetToolBarColorInt;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.PorterDuff;
import android.view.Menu;
import android.view.MenuItem;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import java.text.DateFormatSymbols;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

import ru.yanus171.feedexfork.Constants;
import ru.yanus171.feedexfork.R;
import ru.yanus171.feedexfork.service.ReadingService;
import ru.yanus171.feedexfork.utils.Brightness;
import ru.yanus171.feedexfork.utils.PrefUtils;
import ru.yanus171.feedexfork.utils.Theme;
import ru.yanus171.feedexfork.utils.UiUtils;


public abstract class BaseActivity extends AppCompatActivity {

    View mDecorView;
    public Brightness mBrightness = null;

    public static final int PAGE_SCROLL_DURATION_MSEC = 450;
    public ProgressBar mProgressBarRefresh = null;
    private static int mActivityCount = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        InitLocale(this);
        UiUtils.setTheme(this);
        super.onCreate(savedInstanceState);
        ru.yanus171.feedexfork.sk.SkFileAccess.onCreate( this, savedInstanceState );
        mDecorView = getWindow().getDecorView();
        StartReadingServiceIfNeeded();
    }

    @Override
    protected void onPostCreate( @Nullable android.os.Bundle savedInstanceState ) {
        super.onPostCreate( savedInstanceState );
        ru.yanus171.feedexfork.sk.SkTooltips.watch( this );
    }

    // 白い熊: every overflow row gets its icon (MenuPills), so PillMenuItemView can draw it as a pill
    @Override
    public boolean onPreparePanel( int featureId, @Nullable View view, @NonNull android.view.Menu menu ) {
        final boolean result = super.onPreparePanel( featureId, view, menu );
        ru.yanus171.feedexfork.view.MenuPills.decorate( this, menu );
        return result;
    }

    public void applyOrientation() {
        final int newOr = PrefUtils.isForceOrientationBySensor() ?
            ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR :
            ActivityInfo.SCREEN_ORIENTATION_NOSENSOR;
        if ( getRequestedOrientation() != newOr )
            setRequestedOrientation( newOr );
    }

    private void applyDisplayCutoutMode() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P)
            return;
        WindowManager.LayoutParams params = getWindow().getAttributes();
        final int newMode = PrefUtils.getBoolean( PrefUtils.USE_AREA_AROUND_CUTOUT, true )
            ? WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            : WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT;
        if ( params.layoutInDisplayCutoutMode != newMode ) {
            params.layoutInDisplayCutoutMode = newMode;
            getWindow().setAttributes( params );
        }
    }

    @Override
    public void onDestroy() {
        ru.yanus171.feedexfork.sk.SkFileAccess.onDestroy( this );
        mActivityCount--;
        if ( mActivityCount == 0 )
            stopService( new Intent(this, ReadingService.class) );
        super.onDestroy();
    }

    private void StartReadingServiceIfNeeded() {
        if ( Build.VERSION.SDK_INT > 30 )
            return;
        if ( ( mActivityCount == 0 || !isServiceRunning( ReadingService.class ) ) && PrefUtils.getBoolean(READING_NOTIFICATION, false ) ){
            Intent serviceIntent = new Intent(this, ReadingService.class);
            if ( Build.VERSION.SDK_INT >= Build.VERSION_CODES.O )
                startForegroundService( serviceIntent );
            else
                startService( serviceIntent );
        }
        mActivityCount++;
    }
    @Override
    protected void onStart() {
        super.onStart();
        if ( mBrightness == null && findViewById( R.id.dimFrame ) != null )
            mBrightness = new Brightness( this, findViewById( R.id.dimFrame ).getRootView() );
    }

    @Override
    protected void onResume() {
        super.onResume();
        ru.yanus171.feedexfork.sk.SkFileAccess.onResume( this );
        if (Constants.NOTIF_MGR != null) {
            Constants.NOTIF_MGR.cancel(Constants.NOTIFICATION_ID_REFRESH_SERVICE);
        }
        if ( mBrightness != null ) {
            mBrightness.OnResume();
        }
        if ( getSupportActionBar() != null )
            getSupportActionBar().setBackgroundDrawable( new ColorDrawable(GetToolBarColorInt() ) );
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS );
            getWindow().setStatusBarColor( ru.yanus171.feedexfork.sk.SkRoles.get( ru.yanus171.feedexfork.sk.SkRole.STATUS_BAR ) );
        }
        applyDisplayCutoutMode();
        getWindow().setBackgroundDrawable( new ColorDrawable( Theme.GetChromeBgInt() ) );
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP)
            getWindow().setNavigationBarColor( ru.yanus171.feedexfork.sk.SkRoles.get( ru.yanus171.feedexfork.sk.SkRole.NAV_BAR ) );
        TintChromeForeground();
        applyOrientation();
        Status().UpdateText();
    }

    private void TintChromeForeground() {
        final int fg = Theme.GetChromeFgInt();
        View tbView = findViewById( R.id.toolbar );
        if ( tbView instanceof Toolbar ) {
            Toolbar tb = (Toolbar) tbView;
            tb.setTitleTextColor( fg );
            tb.setSubtitleTextColor( fg );
            if ( tb.getNavigationIcon() != null )
                tb.getNavigationIcon().setColorFilter( fg, android.graphics.PorterDuff.Mode.SRC_IN );
            if ( tb.getOverflowIcon() != null )
                tb.getOverflowIcon().setColorFilter( fg, android.graphics.PorterDuff.Mode.SRC_IN );
        }
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        boolean res = super.onPrepareOptionsMenu(menu);
        final int fg = Theme.GetChromeFgInt();
        for ( int i = 0; i < menu.size(); i++ ) {
            MenuItem item = menu.getItem( i );
            Drawable icon = item.getIcon();
            if ( icon != null ) {
                icon = icon.mutate();
                icon.setColorFilter( fg, PorterDuff.Mode.SRC_IN );
                item.setIcon( icon );
            }
        }
        return res;
    }

    @Override
    public void onPause() {
        if ( mBrightness != null ) {
            mBrightness.OnPause();
        }
        Status().ClearProgress();
        super.onPause();
    }
    // ----------------------------------------------------------------
    private final static String defaultLanguage = "System";
    private static Locale GetLocale(Context context) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        String lang = prefs.getString(PrefUtils.LANGUAGE, defaultLanguage);
        if (defaultLanguage.equals(lang)) {
            if (context.getResources().getConfiguration().locale != null) {
                lang = context.getResources().getConfiguration().locale.getLanguage();
            }
        }
        return new Locale(lang);
    }

    public static Context InitLocale( final Context context ) {
        Context newContext = context;
        Locale locale = GetLocale(context);
        Locale.setDefault(locale);
        Configuration config = new Configuration();
        config.locale = locale;
        if (Build.VERSION.SDK_INT >= 17) {
            newContext = context.createConfigurationContext(config);
        } else
            context.getResources().updateConfiguration(config, context.getResources().getDisplayMetrics());
        return newContext;
    }

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext( InitLocale( base ));
    }


    public void setFullScreen( boolean statusBarHidden, boolean actionBarHidden,
                               String keyStatusBarHidden, String keyActionBarHidden) {
        PrefUtils.putBoolean(keyStatusBarHidden, statusBarHidden);
        PrefUtils.putBoolean(keyActionBarHidden, actionBarHidden);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            if (statusBarHidden)
                mDecorView.setSystemUiVisibility(getFullScreenFlags());
            else
                mDecorView.setSystemUiVisibility(View.SYSTEM_UI_FLAG_VISIBLE);

        }
        if (getSupportActionBar() != null) {

            if (actionBarHidden)
                getSupportActionBar().hide();
            else
                getSupportActionBar().show();
        }
        onBarsHidden( actionBarHidden );
        invalidateOptionsMenu();
    }

    // 白い熊: lists and articles are tabs of one window, though each is a screen of its own to the
    // system; none slides in over the other.
    @Override
    public void startActivity( Intent intent, @Nullable Bundle options ) {
        final String to = intent.getComponent() == null ? "" : intent.getComponent().getClassName();
        final boolean isTab = to.equals( HomeActivity.class.getName() ) || to.equals( EntryActivity.class.getName() );
        if ( isTab )
            intent.addFlags( Intent.FLAG_ACTIVITY_NO_ANIMATION );
        super.startActivity( intent, options );
        if ( isTab )
            overridePendingTransition( 0, 0 );
    }

    /** 白い熊: the bars at the top and the side bar follow the action bar they replaced. */
    protected void onBarsHidden( boolean hidden ) {}

    private int getFullScreenFlags() {
        int result = View.SYSTEM_UI_FLAG_FULLSCREEN |
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY |
            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN |
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE;
        if ( !PrefUtils.getBoolean( "show_navigation_bar_in_fullscreen", false ) )
            result = result | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
        return result;

    }

    public View mRootView = null;

    protected TextView SetupTextView(int id) {
        TextView result = findViewById(id);
        UiUtils.SetupTextView(result);
        return result;
    }
    protected TextView SetupSmallTextView(int id) {
        TextView result = findViewById(id);
        UiUtils.SetupSmallTextView(result);
        return result;
    }
    protected void SetupFont( View view ) {
        if ( view instanceof ViewGroup ) {
            ViewGroup parent = (ViewGroup) view;
            for (int i = 0; i < parent.getChildCount(); i++)
                SetupFont( parent.getChildAt(i));
        } else if ( view instanceof TextView )
            UiUtils.SetTypeFace( (TextView) view);
    }
    private boolean isServiceRunning(Class<?> serviceClass) {
        ActivityManager manager = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
        for (ActivityManager.RunningServiceInfo service : manager.getRunningServices(Integer.MAX_VALUE)) {
            if (serviceClass.getName().equals(service.service.getClassName())) {
                return true;
            }
        }
        return false;
    }
    public void SetTaskTitle(String text) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P)
            setTaskDescription( new ActivityManager.TaskDescription( text, R.drawable.ic_cup, Theme.GetToolBarColorInt() ) );
        else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP)
            setTaskDescription( new ActivityManager.TaskDescription( text ) );
    }

}
