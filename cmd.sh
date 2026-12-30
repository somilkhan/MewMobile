. /tmp/w/cmd/lib.sh
adb shell input tap 231 678; sleep 3
ui cur | grep -vE "^'' View" | sed -n 14,24p
ui cur >/dev/null; python3 - <<'PY'
import re
x=open('cur.xml').read()
ns=[m.group(0) for m in re.finditer(r'<node [^>]*>',x)]
for n in ns:
  b=re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',n); t=re.search(r'text="([^"]*)"',n)
  if b and int(b.group(1))>=699 and t and t.group(1): print(t.group(1)[:50],b.group(0)); 
PY
