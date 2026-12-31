ODIR=qa_20270101/pr104; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh; source /tmp/w/cmd/sz.sh
revive
adb shell input keyevent 4; sleep 2
tosearch; search "Animal"; sleep 25; rowcard "MoviesDrive · CloudStream"; sleep 20; dump
if grep -q 'text="Resume"' u.xml; then tapx "Start from beginning"; else tapx "Play"; fi
for i in $(seq 1 40); do sleep 2; st=$(mp); echo "$st" | grep -q PLAYING && break; done; echo "$st"
adb shell input keyevent 127; sleep 1; adb shell input tap 1200 300; sleep 1; s 34_vod_paused; mp
adb shell input motionevent DOWN 300 865; for x in 500 800 1100 1400; do adb shell input motionevent MOVE $x 865; sleep 0.4; done
s 35_thumb_middrag
adb shell input motionevent MOVE 1500 865; sleep 0.3; adb shell input motionevent UP 1500 865; sleep 2; s 36_thumb_after; mp
adb shell input tap 1200 300; sleep 1; adb shell input tap 840 587; sleep 2; mp
