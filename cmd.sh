ODIR=qa_20270101/polish3; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh; source /tmp/w/cmd/sz.sh
revive
adb logcat -c
tosearch; tq "Search" 0; sleep 1; search "Dune Part Two"; sleep 20; rowcard "CineStream · CloudStream"; sleep 12; tq "Resume" 1400
for i in $(seq 1 14); do sleep 8; dump 2>/dev/null; grep -q 'Playback error' u.xml && break; done
adb logcat -d | grep MewSourceFailover | tail -2
s 03_error; adb shell input keyevent 4; sleep 4; s 04_after_back; dump; grep -o '\(text\|content-desc\)="[^"]\+"' u.xml | head -25
sleep 5; s 05_after_back_5s
echo FATAL=$(adb logcat -d | grep -c "FATAL EXCEPTION")
