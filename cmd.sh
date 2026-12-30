. /tmp/w/cmd/lib.sh
adb logcat -c
ui cur >/dev/null; tapx "Search" cur 3
ui cur | grep -n "Clear search" | head -2; ui cur >/dev/null; tapx "Clear search" cur 1
adb shell input tap 540 354; sleep 1; adb shell input text "Oppenheimer"; adb shell input keyevent 66; sleep 25
adb shell input keyevent 111; sleep 1
for i in 1 2 3 4; do ui cur | grep -E "CloudStream'" ; adb shell input swipe 540 2000 540 900 400; sleep 1; done | sort -u
adb logcat -d | grep -iE "khd" | grep -v "	at " | tail -10 | cut -c1-300
