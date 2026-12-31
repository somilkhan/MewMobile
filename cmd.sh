source /tmp/w/cmd/lib.sh
adb logcat -c; t0=$(date +%s); tapx "Resume"
for i in $(seq 1 20); do sleep 9; s=$(( $(date +%s)-t0 )); echo "t=${s}s $(mp)"; [ $((i%4)) = 0 ] && shot /tmp/w/out/cs3v/bf4_$i; done
diag "NuvioPlayerDiag.*(prepare begin|error attempt|firstFrame|READY|mpv_error)|MewSourceFailover|cs-load-links-result" 40
