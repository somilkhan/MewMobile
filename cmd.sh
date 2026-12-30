source /tmp/w/cmd/lib.sh
curl -sI -m 15 "https://transfer.it/" | head -3
tapx "Sources"; sleep 3; tapx "Bollyflix · CS3"; sleep 2
for i in 1 2 3 4 5 6; do dump; grep -q 'FAST CLOUD' u.xml && break; adb shell input swipe 1200 900 1200 350 400; sleep 1; done
adb logcat -c; tap "GDFlix[FAST CLOUD]"
for i in 1 2 3 4 5; do sleep 8; adb exec-out screencap -p > fc$i.png; done
adb logcat -d -v time | grep -aE "NuvioPlayerDiag" | grep -v "^\s*at" | cut -c1-260 | head -8
