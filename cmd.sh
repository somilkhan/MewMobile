. /tmp/w/cmd/lib.sh
adb shell input keyevent 4; sleep 2; adb shell input keyevent 4; sleep 3
ui cur >/dev/null; tapx "Close mini player" cur 2
shot f1; ui f1 | grep -E "S2 E|Season|episodes|Play" | head
