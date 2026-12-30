. /tmp/w/cmd/lib.sh
adb shell input keyevent 4; sleep 2
ui cur >/dev/null; tapx "Search" cur 3
ui cur | grep -vE "^'' View" | head -20
