# Playback regression: CloudStream title plays, seek, Sources (failover), mini player, back navigation
setp hero.style=classic details.hero=classic >/dev/null; legacy default; sete cloudStreamAutoPlayEnabled=true >/dev/null; home0 5
tosearch; tq "Search" 0; sleep 1; search "Dune Part Two"; sleep 20; s pb_search; rowcard "CineStream · CloudStream"; sleep 12; s pb_details; tq "Play" $((H/2)); sleep 45
echo "play state: $(mp)" >> $L; diag "MewSourceFailover|NuvioPlayerDiag.*(prepare begin|READY|error attempt)" 6 >> $L; s pb_playing
showctl; b=$(bar); echo "seekbar $b" >> $L; set -- $b; [ -n "$3" ] && adb shell input tap $(( $1 + ($2-$1)/2 )) $3; sleep 8; echo "after seek to 50%: $(mp)" >> $L; showctl; s pb_after_seek
showctl; tq "Sources" 0; sleep 10; s pb_sources; lst 30 >> $L; adb shell input keyevent 4; sleep 2
adb shell input keyevent 4; sleep 4; s pb_back_from_player; mini >> $L; echo "state: $(mp)" >> $L
adb shell input keyevent 4; sleep 3; s pb_back2; mini >> $L; adb shell input keyevent 4; sleep 3; s pb_back3; dump; grep -q 'Home source' u.xml && echo "BACK-NAV reached Home" >> $L || echo "BACK-NAV not at Home" >> $L
