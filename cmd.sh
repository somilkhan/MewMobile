ODIR=qa_20270101/pr104; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh; source /tmp/w/cmd/sz.sh
revive; geom
toprof; findup 'text="Playback"' 6; tq "Playback" 300; sleep 3; tq "Stream selection" 300; sleep 3; s 04_stream_sel
for i in 1 2 3; do dump; python3 -c "
import re;s=open('u.xml').read()
for n in re.findall(r'<node [^>]*>',s):
  t=re.search(r' text=\"([^\"]*)\"',n).group(1)
  if t: print(repr(t[:90]), 'checked' if 'checked=\"true\"' in n else '', re.search(r'bounds=\"([^\"]*)\"',n).group(1))"; up; s 04_stream_sel_$i; done
