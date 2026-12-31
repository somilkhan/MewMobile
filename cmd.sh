ODIR=qa_20270101/polish; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh
revive
prof; for i in 1 2; do adb shell input swipe 540 1800 540 900 400; sleep 1; done; tapx "Playback"; sleep 3; s 03_playback
scrollto 'text="Mini Player"' 10; s 04_mini_setting
python3 -c "
import re;s=open('u.xml').read()
ns=re.findall(r'<node [^>]*>',s)
for i,n in enumerate(ns):
  if 'text=\"Mini Player\"' in n:
    for m in ns[max(0,i-3):i+6]: print(re.sub(r' (index|resource-id|package|class|focusable|focused|scrollable|long-clickable|password|enabled|selected)=\"[^\"]*\"','',m)[:300])"
