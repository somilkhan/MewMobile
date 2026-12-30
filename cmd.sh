. /tmp/w/cmd/lib.sh
ui cur >/dev/null; tapt "CloudStream extensions. Home source" cur 3
ui cur >/dev/null; tapx "Home source" cur 2
ui cur >/dev/null; tapx "CineStream" cur 3
adb logcat -c
ui cur >/dev/null; tapx "Close" cur 45
shot h2
ui cur | grep -vE "^'' View" | head -25
adb logcat -d | grep -iE "CS details|cs-load|cloudstream" | tail -25
