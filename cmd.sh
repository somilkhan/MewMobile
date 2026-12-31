source /tmp/w/cmd/lib.sh
D=/tmp/w/out/studio_settings; mkdir -p $D
s(){ adb exec-out screencap -p > $D/$1.png; echo "shot $1"; }
tapx "Presets &amp; backup"; sleep 3; s 08_presets; texts 30 | cut -c1-60
dump; grep -q 'Save current' u.xml || { adb shell input swipe 540 1700 540 1000 400; sleep 2; }
tapx "Save current"; sleep 2; s 08_save_current_dialog; texts 10 | cut -c1-60
dump; grep -q 'text="Save"' u.xml && { tapx "Save"; sleep 2; }
s 08_after_save; texts 30 | cut -c1-60
