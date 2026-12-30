. /tmp/w/cmd/lib.sh
adb logcat -c
tap 207 920 10
ui n1 | head -50; shot n1
adb logcat -d | grep -E "MewMobile|CloudStream" | grep -E "cs-|load" | tail -15 | cut -c1-250
