. /tmp/w/cmd/lib.sh
tap 540 655 1; text "Tester"; adb shell input keyevent 111; sleep 1
tap 975 132 3
ui e1 | head -20
ui cur >/dev/null; tapt "Done" cur 2; ui cur > /dev/null; tapt "Tester" cur 8
ui e2; shot e2
