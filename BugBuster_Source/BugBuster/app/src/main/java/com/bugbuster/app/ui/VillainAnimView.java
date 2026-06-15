package com.bugbuster.app.ui;

import android.content.Context;
import android.graphics.Color;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

public class VillainAnimView extends LinearLayout {

    private TextView    mVillainEmoji;
    private ProgressBar mHpBar;
    private int         mVillainHpMax = 100;

    public VillainAnimView(Context context) {
        super(context);
        init();
    }

    public VillainAnimView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        setOrientation(VERTICAL);
        setGravity(Gravity.CENTER);

        mVillainEmoji = new TextView(getContext());
        mVillainEmoji.setText("🦹");
        mVillainEmoji.setTextSize(64f);
        mVillainEmoji.setGravity(Gravity.CENTER);
        addView(mVillainEmoji);

        mHpBar = new ProgressBar(getContext(), null,
                android.R.attr.progressBarStyleHorizontal);
        mHpBar.setMax(100);
        mHpBar.setProgress(100);
        mHpBar.getProgressDrawable().setColorFilter(
                Color.parseColor("#C0392B"),
                android.graphics.PorterDuff.Mode.SRC_IN);

        LayoutParams params = new LayoutParams(
                LayoutParams.MATCH_PARENT, 20);
        params.setMargins(0, 8, 0, 0);
        mHpBar.setLayoutParams(params);
        addView(mHpBar);
    }

    public void setVillainHp(int hp, int maxHp) {
        mVillainHpMax = maxHp;
        mHpBar.setMax(maxHp);
        mHpBar.setProgress(Math.max(0, hp));
        if (hp <= 0) mVillainEmoji.setText("💀");
    }

    public int getVillainHpMax() {
        return mVillainHpMax;
    }

    /** Flash the villain when hit */
    public void playDamageAnimation() {
        AlphaAnimation flash = new AlphaAnimation(1f, 0.1f);
        flash.setDuration(120);
        flash.setRepeatCount(3);
        flash.setRepeatMode(Animation.REVERSE);
        mVillainEmoji.startAnimation(flash);
    }
}
