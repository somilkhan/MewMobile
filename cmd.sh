source /tmp/w/cmd/dlib.sh
hs nav.style=classic cards.style=classic hero.style=classic; s hero_02_Default_Mew_banner
n=2
for o in "Cinematic:marquee" "Poster_card:split_spotlight" "3D_carousel:peek_carousel" "Spotlight:editorial" "Billboard:logo_stage"; do
  n=$((n+1)); hs hero.style=${o#*:}; s hero_$(printf %02d $n)_${o%%:*}
done
