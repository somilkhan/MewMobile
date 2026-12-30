. /tmp/w/cmd/lib.sh
adb shell input tap 1558 520; sleep 0.6; adb shell input tap 1558 520; sleep 3
shot sk1
adb shell input tap 1199 892; sleep 6
adb shell input tap 1200 300; sleep 1.5; shot sk2
adb shell input tap 372 991; sleep 3; shot cc1; ui cc1 | grep -vE "^'' View" | head -30
