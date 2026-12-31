ODIR=qa_20270101; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh
revive
adb logcat -d -v time | grep -a -A12 "FATAL EXCEPTION" | cut -c1-220 | head -30
mp; adb shell input keyevent 127; sleep 2; mp
for k in 1 2 3 4; do dump; grep -q 'Playback position' u.xml && break; adb shell input tap 1200 300; sleep 1.5; done
pos; read X1 X2 Y <<<"$(bar)"; echo bar $X1 $X2 $Y; s 30_paused_ctl
P0=$(mp | awk '{print $2}'); TX=$(python3 -c "print(int($X1+($X2-$X1)*$P0/8888))"); echo P0=$P0 thumb=$TX
adb shell input swipe $TX $Y $(( X1 + (X2-X1)/2 )) $Y 1500; sleep 3; echo after-drag; mp; dump; pos; s 31_after_drag_paused
adb shell input keyevent 126; sleep 3; mp; s 32_after_drag_play_a; sleep 12; mp; s 33_after_drag_play_b
a=$(mp); adb shell input tap 1200 300; sleep 0.8; adb shell input tap 1560 587; sleep 0.5; adb shell input tap 1560 587; sleep 2; b=$(mp); echo "fwd x2: $a -> $b"; s 34_after_fwd
adb shell input tap 1200 300; sleep 0.8; adb shell input tap 840 587; sleep 2; c=$(mp); echo "back x1: $b -> $c"; s 35_after_back
adb shell input tap 1200 300; sleep 0.8; adb shell input tap 840 587; sleep 0.5; adb shell input tap 840 587; sleep 0.5; adb shell input tap 840 587; sleep 2; d=$(mp); echo "back x3: $c -> $d"
adb logcat -d | grep -c "FATAL EXCEPTION"
