package com.bugbuster.app.ui;

import android.content.Context;
import android.util.AttributeSet;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

public class HealthBarView extends LinearLayout {

    private final TextView[] mHearts = new TextView[3];

    public HealthBarView(Context context) {
        super(context);
        init();
    }

    public HealthBarView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        for (int i = 0; i < 3; i++) {
            mHearts[i] = new TextView(getContext());
            mHearts[i].setText("❤️");
            mHearts[i].setTextSize(24f);
            mHearts[i].setPadding(4, 0, 4, 0);
            addView(mHearts[i]);
        }
    }

    /** Call with the number of lives remaining after losing one */
    public void loseLife(int livesRemaining) {
        for (int i = 0; i < 3; i++) {
            mHearts[i].setText(i < livesRemaining ? "❤️" : "🖤");
        }
    }
}
