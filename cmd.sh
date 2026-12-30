. /tmp/w/cmd/lib.sh
tap 207 1650 10
for i in 1 2 3; do adb shell input swipe 540 2000 540 700 400; sleep 1; done
ui cur >/dev/null; tapx "Season 2" cur 3
adb logcat -c
tap 430 1400 6
ui g1 | head -4
adb shell input keyevent 4; sleep 3
ui g2 | grep -E "S2 E1|Season 2" | head -3
sleep 3
adb logcat -d | grep -E "MewMobile|CloudStreamFetch|StreamsRepo" | grep -vE "	at " | grep -iE "cancel|session|Found|produced|resolved" | tail -15 | cut -c1-250
adb logcat -c
tap 430 1400 8
ui g3 | head -4
adb logcat -d | grep -E "MewMobile|CloudStreamFetch|StreamsRepo" | grep -vE "	at " | grep -iE "cancel|session|reuse|Found|search-start|cs-search-provider-start" | tail -15 | cut -c1-250
