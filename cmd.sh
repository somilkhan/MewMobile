source /tmp/w/cmd/dlib.sh
for pg in "Hero banner" "Details page" "Rows &amp; cards" "Navigation"; do
  page "$pg"; echo "== $pg"
  for j in $(seq 1 18); do dump; grep -o 'content-desc="[^"]*, [0-9]* of [0-9]*"' u.xml; tapx "Next style" >/dev/null; sleep 0.5; done | sort -u
  texts 30 | grep -v ' of [0-9]' | cut -c1-60 | head -20
  adb shell input keyevent 4; sleep 2; adb shell input keyevent 4; sleep 2
done
