source /tmp/w/cmd/lib.sh
adb logcat -c; t0=$(date +%s); tapx "Play"
for i in $(seq 1 14); do sleep 8; s=$(( $(date +%s)-t0 )); dump; echo "t=${s}s $(grep -o 'text="[0-9:]* / [0-9:]*"\|Trying next source[^"]*\|Finding[^"]*\|Playback error\|text="Sources"' u.xml | head -4 | tr '\n' ' ')"; shot b$i; done
diag "NuvioPlayerDiag|MewSourceFailover|cs-load-links-result|PlaybackException" 50
texts 25
