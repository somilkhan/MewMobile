# Cycle-3 retest helpers (/root, release/1.3.0 fa9e6ffff, APK run 53238465521). Source after plib.sh.
# Each fixes a harness fault found in emulator run 53238513791; the app UI is unchanged.
# navtop: top y of the floating nav pill (lowest-screen Home/Search/Library/Profile nav items), H if none
navtop(){ dump; python3 - $H <<'P'
import re,sys; s=open('u.xml').read(); H=int(sys.argv[1])
ys=[int(m.group(1)) for m in re.finditer(r'content-desc="(?:Home|Search|Library|Profile|SportsHub)"[^>]*bounds="\[\d+,(\d+)\]',s) if int(m.group(1))>H*0.7]
print(min(ys) if ys else H)
P
}
ycenter(){ python3 - "$1" <<'P'
import re,sys; s=open('u.xml').read()
m=re.search(r'text="'+re.escape(sys.argv[1])+r'"[^>]*bounds="\[\d+,(\d+)\]\[\d+,(\d+)\]"',s)
print((int(m.group(1))+int(m.group(2)))//2 if m else -1)
P
}
# navclear TEXT: findup only proves TEXT is in the dump; at 130 % the "Mew Studio" row sat under the floating nav
# (y=2279, nav 2174-2300) and the tap opened Search. Drag until TEXT's centre is above the nav pill.
navclear(){ local k nt y; for k in 1 2 3 4; do nt=$(navtop); y=$(ycenter "$1"); echo "NAVCLEAR '$1' y=$y navtop=$nt" >> $L
  [ "$y" -gt 0 ] && [ "$y" -lt $((nt-24)) ] && return 0; vdrag $((H*60/100)) $((H*42/100)) 400; sleep 1.5; done; return 1; }
tostudio(){ toprof; [ "$DEV" = tablet ] && { tq "System"; sleep 2; }; findup 'text="Mew Studio"' 10; navclear "Mew Studio"; tq "Mew Studio"; sleep 4; }
# waitplay SECS: details finished loading (Play/Resume painted), not just the Back arrow of the loading page
waitplay(){ local k; for k in $(seq 1 $(( ${1:-120}/4 ))); do dump; grep -qE 'text="(Play|Resume)' u.xml && { echo "LOADED after $((k*4))s" >> $L; return 0; }; sleep 4; done; echo "NOT-LOADED ${1:-120}s" >> $L; return 1; }
# tapsources: the player toolbar shows speed/fit/subtitles/More controls; Sources is inside "More controls"
tapsources(){ showctl; dump; if grep -qE '(text|content-desc)="Sources"' u.xml; then echo "SOURCES direct" >> $L; else
  tapx "More controls" >/dev/null; sleep 2; dump; grep -oE '(text|content-desc)="[^"]+"' u.xml | head -20 | sed 's/^/MORE /' >> $L; echo "SOURCES via More controls" >> $L; fi
  grep -qE '(text|content-desc)="Sources"' u.xml && { tq "Sources" 0; echo "SOURCES-OPENED" >> $L; } || { echo "NOTFOUND 'Sources'" >> $L; MISS=$((MISS+1)); }; }
# backhome: press Back only until Home is showing (the extra Back opened the Exit-app dialog)
backhome(){ local k; for k in 1 2 3 4; do dump; grep -qE "$HOMEMARK" u.xml && ! grep -qiE 'text="(Exit|Exit app|Quit)' u.xml && { echo "BACK-NAV reached Home after $((k-1)) more Back" >> $L; s ${1}_home; return 0; }
  adb shell input keyevent 4; sleep 3; done; echo "BACK-NAV not at Home" >> $L; MISS=$((MISS+1)); s ${1}_nothome; }
# playcheck NAME: two media-session reads 6 s apart; PLAYING or a moving position is playback
playcheck(){ local a b; a=$(mp); sleep 6; b=$(mp); echo "PLAYCHECK $1 t0=[$a] t6=[$b]" >> $L
  python3 - "$a" "$b" <<'P' >> $L
import re,sys; p=[int((re.search(r'(\d+) s',x) or [0,0])[1]) for x in sys.argv[1:]]
ok='PLAYING' in sys.argv[2] or p[1]>p[0]
print('PLAYCHECK-VERDICT', 'PLAYED' if ok else 'NOT-PLAYED', p)
P
}
