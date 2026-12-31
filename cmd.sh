source /tmp/w/cmd/lib.sh
tapx "CineStream · CS3"; sleep 3; texts 30 | grep -v "^content-desc=\"\(Close\|Refresh\)" | cut -c1-150
dump; first=$(python3 - <<'P'
import re
s=open('u.xml').read(); ok=False
for n in re.findall(r'<node [^>]*>',s):
  t=re.search(r' text="([^"]*)"',n).group(1)
  if t=='More sources': ok=True
  if ok and len(t)>25: print(t); break
P
); echo "first=$first"
adb logcat -c; tapx "$first"; t0=$(date +%s)
for i in $(seq 1 10); do sleep 8; s=$(( $(date +%s)-t0 )); adb shell input tap 1200 250; sleep 1; dump; echo "t=${s}s $(grep -o 'text="[0-9:]* / [0-9:]*"\|Trying next source[^"]*\|Playback error' u.xml | head -3 | tr '\n' ' ')"; shot cs$i; done
diag "NuvioPlayerDiag|MewSourceFailover" 15
