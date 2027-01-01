# Filmstrip at animator 0 (0s/8s; it hides the Home source chip by design, so verify the strip), then Marquee + Editorial as 3 frames 3s apart (separate crossfade frames from settled ones)
legacy default
anim0 0; setp hero.style=filmstrip >/dev/null; home0 2; sv a0_filmstrip_0s "Show featured title"; herotxt a0_filmstrip_0s; sleep 8; sv a0_filmstrip_8s "Show featured title"; herotxt a0_filmstrip_8s; anim0 1
for h in marquee editorial; do setp hero.style=$h >/dev/null; home0 6; for k in 1 2 3; do sv hero_${h}_f$k "Open details for|Home source"; herotxt hero_${h}_f$k; sleep 3; done; done
setp hero.style=classic >/dev/null
