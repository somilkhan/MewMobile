ODIR=qa_20270101/pr104; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh; source /tmp/w/cmd/sz.sh
revive
tq "Balanced"; sleep 2
KEY=enhanced_settings_payload_1 setp cloudStreamAutoPlayEnabled=true
launch; sleep 8
tosearch; tq "Search" 0; sleep 1; search "Dune Part Two"; sleep 20; rowcard "CineStream · CloudStream"; sleep 12; tq "Play" 1400
for i in 1 2 3 4 5 6; do sleep 8; s 29_cs_autoplay_$i; adb logcat -d | grep -E "MewSourceFailover|Finding the best" | tail -2; done
mp
adb shell input keyevent 127; sleep 2; adb shell input tap 1200 300; sleep 1
s 30_paused_ctl; mp
adb shell input motionevent DOWN 400 865; for x in 600 800 1000 1200; do adb shell input motionevent MOVE $x 865; sleep 0.5; done
s 31_thumb_middrag
adb shell input motionevent UP 1200 865; sleep 2; s 32_thumb_after; mp
adb shell input tap 1200 300; sleep 1; adb shell input tap 1560 587; sleep 1; adb shell input tap 1560 587; sleep 2; mp
adb shell input tap 840 587; sleep 2; mp
adb shell input keyevent 126; sleep 10; mp; s 33_after_seek_play
echo FATAL=$(adb logcat -d | grep -c "FATAL EXCEPTION")
