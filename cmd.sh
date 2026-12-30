. /tmp/w/cmd/lib.sh
rm -rf /tmp/apk94; gh run download 52659625290 -R somilkhan/MewMobile -D /tmp/apk94 && adb install -r -g $(find /tmp/apk94 -name "*.apk" | head -1) | tail -1
adb logcat -c
adb shell monkey -p com.mew.mobile.debug -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 12
ui h1 | head -25
tap 906 314 90
shot p94
ui s1 | head -40
adb logcat -d > lc94.txt; grep -iE "cs-match|cs-route|moviesdrive|JsonParse" lc94.txt | grep -v WatchedMarker | cut -c1-300 | head -40
