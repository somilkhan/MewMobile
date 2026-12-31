source /tmp/w/cmd/lib.sh
P=com.mew.mobile.debug; F=/data/data/$P/shared_prefs/nuvio_player_settings.xml
adb shell am force-stop $P
adb shell "grep -o 'name=\"[a-z_]*_[0-9]\"' $F | head -3"
adb shell "sed -i 's#</map>#    <int name=\"stream_auto_play_fallback_startup_timeout_seconds_1\" value=\"30\" />\n    <int name=\"stream_auto_play_fallback_startup_timeout_seconds_0\" value=\"30\" />\n</map>#' $F && grep startup $F"
adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 25
tapx "Search" 0; sleep 4; tapx "Search" 0; sleep 3
search "Interstellar"; sleep 5
waitfor "Interstellar (2014)" 60
tap "Interstellar (2014)"; waitfor 'text="Play"' 60; texts 3
adb logcat -c; t0=$(date +%s); tapx "Play"
for i in $(seq 1 20); do sleep 9; s=$(( $(date +%s)-t0 )); echo "t=${s}s $(mp)"; [ $((i%4)) = 0 ] && shot /tmp/w/out/cs3v/bf3_$i; done
diag "NuvioPlayerDiag.*(prepare begin|error attempt|firstFrame|READY|mpv_error)|MewSourceFailover|cs-load-links-result" 40
