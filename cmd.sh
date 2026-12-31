ODIR=job3_1.1.0; source /tmp/w/cmd/qlib.sh
revive
adb shell am force-stop $P; launch 4; waitfor "Home source" 60 >/dev/null; sleep 4
tapx "Search"; sleep 2; tapx "Search" 0; sleep 2; search "Oppenheimer"; sleep 20
adb shell input tap 205 900; sleep 25; texts 8 | grep -i "via\|Play\|Resume"
adb logcat -c; adb shell input tap 540 1613; sleep 3; tapx "Start from beginning"; sleep 30; mp; s 16_play_ok; sleep 4; mp
for k in 1 2 3 4; do dump; grep -q 'Playback position' u.xml && break; adb shell input tap 1200 400; sleep 0.8; done
b=$(python3 -c "
import re;s=open('u.xml').read()
for n in re.findall(r'<node [^>]*>',s):
  if 'Playback position' in n:
    a=list(map(int,re.findall(r'\d+',re.search(r'bounds=\"([^\"]*)\"',n).group(1))));print(a[0]+int((a[2]-a[0])*0.2),(a[1]+a[3])//2);break")
echo bar=$b; mp; adb shell input tap $b; sleep 4; mp; adb shell input tap 1200 400; sleep 1; s 17_seek_ok; sleep 4; mp
diag "MewSourceFailover|NuvioPlayerDiag.*(prepare begin|READY)" 10
adb logcat -d | grep -c "FATAL EXCEPTION"
