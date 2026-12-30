. /tmp/w/cmd/lib.sh
typeslow(){ s="$1"; while [ -n "$s" ]; do adb shell input text "${s:0:12}"; s="${s:12}"; sleep 0.6; done; }
tap 425 2216 3; ui cur >/dev/null
python3 - <<'PY' > /tmp/xy
import re
x=open('cur.xml').read()
m=re.search(r'<node [^>]*class="android.widget.EditText"[^>]*>',x)
b=list(map(int,re.findall(r'\d+',re.search(r'bounds="([^"]*)"',m.group(0)).group(1)))); print((b[0]+b[2])//2,(b[1]+b[3])//2)
PY
adb shell input tap $(cat /tmp/xy); sleep 1; adb shell input keyevent 123; adb shell input keyevent --longpress 67 67 67 67 67 67 67 67 67 67 67 67 67 67; typeslow "Inception"; adb shell input keyevent 66; sleep 20
ui s1 | head -40
