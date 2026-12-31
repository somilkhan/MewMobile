ODIR=qa_20270101/polish; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh
revive
adb shell wm size; mb start
adb shell input swipe 727 1750 727 60 1500; sleep 2; s 15_mini_drag_top; mb after_drag_top
adb shell input swipe 727 600 727 1150 1200; sleep 2; s 16_mini_mid; mb mid
adb shell settings put system user_rotation 1; sleep 4; s 17_mini_rot_land; mb land
adb shell settings put system user_rotation 0; sleep 4; s 18_mini_rot_back; mb portrait_back
tapx "Open full screen player"; sleep 6; s 19_expanded; adb shell input keyevent 4; sleep 3; s 20_reminimised; mb reminimised
for i in 1 2 3; do adb shell screencap -p /sdcard/f$i.png; done; adb pull /sdcard/f1.png $O/20b_f1.png >/dev/null
adb logcat -d | grep -c "FATAL EXCEPTION"
