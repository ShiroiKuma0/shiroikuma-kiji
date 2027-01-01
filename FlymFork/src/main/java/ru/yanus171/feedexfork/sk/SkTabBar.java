package ru.yanus171.feedexfork.sk;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.text.TextUtils;
import android.view.DragEvent;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

import ru.yanus171.feedexfork.R;

/**
 * 白い熊: the house tab bar (black-yellow-theme, "Tabs") for the open tabs. One border line wraps
 * the shown tab and slants down on its right; the tabs behind are outlined at reduced strength and
 * nothing is filled. The mark at the end switches between one line that scrolls and as many lines
 * as the tabs need (SkFold). A tab held and moved travels, the others make room; held and let go it opens
 * its menu.
 */
public class SkTabBar extends LinearLayout {
    public interface Host {
        void onTab(SkTabs.Tab tab);
        void onTabClosed(SkTabs.Tab tab);
        void onTabMenu(SkTabs.Tab tab, View anchor);
        /** The number behind a list's name, or "" */
        String count(SkTabs.Tab tab);
    }

    // The measures of 白い熊 書類管理's tabs (skui/SkTabBar.kt). None of them grows without 白い熊's word.
    private static final float LINE = 1.5f;
    private static final int ROW = 42, BEHIND = 34, SHOWN = 38, SLANT = 10, CORNER = 8, END = 42;

    private final Host mHost;
    private final HorizontalScrollView mScroll;
    private final Strip mStrip;
    private final SkFold mFold;
    private String mShown = "";

    public SkTabBar(Context c, Host host) {
        super(c);
        mHost = host;
        setOrientation(HORIZONTAL);
        mFold = new SkFold(c, "sk_tabs_unfolded", false, R.string.sk_tabs_fold, R.string.sk_tabs_unfold, () -> {
            relayout();
            reveal();
        }, this::relayout);
        mStrip = new Strip(c);
        mScroll = new HorizontalScrollView(c) {
            @Override
            protected void onMeasure(int w, int h) {
                mStrip.mRoom = MeasureSpec.getSize(w);
                super.onMeasure(w, h);
                setMeasuredDimension(getMeasuredWidth(), mFold.height(mStrip.getMeasuredHeight(), mStrip.mLine));
                // Rolled up, the line of the shown tab is the one that stays.
                mStrip.setTranslationY(-mFold.at() * Math.max(0, mStrip.mShownLine) * mStrip.mLine);
            }
        };
        mScroll.setHorizontalScrollBarEnabled(false);
        mScroll.setFillViewport(true);
        mScroll.addView(mStrip);
        addView(mScroll, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));
        addView(mFold.mark, new LayoutParams(SkUi.dp(c, END), SkUi.dp(c, ROW)));
        update();
    }

    // The base line of every line runs on under the fold mark, to the edge of the screen.
    @Override
    protected void dispatchDraw(Canvas canvas) {
        super.dispatchDraw(canvas);
        for (int line = 0; line < mStrip.getHeight() / mStrip.mLine; line++) {
            mStrip.ink(mLinePaint, line == mStrip.mShownLine);
            final float y = (line + 1) * mStrip.mLine - mStrip.mHalf + mStrip.getTranslationY();
            canvas.drawLine(mScroll.getRight(), y, getWidth(), y, mLinePaint);
        }
    }
    private final Paint mLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private void relayout() {
        mStrip.requestLayout();
        mScroll.requestLayout();
        invalidate();
    }

    void roll(boolean rolled, boolean moving) { mFold.roll(rolled, moving); }
    /** How much lower the bar gets when it is rolled up. */
    int rollable() { return mFold.isUnfolded() ? Math.max(0, mStrip.getMeasuredHeight() - mStrip.mLine) : 0; }

    /** Draws the bar anew from the open tabs. */
    public void update() {
        if (mStrip.mDragged != null)
            return; // the drop hands over the order and draws anew
        final String active = SkTabs.active().key;
        setBackgroundColor(SkRoles.get(SkRole.TAB_GROUND));
        mStrip.removeAllViews();
        for (SkTabs.Tab t : SkTabs.all())
            mStrip.addView(new TabView(getContext(), t, t.key.equals(active)));
        mFold.show(false);
        relayout();
        if (!active.equals(mShown)) {
            mShown = active;
            reveal();
        }
    }

    private void reveal() {
        post(() -> {
            for (int i = 0; i < mStrip.getChildCount(); i++) {
                final TabView v = (TabView) mStrip.getChildAt(i);
                if (!v.mOn)
                    continue;
                final int margin = SkUi.dp(getContext(), 40);
                if (v.getLeft() - margin < mScroll.getScrollX())
                    mScroll.smoothScrollTo(Math.max(0, v.getLeft() - margin), 0);
                else if (v.getRight() + margin > mScroll.getScrollX() + mScroll.getWidth())
                    mScroll.smoothScrollTo(v.getRight() + margin - mScroll.getWidth(), 0);
            }
        });
    }

    // ---- one tab -------------------------------------------------------------------------------

    private class TabView extends LinearLayout {
        final SkTabs.Tab mTab;
        final boolean mOn;
        final View mClose;

        TabView(Context c, SkTabs.Tab tab, boolean on) {
            super(c);
            mTab = tab;
            mOn = on;
            setTag(tab.key);
            setGravity(Gravity.CENTER_VERTICAL);
            setPadding(SkUi.dp(c, 12), 0, 0, 0);
            final int label = SkRoles.get(on ? SkRole.TAB_LABEL : SkRole.TAB_DIM);
            final View icon;
            if (tab.isArticle()) {
                icon = new ImageView(c);
                ((ImageView) icon).setImageDrawable(SkUi.icon(c, R.drawable.ic_receipt, SkRoles.get(SkRole.TAB_ARTICLE)));
            } else
                icon = SkMarks.of(c, tab.uri, SkUi.dp(c, 18));
            icon.setAlpha(on ? 1f : 0.88f);
            final int size = SkUi.dp(c, icon instanceof TextView ? 20 : 17);
            final LayoutParams ip = new LayoutParams(size, size);
            ip.setMarginEnd(SkUi.dp(c, 6));
            addView(icon, ip);
            final TextView t = SkUi.text(c, tab.title.isEmpty() ? c.getString(R.string.app_name) : tab.title, 15, label, on);
            t.setSingleLine(true);
            t.setEllipsize(TextUtils.TruncateAt.END);
            t.setMaxWidth(SkUi.dp(c, 200));
            addView(t);
            final String count = tab.isArticle() ? "" : mHost.count(tab);
            if (!count.isEmpty()) {
                final TextView n = SkUi.text(c, count, 14, label, on);
                n.setPadding(SkUi.dp(c, 6), 0, 0, 0);
                addView(n);
            }
            final ImageView x = new ImageView(c);
            x.setImageDrawable(SkUi.icon(c, R.drawable.sk_fl_close, SkRoles.get(on ? SkRole.TAB_CLOSE_ON : SkRole.TAB_CLOSE)));
            // 30 dp of room: the cross 16 dp from its left edge, less room at its right (the slant follows).
            final int left = Math.round(SkUi.dp(c, 11) / 2f);
            x.setPadding(left, 0, SkUi.dp(c, 30) - left - SkUi.dp(c, 21), 0);
            x.setContentDescription(c.getString(R.string.sk_tab_close));
            x.setOnClickListener(v -> mHost.onTabClosed(mTab));
            mClose = x;
            addView(x, new LayoutParams(SkUi.dp(c, 30), SkUi.dp(c, BEHIND)));
            setContentDescription(tab.title);
            setOnClickListener(v -> mHost.onTab(mTab));
            setOnLongClickListener(v -> {
                v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                mStrip.startDrag(this);
                return true;
            });
        }

    }

    // ---- the lines of tabs ---------------------------------------------------------------------

    private class Strip extends ViewGroup {
        final int mLine = SkUi.dp(getContext(), ROW);
        private final int mBehind = SkUi.dp(getContext(), BEHIND), mOnHeight = SkUi.dp(getContext(), SHOWN);
        private final float mCorner = SkUi.dp(getContext(), CORNER);
        /** The slant of a tab ends where the next one begins. */
        private final int mGap = SkUi.dp(getContext(), SLANT);
        private final int mEdge = 0;
        final float mHalf = LINE * getResources().getDisplayMetrics().density / 2;
        int mShownLine = 0, mRoom = 0;
        private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path mPath = new Path();
        TabView mDragged = null;
        private boolean mMoved;
        private float mStartX = -1, mStartY;

        Strip(Context c) {
            super(c);
            setWillNotDraw(false);
            mPaint.setStyle(Paint.Style.STROKE);
            mPaint.setStrokeCap(Paint.Cap.ROUND);
            mPaint.setStrokeJoin(Paint.Join.ROUND);
            setOnDragListener((v, e) -> onDrag(e));
        }

        /** The line around the shown tab, or that of the tabs behind. */
        void ink(Paint p, boolean shown) {
            final int frame = SkRoles.get(SkRole.TAB_FRAME);
            p.setColor(shown ? frame : SkRoles.mix(SkRoles.get(SkRole.TAB_GROUND), frame, 0.39f));
            p.setStrokeWidth(LINE * getResources().getDisplayMetrics().density);
        }

        void startDrag(TabView tab) {
            mDragged = tab;
            mMoved = false;
            mStartX = -1;
            if (tab.startDragAndDrop(null, new DragShadowBuilder(tab) {
                @Override
                public void onDrawShadow(Canvas canvas) {
                    super.onDrawShadow(canvas);
                    ink(mPaint, true);
                    final float half = mPaint.getStrokeWidth() / 2;
                    canvas.drawRect(half, half, tab.getWidth() - half, tab.getHeight() - half, mPaint);
                }
            }, tab, 0))
                tab.setAlpha(0.3f);
            else
                mDragged = null;
        }

        // The slant beside a tab belongs to its closing cross: narrow to look at, wide to hit.
        private TabView mSlant = null;
        @android.annotation.SuppressLint("ClickableViewAccessibility")
        @Override
        public boolean onTouchEvent(android.view.MotionEvent e) {
            switch (e.getActionMasked()) {
                case android.view.MotionEvent.ACTION_DOWN:
                    mSlant = slantAt(e.getX(), e.getY());
                    return mSlant != null;
                case android.view.MotionEvent.ACTION_UP:
                    if (mSlant != null && mSlant.getParent() == this && mSlant == slantAt(e.getX(), e.getY()))
                        mSlant.mClose.performClick();
                    mSlant = null;
                    return true;
                case android.view.MotionEvent.ACTION_CANCEL:
                    mSlant = null;
                    return true;
                default:
                    return mSlant != null;
            }
        }
        private TabView slantAt(float x, float y) {
            for (int i = 0; i < getChildCount(); i++) {
                final TabView v = (TabView) getChildAt(i);
                if (x >= v.getRight() && x < v.getRight() + mGap && y >= v.getTop() && y < v.getBottom())
                    return v;
            }
            return null;
        }

        private boolean onDrag(DragEvent e) {
            if (mDragged == null || e.getLocalState() != mDragged)
                return false;
            if (e.getAction() == DragEvent.ACTION_DRAG_LOCATION) {
                if (mStartX < 0) {
                    mStartX = e.getX();
                    mStartY = e.getY();
                }
                if (Math.hypot(e.getX() - mStartX, e.getY() - mStartY) > SkUi.dp(getContext(), 10))
                    mMoved = true;
                if (mMoved) {
                    moveTo(e.getX(), e.getY());
                    final float x = e.getX() - mScroll.getScrollX();
                    final int zone = SkUi.dp(getContext(), 48);
                    if (x < zone)
                        mScroll.smoothScrollBy(-zone, 0);
                    else if (x > mScroll.getWidth() - zone)
                        mScroll.smoothScrollBy(zone, 0);
                }
            } else if (e.getAction() == DragEvent.ACTION_DRAG_ENDED) {
                final TabView tab = mDragged;
                mDragged = null;
                tab.setAlpha(1f);
                if (mMoved) {
                    final List<String> keys = new ArrayList<>();
                    for (int i = 0; i < getChildCount(); i++)
                        keys.add((String) getChildAt(i).getTag());
                    // Not from inside the event: the bar is drawn anew.
                    post(() -> SkTabs.setOrder(keys));
                } else
                    post(() -> mHost.onTabMenu(tab.mTab, tab));
            }
            return true;
        }

        private void moveTo(float x, float y) {
            final int from = indexOfChild(mDragged);
            for (int i = 0; i < getChildCount(); i++) {
                final View v = getChildAt(i);
                if (v == mDragged || x < v.getLeft() || x > v.getRight()
                        || y < v.getBottom() - mLine || y > v.getBottom())
                    continue;
                final boolean after = x > (v.getLeft() + v.getRight()) / 2f;
                int slot = after ? i + 1 : i;
                if (from < slot)
                    slot--;
                if (slot != from) {
                    removeView(mDragged);
                    addView(mDragged, slot);
                }
                return;
            }
        }

        @Override
        protected void onMeasure(int widthSpec, int heightSpec) {
            final int width = MeasureSpec.getMode(widthSpec) == MeasureSpec.EXACTLY ? MeasureSpec.getSize(widthSpec) : mRoom;
            final boolean wrap = mFold.isUnfolded();
            int x = mEdge, lines = 1, widest = 0;
            mShownLine = -1; // no tab shown here
            for (int i = 0; i < getChildCount(); i++) {
                final TabView v = (TabView) getChildAt(i);
                v.measure(MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED),
                        MeasureSpec.makeMeasureSpec(v.mOn ? mOnHeight : mBehind, MeasureSpec.EXACTLY));
                if (wrap && x > mEdge && x + v.getMeasuredWidth() + mGap > width) {
                    x = mEdge;
                    lines++;
                }
                if (v.mOn)
                    mShownLine = lines - 1;
                x += v.getMeasuredWidth() + mGap;
                widest = Math.max(widest, x);
            }
            setMeasuredDimension(wrap ? width : Math.max(width, widest + mEdge), lines * mLine);
        }

        @Override
        protected void onLayout(boolean changed, int l, int t, int r, int b) {
            int x = mEdge, bottom = mLine;
            for (int i = 0; i < getChildCount(); i++) {
                final View v = getChildAt(i);
                if (mFold.isUnfolded() && x > mEdge && x + v.getMeasuredWidth() + mGap > r - l) {
                    x = mEdge;
                    bottom += mLine;
                }
                v.layout(x, bottom - v.getMeasuredHeight(), x + v.getMeasuredWidth(), bottom);
                x += v.getMeasuredWidth() + mGap;
            }
        }

        // The outlines: weaker ones for the tabs behind, and one line along the bottom of each line of
        // tabs, which goes up around the shown tab and on. No two lines cross: a tab behind ends at
        // the line around the shown one, and nothing reaches below the base line.
        @Override
        protected void dispatchDraw(Canvas canvas) {
            super.dispatchDraw(canvas);
            View shown = null;
            for (int i = 0; i < getChildCount(); i++)
                if (((TabView) getChildAt(i)).mOn)
                    shown = getChildAt(i);
            ink(mPaint, false);
            for (int i = 0; i < getChildCount(); i++) {
                final View v = getChildAt(i);
                if (v == shown)
                    continue;
                canvas.save();
                canvas.clipRect(0, 0, getWidth(), v.getBottom());
                if (shown != null && shown.getBottom() == v.getBottom()) {
                    final float base = v.getBottom() - mHalf;
                    rounded(-mLine, base, shown, getWidth() + mLine);
                    mPath.lineTo(getWidth() + mLine, v.getBottom() + mLine);
                    mPath.lineTo(-mLine, v.getBottom() + mLine);
                    mPath.close();
                    canvas.clipPath(mPath, android.graphics.Region.Op.DIFFERENCE);
                }
                // The first tab's side stands inside the bar, not half cut by its edge.
                final float left = Math.max(v.getLeft(), mHalf), base = v.getBottom() - mHalf, top = v.getTop() + mHalf;
                round(left, base, left, top, v.getRight(), top, v.getRight() + mGap, base);
                canvas.drawPath(mPath, mPaint);
                canvas.restore();
            }
            for (int line = 0; line < getHeight() / mLine; line++) {
                final float base = (line + 1) * mLine - mHalf;
                ink(mPaint, line == mShownLine);
                if (shown != null && line == mShownLine)
                    rounded(-mLine, base, shown, getWidth() + mLine);
                else
                    round(0, base, getWidth(), base);
                canvas.drawPath(mPath, mPaint);
            }
        }

        /** The base line from one end to the other, around this tab. */
        private void rounded(float from, float base, View v, float to) {
            final float left = Math.max(v.getLeft(), mHalf), top = v.getTop() + mHalf;
            round(from, base, left, base, left, top, v.getRight(), top, v.getRight() + mGap, base, to, base);
        }

        /** Puts the line through these points into mPath, with round corners. */
        private void round(float... p) {
            mPath.reset();
            mPath.moveTo(p[0], p[1]);
            for (int i = 2; i < p.length; i += 2) {
                final float dx = p[i] - p[i - 2], dy = p[i + 1] - p[i - 1];
                final float length = (float) Math.hypot(dx, dy), part = length <= 2 * mCorner ? 0.5f : mCorner / length;
                if (i > 2)
                    mPath.quadTo(p[i - 2], p[i - 1], p[i - 2] + dx * part, p[i - 1] + dy * part);
                if (i + 2 < p.length)
                    mPath.lineTo(p[i] - dx * part, p[i + 1] - dy * part);
                else
                    mPath.lineTo(p[i], p[i + 1]);
            }
        }
    }
}
