source /tmp/w/cmd/dlib.sh
revive; echo idle; for i in $(seq 1 12); do sleep 5; adb get-state >/dev/null 2>&1 || { echo DEAD-idle $i; break; }; done
echo launch; L=$(wc -l < /tmp/emulator.log)
adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
for i in $(seq 1 30); do sleep 5; adb get-state >/dev/null 2>&1 || { echo DEAD-app $i; break; }; done
echo alive-check-done; tail -n +$L /tmp/emulator.log | tail -30; dmesg 2>/dev/null | tail -5; pgrep -af qemu | head -2
