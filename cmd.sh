ODIR=design_20270101/heroes/phone; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh; source /tmp/w/cmd/sz.sh
revive
adb shell am force-stop $P; if adb shell pm list packages | grep -q $P; then inst 53077683223; else inst 53077683223; restore; fi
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
  if d.startswith('Live preview'):
    a=list(map(int,re.findall(r'\d+',re.search(r'bounds="([^"]*)"',n).group(1)))); print((a[0]+a[2])//2,(a[1]+a[3])//2); break
P
); echo "HOLD at $1 $2"; [ -n "$1" ] && { adb shell input swipe $1 $2 $1 $2 4000 & sleep 1.6; s $hn; wait; sleep 1; s ${hn}_released; }; }
unplayer(){ dump; mp=$(grep -o 'text="S2 E2 · Grilled"[^>]*bounds="\[[0-9]*,[0-9]*\]\[[0-9]*,[0-9]*\]"' u.xml | grep -o "\]\[[0-9]*,[0-9]*" | grep -o "[0-9]*$"); [ -n "$mp" ] && { echo MINIPLAYER-close; adb shell input tap $((W*91/100)) $((mp-20)); sleep 2; dump; }; if grep -q "Finding stream source\|Buffering\|Viewing full screen\|Got it" u.xml; then echo PLAYER-open; tapx "Got it" >/dev/null 2>&1; adb shell input keyevent 4; sleep 2; adb shell input keyevent 4; sleep 3; dump; grep -q "Home source" u.xml || { launch 4; sleep 6; }; dn; fi; }
ph(){ p=$1; shift; hh "$@"; noanr; unplayer; adb shell cmd statusbar collapse; sleep 3; s ${p}; }
hh hero.style=split_spotlight; noanr; unplayer; s p_feature_card; sleep 7; s p_feature_card_b
spage "Hero banner"; sleep 3; texts 30; dump; grep -q 'text="Home hero"' u.xml && { tapx "Home hero"; sleep 4; }; s p_studio_hero_page; texts 30
unplayer; hold x x p_studio_compare
dump; grep -q 'text="Cinematic"' u.xml || { adb shell input swipe 540 1800 540 1100 400; sleep 2; }; tap "Cinematic, "; sleep 3; s p_studio_pick_cinematic; pp
adb shell am force-stop $P; launch 4; waitfor "Home source" 50 >/dev/null; sleep 9; noanr; unplayer; dn; s p_after_restart_cinematic; pp
echo FATAL=$(adb logcat -d | grep -c "FATAL EXCEPTION")
adb logcat -d | grep -A12 "FATAL EXCEPTION" | head -30
