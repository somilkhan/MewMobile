source /tmp/w/cmd/lib.sh
adb logcat -c; t0=$(date +%s); tapx "Play"
for i in 1 2 3 4 5 6 7 8 9 10 11 12; do sleep 8; s=$(( $(date +%s)-t0 )); adb shell dumpsys activity top 2>/dev/null | grep -q -i player && p=P || p=-; dump; f=$(grep -o 'Finding stream source\|Finding[^"]*' u.xml | head -1); echo "t=${s}s $f"; shot p$i; done
adb logcat -d -v time | grep -E "cs-load-links|partial|READY|STATE_READY|ExoPlayer|mpv|PlayerStart|settle" | grep -v "^--" | head -60
texts 30
