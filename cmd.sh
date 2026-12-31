ODIR=qa_20270101/polish3; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh; source /tmp/w/cmd/sz.sh
revive
adb shell input keyevent 4; sleep 2; adb shell input keyevent 4; sleep 2
adb logcat -c
trytitle "Animal" "MoviesDrive · CloudStream" ani3
mp; sleep 3; mp
adb shell input keyevent 127
echo FATAL=$(adb logcat -d | grep -c "FATAL EXCEPTION")
