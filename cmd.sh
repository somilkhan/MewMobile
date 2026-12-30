. /tmp/w/cmd/lib.sh
adb shell monkey -p com.mew.mobile.debug -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 8
ui cur | tail -8
tap 881 2216 3
ui cur | head -40
