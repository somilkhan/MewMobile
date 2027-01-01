lst(){ dump; python3 -c "
import re;s=open('u.xml').read()
for n in re.findall(r'<node [^>]*>',s):
  d=re.search(r'content-desc=\"([^\"]*)\"',n).group(1); t=re.search(r' text=\"([^\"]*)\"',n).group(1)
  if d or t: print(repr(t[:110]),repr(d[:80]),re.search(r'bounds=\"([^\"]*)\"',n).group(1))" | grep -v "Picture in\|Watch \|Player buttons\|Lock player\|Close player" | head -${1:-60}; }
showctl(){ for k in 1 2 3 4; do dump; grep -q 'Playback position' u.xml && return 0; adb shell input tap 1200 300; sleep 1; done; }
bar(){ python3 -c "
import re;s=open('u.xml').read()
for n in re.findall(r'<node [^>]*>',s):
  if 'Playback position' in n:
    a=list(map(int,re.findall(r'\d+',re.search(r'bounds=\"([^\"]*)\"',n).group(1))));print(a[0],a[2],(a[1]+a[3])//2);break"; }
# open first card of provider row $1 on Search results
rowcard(){ scrollto "$1" 8; dump; hy=$(grep -o "text=\"$1\"[^>]*bounds=\"\[[0-9]*,[0-9]*" u.xml | grep -o "[0-9]*$"); [ -n "$hy" ] && [ "$hy" -gt 1300 ] && { adb shell input swipe 540 $hy 540 500 800; sleep 2; dump; }; b=$(python3 - "$1" <<'P'
import re,sys
s=open('u.xml').read(); seen=False
for n in re.findall(r'<node [^>]*>',s):
  t=re.search(r' text="([^"]*)"',n).group(1); d=re.search(r'content-desc="([^"]*)"',n).group(1)
  if t==sys.argv[1]: seen=True; continue
  if seen and d:
    a=list(map(int,re.findall(r'\d+',re.search(r'bounds="([^"]*)"',n).group(1)))); print((a[0]+a[2])//2,(a[1]+a[3])//2, d[:60].replace(' ','_')); break
P
); echo "rowcard $b"; set -- $b; [ -n "$1" ] && adb shell input tap $1 $2; }
tosearch(){ for k in 1 2 3 4 5; do dump; grep -q 'content-desc="Search"' u.xml && grep -q 'content-desc="Profile"' u.xml && break; adb shell input keyevent 4; sleep 2; done; tapx "Search"; sleep 2; }
trytitle(){ tosearch; search "$1"; sleep 25; rowcard "$2"; sleep 25; s "d_${3}"; dump; grep -o 'text="via [^"]*"' u.xml; adb logcat -c
  if grep -q 'text="Resume"' u.xml; then tapx "Start from beginning"; else tapx "Play"; fi; sleep 60; echo "== $1 / $2:"; mp; diag "MewSourceFailover|NuvioPlayerDiag.*(prepare begin|READY|error attempt)" 6 | cut -c1-200; s "p_${3}"; }
# tap exact text/desc $1 whose center y > ${2:-250}
tapy(){ dump; b=$(python3 - "$1" "${2:-250}" <<'P'
import re,sys
s=open('u.xml').read()
for n in re.findall(r'<node [^>]*>',s):
  t=re.search(r' text="([^"]*)"',n).group(1); d=re.search(r'content-desc="([^"]*)"',n).group(1)
  if sys.argv[1] in (t,d):
    a=list(map(int,re.findall(r'\d+',re.search(r'bounds="([^"]*)"',n).group(1)))); y=(a[1]+a[3])//2
    if y>int(sys.argv[2]) and y<2150: print((a[0]+a[2])//2,y); break
P
); [ -n "$b" ] && { echo "tapy '$1' at $b"; adb shell input tap $b; } || { echo "NOTFOUND '$1'"; MISS=$((MISS+1)); }; }
near(){ python3 -c "
import re;s=open('u.xml').read()
ns=re.findall(r'<node [^>]*>',s)
for i,n in enumerate(ns):
  if '$1' in n:
    for m in ns[max(0,i-${2:-3}):i+${3:-6}]: print(re.sub(r' (index|resource-id|package|focusable|focused|scrollable|long-clickable|password|enabled|selected)=\"[^\"]*\"','',m)[:260])
    break"; }
mini(){ dump; python3 -c "
import re;s=open('u.xml').read()
for n in re.findall(r'<node [^>]*>',s):
  d=re.search(r'content-desc=\"([^\"]*)\"',n).group(1); t=re.search(r' text=\"([^\"]*)\"',n).group(1)
  if d in ('Close mini player','Open full screen player','Pause','Play','Back') or t in ('Home source',) or 'Details' in t: print('MINI/HDR',repr(t),repr(d),re.search(r'bounds=\"([^\"]*)\"',n).group(1))"; }
openinc(){ tosearch; search "Inception"; sleep 25; rowcard "MoviesDrive · CloudStream"; sleep 20; }
mb(){ dump; python3 -c "
import re;s=open('u.xml').read()
for n in re.findall(r'<node [^>]*>',s):
  d=re.search(r'content-desc=\"([^\"]*)\"',n).group(1)
  if d in ('Close mini player','Open full screen player'): print('$1',d,re.search(r'bounds=\"([^\"]*)\"',n).group(1))"; }
pb(){ dump; python3 -c "
import re,html;s=open('u.xml').read()
ns=re.findall(r'<node [^>]*>',s)
for i,n in enumerate(ns):
  if 'Play best for this device' in n:
    t=re.search(r' text=\"([^\"]*)\"',ns[i+1]).group(1); print('PLAYBEST[$1]:',html.unescape(t))
m=re.search(r'text=\"(\d+ OF [^\"]*)\"',s); print('COUNT[$1]:',m.group(1) if m else None)
c=0
for n in ns:
  t=html.unescape(re.search(r' text=\"([^\"]*)\"',n).group(1))
  b=re.search(r'bounds=\"\[\d+,(\d+)\]',n).group(1)
  if len(t)>25 and int(b)>950 and c<3: print('  item:',t[:150].replace(chr(10),' | ')); c+=1"; }
dunestreams(){ tosearch; tq "Search" 0; sleep 1; dump; grep -q EditText u.xml || { tq "Search"; sleep 2; }; search "Dune Part Two"; sleep 20; rowcard "CineStream · CloudStream"; sleep 12; tq "Play" 1400; sleep 40; }
