#pragma once
#include <string>
#include <vector>

namespace BugBuster {

    enum class Language   { PYTHON = 0, JAVASCRIPT = 1, HTML = 2 };
    enum class Difficulty { EASY   = 0, MEDIUM     = 1, HARD = 2 };

    struct Challenge {
        int                      id;
        Language                 language;
        Difficulty               difficulty;
        std::string              title;
        std::string              buggy_code;
        int                      bug_line;          // 0-indexed
        std::string              correct_fix;
        std::vector<std::string> wrong_options;     // exactly 3
        std::string              explanation;
        bool                     is_premium;
    };

} // namespace BugBuster
