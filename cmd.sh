source /tmp/w/cmd/dlib.sh
setp nav.style=classic cards.style=classic hero.style=classic; launch 22; s hero_02_Default_Mew_banner
n=2
for o in "Cinematic:marquee" "Poster_card:split_spotlight" "3D_carousel:peek_carousel" "Spotlight:editorial" "Billboard:logo_stage" "Banner_strip:banner_strip" "Filmstrip:filmstrip" "Mosaic:mosaic"; do
  n=$((n+1)); setp hero.style=${o#*:} >/dev/null; launch 20; s hero_$(printf %02d $n)_${o%%:*}
done
