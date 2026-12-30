. /tmp/w/cmd/lib.sh
adb shell input keyevent 4; sleep 2
ui cur | grep -E "Close mini|Continue|Breaking" | head
