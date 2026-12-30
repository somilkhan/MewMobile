. /tmp/w/cmd/lib.sh
adb logcat -d | grep -E "NuvioPlayer" | grep -iE "engine|mpv|exo" | tail -3 | cut -c1-200
tap 2281 89 3
ui cur | head -8
