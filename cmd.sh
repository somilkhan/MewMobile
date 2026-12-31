ODIR=qa_20270101/polish3; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh; source /tmp/w/cmd/sz.sh
revive
hh hero.style=marquee
dump; d=$(grep -o 'content-desc="Add [^"]* to library"[^>]*bounds="[^"]*"' u.xml | head -1); echo "D=${d%% checkable*}"
set -- $(echo "$d" | grep -o 'bounds="[^"]*"' | grep -o '[0-9]\+' | tr '\n' ' ')
adb logcat -c; adb shell input tap $((($1+$3)/2)) $((($2+$4)/2)); sleep 0.4; s 27_plus_04; sleep 3; s 27_plus_3s; dump; grep -o 'content-desc="[^"]*library[^"]*"' u.xml; grep -o 'text="[^"]\+"' u.xml | head -12
adb logcat -d | grep -i -E "library|watchlist" | tail -5
tapx "Library"; sleep 4; s 28_library; texts 25
tosearch; tq "Search" 0; sleep 1; search "Animal"; sleep 25; rowcard "MoviesDrive · CloudStream"; sleep 20; dump
if grep -q 'text="Resume"' u.xml; then tapx "Resume"; else tapx "Play"; fi
for i in $(seq 1 30); do sleep 2; st=$(mp); echo "$st" | grep -q PLAYING && break; done; echo "$st"; sleep 4; mp; s 29_cs_plays
adb shell input keyevent 127
echo FATAL=$(adb logcat -d | grep -c "FATAL EXCEPTION")
