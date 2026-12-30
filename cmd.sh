. /tmp/w/cmd/lib.sh
ui cur >/dev/null; tapx "Extensions" cur 2
adb shell input tap 540 664; sleep 1; adb shell input text "FourK"; sleep 2; adb shell input keyevent 111; sleep 1
ui cur | sed -n '20,45p'
