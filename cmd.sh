ODIR=job3_1.1.0; source /tmp/w/cmd/qlib.sh
revive
adb shell am force-stop $P; launch 4; waitfor "Home source" 60 >/dev/null; sleep 4
tapx "Search"; sleep 2; tapx "Search" 0; sleep 2; search "Oppenheimer"; sleep 30
adb shell input tap 205 900; sleep 30; texts 8 | grep -i "via\|Play\|Resume"
adb logcat -c; adb shell input tap 540 1613; sleep 3; sleep 14; mp
for k in 1 2 3; do dump; grep -q 'Seek backward 10' u.xml && break; adb shell input tap 1200 400; sleep 0.7; done
mp; tapx "Seek backward 10 seconds"; sleep 1.5; mp; s 17_seek_back10; sleep 3; mp
diag "MewSourceFailover|NuvioPlayerDiag.*(prepare begin|READY)" 10
adb logcat -d | grep -c "FATAL EXCEPTION"
