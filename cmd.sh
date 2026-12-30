. /tmp/w/cmd/lib.sh
adb logcat -c
ui cur >/dev/null; tapx "Clear search" cur 1
tap 500 354 1
adb shell input text "Breaking%sBad"; adb shell input keyevent 66; sleep 35
shot bb1; ui bb1 | grep -E "CloudStream|Breaking|Searching" | head -30
adb logcat -d | grep -E "CloudStream" | grep -iE "search" | tail -20 | cut -c1-260
