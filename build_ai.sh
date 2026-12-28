#!/data/data/com.termux/files/usr/bin/bash
# AI build: :FlymFork:assembleFullDebug + adb install + restart. Output -> $HOME/build_ai.log
set -uo pipefail
cd "$(dirname "$0")"
LOG="$HOME/build_ai.log"
: > "$LOG"
GRADLE_BIN="$(ls -d ~/.gradle/wrapper/dists/gradle-*-bin/*/gradle-*/bin/gradle 2>/dev/null | head -1)"
if [ -z "$GRADLE_BIN" ]; then echo "GRADLE_NOT_FOUND" >> "$LOG"; exit 1; fi
"$GRADLE_BIN" :FlymFork:assembleFullDebug \
    --build-cache \
    -Pandroid.aapt2FromMavenOverride="$HOME/aapt2_static/build-tools/aapt2" \
    --console=plain >> "$LOG" 2>&1
if ! grep -q "BUILD SUCCESSFUL" "$LOG"; then echo "BUILD_FAILED" >> "$LOG"; exit 1; fi
APK="$(ls FlymFork/build/outputs/apk/full/debug/*.apk 2>/dev/null | head -1)"
if [ -z "$APK" ]; then echo "APK_NOT_FOUND" >> "$LOG"; exit 1; fi
echo "APK: $APK" >> "$LOG"
timeout 15 adb install -r "$APK" >> "$LOG" 2>&1
if ! grep -q "Success" "$LOG"; then echo "INSTALL_FAILED" >> "$LOG"; exit 1; fi
timeout 5 adb shell am force-stop ru.yanus171.feedexfork >> "$LOG" 2>&1
timeout 10 adb shell am start -W -f 0x10800000 -n ru.yanus171.feedexfork/.activity.HomeActivity >> "$LOG" 2>&1
sleep 3
echo "PID: $(timeout 5 adb shell pidof ru.yanus171.feedexfork 2>&1)" >> "$LOG"
echo "DONE" >> "$LOG"
