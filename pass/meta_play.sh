# toggle ON: CloudStream playback start, seek, Sources (failover), back to Home (same flow as pass/play.sh)
source /tmp/w/cmd/pass/mlib.sh; setmeta true; sete cloudStreamAutoPlayEnabled=true >/dev/null; home0 5
tosearch; tq "Search" 0; sleep 1; search "Dune Part Two"; sleep 20; anr; s mp_search; rowcard "CineStream · CloudStream"; sleep 15; anr; sv mp_details 'CloudStream'; echo "SRC mp_details: $(srcline)" | tee -a $L
tq "Play" $((H/2)); sleep 45; echo "play state: $(mp)" >> $L; diag "MewSourceFailover|NuvioPlayerDiag.*(prepare begin|READY|error attempt)" 8 >> $L; anr; s mp_playing
showctl; b=$(bar); set -- $b; [ -n "$3" ] && adb shell input tap $(( $1 + ($2-$1)/2 )) $3; sleep 8; echo "after seek to 50%: $(mp)" >> $L; showctl; anr; s mp_after_seek
showctl; tq "Sources" 0; sleep 10; anr; s mp_sources; lst 30 >> $L; adb shell input keyevent 4; sleep 2
adb shell input keyevent 4; sleep 4; anr; s mp_back; mini >> $L; adb shell input keyevent 4; sleep 3; adb shell input keyevent 4; sleep 3; anr; s mp_back_home
dump; grep -q 'Home source' u.xml && echo "BACK-NAV reached Home" >> $L || echo "BACK-NAV not at Home" >> $L
# leave the device for the Studio session: toggle off and force their APK to reinstall on the next chunk
setmeta false; rm -f /tmp/inst_*
