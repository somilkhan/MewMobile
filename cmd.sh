. /tmp/w/cmd/lib.sh
for i in $(seq 1 14); do adb shell input swipe 540 600 540 2000 150; done; sleep 1
ui cur >/dev/null; tapt "Search extensions" cur 1
adb shell input text "4khd"; sleep 2; adb shell input keyevent 111; sleep 1
ui cur >/dev/null; tapx "4khdHub" cur 4
ui cur | grep -vE "^'' View" | head -40; shot r173a
