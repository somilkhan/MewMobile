. /tmp/w/cmd/lib.sh
sleep 15
ui n1 | head -50; shot n1
adb logcat -d | grep -E "MewMobile|CloudStream" | grep -E "cs-|load|fail|Fail" | tail -15 | cut -c1-300
