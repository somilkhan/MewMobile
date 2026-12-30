. /tmp/w/cmd/lib.sh
sleep 40
shot e2; ui e2 | head -30
adb logcat -d | grep -E "CloudStream" | grep -iE "match|loadLinks|links=|episode|resolve|reject" | tail -30 | cut -c1-300
