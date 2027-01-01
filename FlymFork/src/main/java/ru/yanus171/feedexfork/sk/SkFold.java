package ru.yanus171.feedexfork.sk;

import android.animation.ValueAnimator;
import android.content.Context;
import android.view.View;
import android.widget.ImageView;

import ru.yanus171.feedexfork.R;

/**
 * 白い熊: the lines of a bar (tabs, pills). The mark at its end is a "v" while the bar is one line
 * and turns over while all lines are there. While the text below is scrolled the lines roll up to
 * one and come back at its top; the choice made with the mark is not touched by that.
 */
final class SkFold {
    private final String mKey;
    private final boolean mDefault;
    private final int mFoldText, mUnfoldText;
    private final Runnable mLayout;
    final ImageView mark;
    private boolean mRolled = false;
    private float mRoll = 0;
    private ValueAnimator mAnimator = null;

    /** @param relayout the bar puts its lines anew, for the fold and for each step of the rolling */
    SkFold(Context c, String key, boolean unfolded, int foldText, int unfoldText, Runnable refold, Runnable relayout) {
        mKey = key;
        mDefault = unfolded;
        mFoldText = foldText;
        mUnfoldText = unfoldText;
        mLayout = relayout;
        mark = new ImageView(c);
        mark.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        final int pad = SkUi.dp(c, 7);
        mark.setPadding(pad, pad, pad, pad);
        mark.setOnClickListener(v -> {
            if (isUnfolded() && mRolled)
                roll(false, true);
            else {
                ru.yanus171.feedexfork.utils.PrefUtils.putBoolean(mKey, !isUnfolded());
                stop();
                mRolled = false;
                mRoll = 0;
                refold.run();
                show(true);
            }
        });
        show(false);
    }

    boolean isUnfolded() { return ru.yanus171.feedexfork.utils.PrefUtils.getBoolean(mKey, mDefault); }

    void show(boolean turning) {
        final boolean open = isUnfolded() && !mRolled;
        mark.setImageDrawable(SkUi.icon(mark.getContext(), R.drawable.ic_sk_fold, SkRoles.get(SkRole.TAB_LABEL)));
        mark.setContentDescription(mark.getContext().getString(open ? mFoldText : mUnfoldText));
        final float to = open ? 180 : 0;
        mark.animate().cancel();
        if (turning)
            mark.animate().rotation(to).setDuration(160);
        else
            mark.setRotation(to);
    }

    void roll(boolean rolled, boolean moving) {
        if (mRolled == rolled)
            return;
        mRolled = rolled;
        stop();
        final float to = rolled ? 1 : 0;
        if (moving && isUnfolded()) {
            mAnimator = ValueAnimator.ofFloat(mRoll, to).setDuration(160);
            mAnimator.addUpdateListener(a -> {
                mRoll = (float) a.getAnimatedValue();
                mLayout.run();
            });
            mAnimator.start();
        } else {
            mRoll = to;
            mLayout.run();
        }
        show(moving);
    }

    private void stop() {
        if (mAnimator != null)
            mAnimator.cancel();
        mAnimator = null;
    }

    /** 0: all lines, 1: one. */
    float at() { return isUnfolded() ? mRoll : 0; }

    /** The height now, of a bar that is this high with all its lines. */
    int height(int full, int one) { return full <= one ? full : Math.round(full - at() * (full - one)); }
}
