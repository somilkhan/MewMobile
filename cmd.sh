source /tmp/w/cmd/qlib.sh
revive
adb logcat -c
tapx "Resume"; sleep 40; s 92_player_a; mp; texts 15
sleep 15; adb shell input tap 540 1100; sleep 1; s 92_player_b; mp; pos
sleep 15; mp; diag "" 2>/dev/null | tail -0; diag "NuvioPlayerDiag|MewSourceFailover|cs-load-links-result" 15
