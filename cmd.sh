ODIR=design_20270101/heroes/phone; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh; source /tmp/w/cmd/sz.sh
revive
adb shell am force-stop $P; if adb shell pm list packages | grep -q $P; then inst 53089053459; else inst 53089053459; restore; fi
geom
sethero true
echo ANIM=$(for k in window_animation_scale transition_animation_scale animator_duration_scale; do adb shell settings get global $k; done | tr "\n" " "); adb shell settings put global animator_duration_scale 1; adb shell settings put global transition_animation_scale 1
noanr(){ dump; grep -q "isn't responding" u.xml && { echo ANR-dialog; tapx "Wait"; sleep 1; }; }
adb shell pm disable-user --user 0 com.google.android.apps.nexuslauncher >/dev/null 2>&1; sleep 2; noanr
hold(){ hn=$3; dump; set -- $(python3 - <<'P'
import re
s=open('u.xml').read()
for n in re.findall(r'<node [^>]*>',s):
  d=re.search(r'content-desc="([^"]*)"',n).group(1)
  if d.startswith('Live preview') or d.startswith('Hold to compare'):
    a=list(map(int,re.findall(r'\d+',re.search(r'bounds="([^"]*)"',n).group(1)))); print((a[0]+a[2])//2,(a[1]+a[3])//2); break
P
); echo "HOLD at $1 $2"; [ -n "$1" ] && { adb shell input swipe $1 $2 $1 $2 4000 & sleep 1.6; s $hn; wait; sleep 1; s ${hn}_released; }; }
unplayer(){ dump; mp=$(grep -o 'text="S2 E2 · Grilled"[^>]*bounds="\[[0-9]*,[0-9]*\]\[[0-9]*,[0-9]*\]"' u.xml | grep -o "\]\[[0-9]*,[0-9]*" | grep -o "[0-9]*$"); [ -n "$mp" ] && { echo MINIPLAYER-close; adb shell input tap $((W*91/100)) $((mp-20)); sleep 2; dump; }; if grep -q "Finding stream source\|Buffering\|Viewing full screen\|Got it" u.xml; then echo PLAYER-open; tapx "Got it" >/dev/null 2>&1; adb shell input keyevent 4; sleep 2; adb shell input keyevent 4; sleep 3; dump; grep -q "Home source" u.xml || { launch 4; sleep 6; }; dn; fi; }
ph(){ p=$1; shift; hh "$@"; noanr; unplayer; adb shell cmd statusbar collapse; sleep 3; s ${p}; }
ODIR=design_20270101/heroes/flow; O=/tmp/w/out/$ODIR; mkdir -p $O
echo HOSTMEM; free -m; nproc
( while true; do echo "MEM $(date +%T) $(free -m | awk '/Mem/{print $3"/"$2" avail "$7}') qemu=$(pgrep -f qemu-system | head -1)"; sleep 5; done ) > /tmp/w/out/res/memwatch.txt 2>&1 &
MW=$!
adb shell wm size 720x1280; adb shell wm density 320; sleep 2; geom
hh hero.style=marquee; noanr; unplayer
adb logcat -c
tostudio; findup 'text="Hero banner"' 8; tq "Hero banner"; sleep 5; noanr; s sm_studio_hero_page
hold x x sm_studio_compare
echo STATE=$(adb get-state 2>&1)
adb logcat -d -t 300 > /tmp/w/out/res/logcat_tail.txt 2>&1
kill $MW
echo EMULOG; tail -40 /tmp/emulator.log 2>/dev/null; cat /tmp/emu-restarts.log 2>/dev/null | tail -5
echo DMESG; sudo dmesg 2>/dev/null | grep -iE "oom|killed process|qemu" | tail -10
adb get-state >/dev/null 2>&1 && { adb shell wm size reset; adb shell wm density reset; }
