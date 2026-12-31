source /tmp/w/cmd/lib.sh
tapx "Search" 0; sleep 3
search "Interstellar"; sleep 5
waitfor "Interstellar (2014)" 60; grep -o 'text="Interstellar[^"]*"' u.xml | head -3
tap "Interstellar (2014)"; waitfor 'text="Play"' 60
adb logcat -c; t0=$(date +%s); tapx "Play"
for i in $(seq 1 22); do sleep 9; s=$(( $(date +%s)-t0 )); echo "t=${s}s $(mp) | $(adb exec-out uiautomator dump /dev/tty 2>/dev/null | grep -o 'trying [^\"]*\|Source failed[^\"]*\|Playback error' | head -2 | tr '\n' ' ')"; [ $((i%3)) = 0 ] && shot /tmp/w/out/cs3v/bf_$i; done
diag "NuvioPlayerDiag.*(prepare begin|error attempt|firstFrame|READY|mpv_error)|MewSourceFailover|cs-load-links-result" 60
