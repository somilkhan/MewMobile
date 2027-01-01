# Home end (pill clearance at the last row) with Wall + Top 10 first row; Home is long (50+ CloudStream shelves), so up to 160 drags
setp hero.style=classic cards.style=classic nav.style=classic rows.style=wall rows.topTen=first_row | sed "s/^/SETP /" >> $L; legacy default
home0 5; up; sv row_top10_wall "Home source"; toend 160 10; sv row_wall_last "Home source"; vdrag $((H*60/100)) $((H*40/100)) 500; sleep 2; s row_wall_last_b
setp rows.style=classic rows.topTen=off >/dev/null
