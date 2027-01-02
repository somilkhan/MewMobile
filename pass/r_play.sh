# Retest: playback. Run 53238513791: Sources is under "More controls" (never opened), the last Back opened the
# Exit-app dialog, and "BUFFERING 0 s" was counted as PASS. Same title/flow as play.sh, with those three fixed.
source /tmp/w/cmd/pass/rlib.sh
setp hero.style=classic details.hero=classic >/dev/null; legacy default; sete cloudStreamAutoPlayEnabled=true >/dev/null; home0 5
tosearch; tq "Search" 0; sleep 1; search "Dune Part Two"; sleep 20; anr; s r3_pb_search; scrollto "CineStream · CloudStream" 20 || echo "PLAY-ROW CineStream not in 20 drags" >> $L; rowcard "CineStream · CloudStream"; sleep 12; anr; waitplay 240; s r3_pb_details; tq "Play" $((H/2)); sleep 45
playcheck first; grep -q 'PLAYCHECK-VERDICT NOT-PLAYED' $L && { sleep 60; playcheck retry; }
diag "MewSourceFailover|NuvioPlayerDiag.*(prepare begin|READY|error attempt)" 6 >> $L; anr; s r3_pb_playing
showctl; b=$(bar); echo "seekbar $b" >> $L; set -- $b; [ -n "$3" ] && adb shell input tap $(( $1 + ($2-$1)/2 )) $3; sleep 8; playcheck after_seek; showctl; anr; s r3_pb_after_seek
tapsources; sleep 10; anr; s r3_pb_sources; lst 30 >> $L; adb shell input keyevent 4; sleep 2
adb shell input keyevent 4; sleep 4; anr; s r3_pb_back_from_player; mini >> $L; backhome r3_pb_back
grep -q 'PLAYCHECK-VERDICT PLAYED' $L || { echo "PLAYBACK NOT VERIFIED (no PLAYED verdict)" >> $L; MISS=$((MISS+1)); }
