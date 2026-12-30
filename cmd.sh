. /tmp/w/cmd/lib.sh
adb shell input tap 1200 300; sleep 1
adb shell input tap 372 991; sleep 3
adb shell input tap 231 678; sleep 2
adb shell input tap 806 360; sleep 3
shot cc5
adb shell input keyevent 4; sleep 15; shot cc6; sleep 6; shot cc7
adb logcat -d | grep -aiE "subtitle" | tail -8
