source /tmp/w/cmd/qlib.sh
inst 52923845512; adb shell pm list packages | grep mew || { adb push /tmp/a.apk /data/local/tmp/a.apk; adb shell pm install -r -g /data/local/tmp/a.apk; }
adb shell pm list packages | grep mew; restore
adb shell settings put secure immersive_mode_confirmations confirmed
launch 4; waitfor "Home source" 60; sleep 10; s 01_home_default; texts 30
dumpprefs
