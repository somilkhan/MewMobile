source /tmp/w/cmd/dlib.sh
for pg in "Hero banner" "Details page"; do
  page "$pg"; echo "== $pg"
  for j in $(seq 1 16); do dump; grep -o 'content-desc="[^"]*, [0-9]* of [0-9]*"' u.xml; tapx "Next style" >/dev/null; sleep 0.5; done | sort -u
  texts 40 | grep -v ' of [0-9]' | cut -c1-60 | head -25
  adb shell input keyevent 4; sleep 2; adb shell input keyevent 4; sleep 2
done
