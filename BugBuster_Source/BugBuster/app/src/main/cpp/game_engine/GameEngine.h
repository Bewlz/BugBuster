#pragma once
#include "../models/Challenge.h"
#include "../models/GameSession.h"
#include "../utils/JsonParser.h"
#include <string>
#include <vector>
#include <random>

namespace BugBuster {

class GameEngine {
public:
    explicit GameEngine(const std::string& challenges_json);

    // Session control
    void         startSession(Language lang, Difficulty diff, bool premium_unlocked = false);
    void         resetSession();

    // Gameplay
    Challenge    getCurrentChallenge() const;
    GameResult   submitAnswer(int line_index, const std::string& fix_text);
    GameResult   timeExpired();

    // Timer — called every second from Java Handler via JNI
    // Returns seconds remaining; 0 means expired
    int          tickTimer();
    int          getTimerMax() const;

    // State queries
    PlayerState  getPlayerState() const;
    bool         isSessionActive() const;
    std::string  getPlayerStateJson() const;
    std::string  getCurrentChallengeJson() const;

private:
    std::vector<Challenge> m_all_challenges;
    GameSession            m_session;
    int                    m_timer_seconds = 0;
    std::mt19937           m_rng;

    // Helpers
    std::vector<Challenge> filterChallenges(Language lang, Difficulty diff,
                                             bool premium_unlocked);
    void   shuffleChallenges(std::vector<Challenge>& challenges);
    int    timerDuration(Difficulty diff) const;
    int    calcScoreDelta(bool correct, int time_left, Difficulty diff) const;
    int    calcXp(bool correct, int streak) const;
    int    calcVillainDamage(int time_left, int timer_max) const;
    GameResult buildResult(bool correct, int time_left);
};

} // namespace BugBuster
