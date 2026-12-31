source /tmp/w/cmd/lib.sh
tapx "MoviesDrive"; sleep 2
search "Interstellar"; sleep 5
waitfor "Interstellar (2014)" 60; grep -o 'text="Interstellar[^"]*"' u.xml | head -5
tap "Interstellar (2014)"; waitfor 'text="Play"' 60; texts 6
adb logcat -c; t0=$(date +%s); tapx "Play"
for i in $(seq 1 14); do sleep 8; s=$(( $(date +%s)-t0 )); echo "t=${s}s $(adb shell dumpsys media_session | grep -m1 'state=PlaybackState' | grep -o 'state=[A-Z]*\|position=[0-9]*' | head -2 | tr '\n' ' ')"; shot m$i; done
diag "NuvioPlayerDiag.*(prepare begin|error attempt|firstFrame|READY)|MewSourceFailover|cs-load-links-result" 40
