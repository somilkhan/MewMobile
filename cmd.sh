. /tmp/w/cmd/lib.sh
sleep 100
shot l1; ui l1 | head -6
adb logcat -d | grep -E "MewMobile|CloudStreamFetch" | grep -vE "	at " | grep -iE "resolved|links-result|produced" | tail -8 | cut -c1-250
adb logcat -d | grep MediaPlayerList | tail -1 | grep -o "state=[A-Z]*([0-9]), position=[0-9]*"
