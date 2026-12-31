ODIR=upstream_102; source /tmp/w/cmd/qlib.sh
revive
adb shell am force-stop $P; launch 4; waitfor "Home source" 60 >/dev/null; sleep 5
tapx "Avengers: Doomsday (2026) Dual Audio {Hindi-English} Movie 480p | 720p | 1080p | 2160p TELESYNC V4 ESub" 0; sleep 14; s 06_details_avengers; texts 8
adb logcat -c; tapx "Play" || tapx "Resume"; sleep 45; mp; s 07_play_avg_a; sleep 8; mp
adb shell input tap 1200 540; sleep 1; pos; tapx "Seek forward 10 seconds"; sleep 0.5; tapx "Seek forward 10 seconds"; sleep 0.5; tapx "Seek forward 10 seconds"; sleep 6; mp; adb shell input tap 1200 540; sleep 1; s 08_seek_avg; pos
diag "MewSourceFailover|NuvioPlayerDiag.*(state=|terminal|source=)" 8
