package com.bugbuster.app;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Toast;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.bugbuster.app.bridge.BugBusterBridge;
import com.bugbuster.app.ui.CodeDisplayView;
import com.bugbuster.app.ui.VillainAnimView;
import com.bugbuster.app.ui.HealthBarView;
import com.bugbuster.app.ui.TimerBarView;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class GameActivity extends AppCompatActivity {

    private static final String TAG = "BugBuster";

    // ── Engine bridge ─────────────────────────────────────────────────────────
    private BugBusterBridge mBridge;

    // ── Timer ─────────────────────────────────────────────────────────────────
    private Handler  mTimerHandler;
    private Runnable mTimerRunnable;
    private int      mTimerMax;
    private boolean  mAnswerLocked = false;

    // ── UI ────────────────────────────────────────────────────────────────────
    private CodeDisplayView mCodeView;
    private VillainAnimView mVillainView;
    private HealthBarView   mHealthBar;
    private TimerBarView    mTimerBar;
    private TextView        mScoreText;
    private TextView        mStreakText;
    private LinearLayout    mAnswerContainer;
    private TextView        mExplanationText;

    // ── Current challenge state ───────────────────────────────────────────────
    private JSONObject mCurrentChallenge;

    // ─────────────────────────────────────────────────────────────────────────

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_game);

        bindViews();
        initEngine();
        loadChallenge();
        startTimer();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopTimer();
    }

    // ── Initialization ────────────────────────────────────────────────────────

    private void bindViews() {
        mCodeView        = findViewById(R.id.code_display);
        mVillainView     = findViewById(R.id.villain_view);
        mHealthBar       = findViewById(R.id.health_bar);
        mTimerBar        = findViewById(R.id.timer_bar);
        mScoreText       = findViewById(R.id.text_score);
        mStreakText      = findViewById(R.id.text_streak);
        mAnswerContainer = findViewById(R.id.answer_container);
        mExplanationText = findViewById(R.id.text_explanation);
    }

    private void initEngine() {
        mBridge = new BugBusterBridge();

        String json = loadChallengesJson();
        if (json == null || json.isEmpty()) {
            Log.e(TAG, "challenges.json failed to load!");
            Toast.makeText(this, "Error loading challenges", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        Log.d(TAG, "challenges.json loaded, length=" + json.length());
        mBridge.nativeInit(json);

        int lang = getIntent().getIntExtra("language",   BugBusterBridge.LANG_PYTHON);
        int diff = getIntent().getIntExtra("difficulty", BugBusterBridge.DIFF_EASY);
        boolean premium = getSharedPreferences("bugbuster", MODE_PRIVATE)
                .getBoolean("premium_unlocked", false);

        Log.d(TAG, "Starting session: lang=" + lang + " diff=" + diff);
        mBridge.nativeStartSession(lang, diff, premium);
        mTimerMax = mBridge.nativeGetTimerMax();
        Log.d(TAG, "TimerMax=" + mTimerMax);
    }

    private String loadChallengesJson() {
        try {
            InputStream is = getAssets().open("challenges.json");
            byte[] buffer = new byte[is.available()];
            is.read(buffer);
            is.close();
            String json = new String(buffer, StandardCharsets.UTF_8);
            Log.d(TAG, "Loaded challenges.json successfully");
            return json;
        } catch (Exception e) {
            Log.e(TAG, "Failed to load challenges.json: " + e.getMessage());
            return null;
        }
    }

    // ── Challenge Loading ─────────────────────────────────────────────────────

    private void loadChallenge() {
        mAnswerLocked = false;
        mExplanationText.setVisibility(View.GONE);
        mAnswerContainer.removeAllViews();

        try {
            String challengeJson = mBridge.nativeGetChallenge();
            Log.d(TAG, "Raw challenge JSON: " + challengeJson);

            if (challengeJson == null || challengeJson.equals("{}") || challengeJson.isEmpty()) {
                Log.e(TAG, "Got empty challenge JSON from engine!");
                Toast.makeText(this, "No challenges available for this selection", Toast.LENGTH_LONG).show();
                finish();
                return;
            }

            mCurrentChallenge = new JSONObject(challengeJson);

            // Validate required fields exist
            if (!mCurrentChallenge.has("buggy_code")) {
                Log.e(TAG, "Challenge missing buggy_code field: " + challengeJson);
                Toast.makeText(this, "Challenge data error", Toast.LENGTH_SHORT).show();
                finish();
                return;
            }

            // Display the buggy code
            String code = mCurrentChallenge.getString("buggy_code");
            Log.d(TAG, "Setting code: " + code);
            mCodeView.setCode(code);

            // Build answer buttons
            buildAnswerButtons();

            // Reset timer bar
            mTimerBar.setMax(mTimerMax);
            mTimerBar.setProgress(mTimerMax);

        } catch (Exception e) {
            Log.e(TAG, "loadChallenge failed: " + e.getMessage(), e);
            Toast.makeText(this, "Error loading challenge: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }

    private void buildAnswerButtons() {
        mAnswerContainer.removeAllViews();

        try {
            if (mCurrentChallenge == null) {
                Log.e(TAG, "buildAnswerButtons: mCurrentChallenge is null!");
                return;
            }

            // ── Pull fields with fallback logging ────────────────────────────
            String correctFix = mCurrentChallenge.optString("correct_fix", "");
            int    bugLine    = mCurrentChallenge.optInt("bug_line", 0);

            if (correctFix.isEmpty()) {
                Log.e(TAG, "correct_fix is empty! Full JSON: " + mCurrentChallenge.toString());
                return;
            }

            // Build list of all options
            List<String> options = new ArrayList<>();
            options.add(correctFix);

            // Safely read wrong_options array
            if (mCurrentChallenge.has("wrong_options")) {
                JSONArray wrongOptions = mCurrentChallenge.getJSONArray("wrong_options");
                Log.d(TAG, "wrong_options count: " + wrongOptions.length());
                for (int i = 0; i < wrongOptions.length(); i++) {
                    String opt = wrongOptions.optString(i, "");
                    if (!opt.isEmpty()) {
                        options.add(opt);
                    }
                }
            } else {
                Log.e(TAG, "No wrong_options field in challenge JSON!");
            }

            Log.d(TAG, "Total options before shuffle: " + options.size());

            if (options.size() < 2) {
                Log.e(TAG, "Not enough options to build buttons! options=" + options);
                Toast.makeText(this, "Challenge data incomplete", Toast.LENGTH_SHORT).show();
                return;
            }

            // Shuffle so correct answer isn't always first
            Collections.shuffle(options);

            // Create a button for each option
            for (String option : options) {
                Button btn = new Button(this);
                btn.setText(option);
                btn.setTextColor(getColor(R.color.text_primary));
                btn.setPadding(24, 16, 24, 16);
                btn.setAllCaps(false);

                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
                params.setMargins(0, 8, 0, 8);
                btn.setLayoutParams(params);

                // Try to set the custom drawable, fall back to default if missing
                try {
                    btn.setBackgroundResource(R.drawable.btn_answer);
                } catch (Exception e) {
                    Log.w(TAG, "btn_answer drawable not found, using default");
                }

                final String finalOption  = option;
                final int    finalBugLine = bugLine;
                btn.setOnClickListener(v -> onAnswerSelected(finalBugLine, finalOption));
                mAnswerContainer.addView(btn);
            }

            Log.d(TAG, "Built " + options.size() + " answer buttons successfully");

        } catch (Exception e) {
            Log.e(TAG, "buildAnswerButtons failed: " + e.getMessage(), e);
            Toast.makeText(this, "Error building answer options: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }

    // ── Answer Handling ───────────────────────────────────────────────────────

    private void onAnswerSelected(int lineIndex, String fixText) {
        if (mAnswerLocked) return;
        mAnswerLocked = true;
        stopTimer();

        try {
            Log.d(TAG, "Answer submitted: line=" + lineIndex + " fix=" + fixText);
            String resultJson = mBridge.nativeSubmitAnswer(lineIndex, fixText);
            Log.d(TAG, "Result JSON: " + resultJson);

            JSONObject result = new JSONObject(resultJson);

            boolean correct       = result.optBoolean("correct", false);
            boolean gameOver      = result.optBoolean("game_over", false);
            boolean levelComplete = result.optBoolean("level_complete", false);
            int     livesLeft     = result.optInt("lives_remaining", 3);
            int     scoreDelta    = result.optInt("score_delta", 0);
            String  explanation   = result.optString("explanation", "");

            if (correct) {
                mVillainView.playDamageAnimation();
                int villainHp    = result.optInt("villain_hp_remaining", 0);
                int villainHpMax = mVillainView.getVillainHpMax();
                mVillainView.setVillainHp(villainHp, villainHpMax);
                showToast("Nice! +" + scoreDelta + " pts 🎯");
            } else {
                mCodeView.shakeAnimation();
                mHealthBar.loseLife(livesLeft);
                showToast("Wrong! -1 life 💔");
            }

            updateScoreDisplay();

            if (!explanation.isEmpty()) {
                mExplanationText.setText(explanation);
                mExplanationText.setVisibility(View.VISIBLE);
            }

            mCodeView.postDelayed(() -> {
                if (levelComplete) {
                    navigateToResults(true);
                } else if (gameOver) {
                    navigateToResults(false);
                } else {
                    loadChallenge();
                    startTimer();
                }
            }, 2200);

        } catch (Exception e) {
            Log.e(TAG, "onAnswerSelected failed: " + e.getMessage(), e);
        }
    }

    // ── Timer ─────────────────────────────────────────────────────────────────

    private void startTimer() {
        mTimerHandler  = new Handler(Looper.getMainLooper());
        mTimerRunnable = new Runnable() {
            @Override
            public void run() {
                int secondsLeft = mBridge.nativeTick();
                mTimerBar.setProgress(secondsLeft);

                if (secondsLeft <= 0) {
                    handleTimeExpired();
                    return;
                }
                mTimerHandler.postDelayed(this, 1000);
            }
        };
        mTimerHandler.postDelayed(mTimerRunnable, 1000);
    }

    private void stopTimer() {
        if (mTimerHandler != null) {
            mTimerHandler.removeCallbacks(mTimerRunnable);
        }
    }

    private void handleTimeExpired() {
        if (mAnswerLocked) return;
        mAnswerLocked = true;

        try {
            String resultJson = mBridge.nativeTimeExpired();
            JSONObject result = new JSONObject(resultJson);
            boolean gameOver = result.optBoolean("game_over", false);
            int livesLeft    = result.optInt("lives_remaining", 0);

            mCodeView.shakeAnimation();
            mHealthBar.loseLife(livesLeft);
            showToast("Time's up! ⏰ -1 life");
            updateScoreDisplay();

            mCodeView.postDelayed(() -> {
                if (gameOver) navigateToResults(false);
                else {
                    loadChallenge();
                    startTimer();
                }
            }, 1500);

        } catch (Exception e) {
            Log.e(TAG, "handleTimeExpired failed: " + e.getMessage(), e);
        }
    }

    // ── UI Helpers ────────────────────────────────────────────────────────────

    private void updateScoreDisplay() {
        try {
            JSONObject state = new JSONObject(mBridge.nativeGetPlayerState());
            mScoreText.setText("Score: " + state.optInt("score", 0));
            int streak = state.optInt("streak", 0);
            mStreakText.setText(streak > 1 ? "🔥 " + streak + "x streak!" : "");
        } catch (Exception e) {
            Log.e(TAG, "updateScoreDisplay failed: " + e.getMessage());
        }
    }

    private void navigateToResults(boolean levelComplete) {
        try {
            JSONObject state = new JSONObject(mBridge.nativeGetPlayerState());
            Intent intent = new Intent(this, ResultsActivity.class);
            intent.putExtra("score",          state.optInt("score", 0));
            intent.putExtra("xp",             state.optInt("xp", 0));
            intent.putExtra("accuracy",       (int) state.optDouble("accuracy", 0));
            intent.putExtra("level_complete", levelComplete);
            intent.putExtra("language",       getIntent().getIntExtra("language", 0));
            intent.putExtra("difficulty",     getIntent().getIntExtra("difficulty", 0));
            startActivity(intent);
            finish();
        } catch (Exception e) {
            Log.e(TAG, "navigateToResults failed: " + e.getMessage(), e);
        }
    }

    private void showToast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }
}
