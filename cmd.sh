source /tmp/w/cmd/lib.sh
mp(){ adb shell dumpsys media_session | grep -m1 "state=PlaybackState" | grep -o "state=[A-Z]*([0-9])\|position=[0-9]*" | head -2 | tr '\n' ' '; echo; }
adb shell input tap 1200 540; sleep 2; shot t1; dump; grep -c "<node" u.xml; grep -o 'content-desc="Seek[^"]*"\|text="[0-9:]* / [0-9:]*"' u.xml
mp
