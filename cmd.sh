ODIR=qa_20270101/polish; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh
revive
tapx "No"; sleep 2; mb pre
adb shell input tap 727 990; sleep 8; s 19_expanded; adb shell dumpsys window | grep -m1 mCurrentFocus; dump; grep -o 'text="Playback error"\|content-desc="Close player"' u.xml | head -2
adb shell input keyevent 4; sleep 3; s 20_reminimised; mb reminimised
tapx "View Details"; sleep 8; s 21_details_with_mini; mb details; dump; grep -o 'content-desc="Back"[^>]*bounds="[^"]*"' u.xml | grep -o 'bounds=.*'
prof; s 22_profile_with_mini; mb profile
tapy "Playback"; sleep 3; s 23_playback_with_mini; mb playback; grep -o 'text="Playback"[^>]*bounds="[^"]*"' u.xml | grep -o 'bounds=.*' | head -2
adb shell input swipe 727 1750 727 60 1500; sleep 2; s 24_playback_drag_top; mb playback_top
adb logcat -d | grep -c "FATAL EXCEPTION"
