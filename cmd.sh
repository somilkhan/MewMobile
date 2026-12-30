. /tmp/w/cmd/lib.sh
ui cur >/dev/null; tapt "Breaking Bad" cur 8
for i in 1 2 3; do adb shell input swipe 540 2000 540 700 400; sleep 1; done
ui cur >/dev/null; tapx "Season 2" cur 3
ui cur | grep -E "S2 E|episodes|Play" 
adb logcat -c
ui cur >/dev/null; tapx "S2 E1" cur 5
adb logcat -d | grep StreamsRepo | grep -o '"season":[0-9]*,"episode":[0-9]*' | head -3
adb shell input keyevent 4; sleep 3
adb logcat -c
ui cur >/dev/null; tapx "S2 E1" cur 10
adb logcat -d | grep StreamsRepo | grep -o '"season":[0-9]*,"episode":[0-9]*' | head -3
shot i1
adb logcat -d | grep -E "MewMobile|CloudStreamFetch" | grep -vE "	at " | grep -iE "resolved|cs-load-links-result|cs-search-start|reus|cache" | tail -10 | cut -c1-250
