source /tmp/w/cmd/lib.sh
D=/tmp/w/out/studio_settings; mkdir -p $D
s(){ adb exec-out screencap -p > $D/$1.png; echo "shot $1"; }
tapx "Expand preview"; sleep 2; s 05_hero_large
tapx "Compare with default"; sleep 2; s 05_hero_compare
tapx "Compare with default"; sleep 1
tapx "Original banner"; sleep 0.3; s 06_pick1_t0; sleep 0.5; s 06_pick1_t05; sleep 1; s 06_pick1_t15
tapx "Poster art"; sleep 0.3; s 06_pick2_t0; sleep 0.5; s 06_pick2_t05; sleep 1; s 06_pick2_t15
texts 12 | cut -c1-70
tapx "Mew banner"; sleep 1
adb shell screenrecord --time-limit 6 /sdcard/rec.mp4 & sleep 1; tapx "Original banner"; sleep 2; tapx "Poster art"; wait; adb pull /sdcard/rec.mp4 $D/06_switch_recording.mp4 >/dev/null; ls -la $D/06_switch_recording.mp4
tapx "Mew banner"; sleep 1
