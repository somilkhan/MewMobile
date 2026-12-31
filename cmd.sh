source /tmp/w/cmd/dlib.sh
adb wait-for-device; until [ "$(adb shell getprop sys.boot_completed | tr -d '\r')" = 1 ]; do sleep 3; done
adb shell settings put secure immersive_mode_confirmations confirmed
adb shell am force-stop $P; adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 25
n=0
for o in "Off" "Mew banner" "Cinematic" "Poster card" "3D carousel" "Spotlight" "Billboard" "Banner strip" "Filmstrip" "Mosaic"; do
  n=$((n+1)); page "Hero banner"; pick "$o"; home; f=hero_$(printf %02d $n)_$(echo $o | tr ' ' '_'); s $f
done
dump; grep -o 'content-desc="[^"]*, 1[0-9] of 13"\|content-desc="[^"]*, 1 of 13"' u.xml
