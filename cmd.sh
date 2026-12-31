source /tmp/w/cmd/lib.sh
D=/tmp/w/out/studio_settings; mkdir -p $D
s(){ adb exec-out screencap -p > $D/$1.png; echo "shot $1"; }
for i in 1 2 3 4 5 6; do adb shell input swipe 540 900 540 1900 400; sleep 1; done
tapx "Premiere"; sleep 1; s 03_preset_premiere_a; sleep 1.5; s 03_preset_premiere_b; texts 14 | cut -c1-80
tapx "Undo"; sleep 2; s 03_after_undo; texts 6 | cut -c1-80
tapx "Look & style" || true; tapx "Look &amp; style"; sleep 3; texts 30 | cut -c1-70; s 04_look_style
