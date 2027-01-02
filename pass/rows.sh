# Row styles (cycle 3): top + last row (status-bar scrim, header width), FAB hidden on scroll-down / back on scroll-up,
# Centre peek snap (before/after one horizontal fling), Expand on tap before/expanded/animator 0, Top 10 ranked row
setp hero.style=classic cards.style=classic nav.style=classic >/dev/null; legacy default
rowfling(){ local y=$(homecard_y); [ "$y" -gt 0 ] || return 0; adb shell input swipe $((W*80/100)) $((y+W/4)) $((W*45/100)) $((y+W/4)) 250; sleep 2.5; }
for r in spotlight_first centre_peek two_row_grid wall; do setp rows.style=$r rows.topTen=off >/dev/null; home0 5; up; sv row_$r "Home source"
  [ $r = centre_peek ] && { y=$(homecard_y); [ "$y" -gt 0 ] && vdrag $y $((H*30/100)) 600; sleep 3; s row_centre_peek_rest; rowfling; s row_centre_peek_snapped; }
  toend; fabstate row_${r}_end_scrolldown; sv row_${r}_end "Home source"; vdrag $((H*40/100)) $((H*60/100)) 500; sleep 2; fabstate row_${r}_scrollup; s row_${r}_scrollup; done
setp rows.style=expand_on_tap rows.topTen=off >/dev/null; home0 5; up; sv row_expand_on_tap "Home source"
homecard_pos(){ local k y; for k in 1 2 3; do y=$(homecard_y); [ "$y" -gt 0 ] && [ "$y" -lt $((H*55/100)) ] && break; [ "$y" -gt 0 ] && vdrag $y $((H*35/100)) 600 || vdrag $((H*70/100)) $((H*40/100)) 500; sleep 2; done; sleep 3; }
homecard_pos; s row_expand_on_tap_before; homecard2; sleep 1.5; s row_expand_on_tap_expanded; sleep 2; s row_expand_on_tap_expanded_2
ondetails && { echo "EXPAND-TAP opened details (no in-row expand)" | tee -a $L; WRONG=$((WRONG+1)); adb shell input keyevent 4; sleep 2; }
anim0 0; home0 5; up; homecard_pos; s row_expand_on_tap_a0_before; homecard2; sleep 1; s row_expand_on_tap_a0_expanded; anim0 1
ondetails && { echo "EXPAND-TAP a0 opened details" | tee -a $L; WRONG=$((WRONG+1)); adb shell input keyevent 4; sleep 2; }
# Top 10 on the first rendered catalog row: shoot Home at the top (no scroll) and after one drag; log MewTopTen lines
setp rows.style=classic rows.topTen=first_row | sed "s/^/SETP /" >> $L; home0 6; sv row_top10_top "Home source"; topten_log
up; sv row_top10 "Home source"; homecard_pos; s row_top10_row; topten_log 4
grep -q "TOPTEN .*ranked=true" $L && echo "TOPTEN-CHECK ranked row composed (ranked=true logged)" >> $L || echo "TOPTEN-CHECK no ranked=true line" >> $L
toend; sv row_top10_end "Home source"
setp rows.topTen=off >/dev/null
