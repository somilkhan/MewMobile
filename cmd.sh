ODIR=qa_20270101/polish; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh
revive
openinc; s 10_details_inc; adb logcat -c; tapx "Resume" || tapx "Play"; sleep 50; mp
adb shell input keyevent 4; sleep 3; s 11_after_back; mini; adb shell dumpsys window | grep -m1 mCurrentFocus
sleep 3; s 12_after_back_b; adb shell input keyevent 4; sleep 3; s 13_back2; mini
for k in 1 2 3; do dump; grep -q 'Home source' u.xml && break; adb shell input keyevent 4; sleep 2; done; tapx "Home"; sleep 4; s 14_home_with_mini; mini
adb logcat -d | grep -a "MiniPlayer\|Player/PiP" | cut -c1-200 | tail -5
adb logcat -d | grep -c "FATAL EXCEPTION"
