. /tmp/w/cmd/lib.sh
for i in 1 2 3 4 5; do adb shell input swipe 540 800 540 2000 300; done; sleep 1
adb logcat -c
adb shell input tap 207 900; sleep 8
ui cur | head -40; shot r136
