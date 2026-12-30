. /tmp/w/cmd/lib.sh
sleep 5; shot p99; ui cur | head -8
adb logcat -d | grep -iE "ContinueWatching|NextUp|next-up|watched" | grep -iE "breaking|81189|tt0903747|drop|filter" | cut -c1-240 | head -20
