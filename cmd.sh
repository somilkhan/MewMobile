. /tmp/w/cmd/lib.sh
adb logcat -c
tap 207 1660 15
ui cur | grep -vE "^'' View" | head -6
ui cur >/dev/null; tapx "Play" cur 30
shot pl1; ui pl1 | grep -vE "^'' View" | head -40
