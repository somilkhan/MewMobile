. /tmp/w/cmd/lib.sh
sleep 8; shot dt2; ui dt2 | grep -vE "^'' View" | head -40
adb logcat -d | grep -iE "CS details|cs-load" | tail -6
