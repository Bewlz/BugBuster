#pragma once
#include "../models/Challenge.h"
#include "../models/GameSession.h"
#include <string>
#include <vector>

namespace BugBuster {

    class JsonParser {
    public:
        // Parse the full challenges.json into a vector of Challenge structs
        static std::vector<Challenge> parseChallenges(const std::string& json);

        // Serialize a GameResult to JSON string (sent back to Java via JNI)
        static std::string serializeGameResult(const GameResult& result);

        // Serialize a Challenge to JSON string (sent to Java for display)
        static std::string serializeChallenge(const Challenge& challenge);

        // Serialize PlayerState to JSON
        static std::string serializePlayerState(const PlayerState& state);

    private:
        // Minimal JSON helpers — no external deps, hand-rolled for NDK simplicity
        static std::string extractString(const std::string& json, const std::string& key);
        static int         extractInt   (const std::string& json, const std::string& key);
        static bool        extractBool  (const std::string& json, const std::string& key);
        static std::vector<std::string> extractStringArray(const std::string& json,
                                                           const std::string& key);
        static std::vector<std::string> splitObjects(const std::string& json);

        static std::string escapeJson(const std::string& s);
    };

} // namespace BugBuster
