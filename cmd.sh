ODIR=qa_20270101/polish3; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh; source /tmp/w/cmd/sz.sh
revive
inst 53051287952
adb shell dumpsys package com.mew.mobile.debug | grep -E "versionName|lastUpdateTime"
adb logcat -c; launch; sleep 10; s 01_home
tosearch; tq "Search" 0; sleep 1; search "Dune Part Two"; sleep 20; rowcard "CineStream · CloudStream"; sleep 12; s 02_details; tq "Play" 1400
for i in $(seq 1 12); do sleep 8; adb exec-out screencap -p > /tmp/x.png; dump 2>/dev/null; grep -q 'Playback error' u.xml && break; done
adb logcat -d | grep MewSourceFailover | tail -2
s 03_error; adb shell input keyevent 4; sleep 4; s 04_after_back; dump; grep -o 'content-desc="[^"]*"' u.xml | head -20; grep -o 'text="[^"]*"' u.xml | head -15
adb shell input keyevent 4; sleep 3; s 05_after_back2
# Go back button path
tq "Play" 1400 2>/dev/null
echo FATAL=$(adb logcat -d | grep -c "FATAL EXCEPTION")
