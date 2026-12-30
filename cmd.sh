. /tmp/w/cmd/lib.sh
adb shell wm size; adb shell dumpsys input | grep -i "SurfaceOrientation\|orientation" | head -3
adb shell input tap 1542 527; sleep 2
ui cur | grep -vE "^'' View" | head -5
adb shell input tap 527 538; sleep 2
ui cur | grep -vE "^'' View" | head -30; shot pc2
