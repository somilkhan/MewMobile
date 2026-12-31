source /tmp/w/cmd/qlib.sh
rot(){ adb shell settings put system accelerometer_rotation 0; adb shell settings put system user_rotation $1; sleep 3; }
quick(){ for o in "$@"; do tapx "$o" >/dev/null; adb exec-out screencap -p > $O/${n}_${t}_q_${o// /_}.png; done; }
n=30
pg(){ t=$(echo "$1" | sed 's/&amp;/and/; s/ /_/g'); n=$((n+1)); spage "$1"; s ${n}_${t}_top; echo "== $1"; texts 60; }
pg "Hero banner"; nextxy; [ -n "$NX" ] && burst ${n}_${t} 8; sleep 2; s ${n}_${t}_settled; texts 20
  for i in 1 2; do adb shell input swipe 540 1700 540 700 300; sleep 0.3; adb exec-out screencap -p > $O/${n}_${t}_scroll$i.png; done; texts 40
  rot 1; s ${n}_${t}_land; rot 0; sleep 1; s ${n}_${t}_portrait_again
pg "Details page"; quick "Poster split" "Immersive sheet" "Compact banner" "Centred logo" "Gallery" "Default"; sleep 2; s ${n}_${t}_settled
pg "Rows &amp; cards"; texts 60
pg "Metadata line"; nextxy; [ -n "$NX" ] && burst ${n}_${t} 5; sleep 2; s ${n}_${t}_settled; texts 20
pg "Motion"; s ${n}_${t}_settled; texts 20
adb logcat -d | grep -E "FATAL EXCEPTION" -A5 | tail -8
