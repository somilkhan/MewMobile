ODIR=qa_20270101; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh
revive
adb logcat -c; adb shell input tap 1700 630; sleep 40; mp
showctl; pos; s 11_play_a; sleep 12; mp; showctl; pos; s 12_play_b
diag "MewSourceFailover|NuvioPlayerDiag.*(prepare begin|READY|error attempt)" 8
showctl; read X1 X2 Y <<<"$(bar)"; echo bar $X1 $X2 $Y
P0=$(mp | awk '{print $2}'); D=$(pos | grep -o '/ [0-9:]*' | tr -d '/ '); echo P0=$P0 D=$D
DS=$(python3 -c "p='$D'.split(':');import functools;print(functools.reduce(lambda a,b:a*60+int(b),p,0))"); echo DS=$DS
TX=$(python3 -c "print(int($X1+($X2-$X1)*$P0/max($DS,1)))"); echo thumb=$TX
adb shell input swipe $TX $Y $(( X1 + (X2-X1)/2 )) $Y 1200; sleep 3; echo after-drag; mp; showctl; pos; s 13_after_drag
sleep 12; mp; showctl; pos; s 14_after_drag_12s
showctl; lst 30 | grep -iv "Sources\|Hub-Cloud"
a=$(mp); tapx "Seek forward 10 seconds"; sleep 1; tapx "Seek forward 10 seconds"; sleep 1.5; b=$(mp); echo "fwd x2: $a -> $b"
showctl; tapx "Seek backward 10 seconds"; sleep 1.5; c=$(mp); echo "back x1: $b -> $c"; s 15_after_skip
adb shell input keyevent 127; sleep 3; mp; sleep 6; echo paused-6s; mp; s 16_paused
adb shell input keyevent 126; sleep 6; echo resumed-6s; mp; s 17_resumed
adb logcat -d | grep -c "FATAL EXCEPTION"
