ODIR=design_20270101/surfaces/v1; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh; source /tmp/w/cmd/sz.sh
revive; geom
had=$(adb shell pm list packages | grep -c $P); inst 53063140442; [ "$had" = 0 ] && restore
dd(){ hs details.hero=$1 >/dev/null; dump; if grep -q 'text="View Details"' u.xml; then tapx "View Details"; else tapx "Open details for" 0; fi; waitfor 'CloudStream\|Movie Details\|Series Details\|Cast\|Play' 40 >/dev/null; sleep 5; s det_$1; up; up; sleep 1; s det_$1_scroll; }
for h in classic poster_split immersive_sheet color_field magazine; do dd $h; done
setp details.hero=poster_split >/dev/null; launch 4; waitfor "Home source" 45 >/dev/null; sleep 6; openinc; s cs_poster_split; dump; grep -o 'text="via [^"]*"' u.xml
setp details.hero=magazine >/dev/null; launch 4; waitfor "Home source" 45 >/dev/null; sleep 6; openinc; s cs_magazine
setp details.hero=classic >/dev/null
for c in meta_line caption_overlay backdrop_title art_only; do hs cards.style=$c >/dev/null; up; up; sleep 2; s card_$c; done
setp cards.style=classic >/dev/null
for n in expanding_label split_search minimal_underline; do hs nav.style=$n >/dev/null; sleep 2; s nav_$n; tq "Search"; sleep 2; s nav_${n}_search; done
setp nav.style=classic details.hero=poster_split >/dev/null; launch 4; waitfor "Home source" 45 >/dev/null; sleep 5
tostudio; s hub_top; findup 'text="Details page"\|text="Details"' 4; s hub_details_row; dump; grep -o 'text="[^"]*"' u.xml | head -60
setp details.hero=classic >/dev/null
echo FATAL=$(adb logcat -d | grep -c "FATAL EXCEPTION"); adb logcat -d | grep -A8 "FATAL EXCEPTION" | head -30
