# design_20270102 device-pass helpers (studio_engineer). Usage in cmd.sh:
#   COMMIT=<sha9> RUN=<apk run> DEV=phone|small|tablet CH=<chunk>; source /tmp/w/cmd/plib.sh; <chunk body>; finish
ODIR=design_20270102/$COMMIT/${DEVDIR:-$DEV}
source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh; source /tmp/w/cmd/sz.sh; source /tmp/w/cmd/elib.sh; source /tmp/w/cmd/hlib.sh
L=$O/log_$CH.txt; : > $L; : > $O/logcat_$CH.txt
rev ${KEEPGPU:-guest} 4096
# harness hardening: the pass must run on -gpu guest (swiftshader_indirect segfaults the host, repro 3)
[ -n "$KEEPGPU" ] || ps -o args= -p $(pgrep -f qemu-system | head -1) | grep -q -- '-gpu guest' || { echo "RELAUNCH emulator on -gpu guest"; adb emu kill >/dev/null 2>&1; sleep 4; pkill -9 -f qemu-system; sleep 3; rev guest 4096; }
adb shell settings put global animator_duration_scale 1; adb shell settings put global transition_animation_scale 1; adb shell settings put global window_animation_scale 1
case $DEV in phone) WS=1080x2400; DN=420;; small) WS=720x1280; DN=320;; tablet) WS=1600x2560; DN=320;; esac
adb shell wm size $WS; adb shell wm density $DN; sleep 2; geom
adb shell pm disable-user --user 0 com.google.android.apps.nexuslauncher >/dev/null 2>&1
cur=$(adb shell dumpsys package $P | grep -m1 lastUpdateTime | tr -d ' \r'); [ -f /tmp/inst_$RUN ] || { inst $RUN; touch /tmp/inst_$RUN; }
# fresh emulator (relaunched job): restore the test profile (CloudStream repos, Continue Watching, library) once
[ -f /tmp/restored ] || { restore; touch /tmp/restored; }
echo "== $CH dev=$DEV size=$WS dens=$DN commit=$COMMIT apk_run=$RUN $(ver | tr '\n' ' ') gpu=$(ps -o args= -p $(pgrep -f qemu-system | head -1) | grep -o -- '-gpu [a-z_]*')" | tee -a $L
sethero true >/dev/null
adb logcat -c; logstart $CH
sete(){ KEY=enhanced_settings_payload_1 setp "$@"; }
# legacy (Default-path) hero tiles; studio styles go through hero.style
legacy(){ case $1 in
  default) sete originalNuvioHeroBannerEnabled=false posterArtHeroEnabled=false streamingShowcaseHeroEnabled=false >/dev/null;;
  original) sete originalNuvioHeroBannerEnabled=true posterArtHeroEnabled=false streamingShowcaseHeroEnabled=false >/dev/null;;
  poster_art) sete originalNuvioHeroBannerEnabled=false posterArtHeroEnabled=true streamingShowcaseHeroEnabled=false >/dev/null;;
  showcase) sete originalNuvioHeroBannerEnabled=false posterArtHeroEnabled=false streamingShowcaseHeroEnabled=true >/dev/null;; esac
  setp hero.style=classic >/dev/null; }
# Vertical drags run in the 12dp start gutter (outside every card) so a janky main thread can never turn
# them into a tap or long-press on a card (seen: details, player, long-press menu opened by centre drags)
EX=$((DN*12/160)); [ $EX -lt 12 ] && EX=12
vdrag(){ adb shell input swipe $EX $1 $EX $2 ${3:-300}; }
up(){ vdrag $((H*3/4)) $((H/3)) 400; sleep 1.2; }
# close a player / mini player left from an earlier session (never shoot over one)
unplayer(){ dump; if grep -qE 'content-desc="(Close player|Player buttons|Lock player)"' u.xml; then echo "PLAYER-open -> back" | tee -a $L; adb shell input keyevent 4; sleep 2; adb shell input keyevent 4; sleep 2; dump; fi
  grep -q 'content-desc="Close mini player"' u.xml && { echo "MINI-close" | tee -a $L; tapx "Close mini player" >/dev/null; sleep 1.5; }; }
# cold start to Home, settle $1 s; Home restores its scroll offset so scroll to top with slow drags (totop), then close any player left open
# scroll Home to the top; stop when "Continue Watching" no longer moves between two drags. Drags start outside the
# system back-gesture edge: on the non-clickable Continue Watching header text when it is on screen, else mid-width
# (75e79eaa4 tablet heroes2: a start-gutter drag over the hero arrived as a click and opened details)
cwpos(){ python3 - <<'P'
import re
s=open('u.xml').read(); m=re.search(r'text="Continue Watching"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',s)
print(m.group(2),(int(m.group(1))+int(m.group(3)))//2,(int(m.group(2))+int(m.group(4)))//2 if m else '') if m else print(-1)
P
}
totop(){ local k y py= cx cy sx sy ey; for k in 1 2 3 4 5 6 7 8; do dump; read y cx cy <<<"$(cwpos)"
  [ $k -ge 3 ] && [ "$y" -gt 0 ] && [ "$y" = "${py:-x}" ] && return 0; py=$y
  if [ -n "$cy" ] && [ "$cy" -gt $((H*15/100)) ] && [ "$cy" -lt $((H*70/100)) ]; then sx=$cx; sy=$cy; else sx=$((W/2)); sy=$((H*30/100)); fi
  ey=$((sy+H*65/100)); [ $ey -gt $((H*95/100)) ] && ey=$((H*95/100))
  adb shell input swipe $sx $sy $sx $ey 400; sleep 1; dragguard totop; done; echo "TOTOP-unsure y=$y" >> $L; }
# 75e79eaa4 tablet heroes2: under a 1.5 s main-thread stall the first scroll drag over the hero opened the
# hero's details (MetaDetailsRepo load 26 ms after the drag ended; Back-only loading screen). Record it
# (dragtap_N.png, counted in not_found and drag_tap) and go back, so a drag-induced click never passes silently.
DRAGTAP=0
dragguard(){ dump; grep -q 'Home source' u.xml && return 0; grep -q 'content-desc="Back"' u.xml || return 0
  DRAGTAP=$((DRAGTAP+1)); MISS=$((MISS+1)); DT_PENDING=1; echo "DRAG-TAP $1: a scroll drag left Home (details opened) #$DRAGTAP" | tee -a $L
  adb exec-out screencap -p > $O/dragtap_$DRAGTAP.png 2>/dev/null; cp u.xml $O/dragtap_$DRAGTAP.xml 2>/dev/null
  adb logcat -d -v time | grep -aE "MetaDetailsRepo.*load\(\) called|ShellBackPreview.*finish" | tail -3 >> $L
  adb shell input keyevent 4; sleep 3; }
home0(){ DT_PENDING=; adb shell am force-stop $P; launch 4; waitfor "Home source" 60 >/dev/null; sleep ${1:-8}; anr; unplayer; totop; sleep 1; }
# hero text (meta rows) for the log: every text node in the top 55% of the screen
herotxt(){ dump; python3 - "$1" $H <<'P' >> $L
import re,sys,html
s=open('u.xml').read(); H=int(sys.argv[2]); out=[]
for n in re.findall(r'<node [^>]*>',s):
  t=html.unescape(re.search(r' text="([^"]*)"',n).group(1)); d=html.unescape(re.search(r'content-desc="([^"]*)"',n).group(1))
  y=int(re.search(r'bounds="\[\d+,(\d+)\]',n).group(1))
  b=re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',n); wh='%dx%d'%(int(b.group(3))-int(b.group(1)),int(b.group(4))-int(b.group(2)))
  if (t or d) and y<H*0.55: out.append(t or '['+d+' '+wh+']')
print('HERO(dump <=3s after shot)',sys.argv[1],' | '.join(x.replace('\n',' ')[:90] for x in out[:24]))
P
}
# shoot N hero pages (swipe left between pages), logging the hero text of each
heropages(){ local k; for k in $(seq 1 ${2:-3}); do s ${1}_p$k; herotxt ${1}_p$k; adb shell input swipe $((W*85/100)) $((H*28/100)) $((W*12/100)) $((H*28/100)) 500; sleep 3; done; }
# fling to the end of Home (last row above the pill)
# scroll to the end of Home with slow drags (fast <=200ms swipes register as taps on this emulator and opened details/player);
# stop when two consecutive dumps are identical
toend(){ local k a b=""; for k in $(seq 1 ${1:-40}); do vdrag $((H*88/100)) $((H*12/100)) 300; sleep 0.6; [ $((k%${2:-4})) -ne 0 ] && continue; dump; a=$(md5sum < u.xml); [ "$a" = "$b" ] && break; b=$a; done; sleep 2; echo "TOEND drags=$k" >> $L; }
# first card below the first row header ("Home" CloudStream row)
homecard_y(){ dump; python3 -c "
import re;s=open('u.xml').read()
ys=[int(m.group(2)) for m in re.finditer(r'text=\"Home\"[^>]*bounds=\"\[(\d+),(\d+)',s) if 150<int(m.group(2))<$H*0.8]
print(min(ys) if ys else -1)"; }
# tap the first poster of the first CloudStream "... · Home" shelf; bring the header to ~35% of H first so the
# poster is never under the nav pill (c740972fe phone: y=2071 put the tap on the nav bar)
homecard(){ local k y; for k in 1 2 3; do y=$(homecard_y); [ "$y" -gt 0 ] && [ "$y" -lt $((H*55/100)) ] && break
  [ "$y" -gt 0 ] && vdrag $y $((H*35/100)) 600 || vdrag $((H*70/100)) $((H*40/100)) 500; sleep 2; done
  echo "homecard y=$y tap=$((y+W/4))"; adb shell input tap $((W/6)) $((y+W/4)); }
tmdb(){ adb shell am start -a android.intent.action.VIEW -d "nuvio://tmdb/$1" $P >/dev/null; sleep 14; anr; }
# compare control on Studio pages (held + released)
cmp(){ dump; set -- $1 $(python3 - <<'P'
import re
s=open('u.xml').read()
for n in re.findall(r'<node [^>]*>',s):
  d=re.search(r'content-desc="([^"]*)"',n).group(1)
  if d.startswith('Live preview') or d.startswith('Hold to compare'):
    a=list(map(int,re.findall(r'\d+',re.search(r'bounds="([^"]*)"',n).group(1)))); print((a[0]+a[2])//2,(a[1]+a[3])//2); break
P
); [ -n "$3" ] && hold $1 $2 $3 || echo "NO-COMPARE-CONTROL $1"; }
anim0(){ for k in window_animation_scale transition_animation_scale animator_duration_scale; do adb shell settings put global $k ${1:-0}; done; }
# FATAL counts only crashes of the app process: ec5b577f5 phone/log_play FATAL=1 was pid 27368
# com.android.commands.uiautomator.Launcher (NPE in AccessibilityNodeInfoDumper during a dump), not the app
fatals(){ python3 - $O/logcat_$CH.txt $P <<'Q'
import re,sys
s=open(sys.argv[1],errors='replace').read().splitlines(); app=tool=0
for i,l in enumerate(s):
  if 'FATAL EXCEPTION' in l:
    blk=' '.join(s[i:i+4]); m=re.search(r'Process: ([\w.:]+)',blk)
    if m and m.group(1).split(':')[0]==sys.argv[2]: app+=1
    else: tool+=1
print(app,tool)
Q
}
finish(){ anim0 1; adb shell settings put system font_scale 1.0; logstop $CH; set -- $(fatals); APPFATAL=${1:-0}; TOOLFATAL=${2:-0}
  echo "FATAL app=$APPFATAL other=$TOOLFATAL (other = non-app processes, e.g. uiautomator)" | tee -a $L; grep -A8 'FATAL EXCEPTION' $O/logcat_$CH.txt | head -30; summary | tee -a $L; find $O -name '*.png' -size 0 -delete; }
# Tablet Settings is a two-pane list; Mew Studio sits under System (622d462d1 tablet studio: NOTFOUND 'Mew Studio')
tostudio(){ toprof; [ "$DEV" = tablet ] && { tq "System"; sleep 2; }; findup 'text="Mew Studio"' 10; tq "Mew Studio"; sleep 4; }
# getp: log the stored Studio look (hero/details/nav style, migration level) straight from shared_prefs
getp(){ adb shell cat $F | python3 -c "
import sys,re,json,html
s=sys.stdin.read(); m=re.search(r'<string name=\"mew_studio_payload_1\">(.*?)</string>',s,re.S); d=json.loads(html.unescape(m.group(1))) if m else {}
print('PREFS $1', json.dumps({'hero':d.get('hero',{}).get('style'),'details':d.get('details',{}).get('hero'),'nav':d.get('nav',{}).get('style'),'cards':d.get('cards',{}).get('style'),'ui':d.get('ui',{})})[:300])" | tee -a $L; }
# split compare on Studio pages (Details has a Compare-with-default toggle, not a hold): shot off, on, off
split(){ s ${1}_split_off; dump; grep -q 'content-desc="Compare with default"' u.xml && { tapx "Compare with default" >/dev/null; sleep 2.5; s ${1}_split_on; tapx "Stop comparing" >/dev/null; sleep 2; s ${1}_split_off2; } || echo "NO-SPLIT-CONTROL $1" | tee -a $L; }

# shots taken after a drag_tap (until the next home0 cold start) are listed in excluded_<chunk>.txt and are not
# evidence; a drag_tap also counts in not_found, so the chunk is PARTIAL at best, never PASS
eval "mew_orig_s() $(declare -f s | tail -n +2)"
s(){ [ -n "$DT_PENDING" ] && echo "$1 (after drag_tap #$DRAGTAP)" >> $O/excluded_$CH.txt; mew_orig_s "$@"; }
