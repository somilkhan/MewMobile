# Default hero next to the upstream-equivalent Original banner over 8 pages, so both a series and a movie are shown
# (622d462d1 tablet heroes: p1-p4 were all movies). Tablet settle 15 s.
SETTLE=8; [ $DEV = tablet ] && SETTLE=15
setp rows.style=classic rows.topTen=off cards.style=classic nav.style=classic hero.style=classic >/dev/null
sete compactHeroMetadata=true showHeroOverview=true >/dev/null
legacy default; home0 $SETTLE; heropages pair_default 8
legacy original; home0 $SETTLE; heropages pair_original 8
legacy default
