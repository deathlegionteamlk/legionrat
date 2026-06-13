#!/usr/bin/env bash
# Run LegionRat Desktop Control Panel
# Usage: ./run.sh [port]   (default port: 7070)

set -e
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
BUILD_DIR="$SCRIPT_DIR/build"
LIB_DIR="$SCRIPT_DIR/lib"
JSON_JAR="$LIB_DIR/json-20231013.jar"

if [ ! -d "$BUILD_DIR" ]; then
    echo "Not built yet. Run ./build.sh first."
    exit 1
fi

PORT="${1:-7070}"

echo "Starting LegionRat Control Panel on port $PORT ..."
java -cp "$BUILD_DIR:$JSON_JAR" LegionRatDesktop "$PORT"
