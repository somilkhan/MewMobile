. /tmp/w/cmd/lib.sh
sleep 10
adb logcat -d | grep -iE "4khd" | grep -v "	at " | tail -15 | cut -c1-300
for i in 1 2 3; do adb shell input swipe 540 2000 540 800 400; sleep 1; done
ui cur | grep -E "CloudStream|4khd" | head
