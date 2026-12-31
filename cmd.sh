source /tmp/w/cmd/lib.sh
mp(){ adb shell dumpsys media_session | grep -m1 "state=PlaybackState" | grep -o "state=[A-Z]*([0-9])\|position=[0-9]*" | head -2 | tr '\n' ' '; echo; }
f=$(adb shell ls -t /data/anr | head -1 | tr -d '\r'); adb shell cat /data/anr/$f > anr.txt
awk '/^"RenderThread"/,/^$/' anr.txt | grep -E "native: #0[0-9]|#1[0-5]" | sed 's/(BuildId.*//' | head -16
adb shell settings put global hide_error_dialogs 1; adb shell settings get global hide_error_dialogs
dump; grep -q "isn't responding" u.xml && tap "Wait"; sleep 2
mp
adb shell input tap 1200 250; sleep 2; dump; grep -c "<node" u.xml; grep -o 'content-desc="Seek[^"]*"\|text="[0-9:]* / [0-9:]*"' u.xml
