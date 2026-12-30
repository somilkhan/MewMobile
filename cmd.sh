. /tmp/w/cmd/lib.sh
ui cur >/dev/null; tapx "Go back" cur 4
adb shell input keyevent 4; sleep 3
ui cur | head -60; shot r139
