. /tmp/w/cmd/lib.sh
adb logcat -c
tap 540 1614 100
shot p104
ui cur | head -30
adb logcat -d > lc104.txt; grep -E "MewMobile|CloudStream|NuvioPlayerDiag" lc104.txt | grep -iE "match|links-result|load-success|Resolved|no streams|prepare begin" | grep -v WatchedMarker | cut -c1-260 | head -40
grep -B1 -A2 "Bollyflix" lc104.txt | grep -iE "not found|Exception" | head -5 | cut -c1-200
