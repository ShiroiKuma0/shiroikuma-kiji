#!/data/data/com.termux/files/usr/bin/bash
# Return focus to DeepSeek chat from Termux (silent).
timeout 15 adb shell monkey -p com.deepseek.chat -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
