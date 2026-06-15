package com.bugbuster.app.bridge;

/**
 * Java-side JNI bridge to the C++ GameEngine.
 * All game logic lives in the native layer; this class is the only
 * entry point the UI should use to interact with it.
 */
public class BugBusterBridge {

    static {
        System.loadLibrary("bugbuster_engine");
    }

    // ── Language constants (must match C++ Language enum order) ───────────────
    public static final int LANG_PYTHON     = 0;
    public static final int LANG_JAVASCRIPT = 1;
    public static final int LANG_HTML       = 2;

    // ── Difficulty constants (must match C++ Difficulty enum order) ───────────
    public static final int DIFF_EASY   = 0;
    public static final int DIFF_MEDIUM = 1;
    public static final int DIFF_HARD   = 2;

    // ── Native declarations ───────────────────────────────────────────────────

    /** Call once on app start with the raw challenges.json content. */
    public native void   nativeInit(String challengesJson);

    /**
     * Start a new game session.
     * @param language        LANG_PYTHON / LANG_JAVASCRIPT / LANG_HTML
     * @param difficulty      DIFF_EASY / DIFF_MEDIUM / DIFF_HARD
     * @param premiumUnlocked true if the user has purchased a level pack
     */
    public native void   nativeStartSession(int language, int difficulty,
                                             boolean premiumUnlocked);

    /** Returns the current challenge as a JSON string. */
    public native String nativeGetChallenge();

    /**
     * Submit the player's answer.
     * @param lineIndex  0-indexed line the player tapped as buggy
     * @param fixText    the fix option the player selected
     * @return GameResult JSON string
     */
    public native String nativeSubmitAnswer(int lineIndex, String fixText);

    /**
     * Call every second from the UI thread Handler.
     * @return seconds remaining on the timer (0 = expired)
     */
    public native int    nativeTick();

    /** Call when the timer reaches 0 — treated as a wrong answer. */
    public native String nativeTimeExpired();

    /** Returns current player state as JSON (score, lives, XP, etc.). */
    public native String nativeGetPlayerState();

    /** Returns the max timer duration in seconds for current difficulty. */
    public native int    nativeGetTimerMax();

    /** Reset the current session without destroying the engine. */
    public native void   nativeReset();
}
