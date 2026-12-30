. /tmp/w/cmd/lib.sh
ui cur >/dev/null; tapt "Go back" cur 4
adb shell dumpsys activity activities | grep -E "mResumedActivity|topResumed" | head -3
shot p97a
ui cur | head -12
adb logcat -c
tapt "Grilled" cur 100
shot p97
ui s | head -45
adb logcat -d > lc97.txt; grep -E "MewMobile|CloudStream" lc97.txt | grep -iE "match|load-links-result|load-success|Resolved|search-provider-success|route" | grep -v WatchedMarker | cut -c1-300 | head -40
