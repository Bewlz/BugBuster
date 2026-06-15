package com.bugbuster.app;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.RadioGroup;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.bugbuster.app.bridge.BugBusterBridge;

public class MainActivity extends AppCompatActivity {

    private int mSelectedLanguage   = BugBusterBridge.LANG_PYTHON;
    private int mSelectedDifficulty = BugBusterBridge.DIFF_EASY;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        setupLanguageSelector();
        setupDifficultySelector();
        setupPlayButton();
        setupStoreButton();
    }

    private void setupLanguageSelector() {
        RadioGroup langGroup = findViewById(R.id.radio_language);
        langGroup.setOnCheckedChangeListener((group, checkedId) -> {
            if      (checkedId == R.id.radio_python) mSelectedLanguage = BugBusterBridge.LANG_PYTHON;
            else if (checkedId == R.id.radio_js)     mSelectedLanguage = BugBusterBridge.LANG_JAVASCRIPT;
            else if (checkedId == R.id.radio_html)   mSelectedLanguage = BugBusterBridge.LANG_HTML;
        });
    }

    private void setupDifficultySelector() {
        RadioGroup diffGroup = findViewById(R.id.radio_difficulty);
        diffGroup.setOnCheckedChangeListener((group, checkedId) -> {
            if      (checkedId == R.id.radio_easy)   mSelectedDifficulty = BugBusterBridge.DIFF_EASY;
            else if (checkedId == R.id.radio_medium) mSelectedDifficulty = BugBusterBridge.DIFF_MEDIUM;
            else if (checkedId == R.id.radio_hard)   mSelectedDifficulty = BugBusterBridge.DIFF_HARD;
        });
    }

    private void setupPlayButton() {
        Button playBtn = findViewById(R.id.btn_play);
        playBtn.setOnClickListener(v -> {
            Intent intent = new Intent(this, GameActivity.class);
            intent.putExtra("language",   mSelectedLanguage);
            intent.putExtra("difficulty", mSelectedDifficulty);
            startActivity(intent);
        });
    }

    private void setupStoreButton() {
        Button storeBtn = findViewById(R.id.btn_store);
        storeBtn.setOnClickListener(v ->
            startActivity(new Intent(this, StoreActivity.class))
        );
    }
}
