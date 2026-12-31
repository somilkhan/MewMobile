source /tmp/w/cmd/lib.sh
mp; adb shell input tap 1200 540; sleep 2; dump; shot ctl
grep -o 'content-desc="[^"]*"\|text="[0-9:]* / [0-9:]*"' u.xml | head -30
b=$(python3 - <<'P'
import re
s=open('u.xml').read()
for n in re.findall(r'<node [^>]*>',s):
  if 'Seek forward' in n:
    a=list(map(int,re.findall(r'\d+',re.search(r'bounds="([^"]*)"',n).group(1)))); print((a[0]+a[2])//2,(a[1]+a[3])//2)
P
); echo ff=$b; mp; [ -n "$b" ] && for k in 1 2 3 4 5 6; do adb shell input tap $b; sleep 0.4; done; sleep 3; mp; shot afterseek
