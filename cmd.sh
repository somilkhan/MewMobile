source /tmp/w/cmd/lib.sh
tapx "Go back"; sleep 3; adb shell input keyevent 4; sleep 3
tap "Interstellar (2014) iMAX-BluRay"; sleep 15; texts 4
adb logcat -c; tapx "Play"
for i in $(seq 1 8); do sleep 9; adb exec-out screencap -p > md$i.png; done
adb logcat -d -v time | grep -aE "NuvioPlayerDiag|cs-load-links-result" | grep -v "	at" | cut -c1-260 | head -12
