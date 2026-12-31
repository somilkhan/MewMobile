ODIR=qa_20270101/polish; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh
revive
adb shell am force-stop $P; inst 53044430097
adb shell dumpsys package $P | grep -m2 "versionName\|lastUpdateTime"
adb shell settings put system user_rotation 0; adb shell settings put system accelerometer_rotation 0
launch 4; waitfor "Home source" 60 >/dev/null; sleep 8; s 01_home
prof; s 02_profile; for i in 1 2 3 4 5 6; do dump; grep -o 'text="[^"]*"' u.xml | tr '\n' ' '; echo; adb shell input swipe 540 1800 540 900 400; sleep 1.5; done
