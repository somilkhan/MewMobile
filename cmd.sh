ODIR=upstream_102; source /tmp/w/cmd/qlib.sh
revive
prof; sleep 1; dump; grep -q 'Hub-Cloud' u.xml && tap "Hub-Cloud[Pixeldrain]"; sleep 4
for k in 1 2 3 4; do dump; grep -q 'Playback position' u.xml && break; adb shell input tap 1200 400; sleep 0.8; done
b=$(python3 -c "
import re;s=open('u.xml').read()
for n in re.findall(r'<node [^>]*>',s):
  if 'Playback position' in n:
    a=list(map(int,re.findall(r'\d+',re.search(r'bounds=\"([^\"]*)\"',n).group(1))));print(a[0]+int((a[2]-a[0])*0.2),(a[1]+a[3])//2);break")
echo bar=$b; mp; adb shell input tap $b; sleep 4; mp; adb shell input tap 1200 400; sleep 1; s 08_seek_back; pos; sleep 6; mp
adb shell input keyevent 4; sleep 2; dump; grep -q 'Close player' u.xml && tapx "Close player"; sleep 2
prof; adb shell input swipe 540 1800 540 900 400; sleep 2; tapx "Tracking"; sleep 3; s 10_tracking; texts 20
tap "Trakt"; sleep 4; s 11_trakt; texts 20
