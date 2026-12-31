ODIR=upstream_102; source /tmp/w/cmd/qlib.sh
revive
adb logcat -c; tapx "Play"; sleep 60; mp; s 07_play_avg_a; sleep 8; mp
adb shell input tap 1200 540; sleep 1; pos; tapx "Seek forward 10 seconds"; sleep 0.5; tapx "Seek forward 10 seconds"; sleep 0.5; tapx "Seek forward 10 seconds"; sleep 6; mp; adb shell input tap 1200 540; sleep 1; s 08_seek_avg; pos
diag "MewSourceFailover|NuvioPlayerDiag.*(state=|terminal|source=)" 10
