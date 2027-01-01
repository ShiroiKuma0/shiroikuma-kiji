package ru.yanus171.feedexfork.sk;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.os.Build;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.util.Collections;

/**
 * 白い熊: the scroll bar of the article list and of an article, the counterpart of the side bar's
 * edge: a grip on a thin line at the right. The grip is dragged; every other touch goes through to
 * what lies below. At the bottom right floats how far one is: bare digits, the ground coming up softly
 * around them. No frame, for a framed one looks like a pill to be tapped (白い熊, 2026-12-31). It lies over the whole screen and
 * draws only where the list or the article stands, so the bars above may roll up and down.
 */
@SuppressLint("ViewConstructor")
public class SkScrollBar extends View {
    public interface Source {
        /** How far it is scrolled, 0 to 1; below 0 when everything fits the screen. */
        float part();
        void scrollTo(float part);
        /** The floating text; empty: none. */
        String count();
        /** A button in the bottom right corner the count stands beside, or null. */
        View corner();
        /** The count stands level with that button's top edge, not with its middle. */
        default boolean raised() { return false; }
    }

    private static final float GRIP = 72, WIDE = 6, WIDE_HELD = 8, LINE = 1.25f, TOUCH = 28, TOUCH_WITHIN = 20, TOUCH_MORE = 10, SWIPE = 36;
    private static final int HALO_STEPS = 12;

    private final View mTarget;
    private final View mStatus;
    private final Source mSource;
    private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextView mText;
    private final float mD = getResources().getDisplayMetrics().density;
    private final RectF mBox = new RectF();
    private final int[] mHere = new int[2], mThere = new int[2];
    private float mTop, mTall, mGrip, mGripTop, mHeldAt, mHeldPart;
    private boolean mThereIsGrip, mHeld;
    private boolean mAtEdge = true;  // of the screen, where the strips of 自由作業盤 lie
    private float mTouch = TOUCH;
    // A touch on the grip is a drag or a sideways swipe; which, the first few dp tell.
    private boolean mDown, mSideways;
    private float mDownX, mDownY;
    private final float mSlop;
    private final SkEdgeGap mGap = new SkEdgeGap(this);

    /** @param status what comes up from the bottom edge; the count moves above it */
    public SkScrollBar(Context c, View target, View status, Source source) {
        super(c);
        mTarget = target;
        mStatus = status;
        mSource = source;
        mText = SkUi.text(c, "", 17, 0, true);
        mSlop = android.view.ViewConfiguration.get(c).getScaledTouchSlop();
    }

    /** Lays it over everything else in the parent. */
    public static SkScrollBar over(ViewGroup parent, View target, View status, Source source) {
        final SkScrollBar bar = new SkScrollBar(parent.getContext(), target, status, source);
        parent.addView(bar, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return bar;
    }

    /** For a panel: not at the edge of the screen, and close beside things that are tapped. */
    public SkScrollBar within() {
        mAtEdge = false;
        mTouch = TOUCH_WITHIN;
        return this;
    }

    public boolean isHeld() { return mHeld; }

    /** It was scrolled, or there is more or less to scroll. */
    public void update() { invalidate(); }

    @Override
    public void onWindowFocusChanged(boolean front) {
        super.onWindowFocusChanged(front);
        if (mAtEdge)
            mGap.front(front);
    }

    @Override
    protected void onDetachedFromWindow() {
        if (mAtEdge)
            mGap.front(false);
        super.onDetachedFromWindow();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        super.onSizeChanged(w, h, oldW, oldH);
        if (mAtEdge)
            mGap.turned();
    }

    private void measure() {
        getLocationInWindow(mHere);
        mTarget.getLocationInWindow(mThere);
        mTop = mThere[1] - mHere[1];
        mTall = Math.min(mTarget.getHeight(), getHeight() - mTop);
        mGrip = Math.min(GRIP * mD, mTall / 3);
        final float part = mHeld ? mHeldPart : mSource.part();
        mThereIsGrip = part >= 0 && mTall > 0;
        mGripTop = mTop + part * (mTall - mGrip);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        measure();
        if (!mHeld && mAtEdge)
            mGap.at(mThereIsGrip ? Math.round(getWidth() - mTouch * mD) : 0, mThereIsGrip ? Math.round(mGripTop - TOUCH_MORE * mD) : 0,
                    mThereIsGrip ? getWidth() : 0, mThereIsGrip ? Math.round(mGripTop + mGrip + TOUCH_MORE * mD) : 0);
        if (mTall <= 0)
            return;
        if (mThereIsGrip) {
            final float right = getWidth(), middle = right - WIDE * mD / 2, wide = (mHeld ? WIDE_HELD : WIDE) * mD, edge = mD;
            mPaint.setStyle(Paint.Style.FILL);
            mPaint.setColor(SkRoles.get(SkRole.SCROLL_LINE));
            canvas.drawRect(middle - LINE * mD / 2, mTop, middle + LINE * mD / 2, mTop + mTall, mPaint);
            // A rim in the ground's colour keeps it apart from yellow letters and bright pictures.
            mPaint.setColor(SkRoles.get(SkRole.COUNT_GROUND));
            mBox.set(right - wide - edge, mGripTop - edge, right + edge, mGripTop + mGrip + edge);
            canvas.drawRoundRect(mBox, wide / 2 + edge, wide / 2 + edge, mPaint);
            mPaint.setColor(SkRoles.get(SkRole.SCROLL_GRIP));
            mBox.set(right - wide, mGripTop, right, mGripTop + mGrip);
            canvas.drawRoundRect(mBox, wide / 2, wide / 2, mPaint);
        }
        drawCount(canvas);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
            setSystemGestureExclusionRects(mThereIsGrip ? Collections.singletonList(new Rect(getWidth() - Math.round(mTouch * mD),
                    Math.round(mGripTop - TOUCH_MORE * mD), getWidth(), Math.round(mGripTop + mGrip + TOUCH_MORE * mD))) : Collections.<Rect>emptyList());
    }

    private void drawCount(Canvas canvas) {
        final String text = mSource.count();
        if (text.isEmpty())
            return;
        final Paint letters = mText.getPaint();
        final float wide = letters.measureText(text);
        float right = getWidth() - 19 * mD, middle = mTop + mTall - 24 * mD;
        final View corner = mSource.corner();
        if (corner != null && corner.isShown() && corner.getWidth() > 0) {
            corner.getLocationInWindow(mThere);
            right = mThere[0] - mHere[0] - 12 * mD;
            middle = mThere[1] - mHere[1] + (mSource.raised() ? 0 : corner.getHeight() / 2f);
        } else if (mStatus != null && mStatus.isShown())
            middle -= mStatus.getHeight();
        halo(canvas, right - wide, right, middle);
        letters.setColor(SkRoles.get(SkRole.COUNT_TEXT));
        letters.setTextAlign(Paint.Align.RIGHT);
        canvas.drawText(text, right, middle - (letters.ascent() + letters.descent()) / 2, letters);
    }

    // The ground behind the digits, whole beneath them and gone 14 dp further out. Laid down in
    // layers from the outside in, because a blur is not drawn by every version of the system.
    private void halo(Canvas canvas, float left, float right, float middle) {
        final int ground = SkRoles.get(SkRole.COUNT_GROUND);
        final float core = 3 * mD, spread = 11 * mD, half = 10 * mD;
        mPaint.setStyle(Paint.Style.FILL);
        float covered = 0;
        for (int i = 1; i <= HALO_STEPS; i++) {
            final float t = i / (float) HALO_STEPS, cover = t * t * (3 - 2 * t) * 0.97f, out = core + spread * (1 - t);
            mPaint.setColor(SkRoles.alpha(ground, (cover - covered) / (1 - covered)));
            covered = cover;
            mBox.set(left - out, middle - half - out, right + out, middle + half + out);
            final float round = half + out;
            canvas.drawRoundRect(mBox, round, round, mPaint);
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                measure();
                if (!mThereIsGrip || e.getX() < getWidth() - mTouch * mD
                        || e.getY() < mGripTop - TOUCH_MORE * mD || e.getY() > mGripTop + mGrip + TOUCH_MORE * mD)
                    return false;
                mDown = true;
                mSideways = false;
                mDownX = e.getX();
                mDownY = e.getY();
                if (getParent() != null)
                    getParent().requestDisallowInterceptTouchEvent(true);
                performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                return true;
            case MotionEvent.ACTION_MOVE:
                if (!mDown || mSideways)
                    return mDown;
                measure();
                if (!mHeld) {
                    final float aside = Math.abs(e.getX() - mDownX), along = Math.abs(e.getY() - mDownY);
                    if (Math.max(aside, along) < mSlop)
                        return true;
                    if (aside > along) {
                        mSideways = true;
                        return true;
                    }
                    mHeldAt = e.getY() - mGripTop; // from here on, so that the grip does not jump
                    mHeldPart = mSource.part();
                    mHeld = true;
                }
                final float part = Math.max(0, Math.min(1, (e.getY() - mHeldAt - mTop) / Math.max(1, mTall - mGrip)));
                if (part != mHeldPart) {
                    mHeldPart = part;
                    mSource.scrollTo(part);
                }
                invalidate();
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                final boolean was = mDown;
                mDown = false;
                if (mAtEdge && mSideways && e.getActionMasked() == MotionEvent.ACTION_UP && mDownX - e.getX() > SWIPE * mD
                        && mGap.wasItsOwn(getWidth() - mDownX))
                    mGap.swipedLeft(mDownY);
                mSideways = false;
                if (!mHeld)
                    return was;
                // The last jump has been laid out by then, and what is left to the place is little.
                post(() -> {
                    mSource.scrollTo(mHeldPart);
                    mHeld = false;
                    invalidate();
                });
                return true;
        }
        return mDown;
    }
}
