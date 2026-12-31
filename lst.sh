lst(){ dump; python3 -c "
import re;s=open('u.xml').read()
for n in re.findall(r'<node [^>]*>',s):
  d=re.search(r'content-desc=\"([^\"]*)\"',n).group(1); t=re.search(r' text=\"([^\"]*)\"',n).group(1)
  if d or t: print(repr(t[:110]),repr(d[:80]),re.search(r'bounds=\"([^\"]*)\"',n).group(1))" | grep -v "Picture in\|Watch \|Player buttons\|Lock player\|Close player" | head -${1:-60}; }
showctl(){ for k in 1 2 3 4; do dump; grep -q 'Playback position' u.xml && return 0; adb shell input tap 1200 300; sleep 1; done; }
bar(){ python3 -c "
import re;s=open('u.xml').read()
for n in re.findall(r'<node [^>]*>',s):
  if 'Playback position' in n:
    a=list(map(int,re.findall(r'\d+',re.search(r'bounds=\"([^\"]*)\"',n).group(1))));print(a[0],a[2],(a[1]+a[3])//2);break"; }
