package ru.yanus171.feedexfork.sk;

import android.content.ContentResolver;
import android.content.Context;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * 白い熊: the edge gestures of 自由作業盤 lie as invisible strips over the outer 12 dp of the screen and
 * would take every touch on the grip. This tells it where the grip is, and it leaves that piece free.
 * A sideways swipe that starts on the grip is handed back to it, so no such gesture is lost.
 *
 * content://shiroikuma.jiyusagyoban.automation
 *   edge_gap   { edge: "right", left, top, right, bottom: screen pixels }; without the four: none
 *              answers strip_px, the width of its strip there, 0 when it has none
 *   edge_swipe { edge: "right", direction: "left", y: screen pixels, where the finger came down }
 */
final class SkEdgeGap {
    private static final Uri DOOR = Uri.parse("content://shiroikuma.jiyusagyoban.automation");
    private static final int REST = 120, TURNED = 900;
    // One thread: the calls arrive in the order they were made, and never hold up the screen.
    private static final ThreadPoolExecutor LINE = new ThreadPoolExecutor(1, 1, 5, TimeUnit.SECONDS, new LinkedBlockingQueue<>());
    static { LINE.allowCoreThreadTimeOut(true); }
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static SkEdgeGap sOwner; // whose grip was announced last: a screen that leaves late takes back only its own

    private final View mBar;
    private final Rect mWanted = new Rect(), mTold = new Rect();
    private final int[] mAt = new int[2];
    private final Runnable mTell = this::tell;
    private final Runnable mAgain = () -> { mTold.setEmpty(); tell(); };
    private boolean mFront, mRefused;
    private int mStrip = 0;

    SkEdgeGap(View bar) { mBar = bar; }

    /** Where the grip is now, in the bar's own coordinates; an empty one when there is none. Told once it rests. */
    void at(int left, int top, int right, int bottom) {
        mBar.getLocationOnScreen(mAt);
        final boolean none = right <= left || bottom <= top;
        final int l = none ? 0 : left + mAt[0], t = none ? 0 : top + mAt[1], r = none ? 0 : right + mAt[0], b = none ? 0 : bottom + mAt[1];
        if (mWanted.left == l && mWanted.top == t && mWanted.right == r && mWanted.bottom == b)
            return;
        mWanted.set(l, t, r, b);
        later();
    }

    private void later() {
        mBar.removeCallbacks(mTell);
        mBar.postDelayed(mTell, REST);
    }

    /** The window of the bar came to the front or left it. */
    void front(boolean front) {
        mFront = front;
        mRefused = false;
        mBar.removeCallbacks(mTell);
        mBar.removeCallbacks(mAgain);
        if (front)
            later();
        else {
            mTold.setEmpty();
            mStrip = 0;
            if (sOwner == this) {
                sOwner = null;
                call(mBar.getContext(), "edge_gap", edge(), null);
            }
        }
    }

    /** Folded or turned: 自由作業盤 forgets every gap then, perhaps only after this one was told. */
    void turned() {
        mTold.setEmpty();
        later();
        mBar.removeCallbacks(mAgain);
        mBar.postDelayed(mAgain, TURNED);
    }

    /** Whether a touch that far from the right edge would have been a gesture of 自由作業盤. */
    boolean wasItsOwn(float fromEdge) { return fromEdge <= mStrip; }

    void swipedLeft(float y) {
        mBar.getLocationOnScreen(mAt);
        final Bundle b = edge();
        b.putString("direction", "left");
        b.putInt("y", Math.round(y) + mAt[1]);
        call(mBar.getContext(), "edge_swipe", b, null);
    }

    private void tell() {
        if (!mFront || mRefused || mWanted.equals(mTold))
            return;
        mTold.set(mWanted);
        sOwner = this;
        final Bundle b = edge();
        if (!mWanted.isEmpty()) {
            b.putInt("left", mWanted.left);
            b.putInt("top", mWanted.top);
            b.putInt("right", mWanted.right);
            b.putInt("bottom", mWanted.bottom);
        }
        call(mBar.getContext(), "edge_gap", b, this);
    }

    private static Bundle edge() {
        final Bundle b = new Bundle();
        b.putString("edge", "right");
        return b;
    }

    private static void call(Context c, String method, Bundle extras, SkEdgeGap asker) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.HONEYCOMB)
            return;
        final ContentResolver door = c.getApplicationContext().getContentResolver();
        LINE.execute(() -> {
            Bundle answer = null;
            try {
                answer = door.call(DOOR, method, null, extras);
            } catch (Exception ignored) {
                // Not installed, or a version without this door: the bar works without it.
            }
            if (asker == null)
                return;
            final int strip = answer == null ? -1 : answer.getInt("strip_px", -1);
            MAIN.post(() -> {
                if (!asker.mFront)
                    return;
                asker.mRefused = strip < 0; // not asked again until the screen comes to the front anew
                asker.mStrip = Math.max(0, strip);
            });
        });
    }
}
