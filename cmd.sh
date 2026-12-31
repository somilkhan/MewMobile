ODIR=qa_20270101; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh
revive
mp; showctl; pos; s 20_inc_play_a; sleep 12; mp; showctl; pos; s 21_inc_play_b
showctl; read X1 X2 Y <<<"$(bar)"; echo bar $X1 $X2 $Y
P0=$(mp | awk '{print $2}'); DS=8888; TX=$(python3 -c "print(int($X1+($X2-$X1)*$P0/$DS))"); echo P0=$P0 thumb=$TX
adb shell input swipe $TX $Y $(( X1 + (X2-X1)/2 )) $Y 1500; sleep 4; echo after-drag; mp; showctl; pos; s 22_after_drag
sleep 12; mp; showctl; pos; s 23_after_drag_12s
showctl; a=$(mp); tapx "Seek forward 10 seconds"; sleep 0.7; tapx "Seek forward 10 seconds"; sleep 2; b=$(mp); echo "fwd x2: $a -> $b"
showctl; tapx "Seek backward 10 seconds"; sleep 2; c=$(mp); echo "back x1: $b -> $c"; s 24_after_skip
showctl; lst 40 | grep -v "Hub-Cloud"
adb shell input keyevent 127; sleep 3; mp; sleep 8; echo paused-8s; mp; showctl; s 25_paused
adb shell input keyevent 126; sleep 8; echo resumed-8s; mp; showctl; s 26_resumed
diag "NuvioPlayerDiag.*(seek|error attempt|READY)" 8 | cut -c1-200
adb logcat -d | grep -c "FATAL EXCEPTION"
