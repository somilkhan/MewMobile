. /tmp/w/cmd/lib.sh
typeslow(){ s="$1"; while [ -n "$s" ]; do adb shell input text "${s:0:12}"; s="${s:12}"; sleep 0.6; done; }
adb logcat -c
adb shell input keyevent 4; sleep 2; ui cur >/dev/null; tapx "Search" cur 3
ui cur | head -20
tapt "Search" cur 1 2>/dev/null; ui cur > /dev/null
python3 - <<'PY' > /tmp/xy
import re
x=open('cur.xml').read()
m=re.search(r'<node [^>]*class="android.widget.EditText"[^>]*>',x)
if m:
  b=list(map(int,re.findall(r'\d+',re.search(r'bounds="([^"]*)"',m.group(0)).group(1)))); print((b[0]+b[2])//2,(b[1]+b[3])//2)
PY
adb shell input tap $(cat /tmp/xy); sleep 1; typeslow "Inception"; adb shell input keyevent 66; sleep 25
ui m1 | head -60; shot m1
adb logcat -d | grep -E "CloudStream|cs-" | tail -30 | cut -c1-250
