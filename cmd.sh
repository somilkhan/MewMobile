. /tmp/w/cmd/lib.sh
adb shell input swipe 540 1900 540 900 400; sleep 1
ui cur >/dev/null
python3 - <<'P' > /tmp/xy
import re
x=open('cur.xml').read()
m=re.search(r'class="android.widget.EditText"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',x)
a=list(map(int,m.groups())); print((a[0]+a[2])//2,(a[1]+a[3])//2)
P
adb shell input tap $(cat /tmp/xy); sleep 1; adb shell input text "4khd"; sleep 2
adb shell input keyevent 111; sleep 1
ui cur | sed -n '1,60p'
