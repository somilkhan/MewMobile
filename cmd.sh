. /tmp/w/cmd/lib.sh
ui cur >/dev/null; tapx "Got it" cur 2
adb shell input tap 1200 540; sleep 2
ui cur | head -40
adb shell input keyevent 4; sleep 4
shot q2; ui cur2 | head -50
