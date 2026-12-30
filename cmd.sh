source /tmp/w/cmd/lib.sh
tapx "Bollyflix · CS3"; sleep 2
for i in 1 2 3 4 5 6; do dump; if grep -q 'GDFlix\[Pixeldrain\]' u.xml; then break; fi; adb shell input swipe 1200 900 1200 350 400; sleep 1; done
grep -o 'text="GDFlix[^"]*"' u.xml | cut -c1-90 | head -12
tap "GDFlix[Pixeldrain]"; adb logcat -c
for i in 1 2 3 4 5; do sleep 8; adb exec-out screencap -p > px$i.png; done
adb logcat -d -v time | grep -aE "NuvioPlayerDiag" | cut -c1-300 | head -8
