ODIR=design_20270101/heroes/phone; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh; source /tmp/w/cmd/sz.sh
revive
adb shell am force-stop $P; if adb shell pm list packages | grep -q $P; then inst 53072283275; else inst 53072283275; restore; fi
geom
sethero true
noanr(){ dump; grep -q "isn't responding" u.xml && { echo ANR-dialog; tapx "Wait"; sleep 1; }; }
adb shell pm disable-user --user 0 com.google.android.apps.nexuslauncher >/dev/null 2>&1; sleep 2; noanr
hold(){ dump; set -- $(python3 - <<'P'
import re
s=open('u.xml').read()
for n in re.findall(r'<node [^>]*>',s):
  d=re.search(r'content-desc="([^"]*)"',n).group(1)
  if d.startswith('Live preview'):
    a=list(map(int,re.findall(r'\d+',re.search(r'bounds="([^"]*)"',n).group(1)))); print((a[0]+a[2])//2,(a[1]+a[3])//2); break
P
); echo "HOLD at $1 $2"; [ -n "$1" ] && { adb shell input swipe $1 $2 $1 $2 4000 & sleep 1.6; s $3; wait; sleep 1; s ${3}_released; }; }
ph(){ p=$1; shift; hh "$@"; noanr; adb shell cmd statusbar collapse; sleep 3; s ${p}; }
ph p_00_default hero.style=classic
for h in marquee split_spotlight peek_carousel filmstrip; do ph p_$h hero.style=$h; sleep 7; s p_${h}_b; done
up; s p_filmstrip_scroll1; up; s p_filmstrip_scroll2
ph p_editorial_migrated hero.style=editorial; pp
ph p_reduced_marquee hero.style=marquee motion.intensity=reduced; sleep 8; s p_reduced_marquee_8s
setp motion.intensity=classic hero.style=classic >/dev/null 2>&1
echo FATAL=$(adb logcat -d | grep -c "FATAL EXCEPTION")
adb logcat -d | grep -A12 "FATAL EXCEPTION" | head -30
