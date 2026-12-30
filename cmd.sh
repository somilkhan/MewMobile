. /tmp/w/cmd/lib.sh
sleep 15; ui d1 | head -40
adb logcat -d | grep -E "CloudStream|cs-|MetaDetails" | tail -15 | cut -c1-300
