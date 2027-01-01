# Animator-0 Peek / Filmstrip at 0s and 8s, then the other Mew heroes once each
legacy default
for h in peek_carousel filmstrip; do anim0 0; setp hero.style=$h >/dev/null; home0 2; sv a0_${h}_0s "Home source"; herotxt a0_${h}_0s; sleep 8; sv a0_${h}_8s "Home source"; herotxt a0_${h}_8s; anim0 1; done
for h in marquee editorial logo_stage mosaic logo_collapse banner_strip; do setp hero.style=$h >/dev/null; home0 6; sv hero_$h "Home source"; herotxt hero_$h; done
setp hero.style=classic >/dev/null
