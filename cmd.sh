source /tmp/w/cmd/qlib.sh
rot(){ adb shell settings put system accelerometer_rotation 0; adb shell settings put system user_rotation $1; sleep 3; }
n=20
for pg in "Hero banner" "Details page" "Rows &amp; cards" "Navigation" "Metadata line" "Motion"; do
  t=$(echo "$pg" | sed 's/&amp;/and/; s/ /_/g'); n=$((n+1))
  spage "$pg"; s ${n}_${t}_top; echo "== $pg"; texts 45
  nextxy; [ -n "$NX" ] && burst ${n}_${t} 6
  sleep 2; s ${n}_${t}_settled; texts 12
  for i in 1 2; do adb shell input swipe 540 1700 540 700 300; sleep 0.3; adb exec-out screencap -p > $O/${n}_${t}_scroll$i.png; done
  adb shell input swipe 540 700 540 1700 300; sleep 0.3; s ${n}_${t}_scrollback
  rot 1; s ${n}_${t}_land; texts 10; rot 0; sleep 1; s ${n}_${t}_portrait_again
  adb logcat -d | grep -E "FATAL|AndroidRuntime: " | tail -3
done
