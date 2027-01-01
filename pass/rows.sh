# Row styles: top + last row scrolled (pill clearance)
setp hero.style=classic cards.style=classic nav.style=classic >/dev/null; legacy default
for r in spotlight_first centre_peek two_row_grid expand_on_tap wall; do setp rows.style=$r rows.topTen=off >/dev/null; home0 5; up; sv row_$r "Home source"; toend; sv row_${r}_end "Home source"; done
setp rows.style=classic rows.topTen=first_row | sed "s/^/SETP /" >> $L; home0 5; up; sv row_top10 "Home source"; toend; sv row_top10_end "Home source"
setp rows.topTen=off >/dev/null
