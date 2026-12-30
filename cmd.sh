. /tmp/w/cmd/lib.sh
adb shell input keyevent 4; sleep 2; adb shell input keyevent 4; sleep 2
ui cur >/dev/null; tapx "Close mini player" cur 2
adb shell input keyevent 4; sleep 2
ui cur | head -5
ui cur >/dev/null; tapx "Clear search" cur 1
tap 500 354 1
adb logcat -c
adb shell input text "Frieren"; adb shell input keyevent 66; sleep 30
shot an1; ui an1 | grep -E "CloudStream|Frieren|Searching" | head -30
