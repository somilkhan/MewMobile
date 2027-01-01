# Studio hub + Details page with each style (picker + live preview), compare held/released, Hero banner page
# Each page opens from a fresh hub at the top (c740972fe phone: hub() left the list at the end, so "Details" was NOTFOUND)
setp hero.style=classic details.hero=classic >/dev/null; legacy default; sete cinematicDetailHeaderEnabled=false >/dev/null; home0 5
tostudio; sv hub_1 "Mew Studio"; up; s hub_2; up; s hub_3; toend; s hub_end
home0 3; tostudio; tq "Details page" $((H/6)); sleep 4; sv studio_details_0 "Next style"
nextxy; for k in $(seq 1 4); do [ -n "$NX" ] && adb shell input tap $NX; sleep 2.5; dump; echo "details pick $k: $(grep -oE 'content-desc="[^"]*, [0-9]+ of [0-9]+"' u.xml | head -1)" >> $L; s studio_details_s$k; done
# compare only means something once the pick differs from the saved look (622d462d1: held == released on Default)
cmp studio_details_cmp
home0 3; tostudio; tq "Hero banner" $((H/6)); sleep 5; sv studio_hero_0 "Next style"; nextxy; [ -n "$NX" ] && adb shell input tap $NX; sleep 3; s studio_hero_pick1; cmp studio_hero_cmp
setp details.hero=classic >/dev/null; sete cinematicDetailHeaderEnabled=false >/dev/null
