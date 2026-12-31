source /tmp/w/cmd/qlib.sh
revive
mkdir -p $O/prefs
restore; launch 4; waitfor "Home source" 45 >/dev/null; sleep 20; s 85_ENH_restored_home
adb shell "su 0 sh -c 'cd /data/data/$P/shared_prefs && cat *.xml'" > $O/prefs/enh_restored.txt 2>/dev/null || adb shell "cat /data/data/$P/shared_prefs/*.xml" > $O/prefs/enh_restored.txt
adb shell am force-stop $P; inst 52940491473; launch 4; waitfor "Home source" 45 >/dev/null; sleep 20; s 86_STUDIO_upgraded_home; texts 12
adb shell am force-stop $P; adb shell "cat /data/data/$P/shared_prefs/*.xml" > $O/prefs/studio_upgraded.txt
wc -c $O/prefs/*
