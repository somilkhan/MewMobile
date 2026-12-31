source /tmp/w/cmd/lib.sh
adb logcat -d -v time > full.log
grep -aE "NuvioPlayerDiag|MewSourceFailover|cs-load-links|Toast|PlayerScreen|SourceFallback|Fallback" full.log | grep -av "	at\|mpv_log" | cut -c1-230 | head -60
