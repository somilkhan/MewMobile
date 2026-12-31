source /tmp/w/cmd/lib.sh
D=/tmp/w/out/studio_settings; mkdir -p $D
s(){ adb exec-out screencap -p > $D/$1.png; echo "shot $1"; }
tapx "Mew Studio"; sleep 3; adb shell input swipe 540 1900 540 1100 600; sleep 2
dump; grep -q 'Home &amp; Concierge' u.xml || { adb shell input swipe 540 1000 540 1400 400; sleep 2; }
tapx "Home &amp; Concierge"; sleep 3; s 11_features_home; texts 20 | cut -c1-60
dump; grep -o 'content-desc="[^"]*review[^"]*"\|text="[^"]*review[^"]*"' u.xml
tapx "Live Preview"; sleep 2; s 11_preview_toggled; tapx "Live Preview"; sleep 2; s 11_preview_toggled2
