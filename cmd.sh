. /tmp/w/cmd/lib.sh
sleep 25; shot dt3; ui dt3 | grep -vE "^'' View" | head -12
adb logcat -d | grep -iE "Bollyflix|BollyFlix" | grep -iE "success|fail|error|timeout" | tail -4
adb shell input keyevent 4; sleep 3
ui cur | grep -vE "^'' View" | head -14
