. /tmp/w/cmd/lib.sh
sleep 40
shot p105
ui cur | grep -iE "Finding|error|Playback|/" | head -8
adb logcat -d | grep -E "NuvioPlayerDiag|CineTmdb|Resolved" | grep -iE "prepare begin|links-result|Resolved|ready|error" | cut -c1-230 | tail -8
