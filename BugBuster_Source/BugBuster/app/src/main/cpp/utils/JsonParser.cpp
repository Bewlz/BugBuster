#include "JsonParser.h"
#include <sstream>
#include <algorithm>
#include <stdexcept>

namespace BugBuster {

// ─── PUBLIC ───────────────────────────────────────────────────────────────────

std::vector<Challenge> JsonParser::parseChallenges(const std::string& json) {
    std::vector<Challenge> challenges;

    // Find the "challenges" array
    size_t arr_start = json.find("\"challenges\"");
    if (arr_start == std::string::npos) return challenges;

    size_t bracket = json.find('[', arr_start);
    if (bracket == std::string::npos) return challenges;

    // Split into individual challenge objects
    auto objects = splitObjects(json.substr(bracket + 1));

    for (const auto& obj : objects) {
        if (obj.find("\"id\"") == std::string::npos) continue;

        Challenge c;
        c.id          = extractInt(obj, "id");
        c.title       = extractString(obj, "title");
        c.buggy_code  = extractString(obj, "buggy_code");
        c.bug_line    = extractInt(obj, "bug_line");
        c.correct_fix = extractString(obj, "correct_fix");
        c.explanation = extractString(obj, "explanation");
        c.is_premium  = extractBool(obj, "is_premium");
        c.wrong_options = extractStringArray(obj, "wrong_options");

        std::string lang = extractString(obj, "language");
        if      (lang == "python")     c.language = Language::PYTHON;
        else if (lang == "javascript") c.language = Language::JAVASCRIPT;
        else                           c.language = Language::HTML;

        std::string diff = extractString(obj, "difficulty");
        if      (diff == "easy")   c.difficulty = Difficulty::EASY;
        else if (diff == "medium") c.difficulty = Difficulty::MEDIUM;
        else                       c.difficulty = Difficulty::HARD;

        challenges.push_back(c);
    }

    return challenges;
}

std::string JsonParser::serializeGameResult(const GameResult& r) {
    std::ostringstream ss;
    ss << "{"
       << "\"correct\":"             << (r.correct ? "true" : "false")  << ","
       << "\"score_delta\":"         << r.score_delta                    << ","
       << "\"xp_earned\":"           << r.xp_earned                      << ","
       << "\"damage_dealt\":"        << r.damage_dealt                   << ","
       << "\"lives_remaining\":"     << r.lives_remaining                << ","
       << "\"villain_hp_remaining\":" << r.villain_hp_remaining          << ","
       << "\"level_complete\":"      << (r.level_complete ? "true" : "false") << ","
       << "\"game_over\":"           << (r.game_over ? "true" : "false") << ","
       << "\"explanation\":\""       << escapeJson(r.explanation) << "\""
       << "}";
    return ss.str();
}

std::string JsonParser::serializeChallenge(const Challenge& c) {
    std::ostringstream ss;
    ss << "{"
       << "\"id\":"         << c.id                          << ","
       << "\"title\":\""    << escapeJson(c.title)   << "\"," 
       << "\"buggy_code\":\""  << escapeJson(c.buggy_code) << "\","
       << "\"bug_line\":"   << c.bug_line                    << ","
       << "\"correct_fix\":\""  << escapeJson(c.correct_fix) << "\","
       << "\"wrong_options\":[";
    for (size_t i = 0; i < c.wrong_options.size(); ++i) {
        ss << "\"" << escapeJson(c.wrong_options[i]) << "\"";
        if (i + 1 < c.wrong_options.size()) ss << ",";
    }
    ss << "],"
       << "\"explanation\":\""  << escapeJson(c.explanation) << "\","
       << "\"is_premium\":"     << (c.is_premium ? "true" : "false")
       << "}";
    return ss.str();
}

std::string JsonParser::serializePlayerState(const PlayerState& s) {
    std::ostringstream ss;
    ss << "{"
       << "\"lives\":"               << s.lives              << ","
       << "\"score\":"               << s.score              << ","
       << "\"xp\":"                  << s.xp                 << ","
       << "\"streak\":"              << s.streak             << ","
       << "\"villain_hp\":"          << s.villain_hp         << ","
       << "\"villain_hp_max\":"      << s.villain_hp_max     << ","
       << "\"challenges_seen\":"     << s.challenges_seen    << ","
       << "\"challenges_correct\":"  << s.challenges_correct << ","
       << "\"accuracy\":"            << s.accuracy()
       << "}";
    return ss.str();
}

// ─── PRIVATE ──────────────────────────────────────────────────────────────────

std::string JsonParser::extractString(const std::string& json, const std::string& key) {
    std::string search = "\"" + key + "\"";
    size_t pos = json.find(search);
    if (pos == std::string::npos) return "";

    size_t colon = json.find(':', pos + search.size());
    if (colon == std::string::npos) return "";

    size_t quote1 = json.find('"', colon + 1);
    if (quote1 == std::string::npos) return "";

    size_t quote2 = quote1 + 1;
    while (quote2 < json.size()) {
        if (json[quote2] == '\\') { quote2 += 2; continue; }
        if (json[quote2] == '"')  break;
        ++quote2;
    }
    return json.substr(quote1 + 1, quote2 - quote1 - 1);
}

int JsonParser::extractInt(const std::string& json, const std::string& key) {
    std::string search = "\"" + key + "\"";
    size_t pos = json.find(search);
    if (pos == std::string::npos) return 0;

    size_t colon = json.find(':', pos + search.size());
    if (colon == std::string::npos) return 0;

    size_t num_start = colon + 1;
    while (num_start < json.size() && (json[num_start] == ' ' || json[num_start] == '\n'))
        ++num_start;

    return std::stoi(json.substr(num_start));
}

bool JsonParser::extractBool(const std::string& json, const std::string& key) {
    std::string search = "\"" + key + "\"";
    size_t pos = json.find(search);
    if (pos == std::string::npos) return false;

    size_t colon = json.find(':', pos + search.size());
    if (colon == std::string::npos) return false;

    size_t val = json.find_first_not_of(" \n\r\t", colon + 1);
    return (val != std::string::npos && json.substr(val, 4) == "true");
}

std::vector<std::string> JsonParser::extractStringArray(const std::string& json,
                                                         const std::string& key) {
    std::vector<std::string> result;
    std::string search = "\"" + key + "\"";
    size_t pos = json.find(search);
    if (pos == std::string::npos) return result;

    size_t bracket = json.find('[', pos);
    if (bracket == std::string::npos) return result;

    size_t end = json.find(']', bracket);
    std::string arr = json.substr(bracket + 1, end - bracket - 1);

    size_t p = 0;
    while (p < arr.size()) {
        size_t q1 = arr.find('"', p);
        if (q1 == std::string::npos) break;
        size_t q2 = q1 + 1;
        while (q2 < arr.size()) {
            if (arr[q2] == '\\') { q2 += 2; continue; }
            if (arr[q2] == '"')  break;
            ++q2;
        }
        result.push_back(arr.substr(q1 + 1, q2 - q1 - 1));
        p = q2 + 1;
    }
    return result;
}

std::vector<std::string> JsonParser::splitObjects(const std::string& json) {
    std::vector<std::string> objects;
    int depth = 0;
    size_t start = std::string::npos;

    for (size_t i = 0; i < json.size(); ++i) {
        if (json[i] == '{') {
            if (depth == 0) start = i;
            ++depth;
        } else if (json[i] == '}') {
            --depth;
            if (depth == 0 && start != std::string::npos) {
                objects.push_back(json.substr(start, i - start + 1));
                start = std::string::npos;
            }
        }
    }
    return objects;
}

std::string JsonParser::escapeJson(const std::string& s) {
    std::ostringstream ss;
    for (char c : s) {
        switch (c) {
            case '"':  ss << "\\\""; break;
            case '\\': ss << "\\\\"; break;
            case '\n': ss << "\\n";  break;
            case '\r': ss << "\\r";  break;
            case '\t': ss << "\\t";  break;
            default:   ss << c;      break;
        }
    }
    return ss.str();
}

} // namespace BugBuster
