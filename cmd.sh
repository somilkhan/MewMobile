ODIR=qa_20270101; source /tmp/w/cmd/qlib.sh
revive
tapx "Sources"; sleep 15; s 09_sources
python3 -c "
import re;s=open('u.xml').read()
for n in re.findall(r'<node [^>]*>',s):
  d=re.search(r'content-desc=\"([^\"]*)\"',n).group(1); t=re.search(r' text=\"([^\"]*)\"',n).group(1)
  if d or t: print(repr(t[:120]),repr(d[:80]),re.search(r'bounds=\"([^\"]*)\"',n).group(1))" | head -70
