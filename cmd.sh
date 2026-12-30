. /tmp/w/cmd/lib.sh
rm -rf /tmp/apk9; gh run download 52670732540 -R somilkhan/MewMobile -n mew-cloudstream-full-debug -D /tmp/apk9 && adb install -r -g $(find /tmp/apk9 -name "*.apk" | head -1)
adb shell am force-stop com.mew.mobile.debug; adb logcat -c
adb shell monkey -p com.mew.mobile.debug -c android.intent.category.LAUNCHER 1 >/dev/null; sleep 12
ui cur | head -25; shot r154
