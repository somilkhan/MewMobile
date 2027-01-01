# Row styles: top + last row scrolled (pill clearance)
setp hero.style=classic cards.style=classic nav.style=classic >/dev/null; legacy default
for r in spotlight_first centre_peek two_row_grid expand_on_tap wall; do setp rows.style=$r rows.topTen=off >/dev/null; home0 5; up; sv row_$r "Home source"; toend; s row_${r}_end; done
setp rows.style=classic rows.topTen=first_row >/dev/null; home0 5; up; sv row_top10 "Home source"; toend; s row_top10_end
setp rows.topTen=off >/dev/null
