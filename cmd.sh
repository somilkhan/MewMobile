ODIR=upstream_102; source /tmp/w/cmd/qlib.sh; mkdir -p $O
revive
adb shell am force-stop $P; inst 52883417501 | tail -1; restore >/dev/null 2>&1; launch 4; waitfor "Home source" 45 >/dev/null; sleep 8; adb shell am force-stop $P
inst 52927956327 | tail -2; adb shell dumpsys package $P | grep -m2 "versionName\|lastUpdateTime"
adb logcat -c; launch 4; waitfor "Home source" 60 >/dev/null; sleep 25; totop; sleep 4; s 01_home; texts 10
adb shell pidof $P; adb logcat -d | grep -c "FATAL EXCEPTION"
tapx "Search"; sleep 2; tapx "Search" 0; sleep 2; search "Oppenheimer"; sleep 18; s 02_search; texts 12
tapx "Oppenheimer" 1; sleep 14; s 03_details; texts 8
adb logcat -c; tapx "Play" || tapx "Resume"; sleep 40; mp; s 04_play_a; sleep 6; mp
adb shell input tap 1200 540; sleep 1; pos; tapx "Seek backward 10 seconds"; sleep 4; mp; s 05_seek
diag "MewSourceFailover|NuvioPlayerDiag.*(state=|terminal)" 10
