source /tmp/w/cmd/qlib.sh
revive
adb shell am force-stop $P; launch 4; waitfor "Home source" 45 >/dev/null; sleep 5
adb logcat -c; tapx "Breaking Bad" 0; sleep 45; mp; s 98_bb_a; sleep 10; mp; s 98_bb_b
adb shell input tap 1200 540; sleep 1; pos; tapx "Seek forward 10 seconds"; sleep 1; tapx "Seek forward 10 seconds"; sleep 5; mp; s 98_bb_seek
diag "MewSourceFailover|NuvioPlayerDiag.*(state=|terminal|source=)" 10
