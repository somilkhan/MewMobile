# Removed-style migration, settings persistence after restart, 130% system font
# 1) removed styles stored by an old build (migration level 1) -> successor on Home, rewritten once the Studio loads
setp hero.style=split_spotlight details.hero=color_field nav.style=minimal_underline ui.migrationLevel=1 >/dev/null; getp before_migration
home0 6; sv mig_home "Home source"; herotxt mig_home; axdesc "(Search|Library)" 4 >> $L
tostudio; sv mig_hub "Mew Studio"; adb shell input keyevent 4; sleep 2; adb shell am force-stop $P; getp after_migration
home0 5; sv mig_home_restart "Home source"
# 2) persistence: change the hero through the Studio UI, restart the app, the stored look and Home keep it
setp hero.style=classic >/dev/null; home0 3; tostudio; tq "Hero banner" $((H/6)); sleep 4; nextxy; [ -n "$NX" ] && adb shell input tap $NX; sleep 3
dump; echo "picked: $(grep -oE 'content-desc="[^"]*, [0-9]+ of [0-9]+"' u.xml | head -1)" >> $L; s persist_pick
adb shell input keyevent 4; sleep 2; adb shell input keyevent 4; sleep 2; getp before_restart; adb shell am force-stop $P; getp after_restart
home0 6; sv persist_home_restart "Home source"; herotxt persist_home_restart
# 3) 130% font: Default hero, Cinematic hero, Filmstrip, a details page, Studio hub
adb shell settings put system font_scale 1.3; setp hero.style=classic nav.style=classic >/dev/null; legacy default
home0 8; sv font130_default "Home source"; herotxt font130_default
for h in marquee filmstrip; do setp hero.style=$h >/dev/null; home0 8; sv font130_$h "Open details for|Home source|Show featured title"; herotxt font130_$h; done
setp hero.style=classic details.hero=cinematic >/dev/null; home0 5; homecard; sleep 12; anr; s font130_details_cinematic; up; s font130_details_cinematic_2
home0 3; tostudio; sv font130_hub "Mew Studio"; up; s font130_hub_2
adb shell settings put system font_scale 1.0; setp hero.style=classic details.hero=classic nav.style=classic >/dev/null
