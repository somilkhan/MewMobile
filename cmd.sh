. /tmp/w/cmd/lib.sh
adb logcat -c
adb shell input keyevent 4; sleep 3; adb shell input keyevent 4; sleep 3
ui h | head -12
tap 366 314 100
shot p95
ui s | head -50
adb logcat -d > lc95.txt; grep -iE "cs-match|cs-load-links-result|cs-load-success|Resolved|mpv.*error|ExoPlayer.*rror" lc95.txt | grep -v WatchedMarker | cut -c1-280 | head -40
