. /tmp/w/cmd/lib.sh
adb logcat -c
ui cur >/dev/null; tapx "Play" cur 45
ui o1 | head -70; shot o1
adb logcat -d | grep -E "MewMobile|CloudStream|StreamSearch" | grep -vE "registry count" | tail -40 | cut -c1-300
