. /tmp/w/cmd/lib.sh
adb shell input tap 1200 400; sleep 0.5; shot t1
sleep 10; adb shell input tap 1200 400; sleep 0.5; shot t2
adb logcat -d | grep -E "Mew|Nuvio|Player|Exo" | grep -iE "header|agent|error|open|http" | tail -20
