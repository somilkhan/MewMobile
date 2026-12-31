source /tmp/w/cmd/qlib.sh
revive
tapx "CineStream · CS3"; sleep 3; s 95_sources_cs; dump; python3 - <<'P'
import re,html
s=open('u.xml').read()
for n in re.findall(r'<node [^>]*>',s):
  t=re.search(r' text="([^"]*)"',n).group(1)
  if len(t)>3: print(re.search(r'bounds="([^"]*)"',n).group(1), html.unescape(t)[:90].replace('\n',' '))
P
