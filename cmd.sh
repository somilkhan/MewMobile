source /tmp/w/cmd/lib.sh
adb shell settings put global hide_error_dialogs 0
adb shell monkey -p com.mew.mobile.debug -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 20
tapx "Search" 0; sleep 3; tapx "Bollyflix"; sleep 2; texts 30; shot chip
