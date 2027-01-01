package ru.yanus171.feedexfork.utils;

import ru.yanus171.feedexfork.sk.SkRole;
import ru.yanus171.feedexfork.sk.SkRoles;
import java.util.HashMap;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.widget.Button;
import android.widget.TextView;
import android.content.Context;
import android.graphics.Color;
import android.text.SpannableString;
import android.text.style.ForegroundColorSpan;

import androidx.core.content.ContextCompat;

import ru.yanus171.feedexfork.MainApplication;
import ru.yanus171.feedexfork.R;

import static ru.yanus171.feedexfork.utils.PrefUtils.THEME;

public class Theme {
	private static final String MENU_BACKGROUND_COLOR = "menuBackgroundColor";
	private static final String MENU_FONT_COLOR = "menuFontColor";
	static final String BACKGROUND_RES_ID = "BackgroundResID";
	static final String BUTTON_BACKGROUND_RES_ID = "ButtonBackgroundResID";
	static final String DARK = "Dark";
	static final String LIGHT = "Light";
	static final String BLACK = "Black";
	public static final String TEXT_COLOR_BACKGROUND = "textColor_background";
	public static final String TEXT_COLOR = "textColor";
	public static final String TEXT_COLOR_READ = "textColorRead";
	static final String BACKGROUND = "_background";
	public static final String TEXT_COLOR_READ_BACKGROUND = TEXT_COLOR_READ + BACKGROUND;
	public static final String LINK_COLOR = "linkColor";
	public static final String LOADED_LINK_COLOR = "loadedLinkColor";
	public static final String LINK_COLOR_BACKGROUND = LINK_COLOR + BACKGROUND;
	public static final String LOADED_LINK_COLOR_BACKGROUND = LOADED_LINK_COLOR + BACKGROUND;
	public static final String QUOTE_BACKGROUND_COLOR = "quote_background_color";
	public static final String QUOTE_LEFT_COLOR = "quote_left_color";
	//public static final String BUTTON_COLOR = "button_color";
	public static final String SUBTITLE_COLOR = "subtitle_color";
	public static final String SUBTITLE_BORDER_COLOR = "subtitle_border_color";
	//public static final String ENTRY_LIST_BACKGROUND = "entry_list_background";
	static final String STYLE_THEME = "style_theme";
	static final String PREF_STYLE_THEME = "pref_style_theme";
	public static final String NEW_ARTICLE_INDICATOR_RES_ID = "NEW_ARTICLE_INDICATOR";
	public static final String STARRED_ARTICLE_INDICATOR_RES_ID = "STARRED_ARTICLE_INDICATOR";
	private static final String TOOL_BAR_COLOR = "toolBarColor";
	private static final String SEARCH_BAR_COLOR = "searchBarColor";
	private static final String FEED_LIST_COLOR = "feedListColor";
	public static final String CHROME_BG = "chrome_bg";
	public static final String CHROME_FG = "chrome_fg";
	private static HashMap<String, HashMap<String, String>> ThemeList = null;
	static final String THEME_CUSTOM = "Custom";
	private static String mTheme = DARK;

	// -------------------------------------------------------------------
	public static boolean IsCustom() {
		return PrefUtils.getBoolean("customColors", false);
	}
	public static void ReInit() {
		ThemeList = null;
	}
	//-------------------------------------------------------------------

	private static void CheckInit() {
		if (ThemeList == null) {
			ThemeList = new HashMap<>();

			{   // Light theme
				HashMap<String, String> theme = new HashMap<>();
				theme.put(TEXT_COLOR, GetResourceColor(R.color.light_theme_color_unread));
				theme.put(TEXT_COLOR_BACKGROUND, GetResourceColor(R.color.light_theme_background));
				theme.put(TEXT_COLOR_READ, GetResourceColor(R.color.light_theme_color_read));
				theme.put(MENU_FONT_COLOR, "#000000");
				theme.put(MENU_BACKGROUND_COLOR, "#CCCCCC");
				theme.put(QUOTE_BACKGROUND_COLOR, "#e6e6e6");
				theme.put(QUOTE_LEFT_COLOR, "#FFA500");
				theme.put(SUBTITLE_COLOR, "#666666");
				theme.put(SUBTITLE_BORDER_COLOR, "#dddddd");
				theme.put(STYLE_THEME, String.valueOf( R.style.Theme_Light) );
				theme.put(PREF_STYLE_THEME, String.valueOf( R.style.Theme_Light_Pref) );
				theme.put(TOOL_BAR_COLOR, GetResourceColor( R.color.light_theme_color_primary));
				theme.put(SEARCH_BAR_COLOR, GetResourceColor( R.color.light_theme_search_bar_color));
				theme.put(FEED_LIST_COLOR, GetResourceColor( R.color.light_theme_drawer_background));
				theme.put(NEW_ARTICLE_INDICATOR_RES_ID, String.valueOf(R.drawable.ic_indicator_new_article_light) );
				theme.put(STARRED_ARTICLE_INDICATOR_RES_ID, String.valueOf(R.drawable.ic_indicator_star_light) );
				ThemeList.put(LIGHT, theme);
			}	

			{   // Dark theme
				HashMap<String, String> theme = new HashMap<>();
				theme.put(TEXT_COLOR, GetResourceColor( R.color.dark_theme_color_unread));
				theme.put(TEXT_COLOR_BACKGROUND, GetResourceColor(R.color.dark_theme_background));
				theme.put(TEXT_COLOR_READ, GetResourceColor( R.color.dark_theme_color_read));
				theme.put(MENU_FONT_COLOR, "#FFFFFF");
				theme.put(MENU_BACKGROUND_COLOR, "#222222");
				theme.put(QUOTE_BACKGROUND_COLOR, "#000000");
				theme.put(QUOTE_LEFT_COLOR, "#FFA500");
				theme.put(SUBTITLE_COLOR, "#8c8c8c");
				theme.put(SUBTITLE_BORDER_COLOR, "#303030");
				theme.put(STYLE_THEME, String.valueOf( R.style.Theme_Dark) );
				theme.put(PREF_STYLE_THEME, String.valueOf( R.style.Theme_Dark_Pref) );
				theme.put(TOOL_BAR_COLOR, GetResourceColor(R.color.dark_theme_color_primary));
				theme.put(SEARCH_BAR_COLOR, GetResourceColor(R.color.dark_theme_search_bar_color));
				theme.put(FEED_LIST_COLOR, GetResourceColor( R.color.dark_theme_drawer_background));
				theme.put(NEW_ARTICLE_INDICATOR_RES_ID, String.valueOf(R.drawable.ic_indicator_new_article_dark) );
				theme.put(STARRED_ARTICLE_INDICATOR_RES_ID, String.valueOf(R.drawable.ic_indicator_star_dark) );
				theme.put(STARRED_ARTICLE_INDICATOR_RES_ID, String.valueOf(R.drawable.ic_indicator_star_dark) );
				ThemeList.put(DARK, theme);
			}

			{   // Black theme
				HashMap<String, String> theme = (HashMap<String, String>) ThemeList.get(DARK).clone(); // clone from dark theme, so we need not repeat equal settings
				theme.put(TEXT_COLOR, GetResourceColor(R.color.black_theme_color_unread));
				theme.put(TEXT_COLOR_BACKGROUND, GetResourceColor( R.color.black_theme_background));
				theme.put(TEXT_COLOR_READ, GetResourceColor(R.color.black_theme_color_read));
				theme.put(STYLE_THEME, String.valueOf( R.style.Theme_Black) );
				theme.put(TOOL_BAR_COLOR, GetResourceColor(R.color.black_theme_color_primary));
				theme.put(SEARCH_BAR_COLOR, GetResourceColor(R.color.black_theme_search_bar_color));
				theme.put(PREF_STYLE_THEME, String.valueOf( R.style.Theme_Black_Pref) );
				ThemeList.put(BLACK, theme);
			}
			// for all themes
			for ( HashMap<String, String> theme: ThemeList.values() ) {
				theme.put("notificationBackgroundColor", theme.get(MENU_BACKGROUND_COLOR) );
				theme.put(LINK_COLOR, MainApplication.getContext().getString( R.string.default_link_color ) );
				theme.put(LINK_COLOR_BACKGROUND, theme.get( TEXT_COLOR_BACKGROUND ) );
				theme.put(TEXT_COLOR_READ_BACKGROUND, theme.get( TEXT_COLOR_BACKGROUND ) );
			}
			// 白い熊 記事 is black-yellow only (白い熊, 2026-12-14): upstream's Light and Dark themes
			// are no longer selectable, whatever the stored value says.
			mTheme = BLACK;
		}

	}

	private static String GetResourceColor( int resID ) {
		return "#"+Integer.toHexString(ContextCompat.getColor(MainApplication.getContext(), resID )).substring(2);
	}
	private static String GetTheme() { return BLACK; }
	public static String GetTextColor() {
		//if ( IsCustom() )
			return GetColor( TEXT_COLOR, R.string.default_text_color );
		//else
		//	return IsLight() ? getTextColorLightTheme() : getTextColorDarkTheme();
	}
	public static int GetTextColorInt() {
		return GetColorInt(TEXT_COLOR, R.string.default_text_color);
	}

	public static String GetBackgroundColor() {
		return Theme.GetColor( TEXT_COLOR_BACKGROUND, R.string.default_text_color_background );
	}
	public static int GetBackgroundColorInt() {
		return Theme.GetColorInt( TEXT_COLOR_BACKGROUND, R.string.default_text_color_background );
	}


//	private static String getTextColorDarkTheme() {
//
//		int b = 200;
//		try {
//			b = Integer.parseInt( PrefUtils.getString(PrefUtils.TEXT_COLOR_BRIGHTNESS, "200") );
//		} catch (NumberFormatException e) {
//
//		}
//		return "#" + Integer.toHexString( Color.argb( 255, b, b, b ) ).substring( 2 );
//	}
//
//	private static String getTextColorLightTheme() {
//
//		int b = 200;
//		try {
//			b = Integer.parseInt( PrefUtils.getString(PrefUtils.TEXT_COLOR_BRIGHTNESS, "200") );
//		} catch (NumberFormatException e) {
//
//		}
//		b = 255 - b;
//		return "#" + Integer.toHexString( Color.argb( 255, b, b, b ) ).substring( 2 );
//	}

	//-------------------------------------------------------------------
	public static int GetMenuFontColor() {
		return GetColorInt (MENU_FONT_COLOR, R.color.light_theme_color_primary);
	}
	//-------------------------------------------------------------------
	public static int GetToolBarColorInt() {
		return SkRoles.get( SkRole.BAR_GROUND );
	}
	//-------------------------------------------------------------------
	public static String GetToolBarColor() {
		return SkRoles.hex( SkRoles.get( SkRole.BAR_GROUND ) );
	}
	//-------------------------------------------------------------------
	public static int GetFeedListColorInt() {
		return SkRoles.get( SkRole.DRAWER_GROUND );
	}
	//-------------------------------------------------------------------
	public static int GetSearchBarColorInt() {
		return SkRoles.get( SkRole.SEARCH_BAR );
	}
	//-------------------------------------------------------------------
	@SuppressLint("DefaultLocale")
	public static String GetToolBarColorRGBA() {
		final int color = GetToolBarColorInt();
		return String.format( "%d, %d, %d, %d", Color.red( color ), Color.green( color ), Color.blue( color ), Color.alpha( color ) );
	}
	//-------------------------------------------------------------------
	public static int GetMenuBackgroundColor() {
		return GetColorInt(MENU_BACKGROUND_COLOR, android.R.color.background_dark);
	}
//	static int GetTheme() {
//		return Theme.GetResID("theme");
//	}
	static int GetThemeDialog() {
		CheckInit();
		// 白い熊: the screen's own theme made every dialog as large as the screen.
		final int screen = Theme.GetResID( STYLE_THEME );
		return screen == R.style.Theme_Light ? R.style.Theme_Light_Dialog
				: screen == R.style.Theme_Black ? R.style.Theme_Black_Dialog : R.style.Theme_Dark_Dialog;
	}
	//-------------------------------------------------------------------
	// 白い熊: the ground of a chosen row (drawer, feeds screen) — derived from the accent, since
	// the bar's own ground is black and would not show.
	public static int GetSelectedRowColorInt() { return SkRoles.alpha( SkRoles.get( SkRole.ACCENT ), 0.22f ); }
	public static int GetChromeBgInt() { return SkRoles.get( SkRole.WINDOW ); }
	public static int GetChromeFgInt() { return SkRoles.get( SkRole.BAR_FG ); }
	public static CharSequence SpanChromeFg( CharSequence text ) {
		if ( text == null ) return null;
		SpannableString s = new SpannableString( text );
		s.setSpan( new ForegroundColorSpan( GetChromeFgInt() ), 0, s.length(), 0 );
		return s;
	}
	// Black background + yellow border + yellow title/message/button text, all from the
	// runtime chrome_bg / chrome_fg prefs. Call AFTER dialog.show() (buttons/title don't
	// exist before). The window-bg border shows through transparent list rows, so list
	// dialogs must NOT paint their own opaque ListView background or it covers the stroke.
	/** Text in the chrome foreground colour, for views no tint pass can find (progress messages). */
	public static CharSequence ChromeText( CharSequence text ) {
		final android.text.SpannableString s = new android.text.SpannableString( text );
		s.setSpan( new android.text.style.ForegroundColorSpan( GetChromeFgInt() ), 0, s.length(),
				   android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE );
		return s;
	}
	// 白い熊: a dialog of CreateDialog has one width, never wider than the screen; it is as high as its
	// contents. Other dialogs keep the width of their own theme.
	public static void SetDialogWidth( AlertDialog dialog, int widthDp ) {
		final android.view.Window window = dialog.getWindow();
		if ( window == null ) return;
		final android.content.res.Resources res = dialog.getContext().getResources();
		final int dp = Math.min( widthDp, res.getConfiguration().screenWidthDp - 32 );
		window.setLayout( Math.round( dp * res.getDisplayMetrics().density ), android.view.WindowManager.LayoutParams.WRAP_CONTENT );
	}
	private static void SetThemeWidth( AlertDialog dialog ) {
		final android.util.TypedValue v = new android.util.TypedValue();
		if ( dialog.getContext().getTheme().resolveAttribute( R.attr.skDialogWidth, v, true ) )
			SetDialogWidth( dialog, Math.round( android.util.TypedValue.complexToFloat( v.data ) ) );
	}
	public static void TintDialog( AlertDialog dialog ) {
		if ( dialog == null ) return;
		final int fg = SkRoles.get( SkRole.DLG_TEXT );
		TintDialogWindow( dialog.getWindow() );
		SetThemeWidth( dialog );
		int[] buttons = { DialogInterface.BUTTON_POSITIVE, DialogInterface.BUTTON_NEGATIVE, DialogInterface.BUTTON_NEUTRAL };
		for ( int which : buttons ) {
			Button b = dialog.getButton( which );
			if ( b != null ) PillButton( b, which == DialogInterface.BUTTON_POSITIVE );
		}
		TextView msg = dialog.findViewById( android.R.id.message );
		if ( msg != null ) msg.setTextColor( fg );
		if ( dialog.getWindow() != null )
			ru.yanus171.feedexfork.sk.SkWidgets.paintTree( dialog.getWindow().getDecorView() );
		TintDialogTitle( dialog.findViewById( GetAlertTitleId() ) );
	}
	public static void TintDialog( androidx.appcompat.app.AlertDialog dialog ) {
		if ( dialog == null ) return;
		final int fg = SkRoles.get( SkRole.DLG_TEXT );
		TintDialogWindow( dialog.getWindow() );
		int[] buttons = { DialogInterface.BUTTON_POSITIVE, DialogInterface.BUTTON_NEGATIVE, DialogInterface.BUTTON_NEUTRAL };
		for ( int which : buttons ) {
			Button b = dialog.getButton( which );
			if ( b != null ) PillButton( b, which == DialogInterface.BUTTON_POSITIVE );
		}
		TextView msg = dialog.findViewById( android.R.id.message );
		if ( msg != null ) msg.setTextColor( fg );
		if ( dialog.getWindow() != null )
			ru.yanus171.feedexfork.sk.SkWidgets.paintTree( dialog.getWindow().getDecorView() );
		TintDialogTitle( dialog.findViewById( GetAlertTitleId() ) );
	}
	// 白い熊: a dialog button as an outlined pill (black-yellow-theme skill) — never filled; the
	// positive button is the dialog's main action (3 dp frame, bold), the others 1.25 dp, normal.
	private static void PillButton( Button b, boolean main ) {
		Pill( b, main, SkRoles.get( SkRole.DLG_BTN_TEXT ), SkRoles.get( SkRole.DLG_BTN_FRAME ) );
		PillRoom( b );
	}
	// 白い熊: any button as an outlined pill — never filled; main = 3 dp frame and a bold label.
	public static void Pill( Button b, boolean main, int fg, int frameColor ) {
		final float density = b.getResources().getDisplayMetrics().density;
		final float radius = 100 * density;
		final GradientDrawable frame = new GradientDrawable();
		frame.setColor( Color.TRANSPARENT );
		frame.setCornerRadius( radius );
		frame.setStroke( Math.max( 1, Math.round( ( main ? 3f : 1.25f ) * density ) ), frameColor );
		final GradientDrawable mask = new GradientDrawable();
		mask.setColor( Color.WHITE );
		mask.setCornerRadius( radius );
		b.setBackground( new android.graphics.drawable.RippleDrawable(
				android.content.res.ColorStateList.valueOf( SkRoles.ripple( frameColor ) ), frame, mask ) );
		b.setTextColor( new android.content.res.ColorStateList(
				new int[][]{ { -android.R.attr.state_enabled }, { } }, new int[]{ SkRoles.disabled( fg ), fg } ) );
		b.setAllCaps( false );
		b.setTypeface( b.getTypeface(), main ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL );
		b.setMinHeight( 0 );
		b.setMinimumHeight( 0 );
		b.setMinWidth( 0 );
		b.setMinimumWidth( 0 );
		b.setPadding( Math.round( 18 * density ), Math.round( 6 * density ), Math.round( 18 * density ), Math.round( 6 * density ) );
		if ( b.getLayoutParams() instanceof android.view.ViewGroup.MarginLayoutParams ) {
			final android.view.ViewGroup.MarginLayoutParams lp = (android.view.ViewGroup.MarginLayoutParams) b.getLayoutParams();
			lp.leftMargin = lp.rightMargin = Math.round( 4 * density );
			b.setLayoutParams( lp );
		}
	}
	private static void PillRoom( Button b ) {
		final float density = b.getResources().getDisplayMetrics().density;
		// The button bar (and the panel around it) clip to their bounds and keep their stock
		// height, which cut the top and bottom of the frame off. Let the pill draw whole and give
		// the bar room for it.
		android.view.ViewParent parent = b.getParent();
		for ( int level = 0; level < 3 && parent instanceof android.view.ViewGroup; level++, parent = parent.getParent() ) {
			final android.view.ViewGroup g = (android.view.ViewGroup) parent;
			g.setClipChildren( false );
			g.setClipToPadding( false );
			if ( level == 0 )
				g.setPadding( g.getPaddingLeft(), Math.max( g.getPaddingTop(), Math.round( 6 * density ) ),
							  g.getPaddingRight(), Math.max( g.getPaddingBottom(), Math.round( 8 * density ) ) );
		}
	}
	// 白い熊: a text-entry field in the chrome colours — a rounded box with a thin yellow frame,
	// yellow text, a yellow cursor and selection, for the Settings entry dialogs.
	public static void StyleEntryField( android.widget.EditText edit ) {
		if ( edit == null ) return;
		final int fg = SkRoles.get( SkRole.FIELD_TEXT );
		final float density = edit.getResources().getDisplayMetrics().density;
		final GradientDrawable box = new GradientDrawable();
		box.setColor( SkRoles.get( SkRole.FIELD_GROUND ) );
		box.setCornerRadius( 8 * density );
		box.setStroke( Math.max( 1, Math.round( 1.25f * density ) ), SkRoles.get( SkRole.FIELD_FRAME ) );
		edit.setBackground( box );
		final int pad = Math.round( 10 * density );
		edit.setPadding( pad, pad, pad, pad );
		edit.setTextColor( fg );
		edit.setHintTextColor( SkRoles.get( SkRole.TEXT_HINT ) );
		edit.setHighlightColor( SkRoles.get( SkRole.SELECTION ) );
		if ( android.os.Build.VERSION.SDK_INT >= 29 ) {
			final GradientDrawable cursor = new GradientDrawable();
			cursor.setColor( SkRoles.get( SkRole.CURSOR ) );
			cursor.setSize( Math.max( 2, Math.round( 2 * density ) ), Math.round( 20 * density ) );
			edit.setTextCursorDrawable( cursor );
		}
	}
	private static int GetAlertTitleId() {
		return MainApplication.getContext().getResources().getIdentifier( "alertTitle", "id", "android" );
	}
	private static void TintDialogTitle( android.view.View titleView ) {
		if ( titleView instanceof TextView )
			( (TextView) titleView ).setTextColor( SkRoles.get( SkRole.DLG_TITLE ) );
	}
	private static void TintDialogWindow( android.view.Window window ) {
		if ( window == null ) return;
		float density = MainApplication.getContext().getResources().getDisplayMetrics().density;
		GradientDrawable d = new GradientDrawable();
		d.setShape( GradientDrawable.RECTANGLE );
		d.setColor( SkRoles.get( SkRole.DLG_GROUND ) );
		d.setStroke( Math.round( 2 * density ), SkRoles.get( SkRole.DLG_FRAME ) );
		d.setCornerRadius( 8 * density );
		window.setBackgroundDrawable( d );
	}
	public static int GetColorInt(String key, int defID) {
		int result = Color.BLACK;
		try {
			result = Color.parseColor(GetColor(key, defID));
		} catch ( Exception e ) {
			e.printStackTrace();
		}
		return result;
	}
	//-------------------------------------------------------------------
	public static String GetColor(String key, int defID) {
		CheckInit();		
		
		HashMap<String, String> map = ThemeList.get(mTheme);
		
		if ( map == null )
			map = ThemeList.get(DARK);
		
		String result = MainApplication.getContext().getString(defID);
		if ( PrefUtils.contains( key ) && ( !map.containsKey(key) || IsCustom() ) )
			result = PrefUtils.getString( key, result );
		else if ( map.containsKey( key ) )
			result = map.get( key);

		return result;
	}


	//-------------------------------------------------------------------
	public static String GetColor(String key, String defaultColor) {
		CheckInit();

		HashMap<String, String> map = ThemeList.get(mTheme);

		if ( map == null )
			map = ThemeList.get(DARK);

		String result = defaultColor;
		if ( IsCustom() || !map.containsKey(key) )
			result = PrefUtils.getString( key, result );
		else
			result = map.get(key);

		return result;
	}
	public static int GetResID( String key ) {
		CheckInit();

		HashMap<String, String> map = ThemeList.get(mTheme);
		if ( map.containsKey( key ) )
			return Integer.parseInt( map.get( key ) );
		else
			return android.R.drawable.screen_background_dark;
	}
	
	public static boolean GetBoolean( String key, boolean def ) {
		CheckInit();
		
		HashMap<String, String> map = ThemeList.get(mTheme);
		if ( map.containsKey( key ) )
			return Boolean.parseBoolean(map.get( key ) );
		else 
			return def;
	}

	public static AlertDialog.Builder CreateDialog(Context context) {
		return new AlertDialog.Builder(context, GetThemeDialog());
	}
	public static String GetTextColorRead() {
		return GetColor( TEXT_COLOR_READ, R.string.default_read_color );
	}
	public static int GetTextColorReadInt() {
		return GetColorInt( TEXT_COLOR_READ, R.string.default_read_color );
	}

	public static int GetErrorTextColorInt() {
		return Color.WHITE;
	}
	public static int GetErrorTextBackroundColorInt() {
		return Color.RED;
	}
}
