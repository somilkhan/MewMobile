. /tmp/w/cmd/lib.sh
adb logcat -c
ui cur >/dev/null; tapx "Search" cur 3
ui cur | head -12
adb shell input text "Oppenheimer"; adb shell input keyevent 66; sleep 15
ui cur | head -40; shot r146
