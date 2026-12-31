ODIR=job3_1.1.0; source /tmp/w/cmd/qlib.sh
revive
adb shell am force-stop $P; launch 4; waitfor "Home source" 60 >/dev/null; sleep 4
tapx "Search"; sleep 2; tapx "Search" 0; sleep 2; search "Avengers Doomsday"; sleep 20; s 09_search; texts 14 | grep -i "cloudstream\|avengers" | head -8
tapx "Avengers: Doomsday (2026) Dual Audio {Hindi-English} Movie 480p | 720p | 1080p | 2160p TELESYNC V4 ESub" 0; waitfor 'Play\|Resume' 40 >/dev/null; sleep 8; s 10_details; texts 6
adb logcat -c; tapx "Start from beginning" >/dev/null || tapx "Play" || tapx "Resume"; sleep 60; mp; s 11_play_a; sleep 10; mp
for k in 1 2 3 4; do dump; grep -q 'Playback position' u.xml && break; adb shell input tap 1200 400; sleep 0.8; done
b=$(python3 -c "
import re;s=open('u.xml').read()
for n in re.findall(r'<node [^>]*>',s):
  if 'Playback position' in n:
    a=list(map(int,re.findall(r'\d+',re.search(r'bounds=\"([^\"]*)\"',n).group(1))));print(a[0]+int((a[2]-a[0])*0.5),(a[1]+a[3])//2);break")
echo bar=$b; mp; adb shell input tap $b; sleep 5; mp; adb shell input tap 1200 400; sleep 1; s 12_seek; sleep 6; mp
diag "MewSourceFailover|NuvioPlayerDiag.*(prepare begin|READY|terminal)" 8
adb logcat -d | grep -c "FATAL EXCEPTION"
