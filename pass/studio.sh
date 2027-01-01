# Studio hub + Details page with each style (picker + live preview), Compare-with-Default on both pages, Hero banner page
# Each page opens from a fresh hub at the top (c740972fe phone: hub() left the list at the end, so "Details" was NOTFOUND)
setp hero.style=classic details.hero=classic >/dev/null; legacy default; sete cinematicDetailHeaderEnabled=false >/dev/null; home0 5
tostudio; sv hub_1 "Mew Studio"; up; s hub_2; up; s hub_3; toend; s hub_end
# Details: saved look = Magazine so the split compare shows Classic | Yours (ec5b577f5: hold on "Live preview" did nothing here)
setp details.hero=magazine >/dev/null; home0 3; tostudio; tq "Details page" $((H/6)); sleep 4; sv studio_details_0 "Next style"
split studio_details_cmp
nextxy; for k in $(seq 1 4); do [ -n "$NX" ] && adb shell input tap $NX; sleep 2.5; dump; echo "details pick $k: $(grep -oE 'content-desc="[^"]*, [0-9]+ of [0-9]+"' u.xml | head -1)" >> $L; s studio_details_s$k; done
# Hero: hold compare exists only on Studio heroes (ec5b577f5 picked Original banner, so held == released); save Cinematic (marquee) first
setp hero.style=marquee >/dev/null; home0 3; tostudio; tq "Hero banner" $((H/6)); sleep 5; sv studio_hero_0 "Next style"; cmp studio_hero_cmp; split studio_hero_cmp
nextxy; [ -n "$NX" ] && adb shell input tap $NX; sleep 3; s studio_hero_pick1
setp hero.style=classic details.hero=classic >/dev/null; sete cinematicDetailHeaderEnabled=false >/dev/null
