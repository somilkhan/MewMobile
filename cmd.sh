. /tmp/w/cmd/lib.sh
adb shell input tap 540 688; sleep 1; adb shell input text "4khd"; sleep 2; adb shell input keyevent 111; sleep 1
for i in 1 2; do adb shell input swipe 540 1900 540 900 400; sleep 1; done
ui cur >/dev/null
python3 - <<'P'
import re
x=open('cur.xml').read()
i=x.find('text="4khdHub"')
seg=x[i:i+6000]
m=re.search(r'checkable="true" checked="([a-z]+)"[^>]*enabled="([a-z]+)"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',seg)
print(m.groups() if m else "nomatch")
open('/tmp/sw','w').write("%d %d"%((int(m.group(3))+int(m.group(5)))//2,(int(m.group(4))+int(m.group(6)))//2) if m else "")
P
