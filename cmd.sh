. /tmp/w/cmd/lib.sh
tap 906 314 75
shot p93
adb logcat -d > lc93.txt; grep -iE "moviesdrive|cs-match|cs-route" lc93.txt | grep -v WatchedMarker | cut -c1-330 | head -40
