package ru.yanus171.feedexfork.sk;

import android.content.Context;
import android.view.DragEvent;
import android.view.View;
import android.view.ViewGroup;

import java.util.ArrayList;
import java.util.List;

/**
 * 白い熊: the chip index of the UI page — a wrapping grid of chips, each exactly as wide as its
 * content. A long-press lifts a chip into a drag; the chips reorder live under the finger, and the
 * new order is handed over on drop (black-yellow-theme: "the chips must move live").
 */
public class SkChipFlow extends ViewGroup {
    public interface OnReorder { void onReordered(List<String> ids); }

    private final int mGapX, mGapY;
    private OnReorder mOnReorder;
    private View mDragged;

    public SkChipFlow(Context context) {
        super(context);
        mGapX = SkUi.dp(context, 6);
        mGapY = SkUi.dp(context, 6);
        setOnDragListener((v, e) -> onDrag(e));
    }

    /** A chip held and let go without moving it. */
    public interface OnHeld { void onHeld(View chip); }
    private OnHeld mOnHeld;
    private boolean mOneLine, mMoved;
    private float mStartX = -1, mStartY;
    public void setOnHeld(OnHeld l) { mOnHeld = l; }
    /** All chips on one line, for a row that scrolls sideways. */
    public void setOneLine(boolean oneLine) { mOneLine = oneLine; }
    private int mIndent = 0;
    /** Room before the first chip, on the first line only. */
    void setIndent(int indent) {
        if (mIndent == indent)
            return;
        mIndent = indent;
        requestLayout();
    }
    public boolean isDragging() { return mDragged != null; }

    public void setOnReorder(OnReorder l) { mOnReorder = l; }

    /** Starts dragging a chip of this flow; its tag is the section id. */
    public void startChipDrag(View chip) {
        mMoved = false;
        mStartX = -1;
        if (!chip.startDragAndDrop(null, new View.DragShadowBuilder(chip), chip, 0))
            return;
        mDragged = chip;
        chip.setAlpha(0.3f);
    }

    private boolean onDrag(DragEvent e) {
        if (e.getAction() == DragEvent.ACTION_DRAG_STARTED)
            return e.getLocalState() instanceof View && ((View) e.getLocalState()).getParent() == this;
        if (mDragged == null)
            return false;
        switch (e.getAction()) {
            case DragEvent.ACTION_DRAG_LOCATION: {
                if (mStartX < 0) {
                    mStartX = e.getX();
                    mStartY = e.getY();
                }
                if (Math.hypot(e.getX() - mStartX, e.getY() - mStartY) > SkUi.dp(getContext(), 10))
                    mMoved = true;
                if (!mMoved)
                    return true;
                if (mOneLine && getParent() instanceof android.widget.HorizontalScrollView) {
                    final android.widget.HorizontalScrollView s = (android.widget.HorizontalScrollView) getParent();
                    final float at = e.getX() - s.getScrollX();
                    final int zone = SkUi.dp(getContext(), 48);
                    if (at < zone)
                        s.smoothScrollBy(-zone, 0);
                    else if (at > s.getWidth() - zone)
                        s.smoothScrollBy(zone, 0);
                }
                final int target = slotAt(e.getX(), e.getY());
                final int from = indexOfChild(mDragged);
                if (target >= 0 && from >= 0 && target != from) {
                    // Moving the chip in the tree does not cancel the drag: the shadow drives it.
                    removeView(mDragged);
                    addView(mDragged, Math.min(target, getChildCount()));
                }
                return true;
            }
            case DragEvent.ACTION_DROP:
                return true;
            case DragEvent.ACTION_DRAG_ENDED: {
                final View chip = mDragged;
                mDragged.setAlpha(1f);
                mDragged = null;
                if (!mMoved && mOnHeld != null)
                    mOnHeld.onHeld(chip);
                else if (mMoved && mOnReorder != null) {
                    final List<String> ids = new ArrayList<>();
                    for (int i = 0; i < getChildCount(); i++)
                        if (getChildAt(i).getTag() instanceof String)
                            ids.add((String) getChildAt(i).getTag());
                    mOnReorder.onReordered(ids);
                }
                return true;
            }
            default:
                return true;
        }
    }

    // The slot under the finger: the chip whose box holds the point; before or after it by which
    // half the point is in.
    private int slotAt(float x, float y) {
        for (int i = 0; i < getChildCount(); i++) {
            final View c = getChildAt(i);
            if (c == mDragged)
                continue;
            if (x >= c.getLeft() - mGapX / 2f && x <= c.getRight() + mGapX / 2f
                    && y >= c.getTop() - mGapY / 2f && y <= c.getBottom() + mGapY / 2f) {
                final int from = indexOfChild(mDragged);
                final boolean after = x > (c.getLeft() + c.getRight()) / 2f;
                int slot = after ? i + 1 : i;
                if (from < slot)
                    slot--;
                return slot;
            }
        }
        return -1;
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        final int width = MeasureSpec.getSize(widthSpec) - getPaddingLeft() - getPaddingRight();
        int x = mIndent, y = 0, rowHeight = 0;
        for (int i = 0; i < getChildCount(); i++) {
            final View c = getChildAt(i);
            if (c.getVisibility() == GONE)
                continue;
            c.measure(mOneLine ? MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED) : MeasureSpec.makeMeasureSpec(Math.max(0, width - mIndent), MeasureSpec.AT_MOST), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
            if (!mOneLine && x > (y == 0 ? mIndent : 0) && x + c.getMeasuredWidth() > width) {
                x = 0;
                y += rowHeight + mGapY;
                rowHeight = 0;
            }
            x += c.getMeasuredWidth() + mGapX;
            rowHeight = Math.max(rowHeight, c.getMeasuredHeight());
        }
        setMeasuredDimension(mOneLine ? Math.max(0, x - mGapX) + getPaddingLeft() + getPaddingRight() : MeasureSpec.getSize(widthSpec), y + rowHeight + getPaddingTop() + getPaddingBottom());
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        final int width = r - l - getPaddingLeft() - getPaddingRight();
        int x = mIndent, y = 0, rowHeight = 0;
        for (int i = 0; i < getChildCount(); i++) {
            final View c = getChildAt(i);
            if (c.getVisibility() == GONE)
                continue;
            if (!mOneLine && x > (y == 0 ? mIndent : 0) && x + c.getMeasuredWidth() > width) {
                x = 0;
                y += rowHeight + mGapY;
                rowHeight = 0;
            }
            c.layout(getPaddingLeft() + x, getPaddingTop() + y,
                    getPaddingLeft() + x + c.getMeasuredWidth(), getPaddingTop() + y + c.getMeasuredHeight());
            x += c.getMeasuredWidth() + mGapX;
            rowHeight = Math.max(rowHeight, c.getMeasuredHeight());
        }
    }
}
