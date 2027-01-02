# anr before every frame: the player ANRs on this software-GPU emulator (622d462d1 phone a1 pb_after_seek)
# cycle 3: small 720x1280 never reached the CineStream row (10 drags) and showctl tapped x=1200 (off screen): 20 drags, showctl at W/2,H/4 (hlib)
# Playback regression: CloudStream title plays, seek, Sources (failover), mini player, back navigation
setp hero.style=classic details.hero=classic >/dev/null; legacy default; sete cloudStreamAutoPlayEnabled=true >/dev/null; home0 5
tosearch; tq "Search" 0; sleep 1; search "Dune Part Two"; sleep 20; anr; s pb_search; scrollto "CineStream · CloudStream" 20 || echo "PLAY-ROW CineStream not in 20 drags" >> $L; rowcard "CineStream · CloudStream"; sleep 12; anr; s pb_details; tq "Play" $((H/2)); sleep 45
echo "play state: $(mp)" >> $L; diag "MewSourceFailover|NuvioPlayerDiag.*(prepare begin|READY|error attempt)" 6 >> $L; anr; s pb_playing
showctl; b=$(bar); echo "seekbar $b" >> $L; set -- $b; [ -n "$3" ] && adb shell input tap $(( $1 + ($2-$1)/2 )) $3; sleep 8; echo "after seek to 50%: $(mp)" >> $L; showctl; anr; s pb_after_seek
showctl; tq "Sources" 0; sleep 10; anr; s pb_sources; lst 30 >> $L; adb shell input keyevent 4; sleep 2
adb shell input keyevent 4; sleep 4; anr; s pb_back_from_player; mini >> $L; echo "state: $(mp)" >> $L
adb shell input keyevent 4; sleep 3; anr; s pb_back2; mini >> $L; adb shell input keyevent 4; sleep 3; anr; s pb_back3; dump; grep -q 'Home source' u.xml && echo "BACK-NAV reached Home" >> $L || echo "BACK-NAV not at Home" >> $L
