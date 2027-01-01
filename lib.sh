dump(){ adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb pull /sdcard/u.xml u.xml >/dev/null 2>&1; }
# tap element whose text or content-desc contains $1 (first match)
tap(){ dump; b=$(python3 - "$1" <<'P'
import re,sys
s=open('u.xml').read(); k=sys.argv[1]
for m in re.finditer(r'<node [^>]*>',s):
  n=m.group(0); t=re.search(r' text="([^"]*)"',n).group(1); d=re.search(r'content-desc="([^"]*)"',n).group(1)
  if k in t or k in d:
    x1,y1,x2,y2=map(int,re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',n).groups()); print((x1+x2)//2,(y1+y2)//2); break
P
); [ -n "$b" ] && { echo "tap '$1' at $b"; adb shell input tap $b; } || { echo "NOTFOUND '$1'"; MISS=$((MISS+1)); }; }
texts(){ dump; grep -o 'text="[^"]*"\|content-desc="[^"]*"' u.xml | grep -v '""' | head -${1:-40}; }
shot(){ adb exec-out screencap -p > "$1.png"; }
tapx(){ dump; b=$(python3 - "$1" "${2:-0}" <<'P'
import re,sys
s=open('u.xml').read(); k=sys.argv[1]; idx=int(sys.argv[2]); c=0
for n in re.findall(r'<node [^>]*>',s):
  t=re.search(r' text="([^"]*)"',n).group(1); d=re.search(r'content-desc="([^"]*)"',n).group(1)
  if k==t or k==d:
    if c==idx:
      a=list(map(int,re.findall(r'\d+',re.search(r'bounds="([^"]*)"',n).group(1)))); print((a[0]+a[2])//2,(a[1]+a[3])//2); break
    c+=1
P
); [ -n "$b" ] && { echo "tapx '$1' at $b"; adb shell input tap $b; } || { echo "NOTFOUND '$1'"; MISS=$((MISS+1)); }; }
# wait up to $2 s for text/desc containing $1
waitfor(){ for i in $(seq 1 $(( ${2:-30}/3 ))); do dump; grep -q -- "$1" u.xml && { echo "found '$1'"; return 0; }; sleep 3; done; echo "TIMEOUT '$1'"; return 1; }
# type a fresh query in the Search screen's field
search(){ dump; grep -q 'content-desc="Clear search"' u.xml && { tapx "Clear search"; sleep 1; dump; }; e=$(python3 -c "
import re;s=open('u.xml').read()
for n in re.findall(r'<node [^>]*>',s):
  if 'EditText' in n:
    a=list(map(int,re.findall(r'\\d+',re.search(r'bounds=\"([^\"]*)\"',n).group(1))));print((a[0]+a[2])//2,(a[1]+a[3])//2);break"); adb shell input tap ${e:-540 353}; sleep 1; adb shell input keyevent KEYCODE_MOVE_END; for i in $(seq 1 40); do adb shell input keyevent 67; done; adb shell input text "${1// /%s}"; adb shell input keyevent 66; }
# scroll down until $1 visible (max $2 swipes)
scrollto(){ for i in $(seq 1 ${2:-6}); do dump; grep -q -- "$1" u.xml && return 0; adb shell input swipe 540 1800 540 900 400; sleep 2; done; dump; grep -q -- "$1" u.xml; }
# playback position text from player (tap to show controls first)
pos(){ dump; grep -o 'text="[0-9:]* / [0-9:]*"' u.xml | head -1; }
diag(){ adb logcat -d -v time | grep -aE "${1:-NuvioPlayerDiag|MewSourceFailover|cs-load-links-result}" | grep -v "	at" | cut -c1-260 | tail -${2:-20}; }
mp(){ adb shell dumpsys media_session | python3 -c "
import sys,re
s=sys.stdin.read(); m=re.search(r'state=PlaybackState \{state=(\w+)\(\d\), position=(\d+)',s); print(m.group(1), int(m.group(2))//1000,'s') if m else print('none')"; }
