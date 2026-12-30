. /tmp/w/cmd/lib.sh
shot e6
adb logcat -d | grep -E "NuvioPlayer|Exo|MediaPlayerList" | grep -iE "error|position=|prepare|source" | tail -6 | cut -c1-250
