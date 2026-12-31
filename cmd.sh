ODIR=qa_20270101/polish; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh
revive
adb logcat -c; tapx "Inception"; sleep 12; s 10_after_cw_tap; dump; grep -q 'text="Resume"' u.xml && { tapx "Resume"; }; sleep 45; mp; s 10b_player
adb shell input keyevent 4; sleep 3; s 11_after_back; mini; adb shell dumpsys window | grep -m1 mCurrentFocus
sleep 3; s 12_after_back_b; adb shell input keyevent 4; sleep 3; s 13_back2; mini
for k in 1 2 3; do dump; grep -q 'Home source' u.xml && break; adb shell input keyevent 4; sleep 2; done; tapy "Home" 1900; sleep 4; totop; s 14_home_with_mini; mini
adb logcat -d | grep -a "MiniPlayer\|Player/PiP" | cut -c1-200 | tail -5
adb logcat -d | grep -c "FATAL EXCEPTION"
