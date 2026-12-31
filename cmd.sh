ODIR=qa_20270101/polish3; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh; source /tmp/w/cmd/sz.sh
revive
geom
hh hero.style=marquee hero.height=variant_default meta.layout=classic meta.scope=both
dump; d=$(grep -o 'content-desc="Add [^"]* to library"[^>]*bounds="[^"]*"' u.xml | head -1); echo "D=$d"
set -- $(echo "$d" | grep -o 'bounds="[^"]*"' | grep -o '[0-9]\+' | tr '\n' ' ')
adb shell input tap $((($1+$3)/2)) $((($2+$4)/2)); sleep 0.8; s 20_plus_tapped; dump; grep -o 'content-desc="[^"]*library[^"]*"' u.xml; grep -o 'text="[^"]*\(ibrary\|dded\|atchlist\)[^"]*"' u.xml
hh meta.layout=chip_row meta.scope=both; s 21_home_chip_both; sleep 5; s 21_home_chip_both_b
tostudio; findup 'text="Hero banner"' 4; tq "Hero banner"; sleep 4; findup 'Live Preview' 6; up; sleep 2; s 22_preview_chip_both
hh meta.layout=chip_row meta.scope=details_only; s 23_home_chip_detonly; sleep 5; s 23_home_chip_detonly_b
tostudio; findup 'text="Hero banner"' 4; tq "Hero banner"; sleep 4; findup 'Live Preview' 6; up; sleep 2; s 24_preview_chip_detonly
hh hero.style=classic meta.layout=chip_row meta.scope=both
tostudio; texts 40
for pgn in "Metadata line" "Metadata" "Meta line"; do findup "text=\"$pgn\"" 6 && { tq "$pgn"; break; }; done; sleep 3; s 25_metapage_classic; texts 40; up; s 25_metapage_classic_b; texts 40 | grep -i -E "classic|ignore"
hh hero.style=classic meta.layout=classic meta.scope=both; s 26_classic_defaults
echo FATAL=$(adb logcat -d | grep -c "FATAL EXCEPTION")
