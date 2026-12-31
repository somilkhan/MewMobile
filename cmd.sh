source /tmp/w/cmd/dlib.sh
for o in "04:Poster_card:split_spotlight" "08:Banner_strip:banner_strip" "09:Filmstrip:filmstrip" "10:Mosaic:mosaic"; do
  IFS=: read a b c <<<"$o"; hs hero.style=$c; s hero_${a}_$b
done
for o in classic:Classic meta_line:Title_under caption_overlay:Caption_overlay ambient:Glass; do
  hs hero.style=classic cards.style=${o%%:*}; adb shell input swipe 540 1700 540 700 800; sleep 3; s cards_${o#*:}
done
