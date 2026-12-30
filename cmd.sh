. /tmp/w/cmd/lib.sh
adb logcat -d | grep -E "NuvioPlayerDiag|PlayerLaunch|StreamAutoPlay|autoplay" | grep -v "	at " | head -30 | cut -c1-400
