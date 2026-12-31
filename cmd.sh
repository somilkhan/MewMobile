source /tmp/w/cmd/dlib.sh
hs hero.style=banner_strip; s hero_08_Banner_strip
for o in caption_overlay:Caption_overlay progress:Progress art_only:Art_only; do
  hs hero.style=classic cards.style=${o%%:*}; sw 1700 700 800; s cards_${o#*:}
done
hs cards.style=classic
for o in classic:Classic split_search:Split_search expanding_label:Expanding_label icon_dock:Icon_dock; do
  hs nav.style=${o%%:*}; s nav_${o#*:}
done
