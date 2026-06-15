package com.bugbuster.app.ui;

import android.content.Context;
import android.graphics.Color;
import android.util.AttributeSet;
import android.widget.ProgressBar;

public class TimerBarView extends ProgressBar {

    private int mMax = 30;

    public TimerBarView(Context context) {
        super(context, null, android.R.attr.progressBarStyleHorizontal);
    }

    public TimerBarView(Context context, AttributeSet attrs) {
        super(context, attrs, android.R.attr.progressBarStyleHorizontal);
    }

    @Override
    public void setMax(int max) {
        mMax = max;
        super.setMax(max);
    }

    @Override
    public void setProgress(int value) {
        super.setProgress(value);
        float ratio = (mMax > 0) ? (float) value / mMax : 1f;
        if (ratio < 0.33f) {
            getProgressDrawable().setColorFilter(
                Color.parseColor("#E05C1A"),
                android.graphics.PorterDuff.Mode.SRC_IN);
        } else {
            getProgressDrawable().setColorFilter(
                Color.parseColor("#1A3C6E"),
                android.graphics.PorterDuff.Mode.SRC_IN);
        }
    }
}
