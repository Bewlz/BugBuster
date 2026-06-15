#pragma once
#include <string>

namespace BugBuster {

    struct PlayerState {
        int  lives          = 3;
        int  score          = 0;
        int  xp             = 0;
        int  streak         = 0;        // consecutive correct answers
        int  villain_hp     = 100;
        int  villain_hp_max = 100;
        int  challenges_seen   = 0;
        int  challenges_correct = 0;
        bool session_active = false;

        // Derived helpers
        float accuracy() const {
            if (challenges_seen == 0) return 0.0f;
            return static_cast<float>(challenges_correct) / challenges_seen * 100.0f;
        }

        bool isDead()    const { return lives <= 0; }
        bool bossDefeated() const { return villain_hp <= 0; }
    };

} // namespace BugBuster
