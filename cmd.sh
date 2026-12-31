source /tmp/w/cmd/lib.sh
adb shell settings put global hide_error_dialogs 0
adb shell am force-stop com.mew.mobile.debug; adb shell monkey -p com.mew.mobile.debug -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 25
tapx "Search" 0; sleep 4; texts 25; shot /tmp/w/out/cs3v/discover
