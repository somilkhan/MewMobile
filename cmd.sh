. /tmp/w/cmd/lib.sh
adb logcat -c
ui cur >/dev/null; tapt "Grilled" cur 100
shot p96
ui s | head -45
adb logcat -d > lc96.txt; grep -E "MewMobile|CloudStream" lc96.txt | grep -iE "match|load-links-result|load-success|Resolved|search-provider-success|route" | grep -v WatchedMarker | cut -c1-300 | head -40
