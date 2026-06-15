cmake_minimum_required(VERSION 3.22.1)

project("bugbuster_engine" VERSION 1.0 LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

# ─── Source files ─────────────────────────────────────────────────────────────
set(SOURCES
    jni/BugBusterJNI.cpp
    game_engine/GameEngine.cpp
    utils/JsonParser.cpp
)

# ─── Shared library (.so) ─────────────────────────────────────────────────────
add_library(bugbuster_engine SHARED ${SOURCES})

# Include own directory so headers resolve cleanly
target_include_directories(bugbuster_engine PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}
)

# ─── Android system libs ──────────────────────────────────────────────────────
find_library(log-lib log)

target_link_libraries(bugbuster_engine
    ${log-lib}
)

# ─── Compiler flags ───────────────────────────────────────────────────────────
target_compile_options(bugbuster_engine PRIVATE
    -Wall
    -Wextra
    -O2
)
