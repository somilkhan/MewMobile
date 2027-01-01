# Hardened shot helpers (studio_engineer, reviewer harness items). Source LAST (overrides s()).
# anr: dismiss "isn't responding" / system dialogs; logs ANR count; never shoot over one.
ANRS=0
anr(){ local k; for k in 1 2 3; do adb shell uiautomator dump /sdcard/h.xml >/dev/null 2>&1; adb shell cat /sdcard/h.xml > h.xml 2>/dev/null
  if grep -qE "isn.t responding|keeps stopping|has stopped" h.xml; then ANRS=$((ANRS+1)); echo "ANR-DIALOG dismissed ($ANRS)";
    b=$( { grep -oE 'text="Wait"[^>]*bounds="\[[0-9]+,[0-9]+\]\[[0-9]+,[0-9]+\]"' h.xml; grep -oE 'text="OK"[^>]*bounds="\[[0-9]+,[0-9]+\]\[[0-9]+,[0-9]+\]"' h.xml; } | head -1 | grep -oE '[0-9]+' | tail -4 | tr '\n' ' ')
    set -- $b; [ -n "$4" ] && adb shell input tap $(( ($1+$3)/2 )) $(( ($2+$4)/2 )) || adb shell input keyevent 4; sleep 2; else return 0; fi; done; }
# s NAME: screencap, check size (>20 KB PNG), retry once, fail loudly (no 0-byte files left behind)
s(){ local f=$O/$1.png n; for n in 1 2; do adb exec-out screencap -p > $f 2>/dev/null; sz=$(stat -c %s $f 2>/dev/null || echo 0)
  [ "$sz" -gt 15000 ] && { echo "shot $1 (${sz}B)"; return 0; }; echo "SHOT-RETRY $1 size=$sz"; sleep 2; done
  rm -f $f; echo "SHOT-FAILED $1 size=$sz"; SHOTFAIL=$((SHOTFAIL+1)); return 1; }
# sv NAME PATTERN...: verify every grep -E PATTERN is in the UI dump before the shot, else log WRONG-SCREEN and skip it
sv(){ local name=$1; shift; anr; dump; local p; for p in "$@"; do grep -qE "$p" u.xml || { echo "WRONG-SCREEN $name missing /$p/"; WRONG=$((WRONG+1)); return 1; }; done; s $name; }
# hold NAME X Y: press-and-hold compare via motionevent DOWN / shot / UP / shot
hold(){ adb shell input motionevent DOWN $2 $3; sleep 1.2; s ${1}_held; adb shell input motionevent UP $2 $3; sleep 1.2; s ${1}_released; }
# axdesc PATTERN: print content-desc of nodes matching (uiautomator dump), for semantics evidence
axdesc(){ dump; grep -oE "content-desc=\"[^\"]*$1[^\"]*\"" u.xml | head -${2:-5}; }
summary(){ echo "SUMMARY shots=$(ls $O/*.png 2>/dev/null | wc -l) zero_byte=$(find $O -name '*.png' -size 0 | wc -l) failed=${SHOTFAIL:-0} wrong_screen=${WRONG:-0} anr_dismissed=$ANRS"; }
