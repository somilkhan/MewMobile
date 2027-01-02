# r_play3 (phone): as r_play2, but the phone overflow ">" (content-desc "More controls", PlayerControlActions.kt) never
# showed up in a uiautomator dump while the overlay was up, so it is tapped at its on-screen position
# (r3_pb_after_seek.png: ~[499,989] in 2400x1080 landscape) right after showing the overlay.
# Retest: Sources in the player toolbar. In run 53256835257 playback was proven (PLAYED on phone and tablet) but
# "More controls" was tapped after the overlay had auto-hidden, so the Sources entry was never seen. Here the
# overlay is shown and More controls is tapped in the same breath, from coordinates read off a live dump.
source /tmp/w/cmd/pass/rlib.sh
cxy(){ python3 - "$1" <<'P'
import re,sys; s=open('u.xml').read(); q=re.escape(sys.argv[1])
m=re.search(r'(?:text|content-desc)="'+q+r'"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',s)
print('%d %d'%((int(m[1])+int(m[3]))//2,(int(m[2])+int(m[4]))//2) if m else '')
P
}
tapsources2(){ local k xy mx=; for k in 1 2 3 4 5; do adb shell input tap $((W/2)) $((H/3)); sleep 0.7; dump
  xy=$(cxy "Sources"); [ -n "$xy" ] && { echo "SOURCES direct try=$k at $xy" >> $L; adb shell input tap $xy; return 0; }
  [ -z "$mx" ] && mx=$(cxy "More controls"); [ -z "$mx" ] && mx="499 989"
  if [ -n "$mx" ]; then echo "MORE-CONTROLS try=$k at $mx" >> $L; adb shell input tap $((W/2)) $((H/3)); sleep 0.5; adb shell input tap $mx; sleep 1.5; dump
    grep -oE '(text|content-desc)="[^"]+"' u.xml | head -24 | sed 's/^/MORE /' >> $L; s r3b_pb_more_$k
    xy=$(cxy "Sources"); [ -n "$xy" ] && { echo "SOURCES in More controls try=$k at $xy" >> $L; adb shell input tap $xy; return 0; }; sleep 3; fi
  done; echo "NOTFOUND 'Sources'" >> $L; MISS=$((MISS+1)); return 1; }
setp hero.style=classic details.hero=classic >/dev/null; legacy default; sete cloudStreamAutoPlayEnabled=true >/dev/null; home0 5
tosearch; tq "Search" 0; sleep 1; search "Dune Part Two"; sleep 20; anr; scrollto "CineStream · CloudStream" 20 || echo "PLAY-ROW CineStream not in 20 drags" >> $L; rowcard "CineStream · CloudStream"; sleep 12; anr; waitplay 240; tq "Play" $((H/2)); sleep 45
playcheck first; grep -q 'PLAYCHECK-VERDICT NOT-PLAYED' $L && { sleep 60; playcheck retry; }; s r3b_pb_playing
if tapsources2; then sleep 4; dump; grep -oE '(text|content-desc)="[^"]+"' u.xml | head -30 | sed 's/^/PANEL /' >> $L; s r3b_pb_sources_panel
  grep -qE 'text="Sources"' u.xml && echo "SOURCES-OPENED panel title present" >> $L || { echo "SOURCES panel title missing" >> $L; MISS=$((MISS+1)); }; adb shell input keyevent 4; sleep 2; fi
adb shell input keyevent 4; sleep 4; anr; s r3b_pb_back_from_player; backhome r3b_pb_back
grep -q 'PLAYCHECK-VERDICT PLAYED' $L || { echo "PLAYBACK NOT VERIFIED (no PLAYED verdict)" >> $L; MISS=$((MISS+1)); }
