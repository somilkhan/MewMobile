. /tmp/w/cmd/lib.sh
shot e5; ui e5 | head -20
adb logcat -d | grep -E "MewMobile|CloudStreamFetch|Streams" | grep -vE "	at " | grep -iE "links-result|produced|fail|complete|timed|stream" | tail -25 | cut -c1-300
