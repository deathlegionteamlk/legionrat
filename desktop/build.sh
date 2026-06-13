#!/usr/bin/env bash
# Build LegionRat Desktop Control Panel
# Requires: JDK 17+ and json.org JAR

set -e
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
BUILD_DIR="$SCRIPT_DIR/build"
LIB_DIR="$SCRIPT_DIR/lib"
SRC_DIR="$SCRIPT_DIR/src"

mkdir -p "$BUILD_DIR" "$LIB_DIR"

# Download org.json if not present
JSON_JAR="$LIB_DIR/json-20231013.jar"
if [ ! -f "$JSON_JAR" ]; then
    echo "Downloading org.json library..."
    curl -L -o "$JSON_JAR" \
        "https://repo1.maven.org/maven2/org/json/json/20231013/json-20231013.jar"
fi

# Check for JDK
if ! command -v javac &>/dev/null; then
    echo "ERROR: javac not found. Install JDK 17+ first."
    echo "  Ubuntu/Debian: sudo apt install openjdk-21-jdk-headless"
    echo "  macOS:         brew install openjdk"
    echo "  Windows:       https://adoptium.net/"
    exit 1
fi

echo "Compiling LegionRat Desktop..."
javac -cp "$JSON_JAR" \
      -d "$BUILD_DIR" \
      "$SRC_DIR/LegionRatDesktop.java" \
      "$SRC_DIR/DeviceConnection.java" \
      "$SRC_DIR/MainFrame.java" \
      "$SRC_DIR/DeviceTab.java"

echo ""
echo "Build successful! Output in $BUILD_DIR"
echo "Run with: ./run.sh [port]"
