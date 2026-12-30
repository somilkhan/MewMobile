. /tmp/w/cmd/lib.sh
tap 425 2216 4
ui cur | grep -iE "Breaking|EditText" | head -5
adb shell input swipe 540 1800 540 900 600; sleep 3
ui cur >/dev/null; python3 - <<'P'
import re
x=open('cur.xml').read()
for m in re.finditer(r'<node [^>]*>',x):
    n=m.group(0)
    if 'CineStream' in n or ('"Breaking Bad"' in n): print(re.search(r'(text|content-desc)="([^"]*)"',n).group(2), re.search(r'bounds="([^"]*)"',n).group(1))
P
