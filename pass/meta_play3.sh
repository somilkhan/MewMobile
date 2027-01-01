# v2 toggle ON: playback from an add-on-enriched CloudStream details page opened from the Home hero
# (v3: meta_play2 a9e5465b1 'Play' opened the stream picker, not the player -> tap 'Play best for this device')
source /tmp/w/cmd/pass/mlib.sh; setmeta true; sete cloudStreamAutoPlayEnabled=true >/dev/null
heroopen play_on Movie 20; sleep 6; detok mp_details; herotxt mp_details; dump; grep -o 'text="via [^"]*"' u.xml | head -1 | sed 's/^/VIA mp_details /' >> $L
scrollto 'Metadata: ' 3; echo "SRC mp_details: $(srcline)" | tee -a $L; s mp_details_src; for k in 1 2 3; do vdrag $((H/3)) $((H*7/8)) 400; sleep 0.5; done
dump; b=$(grep -oE 'text="(Resume[^"]*|Play[^"]*)"' u.xml | head -1 | sed 's/text="//;s/"$//'); echo "PLAYBTN '$b'" >> $L
adb logcat -c; [ -n "$b" ] && tq "$b" $((H/4)); sleep 12; anr; s mp_picker; dump; grep -q "Play best for this device" u.xml && { tq "Play best for this device"; echo "PICKER -> Play best" >> $L; }; sleep 45; echo "play state: $(mp)" >> $L
diag "MewSourceFailover|NuvioPlayerDiag.*(prepare begin|READY|error attempt)|cs-load-links-result" 10 >> $L; anr; s mp_playing
showctl; b=$(bar); set -- $b; [ -n "$3" ] && adb shell input tap $(( $1 + ($2-$1)/2 )) $3; sleep 8; echo "after seek to 50%: $(mp)" >> $L; showctl; anr; s mp_after_seek
showctl; tq "Sources" 0; sleep 10; anr; s mp_sources; lst 30 >> $L; adb shell input keyevent 4; sleep 2
adb shell input keyevent 4; sleep 4; anr; s mp_back; mini >> $L; adb shell input keyevent 4; sleep 3; adb shell input keyevent 4; sleep 3; anr; s mp_back_home
dump; grep -q 'Home source' u.xml && echo "BACK-NAV reached Home" >> $L || echo "BACK-NAV not at Home" >> $L
echo "PLAYCHECK $(grep -c 'play state: PLAYING\|after seek to 50%: PLAYING' $L) playing-lines" >> $L
setmeta false; rm -f /tmp/inst_*
