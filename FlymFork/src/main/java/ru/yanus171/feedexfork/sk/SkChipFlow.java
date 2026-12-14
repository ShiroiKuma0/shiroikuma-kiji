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

    public void setOnReorder(OnReorder l) { mOnReorder = l; }

    /** Starts dragging a chip of this flow; its tag is the section id. */
    public void startChipDrag(View chip) {
        mDragged = chip;
        chip.startDragAndDrop(null, new View.DragShadowBuilder(chip), chip, 0);
        chip.setAlpha(0.3f);
    }

    private boolean onDrag(DragEvent e) {
        if (mDragged == null)
            return false;
        switch (e.getAction()) {
            case DragEvent.ACTION_DRAG_STARTED:
                return true;
            case DragEvent.ACTION_DRAG_LOCATION: {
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
                mDragged.setAlpha(1f);
                mDragged = null;
                if (mOnReorder != null) {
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
        int x = 0, y = 0, rowHeight = 0;
        for (int i = 0; i < getChildCount(); i++) {
            final View c = getChildAt(i);
            if (c.getVisibility() == GONE)
                continue;
            c.measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.AT_MOST), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
            if (x > 0 && x + c.getMeasuredWidth() > width) {
                x = 0;
                y += rowHeight + mGapY;
                rowHeight = 0;
            }
            x += c.getMeasuredWidth() + mGapX;
            rowHeight = Math.max(rowHeight, c.getMeasuredHeight());
        }
        setMeasuredDimension(MeasureSpec.getSize(widthSpec), y + rowHeight + getPaddingTop() + getPaddingBottom());
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        final int width = r - l - getPaddingLeft() - getPaddingRight();
        int x = 0, y = 0, rowHeight = 0;
        for (int i = 0; i < getChildCount(); i++) {
            final View c = getChildAt(i);
            if (c.getVisibility() == GONE)
                continue;
            if (x > 0 && x + c.getMeasuredWidth() > width) {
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
