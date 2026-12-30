. /tmp/w/cmd/lib.sh
adb shell am force-stop com.mew.mobile.debug; sleep 1
adb shell monkey -p com.mew.mobile.debug -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 12
ui cur >/dev/null; tapx "Profile" cur 4
tap 540 444 5
ui cur | head -30
shot p107
