. /tmp/w/cmd/lib.sh
adb logcat -c
adb shell monkey -p com.mew.mobile.debug -c android.intent.category.LAUNCHER 1 >/dev/null; sleep 12
shot a1; ui a1
