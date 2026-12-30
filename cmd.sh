. /tmp/w/cmd/lib.sh
adb shell wm size 1080x2340; adb shell wm density 440; sleep 4
adb shell input swipe 540 1800 540 600 300; sleep 2
ui cur >/dev/null; tapt "Continue Without" cur 6
ui b1; shot b1
