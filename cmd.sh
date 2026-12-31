ODIR=qa_20270101; source /tmp/w/cmd/qlib.sh
revive
adb shell input keyevent 4; sleep 3; dump; grep -q "CineStream · CloudStream" u.xml || { tapx "Search"; sleep 2; tapx "Search" 0; sleep 2; search "Interstellar"; sleep 20; }
s 04_search2; adb shell input tap 208 1660; sleep 25; s 05_details_cine; texts 30 | grep -iv "content-desc=\"Episode" 
dump; grep -o 'text="[^"]*\(Play\|Resume\)[^"]*"\|content-desc="[^"]*\(Play\|Resume\)[^"]*"' u.xml | head
adb logcat -c; tap "Play" ; sleep 45; mp; s 06_play_a
for k in 1 2 3 4 5; do dump; grep -q 'Playback position' u.xml && break; adb shell input tap 1200 400; sleep 1.5; done
s 07_controls; pos; grep -o 'content-desc="[^"]*"\|text="[^"]*"' u.xml | grep -v '""' | head -60
python3 -c "
import re;s=open('u.xml').read()
for n in re.findall(r'<node [^>]*>',s):
  d=re.search(r'content-desc=\"([^\"]*)\"',n).group(1); t=re.search(r' text=\"([^\"]*)\"',n).group(1)
  if d or t: print(repr(t),repr(d),re.search(r'bounds=\"([^\"]*)\"',n).group(1), 'clickable' if 'clickable=\"true\"' in n else '')"
sleep 12; mp; s 08_play_b
diag "MewSourceFailover|NuvioPlayerDiag.*(prepare begin|READY|error)" 12
adb logcat -d | grep -c "FATAL EXCEPTION"
