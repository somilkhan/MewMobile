source /tmp/w/cmd/lib.sh
D=/tmp/w/out/studio_settings; mkdir -p $D
s(){ adb exec-out screencap -p > $D/$1.png; echo "shot $1"; }
adb shell input keyevent 4; sleep 2
dump; grep -q 'CloudStream / CS3' u.xml || { adb shell input swipe 540 1700 540 1200 400; sleep 2; }
tapx "CloudStream / CS3"; sleep 4; s 10_cloudstream; texts 8 | cut -c1-60
adb shell input keyevent 4; sleep 2; s 10_back_to_hub; texts 4 | cut -c1-60
dump; grep -q 'Home &amp; Concierge' u.xml || { adb shell input swipe 540 1000 540 1500 400; sleep 2; }
tapx "Home &amp; Concierge"; sleep 3; s 11_features_home; texts 30 | cut -c1-60
