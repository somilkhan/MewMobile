shot(){ adb exec-out screencap -p > "$1.png"; }
ui(){ adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb shell cat /sdcard/u.xml > "$1.xml"; python3 - "$1.xml" <<'PY'
import re,sys
x=open(sys.argv[1]).read()
for m in re.finditer(r'<node [^>]*>',x):
    n=m.group(0); g=lambda k:(re.search(k+r'="([^"]*)"',n) or [None,""])[1]
    t=g('text') or g('content-desc')
    if t or g('clickable')=='true': print(f"{t[:60]!r} {g('class').split('.')[-1]} clk={g('clickable')} {g('bounds')}")
PY
}
tap(){ adb shell input tap $1 $2; sleep ${3:-2}; }
tapt(){ # tap element by text/desc substring
python3 - "$1" "${2:-cur}.xml" <<'PY' > /tmp/xy || return 1
import re,sys
x=open(sys.argv[2]).read()
for m in re.finditer(r'<node [^>]*>',x):
    n=m.group(0)
    if re.search(r'(text|content-desc)="[^"]*'+re.escape(sys.argv[1]),n,re.I):
        b=list(map(int,re.findall(r'\d+',re.search(r'bounds="([^"]*)"',n).group(1)))); print((b[0]+b[2])//2,(b[1]+b[3])//2); break
PY
[ -s /tmp/xy ] && { echo "tap $1 at $(cat /tmp/xy)"; adb shell input tap $(cat /tmp/xy); sleep ${3:-2}; } || echo "NOTFOUND $1"; }
text(){ adb shell input text "$(echo "$1" | sed 's/ /%s/g')"; }
