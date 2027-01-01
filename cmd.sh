ODIR=design_20270101/heroes/flow; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh; source /tmp/w/cmd/sz.sh
revive
adb shell am force-stop $P; if adb shell pm list packages | grep -q $P; then inst 53061547460; else inst 53061547460; restore; fi
geom
hold(){ dump; set -- $(python3 - <<'P'
import re
s=open('u.xml').read()
for n in re.findall(r'<node [^>]*>',s):
  d=re.search(r'content-desc="([^"]*)"',n).group(1)
  if d.startswith('Live preview'):
    a=list(map(int,re.findall(r'\d+',re.search(r'bounds="([^"]*)"',n).group(1)))); print((a[0]+a[2])//2,(a[1]+a[3])//2); break
P
); echo "HOLD at $1 $2"; [ -n "$1" ] && { adb shell input swipe $1 $2 $1 $2 4000 & sleep 1.6; s $3; wait; sleep 1; s ${3}_released; }; }
ph(){ p=$1; shift; hh "$@"; s ${p}; lst 25 | grep -v "''" | head -25; }
hh hero.style=marquee; dump; grep -q 'text="View Details"' u.xml && tapx "View Details" || tapx "Details"; waitfor 'CloudStream\|Movie Details\|Series Details\|Cast' 40 >/dev/null; sleep 5; s p_details_from_cinematic; adb shell input keyevent 4; sleep 2
hh hero.style=marquee; tap "Home source"; sleep 4; s p_source_sheet; lst 30; adb shell input keyevent 4; sleep 2
hh hero.style=split_spotlight; spage "Home hero"; sleep 4; s p_studio_hero_page; hold x x p_studio_compare; lst 30
tapx "Cinematic" >/dev/null || tap "Cinematic"; sleep 3; s p_studio_pick_cinematic; pp
adb shell input keyevent 4; sleep 1; adb shell input keyevent 4; sleep 1; adb shell input keyevent 4; sleep 2
adb shell am force-stop $P; launch 4; waitfor "Home source" 50 >/dev/null; sleep 9; dn; s p_after_restart_cinematic; pp
echo FATAL=$(adb logcat -d | grep -c "FATAL EXCEPTION")
adb logcat -d | grep -A12 "FATAL EXCEPTION" | head -40
