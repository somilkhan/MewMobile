source /tmp/w/cmd/qlib.sh
revive
adb logcat -c; adb shell input tap 1420 583; sleep 30; mp; s 96_play_a; sleep 10; mp; s 96_play_b
adb shell input tap 1200 540; sleep 1; pos; tapx "Seek forward 10 seconds"; sleep 6; mp; s 96_play_c
diag "MewSourceFailover|NuvioPlayerDiag.*(state=|terminal|first)" 8
