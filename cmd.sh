source /tmp/w/cmd/lib.sh
adb logcat -c; t0=$(date +%s); tapx "Grilled"; sleep 6; texts 15 | cut -c1-100
dump; grep -q 'text="Play' u.xml && tapx "Play S2 E2"
for i in $(seq 1 13); do sleep 9; s=$(( $(date +%s)-t0 )); echo "t=${s}s $(adb shell dumpsys media_session | grep -m1 'state=PlaybackState' | grep -o 'state=[A-Z]*\|position=[0-9]*' | head -2 | tr '\n' ' ')"; shot g$i; done
diag "NuvioPlayerDiag.*(prepare begin|error attempt|firstFrame|READY|mpv_error)|MewSourceFailover|cs-load-links-result" 25
