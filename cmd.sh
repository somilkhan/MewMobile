. /tmp/w/cmd/lib.sh
sleep 4; ui d1 | head -30; shot d1
adb logcat -d | grep -E "CloudStream|cs-" | tail -15 | cut -c1-250
