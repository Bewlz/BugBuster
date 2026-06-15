#include "GameEngine.h"
#include <algorithm>
#include <chrono>
#include <stdexcept>

namespace BugBuster {

// ─── CONSTRUCTOR ──────────────────────────────────────────────────────────────

GameEngine::GameEngine(const std::string& challenges_json) {
    m_all_challenges = JsonParser::parseChallenges(challenges_json);
    auto seed = static_cast<uint32_t>(
        std::chrono::steady_clock::now().time_since_epoch().count());
    m_rng.seed(seed);
}

// ─── SESSION CONTROL ──────────────────────────────────────────────────────────

void GameEngine::startSession(Language lang, Difficulty diff, bool premium_unlocked) {
    m_session = GameSession{};
    m_session.language   = lang;
    m_session.difficulty = diff;
    m_session.queue      = filterChallenges(lang, diff, premium_unlocked);
    shuffleChallenges(m_session.queue);
    m_session.current_idx = 0;

    // Boss has more HP on higher difficulties
    int hp = (diff == Difficulty::EASY) ? 60 :
             (diff == Difficulty::MEDIUM) ? 80 : 100;
    m_session.player.villain_hp     = hp;
    m_session.player.villain_hp_max = hp;
    m_session.player.lives          = 3;
    m_session.player.session_active = true;

    m_timer_seconds = timerDuration(diff);
}

void GameEngine::resetSession() {
    m_session = GameSession{};
    m_timer_seconds = 0;
}

// ─── GAMEPLAY ─────────────────────────────────────────────────────────────────

Challenge GameEngine::getCurrentChallenge() const {
    if (!m_session.hasNext())
        throw std::runtime_error("No active challenge");
    return m_session.queue[m_session.current_idx];
}

GameResult GameEngine::submitAnswer(int line_index, const std::string& fix_text) {
    const auto& challenge = getCurrentChallenge();
    bool correct = (line_index == challenge.bug_line &&
                    fix_text   == challenge.correct_fix);

    GameResult result = buildResult(correct, m_timer_seconds);

    // Advance to next challenge
    m_session.current_idx++;
    m_timer_seconds = timerDuration(m_session.difficulty);

    // Check end conditions
    result.level_complete = m_session.player.bossDefeated();
    result.game_over      = m_session.player.isDead() ||
                            (!m_session.hasNext() && !result.level_complete);

    if (result.level_complete || result.game_over)
        m_session.player.session_active = false;

    return result;
}

GameResult GameEngine::timeExpired() {
    // Treat expiry as a wrong answer with 0 time remaining
    GameResult result = buildResult(false, 0);
    m_session.current_idx++;
    m_timer_seconds = timerDuration(m_session.difficulty);

    result.level_complete = m_session.player.bossDefeated();
    result.game_over      = m_session.player.isDead() || !m_session.hasNext();

    if (result.level_complete || result.game_over)
        m_session.player.session_active = false;

    return result;
}

int GameEngine::tickTimer() {
    if (m_timer_seconds > 0) --m_timer_seconds;
    return m_timer_seconds;
}

int GameEngine::getTimerMax() const {
    return timerDuration(m_session.difficulty);
}

// ─── STATE QUERIES ────────────────────────────────────────────────────────────

PlayerState GameEngine::getPlayerState() const {
    return m_session.player;
}

bool GameEngine::isSessionActive() const {
    return m_session.player.session_active;
}

std::string GameEngine::getPlayerStateJson() const {
    return JsonParser::serializePlayerState(m_session.player);
}

std::string GameEngine::getCurrentChallengeJson() const {
    return JsonParser::serializeChallenge(getCurrentChallenge());
}

// ─── PRIVATE HELPERS ─────────────────────────────────────────────────────────

std::vector<Challenge> GameEngine::filterChallenges(Language lang, Difficulty diff,
                                                     bool premium_unlocked) {
    std::vector<Challenge> filtered;
    for (const auto& c : m_all_challenges) {
        if (c.language   != lang) continue;
        if (c.difficulty != diff) continue;
        if (c.is_premium && !premium_unlocked) continue;
        filtered.push_back(c);
    }
    return filtered;
}

void GameEngine::shuffleChallenges(std::vector<Challenge>& challenges) {
    std::shuffle(challenges.begin(), challenges.end(), m_rng);
}

int GameEngine::timerDuration(Difficulty diff) const {
    switch (diff) {
        case Difficulty::EASY:   return 30;
        case Difficulty::MEDIUM: return 20;
        case Difficulty::HARD:   return 12;
        default:                 return 30;
    }
}

int GameEngine::calcScoreDelta(bool correct, int time_left, Difficulty diff) const {
    if (!correct) return 0;
    int base = (diff == Difficulty::EASY)   ? 100 :
               (diff == Difficulty::MEDIUM) ? 200 : 350;
    // Bonus for speed — up to 50% extra
    int timer_max = timerDuration(diff);
    float speed_bonus = (timer_max > 0) ? static_cast<float>(time_left) / timer_max : 0.0f;
    return base + static_cast<int>(base * 0.5f * speed_bonus);
}

int GameEngine::calcXp(bool correct, int streak) const {
    if (!correct) return 0;
    int base_xp = 10;
    // Streak multiplier: 1x, 1.5x, 2x, 2.5x (caps at 4)
    int multiplier_bonus = std::min(streak, 4);
    return base_xp + (multiplier_bonus * 5);
}

int GameEngine::calcVillainDamage(int time_left, int timer_max) const {
    // Base 15 damage + up to 10 speed bonus
    float speed = (timer_max > 0) ? static_cast<float>(time_left) / timer_max : 0.0f;
    return 15 + static_cast<int>(10.0f * speed);
}

GameResult GameEngine::buildResult(bool correct, int time_left) {
    auto& player    = m_session.player;
    auto& challenge = m_session.queue[m_session.current_idx];
    int   timer_max = timerDuration(m_session.difficulty);

    player.challenges_seen++;

    GameResult r{};
    r.correct      = correct;
    r.explanation  = challenge.explanation;

    if (correct) {
        player.challenges_correct++;
        player.streak++;
        r.score_delta    = calcScoreDelta(correct, time_left, m_session.difficulty);
        r.xp_earned      = calcXp(correct, player.streak);
        r.damage_dealt   = calcVillainDamage(time_left, timer_max);
        player.score    += r.score_delta;
        player.xp       += r.xp_earned;
        player.villain_hp = std::max(0, player.villain_hp - r.damage_dealt);
    } else {
        player.streak  = 0;
        player.lives  -= 1;
        r.score_delta  = 0;
        r.xp_earned    = 0;
        r.damage_dealt = 0;
    }

    r.lives_remaining      = player.lives;
    r.villain_hp_remaining = player.villain_hp;
    r.level_complete       = false;
    r.game_over            = false;

    return r;
}

} // namespace BugBuster
