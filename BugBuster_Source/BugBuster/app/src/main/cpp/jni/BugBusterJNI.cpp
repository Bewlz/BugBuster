#include <jni.h>
#include <string>
#include <memory>
#include <android/log.h>
#include "../game_engine/GameEngine.h"

#define LOG_TAG "BugBusterJNI"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO,  LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

// ─── Singleton engine instance ────────────────────────────────────────────────
static std::unique_ptr<BugBuster::GameEngine> g_engine;

extern "C" {

// ─── Init ─────────────────────────────────────────────────────────────────────
JNIEXPORT void JNICALL
Java_com_bugbuster_app_bridge_BugBusterBridge_nativeInit(
        JNIEnv* env, jobject /* thiz */,
        jstring challenges_json) {
    const char* json = env->GetStringUTFChars(challenges_json, nullptr);
    try {
        g_engine = std::make_unique<BugBuster::GameEngine>(json);
        LOGI("Engine initialized successfully");
    } catch (const std::exception& e) {
        LOGE("Engine init failed: %s", e.what());
    }
    env->ReleaseStringUTFChars(challenges_json, json);
}

// ─── Start Session ────────────────────────────────────────────────────────────
JNIEXPORT void JNICALL
Java_com_bugbuster_app_bridge_BugBusterBridge_nativeStartSession(
        JNIEnv* env, jobject /* thiz */,
        jint language, jint difficulty, jboolean premium_unlocked) {
    if (!g_engine) { LOGE("Engine not initialized"); return; }
    try {
        g_engine->startSession(
            static_cast<BugBuster::Language>(language),
            static_cast<BugBuster::Difficulty>(difficulty),
            static_cast<bool>(premium_unlocked)
        );
        LOGI("Session started: lang=%d diff=%d", language, difficulty);
    } catch (const std::exception& e) {
        LOGE("startSession failed: %s", e.what());
    }
}

// ─── Get Current Challenge ────────────────────────────────────────────────────
JNIEXPORT jstring JNICALL
Java_com_bugbuster_app_bridge_BugBusterBridge_nativeGetChallenge(
        JNIEnv* env, jobject /* thiz */) {
    if (!g_engine) return env->NewStringUTF("{}");
    try {
        std::string json = g_engine->getCurrentChallengeJson();
        return env->NewStringUTF(json.c_str());
    } catch (const std::exception& e) {
        LOGE("getChallenge failed: %s", e.what());
        return env->NewStringUTF("{}");
    }
}

// ─── Submit Answer ────────────────────────────────────────────────────────────
JNIEXPORT jstring JNICALL
Java_com_bugbuster_app_bridge_BugBusterBridge_nativeSubmitAnswer(
        JNIEnv* env, jobject /* thiz */,
        jint line_index, jstring fix_text) {
    if (!g_engine) return env->NewStringUTF("{}");
    const char* fix = env->GetStringUTFChars(fix_text, nullptr);
    std::string result_json;
    try {
        auto result = g_engine->submitAnswer(static_cast<int>(line_index), fix);
        result_json = BugBuster::JsonParser::serializeGameResult(result);
    } catch (const std::exception& e) {
        LOGE("submitAnswer failed: %s", e.what());
        result_json = "{}";
    }
    env->ReleaseStringUTFChars(fix_text, fix);
    return env->NewStringUTF(result_json.c_str());
}

// ─── Timer Tick ───────────────────────────────────────────────────────────────
JNIEXPORT jint JNICALL
Java_com_bugbuster_app_bridge_BugBusterBridge_nativeTick(
        JNIEnv* /* env */, jobject /* thiz */) {
    if (!g_engine) return 0;
    return static_cast<jint>(g_engine->tickTimer());
}

// ─── Time Expired ─────────────────────────────────────────────────────────────
JNIEXPORT jstring JNICALL
Java_com_bugbuster_app_bridge_BugBusterBridge_nativeTimeExpired(
        JNIEnv* env, jobject /* thiz */) {
    if (!g_engine) return env->NewStringUTF("{}");
    try {
        auto result = g_engine->timeExpired();
        return env->NewStringUTF(
            BugBuster::JsonParser::serializeGameResult(result).c_str());
    } catch (const std::exception& e) {
        LOGE("timeExpired failed: %s", e.what());
        return env->NewStringUTF("{}");
    }
}

// ─── Get Player State ─────────────────────────────────────────────────────────
JNIEXPORT jstring JNICALL
Java_com_bugbuster_app_bridge_BugBusterBridge_nativeGetPlayerState(
        JNIEnv* env, jobject /* thiz */) {
    if (!g_engine) return env->NewStringUTF("{}");
    return env->NewStringUTF(g_engine->getPlayerStateJson().c_str());
}

// ─── Get Timer Max ────────────────────────────────────────────────────────────
JNIEXPORT jint JNICALL
Java_com_bugbuster_app_bridge_BugBusterBridge_nativeGetTimerMax(
        JNIEnv* /* env */, jobject /* thiz */) {
    if (!g_engine) return 30;
    return static_cast<jint>(g_engine->getTimerMax());
}

// ─── Reset ────────────────────────────────────────────────────────────────────
JNIEXPORT void JNICALL
Java_com_bugbuster_app_bridge_BugBusterBridge_nativeReset(
        JNIEnv* /* env */, jobject /* thiz */) {
    if (g_engine) g_engine->resetSession();
}

} // extern "C"
