# Home heroes: Default (Mew banner) next to Original (upstream look) with the same items, legacy tiles, animator-0 Peek/Filmstrip
SETTLE=8; [ $DEV = tablet ] && SETTLE=15
setp rows.style=classic rows.topTen=off cards.style=classic nav.style=classic >/dev/null
sete compactHeroMetadata=true showHeroOverview=true >/dev/null
legacy default; home0 $SETTLE; sv default_home "Home source"; heropages default 4
legacy original; home0 $SETTLE; heropages original_upstream 4
legacy default; sete compactHeroMetadata=false >/dev/null; home0 $SETTLE; heropages default_full_meta 2; sete compactHeroMetadata=true >/dev/null
legacy poster_art; home0 $SETTLE; heropages poster_art 2
legacy showcase; home0 $SETTLE; heropages showcase 2
legacy default
for h in peek_carousel filmstrip; do anim0 0; setp hero.style=$h >/dev/null; launch 4; waitfor "Home source" 60 >/dev/null; anr; dn; s a0_${h}_0s; sleep 8; s a0_${h}_8s; anim0 1; done
for h in marquee editorial logo_stage mosaic logo_collapse banner_strip; do setp hero.style=$h >/dev/null; home0 6; herotxt $h; s hero_$h; done
legacy default
