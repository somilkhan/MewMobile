# Mew hero fact row (0f0db0a11): CloudStream previews carry no year/genres, the row fills from item details once
# MetaDetailsRepository.fetch returns (CloudStream details take 30-90 s on this emulator). Animator 0 = no auto-advance.
legacy default; anim0 0
for h in marquee peek_carousel; do setp hero.style=$h >/dev/null; home0 6; sv facts_${h}_6s "Open details for|Home source"; herotxt facts_${h}_6s
  sleep 70; sv facts_${h}_76s "Open details for|Home source"; herotxt facts_${h}_76s; done
anim0 1; setp hero.style=classic >/dev/null
