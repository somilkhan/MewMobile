. /tmp/w/cmd/lib.sh
adb logcat -c
adb shell input keyevent 4; sleep 3
shot q1; ui cur | head -50
