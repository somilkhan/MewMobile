source /tmp/w/cmd/lib.sh
adb logcat -c
tapx "CineStream · CS3"; sleep 3; dump; grep -o 'text="[^"]*"' u.xml | sed -n 1,14p | cut -c1-100
dump; t=$(python3 - <<'P'
import re
s=open('u.xml').read(); ok=False
for n in re.findall(r'<node [^>]*>',s):
  t=re.search(r' text="([^"]*)"',n).group(1)
  if 'Bit by a Dead Bee' in t: ok=True; continue
  if ok and len(t)>12 and '·' not in t[:3] and t not in ('All','Back','Close'): print(t); break
P
); echo "pick=$t"; tapx "$t"
for i in 1 2 3 4 5; do sleep 10; mp; done; shot e3
diag "NuvioPlayerDiag.*(prepare begin|error attempt|firstFrame|READY)|MewSourceFailover" 10
