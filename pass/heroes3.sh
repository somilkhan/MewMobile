# Remaining Mew heroes once each
legacy default
for h in logo_stage mosaic logo_collapse banner_strip; do setp hero.style=$h >/dev/null; home0 6; sv hero_$h "Open details for|Home source"; herotxt hero_$h; done
setp hero.style=classic >/dev/null
