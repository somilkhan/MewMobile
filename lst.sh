lst(){ dump; python3 -c "
import re;s=open('u.xml').read()
for n in re.findall(r'<node [^>]*>',s):
  d=re.search(r'content-desc=\"([^\"]*)\"',n).group(1); t=re.search(r' text=\"([^\"]*)\"',n).group(1)
  if d or t: print(repr(t[:110]),repr(d[:80]),re.search(r'bounds=\"([^\"]*)\"',n).group(1))" | grep -v "Picture in\|Watch \|Player buttons\|Lock player\|Close player" | head -${1:-60}; }
