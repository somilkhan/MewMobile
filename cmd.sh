. /tmp/w/cmd/lib.sh
adb shell input keyevent 4; sleep 2; adb shell input keyevent 4; sleep 2
ui cur >/dev/null; tapx "Close mini player" cur 2
adb shell input keyevent 4; sleep 2
shot b1; ui b1 | head -40
