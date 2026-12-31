ODIR=upstream_102; source /tmp/w/cmd/qlib.sh
revive
mp; for k in 1 2 3; do dump; grep -q 'Seek forward 10 seconds' u.xml && break; adb shell input tap 1200 700; sleep 1; done
pos; tapx "Seek forward 10 seconds"; tapx "Seek forward 10 seconds"; tapx "Seek forward 10 seconds"; s 08_seek_avg; pos; sleep 5; mp; pos
adb shell input keyevent 4; sleep 2; adb shell input keyevent 4; sleep 2; dump; grep -q 'Close player' u.xml && tapx "Close player"; sleep 2
prof; s 09_profile; texts 40
