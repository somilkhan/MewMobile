. /tmp/w/cmd/lib.sh
adb shell input keyevent 4; sleep 2
ui cur >/dev/null; tapx "Profile" cur 4
tap 540 444 5
ui cur >/dev/null; tapx "Switch profile" cur 5
ui cur >/dev/null; tapx "Tester" cur 12
ui cur | head -12
adb shell input keyevent 4; sleep 1
ui cur >/dev/null; tapx "Profile" cur 4
ui cur >/dev/null; tapt "Content & Discovery" cur 4 || tapt "Content &amp; Discovery" cur 4
ui cur | head -30
