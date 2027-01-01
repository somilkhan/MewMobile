# Home heroes: Default (Mew banner) next to Original (the legacy upstream-style banner) on the same items, legacy tiles
SETTLE=8; [ $DEV = tablet ] && SETTLE=15
setp rows.style=classic rows.topTen=off cards.style=classic nav.style=classic >/dev/null
sete compactHeroMetadata=true showHeroOverview=true >/dev/null
legacy default; home0 $SETTLE; sv default_home "Home source"; heropages default 4
legacy original; home0 $SETTLE; heropages original_upstream 4
legacy default; sete compactHeroMetadata=false >/dev/null; home0 $SETTLE; heropages default_full_meta 3; sete compactHeroMetadata=true >/dev/null
legacy poster_art; home0 $SETTLE; heropages poster_art 2
legacy showcase; home0 $SETTLE; heropages showcase 2
legacy default
