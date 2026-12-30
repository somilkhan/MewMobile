. /tmp/w/cmd/lib.sh
shot p1; ui p1 | head -40
adb logcat -d > log.txt; wc -l log.txt
