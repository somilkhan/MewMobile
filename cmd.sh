source /tmp/w/cmd/lib.sh
P=com.mew.mobile.debug
rm -rf /tmp/dl3; mkdir -p /tmp/dl3; cd /tmp/dl3; gh api repos/somilkhan/MewMobile/actions/artifacts/18298169027/zip > a.zip && unzip -o -q a.zip; adb install -r -d /tmp/dl3/$(ls /tmp/dl3 | grep apk | head -1) 2>&1 | tail -1; cd /tmp/w/out/res
adb shell am force-stop $P; adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 22
tapx "Profile"; sleep 2; for i in 1 2 3 4; do adb shell input swipe 540 1900 540 800 400; sleep 1; done; tapx "Mew Studio"; sleep 3
for pg in "Hero banner" "Details page" "Rows &amp; cards" "Navigation"; do
  for i in 1 2 3 4 5 6; do dump; grep -q "text=\"$pg\"" u.xml && break; adb shell input swipe 540 1700 540 1100 400; sleep 2; done
  tap "$pg"; sleep 3; echo "== $pg"
  for j in $(seq 1 16); do dump; grep -o 'content-desc="[^"]*, [0-9]* of [0-9]*"' u.xml; tapx "Next style" >/dev/null; sleep 0.7; done | sort -u
  texts 40 | grep -v 'of [0-9]' | cut -c1-70 | head -30
  adb shell input keyevent 4; sleep 2
done
