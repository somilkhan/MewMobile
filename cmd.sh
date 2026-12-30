. /tmp/w/cmd/lib.sh
rm -rf /tmp/apk98; gh run download 52663796546 -R somilkhan/MewMobile -D /tmp/apk98 && adb install -r -g $(find /tmp/apk98 -name "*.apk" | head -1) | tail -1
adb logcat -c
adb shell monkey -p com.mew.mobile.debug -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 14
ui cur | head -14
tapt "Grilled" cur 110
shot p98
adb logcat -d > lc98.txt; grep -E "MewMobile|CloudStream|NuvioPlayerDiag" lc98.txt | grep -iE "Bollyflix|MoviesDrive|prepare begin|Resolved|FATAL" | grep -iE "match|links-result|load-success|Resolved|no streams|prepare|FATAL|not found" | grep -v WatchedMarker | cut -c1-260 | head -40
grep -A3 "not found" lc98.txt | head -5 | cut -c1-200
grep -c "FATAL EXCEPTION" lc98.txt
