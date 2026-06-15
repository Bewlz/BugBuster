package com.bugbuster.app;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

public class ResultsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_results);

        int     score         = getIntent().getIntExtra("score", 0);
        int     xp            = getIntent().getIntExtra("xp", 0);
        int     accuracy      = getIntent().getIntExtra("accuracy", 0);
        boolean levelComplete = getIntent().getBooleanExtra("level_complete", false);
        int     language      = getIntent().getIntExtra("language", 0);
        int     difficulty    = getIntent().getIntExtra("difficulty", 0);

        // Save high score
        saveHighScore(score, language, difficulty);

        // Update XP
        addXp(xp);

        // Bind UI
        TextView titleText    = findViewById(R.id.text_result_title);
        TextView scoreText    = findViewById(R.id.text_final_score);
        TextView xpText       = findViewById(R.id.text_xp_earned);
        TextView accuracyText = findViewById(R.id.text_accuracy);
        Button   replayBtn    = findViewById(R.id.btn_replay);
        Button   homeBtn      = findViewById(R.id.btn_home);

        titleText.setText(levelComplete ? "🎉 Boss Defeated!" : "💀 Game Over");
        scoreText.setText("Score: " + score);
        xpText.setText("+" + xp + " XP earned");
        accuracyText.setText("Accuracy: " + accuracy + "%");

        replayBtn.setOnClickListener(v -> {
            Intent intent = new Intent(this, GameActivity.class);
            intent.putExtra("language",   language);
            intent.putExtra("difficulty", difficulty);
            startActivity(intent);
            finish();
        });

        homeBtn.setOnClickListener(v -> {
            startActivity(new Intent(this, MainActivity.class));
            finish();
        });
    }

    private void saveHighScore(int score, int language, int difficulty) {
        SharedPreferences prefs = getSharedPreferences("bugbuster", MODE_PRIVATE);
        String key = "highscore_" + language + "_" + difficulty;
        int current = prefs.getInt(key, 0);
        if (score > current) {
            prefs.edit().putInt(key, score).apply();
        }
    }

    private void addXp(int xp) {
        SharedPreferences prefs = getSharedPreferences("bugbuster", MODE_PRIVATE);
        int total = prefs.getInt("total_xp", 0) + xp;
        prefs.edit().putInt("total_xp", total).apply();
    }
}
