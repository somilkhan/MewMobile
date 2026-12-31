source /tmp/w/cmd/lib.sh
search "Interstellar"; sleep 5
waitfor "Interstellar (2014)" 60; grep -o 'text="Interstellar[^"]*"' u.xml | head -5
tap "Interstellar (2014)"; sleep 15; texts 10; shot bdet
adb logcat -c; t0=$(date +%s); tapx "Play"
for i in $(seq 1 12); do sleep 8; s=$(( $(date +%s)-t0 )); dump; echo "t=${s}s $(grep -o 'text="[0-9:]* / [0-9:]*"\|Trying next source[^"]*\|Finding[^"]*\|Playback error' u.xml | head -3 | tr '\n' ' ')"; shot b$i; done
diag "NuvioPlayerDiag|MewSourceFailover|cs-load-links-result|PlaybackException" 40
texts 25
