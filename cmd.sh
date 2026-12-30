. /tmp/w/cmd/lib.sh
adb logcat -d | grep -E "CloudStreamRepo" | grep -v "	at " | tail -4 | cut -c1-250
