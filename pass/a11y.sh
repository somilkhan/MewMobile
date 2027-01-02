# Removed-style migration, settings persistence after restart, 130% system font
# 1) removed styles stored by an old build (migration level 1): Home renders the successors (canonical ids)
setp hero.style=split_spotlight details.hero=color_field nav.style=minimal_underline cards.style=caption_overlay ui.migrationLevel=1 >/dev/null; getp before_migration
home0 6; sv mig_home "Home source"; herotxt mig_home; axdesc "(Search|Library|Profile)" 4 >> $L; grep -q "content-desc=\"Profile\"" u.xml && echo "A11Y profile tab labelled" >> $L || { echo "A11Y-FAIL profile tab has no content-desc"; WRONG=$((WRONG+1)); }
# then the Studio rewrites the stored ids once it loads (nav reset to classic first: the migrated Expanding label pill
# exposes Profile only as a content-desc (75e79eaa4 adds it), which tostudio's text match cannot tap; nav migration is host-tested)
setp nav.style=classic >/dev/null; getp before_studio; home0 3; tostudio; sleep 3; sv mig_hub "Mew Studio|Your look"; sleep 3; adb shell input keyevent 4; sleep 2; adb shell am force-stop $P; getp after_studio
setp details.hero=color_field >/dev/null; home0 3; tapd "Open details for"; sleep 12; anr; sv mig_details "Play|Resume"
# 2) persistence: change the hero through the Studio UI (saved Cinematic -> Next style), restart, prefs + Home keep it
setp hero.style=marquee details.hero=classic cards.style=classic >/dev/null; home0 3; tostudio; findup 'Hero banner' 8; tqc "Hero banner" $((H/6)); sleep 4; getp before_pick; tapx "Next style" >/dev/null; sleep 3
dump; echo "picked: $(grep -oE 'content-desc="[^"]*, [0-9]+ of [0-9]+"' u.xml | head -1)" >> $L; s persist_pick
adb shell input keyevent 4; sleep 2; adb shell input keyevent 4; sleep 2; getp before_restart; adb shell am force-stop $P; getp after_restart
home0 6; sv persist_home_restart "Home source"; herotxt persist_home_restart
# 3) 130% font: Default hero, Cinematic hero, Filmstrip, a details page, Studio hub
adb shell settings put system font_scale 1.3; echo "FONTSCALE $(adb shell settings get system font_scale)" >> $L; setp hero.style=classic nav.style=classic >/dev/null; legacy default
home0 8; sv font130_default "Home source"; herotxt font130_default
for h in marquee filmstrip; do setp hero.style=$h >/dev/null; home0 8; sv font130_$h "Open details for|Home source|Show featured title"; herotxt font130_$h; done
setp hero.style=classic details.hero=cinematic >/dev/null; sete cinematicDetailHeaderEnabled=true >/dev/null; home0 5; homecard2; waitfor 'content-desc="Back"' 30 >/dev/null; for k in $(seq 1 40); do dump; grep -qE 'text="(Play|Resume)' u.xml && break; sleep 4; done; anr; sv font130_details_cinematic 'content-desc="Back"'; herotxt font130_details_cinematic; up; s font130_details_cinematic_2
home0 3; tostudio; sv font130_hub "Mew Studio"; up; s font130_hub_2
adb shell settings put system font_scale 1.0; setp hero.style=classic details.hero=classic nav.style=classic >/dev/null; sete cinematicDetailHeaderEnabled=false >/dev/null
