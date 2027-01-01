geom(){ read W H <<<"$(adb shell wm size | tail -1 | grep -o '[0-9]*x[0-9]*' | tr x ' ')"; echo "W=$W H=$H dens=$(adb shell wm density | tail -1)"; }
up(){ adb shell input swipe $((W/2)) $((H*3/4)) $((W/2)) $((H/3)) 400; sleep 1.2; }
dn(){ for i in 1 2 3; do adb shell input swipe $((W/2)) $((H/3)) $((W/2)) $((H*7/8)) 200; sleep 0.4; done; sleep 1; }
hh(){ setp "$@" >/dev/null 2>&1; launch 4; waitfor "Home source" 50 >/dev/null; sleep 9; dn; sleep 2; }
# tap exact text/desc anywhere with optional min y
tq(){ dump; b=$(python3 - "$1" "${2:-0}" <<'P'
import re,sys
s=open('u.xml').read()
for n in re.findall(r'<node [^>]*>',s):
  t=re.search(r' text="([^"]*)"',n).group(1); d=re.search(r'content-desc="([^"]*)"',n).group(1)
  if sys.argv[1] in (t,d):
    a=list(map(int,re.findall(r'\d+',re.search(r'bounds="([^"]*)"',n).group(1)))); y=(a[1]+a[3])//2
    if y>int(sys.argv[2]): print((a[0]+a[2])//2,y); break
P
); [ -n "$b" ] && { echo "tq '$1' at $b"; adb shell input tap $b; } || { echo "NOTFOUND '$1'"; MISS=$((MISS+1)); }; }
findup(){ for i in $(seq 1 ${2:-8}); do dump; grep -q "$1" u.xml && return 0; up; done; return 1; }
toprof(){ fg; for k in 1 2 3 4; do dump; grep -q 'content-desc="Profile"' u.xml && break; adb shell input keyevent 4; sleep 1.5; done; tq "Profile"; sleep 3; }
tostudio(){ toprof; findup 'text="Mew Studio"' 10; tq "Mew Studio"; sleep 4; }
clip(){ python3 - <<'P'
import re
s=open('u.xml').read()
import subprocess
W,H=[int(x) for x in re.search(r'bounds="\[0,0\]\[(\d+),(\d+)\]"',s).groups()]
for n in re.findall(r'<node [^>]*>',s):
  t=re.search(r' text="([^"]*)"',n).group(1)
  if not t: continue
  a=list(map(int,re.findall(r'\d+',re.search(r'bounds="([^"]*)"',n).group(1))))
  if a[2]>W or a[0]<0: print('OFFSCREEN-X',repr(t[:50]),a)
P
}
