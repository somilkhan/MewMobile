source /tmp/w/cmd/lib.sh
tapx "Go back"; sleep 3; texts 6
waitfor 'text="Play"' 30 || { adb shell input keyevent 4; sleep 3; texts 6; }
adb logcat -c; t0=$(date +%s); tapx "Play"
for i in $(seq 1 18); do sleep 9; s=$(( $(date +%s)-t0 )); echo "t=${s}s $(mp)"; [ $((i%3)) = 0 ] && shot /tmp/w/out/cs3v/bf2_$i; done
diag "NuvioPlayerDiag.*(prepare begin|error attempt|firstFrame|READY|mpv_error)|MewSourceFailover|cs-load-links-result" 40
