ODIR=qa_20270101/pr104; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh; source /tmp/w/cmd/sz.sh
revive
adb shell input keyevent 4; sleep 2
ok=0
for t in "Oppenheimer|CineStream · CloudStream|opp" "Jawan|VegaMovies · CloudStream|jaw" "Animal|MoviesDrive · CloudStream|ani"; do
 IFS='|' read a b c <<<"$t"; trytitle "$a" "$b" "$c" > /tmp/tt.txt 2>&1; cat /tmp/tt.txt | tail -8
 grep -q "PLAYING" /tmp/tt.txt && { ok=1; break; }
done
echo OK=$ok
if [ $ok = 1 ]; then
adb shell input keyevent 127; sleep 2; adb shell input tap 1200 300; sleep 1; s 34_vod_paused; mp
adb shell input motionevent DOWN 400 865; for x in 600 800 1000 1200; do adb shell input motionevent MOVE $x 865; sleep 0.5; done
s 35_thumb_middrag
adb shell input motionevent UP 1200 865; sleep 2; s 36_thumb_after; mp
adb shell input tap 1200 300; sleep 1; adb shell input tap 1560 587; sleep 1; adb shell input tap 1560 587; sleep 2; mp
adb shell input tap 840 587; sleep 2; mp
adb shell input keyevent 126; sleep 12; mp; s 37_after_seek_play
fi
echo FATAL=$(adb logcat -d | grep -c "FATAL EXCEPTION")
