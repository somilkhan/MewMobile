source /tmp/w/cmd/qlib.sh
inst 52923845512; restore
adb shell dumpsys package $P | grep -m2 "versionName\|lastUpdateTime"
adb shell settings put secure immersive_mode_confirmations confirmed
launch 4; waitfor "Home source" 60; sleep 10; s 01_home_default; texts 30
dumpprefs
prof; s 02_profile; texts 50
for i in 1 2 3 4; do adb shell input swipe 540 1900 540 800 300; sleep 0.7; done; s 03_profile_bottom; texts 60
