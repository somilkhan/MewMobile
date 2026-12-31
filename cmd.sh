source /tmp/w/cmd/lib.sh
for i in 1 2 3 4; do adb shell input swipe 540 1900 540 900 500; sleep 2; dump; grep -q 'Season 2\|S2\|Episodes' u.xml && break; done
texts 50 | cut -c1-110; shot bbseason
