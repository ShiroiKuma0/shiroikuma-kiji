package ru.yanus171.feedexfork.sk;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * 白い熊: the text column of a settings row. When the row carries an explanation, a 2 dp rule in
 * the dim gold runs down its left edge, about 10 dp before the text (black-yellow-theme "Settings
 * rows with explanations"). Whether there is an explanation is read when the row is drawn, because
 * the list rebinds a recycled row without telling it.
 */
public class SkRuleLayout extends LinearLayout {
    private final Paint mRule = new Paint();
    private final int mRuleWidth, mGap;

    public SkRuleLayout(Context context, AttributeSet attrs) {
        super(context, attrs);
        setWillNotDraw(false);
        mRuleWidth = SkUi.dp(context, 2);
        mGap = SkUi.dp(context, 10);
        setPadding(mRuleWidth + mGap, 0, 0, 0);
    }

    private boolean explained() {
        final View s = findViewById(android.R.id.summary);
        return s instanceof TextView && s.getVisibility() == VISIBLE && ((TextView) s).length() > 0;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (!explained())
            return;
        mRule.setColor(SkRoles.get(SkRole.DIM));
        canvas.drawRect(0, 0, mRuleWidth, getHeight(), mRule);
    }
}
