. /tmp/w/cmd/lib.sh
adb shell input tap 984 506; sleep 12
for i in 1 2 3; do adb shell input keyevent 4; sleep 2; done
adb shell am start -n com.lagradost.cloudstream3.prerelease/com.lagradost.cloudstream3.MainActivity >/dev/null; sleep 3
adb logcat -c
ui cur >/dev/null; tapx "Search" cur 3
ui cur >/dev/null; tapx "Clear query" cur 1
adb shell input text "Oppenheimer"; adb shell input keyevent 66; sleep 20
ui cur | grep -E "TextView" | head -20
