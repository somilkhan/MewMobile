. /tmp/w/cmd/lib.sh
adb logcat -c
tap 540 1614 40
ui p1 | head -30; shot p1
adb logcat -d > lc90.txt; grep -E "cs-|CloudStream|GDFlix|fastdl|Extractor|Exception" lc90.txt | grep -v WatchedMarker | tail -40 | cut -c1-300
