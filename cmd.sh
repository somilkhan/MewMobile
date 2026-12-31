ODIR=job3_1.1.0; source /tmp/w/cmd/qlib.sh
revive

adb shell am force-stop $P; launch 4; waitfor "Home source" 60 >/dev/null; sleep 4
tapx "Search"; sleep 2; tapx "Search" 0; sleep 2; search "Avengers Doomsday"; sleep 20
adb shell input tap 205 900; sleep 25; texts 8 | grep -i "via\|Play\|Resume"
adb logcat -c; tapx "Start from beginning" >/dev/null || tapx "Play" || tapx "Resume"; sleep 100; mp; s 15_fix2_play_100s; texts 25 | grep -v Seek
diag "MewSourceFailover|prepare begin" 30
echo trying=$(adb logcat -d | grep -c "MewSourceFailover.*trying")
adb logcat -d | grep -c "FATAL EXCEPTION"
