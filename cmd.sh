. /tmp/w/cmd/lib.sh
ui cur >/dev/null; tapx "Add repository" cur 3
ui cur | head -15
ui cur >/dev/null; tapt "EditText" cur 1 || true
python3 - <<'P' > /tmp/xy
import re
x=open('cur.xml').read()
m=re.search(r'class="android.widget.EditText"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',x)
if m: a=list(map(int,m.groups())); print((a[0]+a[2])//2,(a[1]+a[3])//2)
P
cat /tmp/xy; adb shell input tap $(cat /tmp/xy); sleep 1
adb shell input text "https://raw.githubusercontent.com/phisher98/cloudstream-extensions-phisher/refs/heads/builds/repo.json"; sleep 1
ui cur | head -15
