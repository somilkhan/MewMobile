# Hardened shot helpers (studio_engineer, reviewer harness items). Source LAST (overrides s()).
# anr: dismiss "isn't responding" / system dialogs; logs ANR count; never shoot over one.
ANRS=0
anr(){ local k; for k in 1 2 3; do adb shell uiautomator dump /sdcard/h.xml >/dev/null 2>&1; adb shell cat /sdcard/h.xml > h.xml 2>/dev/null
  if grep -qE "isn.t responding|keeps stopping|has stopped" h.xml; then ANRS=$((ANRS+1)); echo "ANR-DIALOG counted as FAILURE ($ANRS; dismissed only so the chunk can finish)"; cp h.xml $O/anr_$ANRS.xml 2>/dev/null;
    b=$( { grep -oE 'text="Wait"[^>]*bounds="\[[0-9]+,[0-9]+\]\[[0-9]+,[0-9]+\]"' h.xml; grep -oE 'text="OK"[^>]*bounds="\[[0-9]+,[0-9]+\]\[[0-9]+,[0-9]+\]"' h.xml; } | head -1 | grep -oE '[0-9]+' | tail -4 | tr '\n' ' ')
    set -- $b; [ -n "$4" ] && adb shell input tap $(( ($1+$3)/2 )) $(( ($2+$4)/2 )) || adb shell input keyevent 4; sleep 2; else return 0; fi; done; }
# s NAME: screencap, check size (>20 KB PNG), retry once, fail loudly (no 0-byte files left behind)
s(){ local f=$O/$1.png n; for n in 1 2; do adb exec-out screencap -p > $f 2>/dev/null; sz=$(stat -c %s $f 2>/dev/null || echo 0)
  # complete PNG only: >15 KB and the file ends with the IEND chunk (a truncated screencap has no trailer)
  [ "$sz" -gt 15000 ] && [ "$(tail -c 8 $f | od -An -tx1 | tr -d ' \n')" = "49454e44ae426082" ] && { echo "shot $1 (${sz}B)"; return 0; }; echo "SHOT-RETRY $1 size=$sz"; sleep 2; done
  rm -f $f; echo "SHOT-FAILED $1 size=$sz"; SHOTFAIL=$((SHOTFAIL+1)); return 1; }
# sv NAME PATTERN...: verify every grep -E PATTERN is in the UI dump before the shot, else log WRONG-SCREEN and skip it
sv(){ local name=$1; shift; anr; dump; local p; for p in "$@"; do grep -qE "$p" u.xml || { echo "WRONG-SCREEN $name missing /$p/"; WRONG=$((WRONG+1)); cp u.xml $O/wrong_$name.xml 2>/dev/null; adb exec-out screencap -p > $O/wrong_$name.png 2>/dev/null; return 1; }; done; s $name; }
# hold NAME X Y: press-and-hold compare via motionevent DOWN / shot / UP / shot
hold(){ adb shell input motionevent DOWN $2 $3; sleep 1.2; s ${1}_held; adb shell input motionevent UP $2 $3; sleep 1.2; s ${1}_released; }
# axdesc PATTERN: print content-desc of nodes matching (uiautomator dump), for semantics evidence
axdesc(){ dump; grep -oE "content-desc=\"[^\"]*$1[^\"]*\"" u.xml | head -${2:-5}; }
# verdict: any failed/incomplete shot, wrong screen, ANR dialog or app FATAL fails the chunk (ANRs are never "passed" by dismissing)
summary(){ local z=$(find $O -name '*.png' -size 0 | wc -l) v=PASS; [ $((${SHOTFAIL:-0}+${WRONG:-0}+ANRS+${APPFATAL:-0}+z)) -gt 0 ] && v=FAIL
  # a missed tap (NOTFOUND) means part of the flow did not run: never report a clean PASS over it
  [ $v = PASS ] && [ ${MISS:-0} -gt 0 ] && v=PARTIAL
  echo "SUMMARY $v chunk=$CH dev=$DEV commit=$COMMIT apk_run=$RUN shots=$(ls $O/*.png 2>/dev/null | wc -l) zero_byte=$z failed=${SHOTFAIL:-0} wrong_screen=${WRONG:-0} anr=$ANRS app_fatal=${APPFATAL:-0} tool_fatal=${TOOLFATAL:-0} not_found=${MISS:-0} drag_tap=${DRAGTAP:-0}"; }
# tapd PREFIX: tap the first node whose content-desc starts with PREFIX (e.g. the hero's "Open details for …")
tapd(){ dump; local b=$(python3 - "$1" <<'P'
import re,sys
s=open('u.xml').read()
for n in re.findall(r'<node [^>]*>',s):
  d=re.search(r'content-desc="([^"]*)"',n)
  if d and d.group(1).startswith(sys.argv[1]):
    a=list(map(int,re.findall(r'\d+',re.search(r'bounds="([^"]*)"',n).group(1)))); print((a[0]+a[2])//2,(a[1]+a[3])//2); break
P
); [ -n "$b" ] && { echo "tapd '$1' at $b"; adb shell input tap $b; } || { echo "NOTFOUND '$1'"; MISS=$((MISS+1)); }; }

# size-relative list scrolling (lib.sh's scrollto/rowcard used phone pixels: on small 720x1280 the swipe from
# y=1800 fell off screen, so the CineStream search row was never reached and play had no details to open)
scrollto(){ for i in $(seq 1 ${2:-6}); do dump; grep -q -- "$1" u.xml && return 0; vdrag $((H*75/100)) $((H*38/100)) 400; sleep 2; done; dump; grep -q -- "$1" u.xml; }
rowcard(){ scrollto "$1" 10; dump; hy=$(grep -o "text=\"$1\"[^>]*bounds=\"\[[0-9]*,[0-9]*" u.xml | grep -o "[0-9]*$"); [ -n "$hy" ] && [ "$hy" -gt $((H*50/100)) ] && { vdrag $hy $((H*20/100)) 800; sleep 2; dump; }; b=$(python3 - "$1" <<'P'
import re,sys
s=open('u.xml').read(); seen=False
for n in re.findall(r'<node [^>]*>',s):
  t=re.search(r' text="([^"]*)"',n).group(1); d=re.search(r'content-desc="([^"]*)"',n).group(1)
  if t==sys.argv[1]: seen=True; continue
  if seen and d:
    a=list(map(int,re.findall(r'\d+',re.search(r'bounds="([^"]*)"',n).group(1)))); print((a[0]+a[2])//2,(a[1]+a[3])//2, d[:60].replace(' ','_')); break
P
); set -- $b; [ -n "$2" ] && { echo "rowcard $1 $2 $3"; adb shell input tap $1 $2; } || { echo "NOTFOUND row '$1'"; MISS=$((MISS+1)); }; }

# ---- cycle 3 (studio_engineer, VERDICTS_CYCLE2 harness list) ----
# Home marker: with a Mew row style the floating Home-source FAB now leaves on scroll-down (cycle-2 X6 fix), so a
# scrolled Home is recognised by the nav "Library" tab as well; every sv "Home source" check accepts either.
HOMEMARK='Home source|content-desc="Library"|text="Library"'
eval "mew_c3_sv() $(declare -f sv | tail -n +2)"
sv(){ local a=("$1") p; shift; for p in "$@"; do [ "$p" = "Home source" ] && p=$HOMEMARK; a+=("$p"); done; mew_c3_sv "${a[@]}"; }
# fabstate TAG: log whether the floating Home-source control is on screen (FAB-VISIBLE / FAB-HIDDEN)
fabstate(){ dump; grep -q 'Home source' u.xml && echo "FAB-VISIBLE $1" >> $L || echo "FAB-HIDDEN $1" >> $L; }
# tqc TEXT MINY: tap the first node whose text or content-desc CONTAINS TEXT with centre y > MINY and above the
# bottom 12% (nav pill). small a11y 75e79eaa4: the hub row "Hero banner" is one merged node
# ("Hero banner, 3D carousel, New") so the exact-match tq reported NOTFOUND and persist_pick never ran.
tqc(){ dump; local b=$(python3 - "$1" "${2:-0}" $H <<'P'
import re,sys,html
s=open('u.xml').read(); k=sys.argv[1]; lo=int(sys.argv[2]); H=int(sys.argv[3])
for n in re.findall(r'<node [^>]*>',s):
  t=html.unescape(re.search(r' text="([^"]*)"',n).group(1)); d=html.unescape(re.search(r'content-desc="([^"]*)"',n).group(1))
  if k in t or k in d:
    a=list(map(int,re.findall(r'\d+',re.search(r'bounds="([^"]*)"',n).group(1)))); y=(a[1]+a[3])//2
    if lo<y<H*0.88: print((a[0]+a[2])//2,y); break
P
); [ -n "$b" ] && { echo "tqc '$1' at $b"; adb shell input tap $b; } || { echo "NOTFOUND '$1'"; MISS=$((MISS+1)); }; }
# homecard2: bring the first "Home" shelf header to ~35% of H, WAIT for the scroll to settle (a tap during the
# fling only stops the fling: 75e79eaa4 card_to_details_* stayed on Home on every device), re-dump, then tap the
# centre of the first card node under the header (a node with a content-desc, >=80px tall).
homecard2(){ local k y b; for k in 1 2 3; do y=$(homecard_y); [ "$y" -gt 0 ] && [ "$y" -lt $((H*55/100)) ] && break
  [ "$y" -gt 0 ] && vdrag $y $((H*35/100)) 600 || vdrag $((H*70/100)) $((H*40/100)) 500; sleep 2; done
  sleep 3; dump; b=$(python3 - $H <<'P'
import re,sys
s=open('u.xml').read(); H=int(sys.argv[1]); hy=None
for n in re.findall(r'<node [^>]*>',s):
  t=re.search(r' text="([^"]*)"',n).group(1); d=re.search(r'content-desc="([^"]*)"',n).group(1)
  a=list(map(int,re.findall(r'\d+',re.search(r'bounds="([^"]*)"',n).group(1))))
  if hy is None and t=='Home' and 150<a[1]<H*0.8: hy=a[3]; continue
  if hy is not None and d and a[1]>=hy and a[3]-a[1]>=80 and a[3]<H*0.88 and 'Home source' not in d:
    print((a[0]+a[2])//2,(a[1]+a[3])//2,d[:50].replace(' ','_')); break
P
); set -- $b; if [ -n "$2" ]; then echo "homecard2 tap $1 $2 $3" | tee -a $L; adb shell input tap $1 $2; else echo "homecard2 no card node -> fallback homecard" | tee -a $L; homecard; fi; }
# ondetails: true when a details screen (Back button) is showing
ondetails(){ dump; grep -q 'content-desc="Back"' u.xml; }
# showctl used x=1200 (off screen on small 720px): tap the upper middle of the player instead
showctl(){ local k; for k in 1 2 3 4; do dump; grep -q 'Playback position' u.xml && return 0; adb shell input tap $((W/2)) $((H/4)); sleep 1; done; }
# MewTopTen kermit lines (row key/title/first row/mode/ranked) for the Top 10 check
topten_log(){ adb logcat -d -v time | grep -a "MewTopTen" | tail -${1:-12} | sed "s/^/TOPTEN /" >> $L; }
# tmdb deep link: wait (<= 45 s) for the details actions instead of a fixed 14 s (75e79eaa4 tablet tm_series_classic
# and the font130 Cinematic details were still loading)
tmdb(){ adb shell am start -a android.intent.action.VIEW -d "nuvio://tmdb/$1" $P >/dev/null; sleep 6; local k
  for k in $(seq 1 13); do dump; grep -qE '(text|content-desc)="(Play|Resume|Watch now)' u.xml && break; sleep 3; done; sleep 3; anr; }
