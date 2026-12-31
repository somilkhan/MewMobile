source /tmp/w/cmd/lib.sh
tapx "Season 2"; sleep 5; dump; grep -o 'text="[0-9]* of [0-9]* episodes"' u.xml; shot s2
adb shell input swipe 540 1900 540 1300 500; sleep 2; texts 70 | grep -iE "episode|content-desc" | cut -c1-90 | tail -15
