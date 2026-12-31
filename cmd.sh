source /tmp/w/cmd/qlib.sh
revive
adb shell am force-stop $P; launch 4; waitfor "Home source" 45 >/dev/null; sleep 3
tapx "Search"; sleep 2; tapx "Search" 0; sleep 2; search "Oppenheimer"; sleep 18; s 97_search_opp; texts 12
tapx "Oppenheimer" 1; sleep 14; s 97_details_opp; texts 8
adb logcat -c; tapx "Play" || tapx "Resume"; sleep 45; mp; s 97_play_a; sleep 10; mp; s 97_play_b
diag "MewSourceFailover|NuvioPlayerDiag.*(state=|terminal)" 8
