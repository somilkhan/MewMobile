source /tmp/w/cmd/lib.sh
mp(){ adb shell dumpsys media_session | grep -m1 "state=PlaybackState" | grep -o "state=[A-Z]*([0-9])\|position=[0-9]*" | head -2 | tr '\n' ' '; echo; }
mp; sleep 10; mp
adb shell input tap 1200 250; sleep 1.5; adb shell uiautomator dump /sdcard/u.xml; adb pull /sdcard/u.xml u.xml >/dev/null; grep -c "<node" u.xml; grep -o 'content-desc="Seek[^"]*"\|text="[0-9:]* / [0-9:]*"' u.xml; shot c1
b=$(python3 - <<'P'
import re
s=open('u.xml').read()
for n in re.findall(r'<node [^>]*>',s):
  if 'Seek forward' in n:
    a=list(map(int,re.findall(r'\d+',re.search(r'bounds="([^"]*)"',n).group(1)))); print((a[0]+a[2])//2,(a[1]+a[3])//2)
P
); echo "ff=$b"; [ -n "$b" ] && { adb shell input tap $b; sleep 0.3; adb shell input tap $b; sleep 0.3; adb shell input tap $b; }
sleep 3; mp; shot c2
