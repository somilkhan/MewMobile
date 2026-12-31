source /tmp/w/cmd/qlib.sh
revive
for c in meta_line:TitleUnder caption_overlay:Overlay ambient:Glass backdrop_title:Backdrop progress:Progress info_card:InfoCard art_only:ArtOnly; do
  hs cards.style=${c%%:*} hero.style=classic >/dev/null; adb shell input swipe 540 1500 540 900 400; sleep 3; s 60_home_cards_${c#*:}; done
setp cards.style=classic >/dev/null 2>&1
for v in split_search:Split expanding_label:Expanding icon_dock:IconDock minimal_underline:Docked side_rail:SideRail orb:Orb; do
  hs nav.style=${v%%:*} >/dev/null; s 61_home_nav_${v#*:}; done
setp nav.style=classic >/dev/null 2>&1
adb logcat -d | grep -E "FATAL EXCEPTION" -A5 | tail -8
