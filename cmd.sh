. /tmp/w/cmd/lib.sh
adb logcat -c
ui cur >/dev/null; tapx "Close" cur 40
shot h1
ui cur | grep -vE "^'' View" | head -25
adb logcat -d | grep -iE "CS details load|cs-load|HighRes|hero" | tail -25
