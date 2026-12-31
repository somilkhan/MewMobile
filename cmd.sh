source /tmp/w/cmd/dlib.sh
adb shell ls /data/data/$P/shared_prefs/
adb shell "grep -il hero /data/data/$P/shared_prefs/*"
adb shell "grep -ioh '<[a-z]* name=\"[^\"]*hero[^\"]*\"[^>]*>[^<]\{0,40\}' /data/data/$P/shared_prefs/*"
adb shell "grep -ioh 'name=\"[^\"]*theme[^\"]*\"[^>]*>[^<]\{0,40\}' /data/data/$P/shared_prefs/*"
adb shell cat $F | head -c 1500
