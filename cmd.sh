source /tmp/w/cmd/dlib.sh
rm -f $D/hero_*.png $D/dbg*.png
hs nav.style=classic cards.style=classic hero.style=classic; s hero_02_Default_Mew_banner
n=2
for o in "Cinematic:marquee" "Poster_card:split_spotlight" "3D_carousel:peek_carousel" "Spotlight:editorial" "Billboard:logo_stage" "Banner_strip:banner_strip" "Filmstrip:filmstrip" "Mosaic:mosaic"; do
  n=$((n+1)); hs hero.style=${o#*:}; s hero_$(printf %02d $n)_${o%%:*}
done
hs hero.style=classic
for o in classic:Classic meta_line:Title_under caption_overlay:Caption_overlay ambient:Glass backdrop_title:Backdrop progress:Progress info_card:Info_card art_only:Art_only; do
  hs cards.style=${o%%:*}; adb shell input swipe 540 1800 540 900 400; sleep 3; s cards_${o#*:}
done
hs cards.style=classic
for o in classic:Classic split_search:Split_search expanding_label:Expanding_label icon_dock:Icon_dock minimal_underline:Docked_bar side_rail:Side_rail orb:Orb; do
  hs nav.style=${o%%:*}; s nav_${o#*:}
done
hs nav.style=classic
