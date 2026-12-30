. /tmp/w/cmd/lib.sh
adb shell input keyevent 4; sleep 2
ui cur >/dev/null; tapx "Details page" cur 4; shot det1
adb shell input keyevent 4; sleep 2
ui cur >/dev/null; tapx "Player &amp; subtitles" cur 4; shot ply1
adb shell input keyevent 4; sleep 2
ui cur >/dev/null; tapx "Home &amp; Concierge" cur 4; shot hm1
adb shell input keyevent 4; sleep 2
ui cur >/dev/null; tapx "Interface" cur 4; shot app1
adb shell input keyevent 4; sleep 2
ui cur >/dev/null; tapx "Home" cur 6; ui cur >/dev/null; tapt "View Details" cur 10; shot dpage1
