ODIR=qa_20270101; source /tmp/w/cmd/qlib.sh
revive
adb logcat -c; tapx "Resume"; sleep 40; mp; s 06_play_a; texts 12
for k in 1 2 3 4 5; do dump; grep -q 'Playback position' u.xml && break; adb shell input tap 540 700; sleep 1.5; done
s 07_controls; pos
python3 -c "
import re;s=open('u.xml').read()
for n in re.findall(r'<node [^>]*>',s):
  d=re.search(r'content-desc=\"([^\"]*)\"',n).group(1); t=re.search(r' text=\"([^\"]*)\"',n).group(1)
  if d or t: print(repr(t),repr(d),re.search(r'bounds=\"([^\"]*)\"',n).group(1), 'clk' if 'clickable=\"true\"' in n else '')"
sleep 12; mp; s 08_play_b
diag "MewSourceFailover|NuvioPlayerDiag.*(prepare begin|READY|rror)" 12
adb logcat -d | grep -c "FATAL EXCEPTION"
