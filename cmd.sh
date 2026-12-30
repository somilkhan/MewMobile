source /tmp/w/cmd/lib.sh
adb logcat -c; tap "GDFlix[Direct] Interstellar (2014) IMAX {Hindi-English} 720p BluRay"
for i in 1 2 3 4 5; do sleep 8; adb exec-out screencap -p > px$i.png; done
adb logcat -d -v time | grep -aE "NuvioPlayerDiag" | cut -c1-300 | head -8
