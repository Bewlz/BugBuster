package com.bugbuster.app.ui;

import android.animation.ObjectAnimator;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.animation.CycleInterpolator;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

/**
 * Displays code lines in a monospace font.
 * Each line is selectable; tapping a line highlights it as the player's answer.
 */
public class CodeDisplayView extends LinearLayout {

    private final List<TextView> mLineViews = new ArrayList<>();
    private int mSelectedLine = -1;

    private static final int COLOR_NORMAL   = Color.parseColor("#1C1C1C");
    private static final int COLOR_SELECTED = Color.parseColor("#E05C1A");
    private static final int COLOR_LINE_NUM = Color.parseColor("#AAAAAA");
    private static final int COLOR_BG       = Color.parseColor("#F4F6F9");
    private static final int COLOR_SEL_BG   = Color.parseColor("#FFF0E8");

    public CodeDisplayView(Context context) {
        super(context); init();
    }

    public CodeDisplayView(Context context, AttributeSet attrs) {
        super(context, attrs); init();
    }

    private void init() {
        setOrientation(VERTICAL);
        setBackgroundColor(COLOR_BG);
        setPadding(8, 8, 8, 8);
    }

    /** Set the code snippet to display. Lines separated by \n */
    public void setCode(String code) {
        removeAllViews();
        mLineViews.clear();
        mSelectedLine = -1;

        String[] lines = code.split("\\n", -1);
        for (int i = 0; i < lines.length; i++) {
            final int lineIndex = i;
            LinearLayout row = new LinearLayout(getContext());
            row.setOrientation(HORIZONTAL);
            row.setPadding(4, 6, 4, 6);

            // Line number
            TextView numView = new TextView(getContext());
            numView.setText(String.format("%2d ", i + 1));
            numView.setTypeface(Typeface.MONOSPACE);
            numView.setTextColor(COLOR_LINE_NUM);
            numView.setTextSize(13f);
            numView.setGravity(Gravity.END);
            row.addView(numView);

            // Code text
            TextView codeView = new TextView(getContext());
            codeView.setText(lines[i]);
            codeView.setTypeface(Typeface.MONOSPACE);
            codeView.setTextColor(COLOR_NORMAL);
            codeView.setTextSize(13f);
            codeView.setPadding(8, 0, 0, 0);
            row.addView(codeView);

            row.setOnClickListener(v -> selectLine(lineIndex));
            mLineViews.add(codeView);
            addView(row);
        }
    }

    private void selectLine(int index) {
        // Deselect previous
        if (mSelectedLine >= 0 && mSelectedLine < mLineViews.size()) {
            mLineViews.get(mSelectedLine).setTextColor(COLOR_NORMAL);
            ((LinearLayout) mLineViews.get(mSelectedLine).getParent())
                .setBackgroundColor(Color.TRANSPARENT);
        }

        mSelectedLine = index;
        mLineViews.get(index).setTextColor(COLOR_SELECTED);
        ((LinearLayout) mLineViews.get(index).getParent())
            .setBackgroundColor(COLOR_SEL_BG);
    }

    public int getSelectedLine() {
        return mSelectedLine;
    }

    /** Shake animation — used when player answers wrong */
    public void shakeAnimation() {
        ObjectAnimator shaker = ObjectAnimator.ofFloat(this, "translationX",
                0f, 18f, -18f, 14f, -14f, 8f, -8f, 0f);
        shaker.setDuration(500);
        shaker.setInterpolator(new CycleInterpolator(1f));
        shaker.start();
    }
}
