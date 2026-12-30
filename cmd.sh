. /tmp/w/cmd/lib.sh
rm -rf /tmp/apk92; gh run download 52654868632 -R somilkhan/MewMobile -D /tmp/apk92 && adb install -r -g $(find /tmp/apk92 -name "*.apk" | head -1) | tail -1
adb logcat -c
adb shell monkey -p com.mew.mobile.debug -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 10
ui h1 | head -30
