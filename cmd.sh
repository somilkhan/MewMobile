ODIR=qa_20270101; source /tmp/w/cmd/qlib.sh
revive
inst 52963210651; restore
adb shell dumpsys package $P | grep -m2 "versionName\|lastUpdateTime"
adb shell settings put secure immersive_mode_confirmations confirmed
launch 4; waitfor "Home source" 60; sleep 10; s 01_home; texts 25
tapx "Search"; sleep 2; tapx "Search" 0; sleep 2; search "Interstellar"; waitfor "Interstellar" 45 >/dev/null; sleep 15; s 02_search; texts 40
adb shell input tap 205 900; sleep 30; s 03_details; texts 40
adb logcat -d | grep -c "FATAL EXCEPTION"
