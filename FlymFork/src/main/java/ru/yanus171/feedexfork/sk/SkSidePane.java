package ru.yanus171.feedexfork.sk;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;

import ru.yanus171.feedexfork.utils.GridLayoutPrefs;
import ru.yanus171.feedexfork.utils.PrefUtils;

/**
 * 白い熊: the side bar and the screen beside it, with a line between them that is dragged. Pulled
 * far to the left, or flung there, the bar is put away, and so it is by a tap on the grip. Put away
 * it leaves nothing at the edge: the three lines before the pills bring it back. The width is kept for each fold state.
 */
public class SkSidePane extends ViewGroup {
    private final View mSide, mContent;
    private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int mSlop = ViewConfiguration.get(getContext()).getScaledTouchSlop();
    private final int mZone = SkUi.dp(getContext(), 14), mGripHalf = SkUi.dp(getContext(), 36);
    private boolean mHidden, mGrabbed, mMoving;
    private float mDownX, mDownY;
    private int mWidth, mDownWidth;
    private String mFold = "";
    private VelocityTracker mSpeed;

    private SkSidePane(Context c, View side, View content) {
        super(c);
        mSide = side;
        mContent = content;
        addView(side);
        addView(content);
        setWillNotDraw(false);
    }

    /** Puts the side bar beside everything the activity shows. */
    public static SkSidePane wrap(Activity a, View side) {
        final ViewGroup root = a.findViewById(android.R.id.content);
        final View content = root.getChildAt(0);
        root.removeView(content);
        final SkSidePane pane = new SkSidePane(a, side, content);
        root.addView(pane, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        return pane;
    }

    // ---- two fingers ---------------------------------------------------------------------------

    public interface Pinch {
        /** The fingers begin to spread or close. @param x, y their middle, as parts of the content */
        void onPinchBegin(boolean overSide, float x, float y);
        /** @param factor since the beginning */
        void onPinch(boolean overSide, float factor);
        void onPinchEnd(boolean overSide);
    }

    private Pinch mPinch = null;
    private boolean mTwo, mPinching, mOverSide;
    private float mSpan, mLastFactor;

    public void setPinch(Pinch pinch) { mPinch = pinch; }

    private static float span(MotionEvent e) { return (float) Math.hypot(e.getX(0) - e.getX(1), e.getY(0) - e.getY(1)); }

    // Seen here, before the lists, the web page and the tap zones, two of which can each have one of
    // the fingers. From the second finger on, the gesture belongs to nobody else.
    @Override
    public boolean dispatchTouchEvent(MotionEvent e) {
        final int action = e.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN)
            mTwo = false;
        if (!mTwo) {
            if (mPinch == null || mGrabbed || action != MotionEvent.ACTION_POINTER_DOWN || e.getPointerCount() != 2)
                return super.dispatchTouchEvent(e);
            final MotionEvent cancel = MotionEvent.obtain(e);
            cancel.setAction(MotionEvent.ACTION_CANCEL);
            super.dispatchTouchEvent(cancel);
            cancel.recycle();
            mTwo = true;
            mPinching = false;
            mSpan = span(e);
            mOverSide = (e.getX(0) + e.getX(1)) / 2 < shown();
            return true;
        }
        if (action == MotionEvent.ACTION_MOVE && e.getPointerCount() >= 2) {
            final float span = Math.max(1, span(e));
            if (!mPinching && Math.abs(span - mSpan) > 1.5f * mSlop) {
                mPinching = true;
                mSpan = span;
                mLastFactor = 1;
                mPinch.onPinchBegin(mOverSide, ((e.getX(0) + e.getX(1)) / 2 - shown()) / Math.max(1, mContent.getWidth()),
                        (e.getY(0) + e.getY(1)) / 2 / Math.max(1, getHeight()));
            } else if (mPinching && Math.abs(span / mSpan / mLastFactor - 1) > 0.03f) {
                mLastFactor = span / mSpan;
                mPinch.onPinch(mOverSide, mLastFactor);
            }
        } else if (mPinching && (action == MotionEvent.ACTION_POINTER_UP || action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL)) {
            mPinching = false;
            mPinch.onPinchEnd(mOverSide);
            mSpan = Float.MAX_VALUE / 4; // a finger set down again does not go on from here
        }
        return true;
    }

    /** In full screen there is neither bar nor grip. */
    public void setHidden(boolean hidden) {
        if (mHidden == hidden)
            return;
        mHidden = hidden;
        requestLayout();
        invalidate();
    }

    private String key() { return "sk_side_width_" + mFold; }
    private String openKey() { return "sk_side_put_away_" + mFold; }

    private void read(int room) {
        final String fold = GridLayoutPrefs.foldState();
        if (!fold.equals(mFold)) {
            mFold = fold;
            final int stored = PrefUtils.getInt(key(), 0);
            mWidth = PrefUtils.getBoolean(openKey(), false) ? 0 : wide(stored, room);
        }
        if (!mMoving && mWidth > most(room))
            mWidth = most(room);
    }

    private int wide(int storedDp, int room) {
        return Math.min(most(room), storedDp > 0 ? SkUi.dp(getContext(), storedDp)
                : Math.min(SkUi.dp(getContext(), 280), Math.round(room * 0.42f)));
    }

    private int most(int room) { return Math.max(0, room - SkUi.dp(getContext(), 120)); }
    private int least() { return SkUi.dp(getContext(), 96); }

    private void settle(boolean away) {
        if (away)
            mWidth = 0;
        else {
            if (mWidth < least())
                mWidth = wide(PrefUtils.getInt(key(), 0), getWidth());
            PrefUtils.putInt(key(), Math.round(mWidth / getResources().getDisplayMetrics().density));
        }
        PrefUtils.putBoolean(openKey(), away);
        requestLayout();
        invalidate();
    }

    /** Whether the bar is put away; asked by the mark that brings it back. */
    boolean isAway() {
        return !mHidden && (mFold.isEmpty() ? PrefUtils.getBoolean("sk_side_put_away_" + GridLayoutPrefs.foldState(), false) : mWidth == 0);
    }
    void open() { settle(false); }
    /** Runs when the bar was put away or brought back. */
    void setWatcher(Runnable watcher) { mWatcher = watcher; }
    private Runnable mWatcher = null;
    private Boolean mToldAway = null;

    private int shown() { return mHidden ? 0 : mWidth; }

    @Override
    protected void onMeasure(int w, int h) {
        final int width = MeasureSpec.getSize(w), height = MeasureSpec.getSize(h);
        read(width);
        final int tall = MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY);
        final int side = shown();
        mSide.setVisibility(side > 0 ? VISIBLE : GONE);
        if (side > 0) // while it is drawn narrower than it can be, it is cut, not squeezed
            mSide.measure(MeasureSpec.makeMeasureSpec(Math.max(side, least()), MeasureSpec.EXACTLY), tall);
        mContent.measure(MeasureSpec.makeMeasureSpec(width - side, MeasureSpec.EXACTLY), tall);
        setMeasuredDimension(width, height);
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        final int side = shown();
        if (side > 0)
            mSide.layout(side - mSide.getMeasuredWidth(), 0, side, b - t);
        mContent.layout(side, 0, r - l, b - t);
        if (!mMoving && (mToldAway == null || mToldAway != isAway())) {
            mToldAway = isAway();
            if (mWatcher != null)
                post(mWatcher);
        }
    }

    @Override
    protected void dispatchDraw(Canvas canvas) {
        super.dispatchDraw(canvas);
        if (mHidden || mWidth == 0)
            return;
        final float d = getResources().getDisplayMetrics().density;
        mPaint.setColor(SkRoles.get(SkRole.TAB_FRAME));
        mPaint.setStrokeCap(Paint.Cap.ROUND);
        final float x = Math.max(mWidth, 3 * d), middle = getHeight() / 2f;
        mPaint.setStrokeWidth(1.25f * d);
        canvas.drawLine(x, 0, x, getHeight(), mPaint);
        mPaint.setStrokeWidth((mMoving ? 8 : 6) * d);
        canvas.drawLine(x, middle - mGripHalf, x, middle + mGripHalf, mPaint);
    }

    private boolean isOnLine(MotionEvent e) {
        if (mHidden || mWidth == 0)
            return false;
        final boolean atGrip = Math.abs(e.getY() - getHeight() / 2f) < mGripHalf + mZone;
        return Math.abs(e.getX() - mWidth) < (atGrip ? 1.4f * mZone : 0.6f * mZone);
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent e) {
        return e.getActionMasked() == MotionEvent.ACTION_DOWN && isOnLine(e);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                mGrabbed = isOnLine(e);
                if (!mGrabbed)
                    return false;
                mDownX = e.getX();
                mDownY = e.getY();
                mDownWidth = mWidth;
                mSpeed = VelocityTracker.obtain();
                mSpeed.addMovement(e);
                return true;
            case MotionEvent.ACTION_MOVE:
                if (!mGrabbed)
                    return false;
                mSpeed.addMovement(e);
                if (!mMoving && Math.abs(e.getX() - mDownX) > mSlop) {
                    mMoving = true;
                    performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                }
                if (mMoving) {
                    mWidth = Math.max(0, Math.min(most(getWidth()), Math.round(mDownWidth + e.getX() - mDownX)));
                    requestLayout();
                    invalidate();
                }
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (!mGrabbed)
                    return false;
                mGrabbed = false;
                mSpeed.computeCurrentVelocity(1000);
                final float speed = mSpeed.getXVelocity() / getResources().getDisplayMetrics().density;
                mSpeed.recycle();
                if (mMoving) {
                    mMoving = false;
                    settle(speed < -900 || speed < 900 && mWidth < least());
                } else if (e.getActionMasked() == MotionEvent.ACTION_UP
                        && Math.abs(mDownY - getHeight() / 2f) < mGripHalf + mZone)
                    settle(mWidth > 0);
                return true;
        }
        return false;
    }
}
