ODIR=design_20270101/heroes/phone; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh; source /tmp/w/cmd/sz.sh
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
ph p_00_default hero.style=classic
for h in marquee split_spotlight peek_carousel filmstrip; do ph p_$h hero.style=$h; sleep 7; s p_${h}_b; done
hh hero.style=marquee; up; s p_marquee_scroll1; up; s p_marquee_scroll2; dn
ph p_editorial_migrated hero.style=editorial; pp
ph p_mosaic_migrated hero.style=mosaic
ph p_reduced_marquee hero.style=marquee motion.intensity=reduced; sleep 8; s p_reduced_marquee_8s
setp motion.intensity=classic hero.style=classic >/dev/null 2>&1
echo FATAL=$(adb logcat -d | grep -c "FATAL EXCEPTION")
adb logcat -d | grep -A12 "FATAL EXCEPTION" | head -40
