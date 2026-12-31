ODIR=job3_1.1.0; source /tmp/w/cmd/qlib.sh
revive
inst 52959056641 2>&1 | tail -2
adb shell dumpsys package $P | grep -m1 versionName
adb shell am force-stop $P; launch 4; waitfor "Home source" 60 >/dev/null; sleep 4
tapx "Search"; sleep 2; tapx "Search" 0; sleep 2; search "Avengers Doomsday"; sleep 20
adb shell input tap 205 900; waitfor 'Play\|Resume' 40 >/dev/null; sleep 8; texts 6
adb logcat -c; tapx "Start from beginning" >/dev/null || tapx "Play" || tapx "Resume"; sleep 100; mp; s 14_fix_play_100s; texts 15
diag "MewSourceFailover" 20
echo trying=$(adb logcat -d | grep -c "MewSourceFailover.*trying")
adb logcat -d | grep -c "FATAL EXCEPTION"
