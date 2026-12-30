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
); [ -n "$b" ] && { echo "tap '$1' at $b"; adb shell input tap $b; } || echo "NOTFOUND '$1'"; }
texts(){ dump; grep -o 'text="[^"]*"\|content-desc="[^"]*"' u.xml | grep -v '""' | head -${1:-40}; }
shot(){ adb exec-out screencap -p > "$1.png"; }
