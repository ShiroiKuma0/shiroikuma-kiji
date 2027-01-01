package ru.yanus171.feedexfork.sk;

import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebView;
import android.widget.ImageView;
import android.widget.TextView;

import java.util.Locale;

import ru.yanus171.feedexfork.R;
import ru.yanus171.feedexfork.utils.GridLayoutPrefs;
import ru.yanus171.feedexfork.utils.PrefUtils;

/**
 * 白い熊: what two fingers do. Three sizes, each its own: the side bar, the cards of the article
 * list, the text of an article. SkSidePane sees the fingers and says over which side they are.
 */
public final class SkZoom {
    private SkZoom() {}

    // ---- the side bar --------------------------------------------------------------------------

    private static String sideKey() { return "sk_side_zoom_" + GridLayoutPrefs.foldState(); }
    public static float side() { return PrefUtils.getInt(sideKey(), 100) / 100f; }
    public static void setSide(float zoom) { PrefUtils.putInt(sideKey(), percent(zoom, 60, 250)); }

    private static int percent(float zoom, int min, int max) { return Math.max(min, Math.min(max, Math.round(zoom * 100))); }

    // ---- the cards of the list -----------------------------------------------------------------

    private static final String TEXT = "list_grid_text", UNIT = "list_grid_unit";

    public static float cards() { return GridLayoutPrefs.get(TEXT, 100) / 100f; }

    /** One gesture over the list: text and picture grow alike, and the line holds as many as then fit. */
    public static final class Cards {
        private final String mFold = GridLayoutPrefs.foldState();
        private final int mColumns = GridLayoutPrefs.get(GridLayoutPrefs.COLUMNS, 4);
        private final int mHeight = GridLayoutPrefs.get(GridLayoutPrefs.IMAGE_HEIGHT, 100);
        private final float mText = cards();
        private final float mUnit;

        public Cards() {
            // Columns times size. Kept, because the columns are rounded: many small gestures would
            // otherwise never reach the next number. Columns set by the slider start it anew.
            final float stored = PrefUtils.getFloatFromText(UNIT + "_" + mFold, 0);
            mUnit = stored > 0 && columns(stored, mText) == mColumns ? stored : mColumns * mText;
        }

        private static int columns(float unit, float zoom) { return Math.max(1, Math.min(12, Math.round(unit / zoom))); }

        public void by(float factor) {
            final int text = percent(mText * factor, 40, 300);
            final float zoom = text / 100f;
            GridLayoutPrefs.put(TEXT, mFold, text);
            GridLayoutPrefs.put(GridLayoutPrefs.IMAGE_HEIGHT, mFold, Math.max(20, Math.round(mHeight * zoom / mText)));
            GridLayoutPrefs.put(GridLayoutPrefs.COLUMNS, mFold, columns(mUnit, zoom));
            PrefUtils.putString(UNIT + "_" + mFold, String.format(Locale.ROOT, "%.4f", mUnit));
        }
    }

    /** The small texts and icons of a card; the views named are sized by the adapter itself. */
    public static void card(View view, float zoom, View... except) {
        final Object now = view.getTag(R.id.sk_zoom_now);
        if (now == null ? zoom == 1f : now.equals(zoom))
            return;
        view.setTag(R.id.sk_zoom_now, zoom);
        scale(view, zoom, except);
    }

    private static void scale(View v, float zoom, View[] except) {
        for (View e : except)
            if (e == v)
                return;
        if (v instanceof TextView) {
            Float base = (Float) v.getTag(R.id.sk_zoom_base);
            if (base == null)
                v.setTag(R.id.sk_zoom_base, base = ((TextView) v).getTextSize());
            ((TextView) v).setTextSize(TypedValue.COMPLEX_UNIT_PX, base * zoom);
        } else if (v instanceof ImageView && v.getLayoutParams() != null) {
            final ViewGroup.LayoutParams p = v.getLayoutParams();
            int[] base = (int[]) v.getTag(R.id.sk_zoom_base);
            if (base == null)
                v.setTag(R.id.sk_zoom_base, base = new int[]{p.width, p.height});
            final int hairline = SkUi.dp(v.getContext(), 3);
            if (base[0] > hairline)
                p.width = Math.round(base[0] * zoom);
            if (base[1] > hairline)
                p.height = Math.round(base[1] * zoom);
            v.setLayoutParams(p);
        } else if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++)
                scale(((ViewGroup) v).getChildAt(i), zoom, except);
    }

    /** After the adapter gave a text its size. */
    public static void text(TextView v, float zoom) {
        if (zoom != 1f)
            v.setTextSize(TypedValue.COMPLEX_UNIT_PX, v.getTextSize() * zoom);
    }

    // ---- the text of an article ----------------------------------------------------------------

    private static final String ARTICLE = "article_text_zoom";

    /** For WebSettings.setTextZoom: the text flows anew, the pictures keep to the screen. */
    public static int article() { return PrefUtils.getInt(ARTICLE, 100); }

    /** One gesture over an article. The words between the fingers stay where they are. */
    public static final class Article {
        private final WebView mView;
        private final int mStart = article();

        /** @param x, y the middle between the fingers, as parts of the view's width and height */
        public Article(WebView view, float x, float y) {
            mView = view;
            js(String.format(Locale.ROOT, "(function(){var x=innerWidth*%.4f,y=innerHeight*%.4f,r=document.caretRangeFromPoint(x,y);"
                    + "window.skPinch=null;if(r){var e=r.startContainer;if(e.nodeType==3&&e.length>0){r.setStart(e,Math.min(r.startOffset,e.length-1));"
                    + "r.setEnd(e,r.startOffset+1)}else{r=document.elementFromPoint(x,y)}}"
                    + "if(r)window.skPinch={r:r,y:r.getBoundingClientRect().top}})()", x, y));
        }

        public void by(float factor) {
            final int zoom = percent(mStart / 100f * factor, 50, 400);
            PrefUtils.putInt(ARTICLE, zoom);
            mView.getSettings().setTextZoom(zoom);
            hold();
        }

        public void end() {
            hold();
            mView.postDelayed(this::hold, 200);
        }

        private void hold() {
            js("requestAnimationFrame(function(){requestAnimationFrame(function(){var p=window.skPinch;"
                    + "if(p)window.scrollBy(0,p.r.getBoundingClientRect().top-p.y)})})");
        }

        private void js(String code) { mView.evaluateJavascript(code, null); }
    }
}
