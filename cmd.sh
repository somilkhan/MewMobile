. /tmp/w/cmd/lib.sh
adb logcat -c
tap 968 1400 6
adb logcat -d | grep StreamsRepo | grep -o '"season":[0-9]*,"episode":[0-9]*' | head -1
adb shell input keyevent 4; sleep 4
ui cur | grep -E "S2 E" | head -3
adb logcat -d | grep -E "MewMobile|CloudStreamFetch|StreamSearch" | grep -vE "	at " | grep -iE "cancel" | tail -5 | cut -c1-250
adb logcat -c
tap 968 1400 5
adb logcat -d | grep -E "StreamsRepo|MewMobile" | grep -vE "	at " | grep -iE "Found|search-start|cs-search-provider-start|reus|session" | head -8 | cut -c1-250
