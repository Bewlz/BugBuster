#pragma once
#include "Challenge.h"
#include "PlayerState.h"
#include <vector>

namespace BugBuster {

    struct GameResult {
        bool correct;
        int  score_delta;
        int  xp_earned;
        int  damage_dealt;      // to villain
        int  lives_remaining;
        int  villain_hp_remaining;
        bool level_complete;
        bool game_over;
        std::string explanation;
    };

    struct GameSession {
        Language                 language;
        Difficulty               difficulty;
        PlayerState              player;
        std::vector<Challenge>   queue;       // shuffled challenges for this session
        int                      current_idx = 0;

        bool hasNext() const { return current_idx < static_cast<int>(queue.size()); }
    };

} // namespace BugBuster
