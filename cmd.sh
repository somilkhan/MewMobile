source /tmp/w/cmd/qlib.sh
dumpprefs | head -c 600; echo
adb shell cat $CF | grep -o 'heroEnabled[^,]*'
setp nav.style=classic >/dev/null 2>&1; sethero false; launch 4; waitfor "Home source" 45 >/dev/null; sleep 8; up3; s 40_home_upstreamHeroOff_classic; texts 8
spage "Hero banner"; s 41_heropage_upstreamOff; texts 14
for j in $(seq 1 8); do tapx "Previous style" >/dev/null; sleep 0.4; done; s 41b_heropage_first_tile; dump; grep -o 'content-desc="[^"]*, [0-9]* of [0-9]*"' u.xml | head -20
pick "Cinematic"; s 42_heropage_picked_cinematic; texts 10
adb shell cat $CF | grep -o 'heroEnabled[^,]*'; dumpprefs | grep -o '"hero":{[^}]*}'
home; s 43_home_cinematic_via_ui_upstreamOff; texts 10
for st in split_spotlight:PosterCard peek_carousel:Carousel3D editorial:Spotlight logo_stage:Billboard banner_strip:BannerStrip filmstrip:Filmstrip mosaic:Mosaic marquee:Cinematic; do
  hs hero.style=${st%%:*} >/dev/null; s 44_home_hero_${st#*:}; done
sethero true; hs hero.style=classic >/dev/null; s 45_home_default_upstreamHeroOn
adb logcat -d | grep -E "FATAL EXCEPTION" -A5 | tail -8
