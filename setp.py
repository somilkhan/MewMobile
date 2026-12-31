import sys,re,json,html
f=sys.argv[1]; s=open(f).read()
m=re.search(r'(<string name="mew_studio_payload_1">)(.*?)(</string>)',s,re.S)
d=json.loads(html.unescape(m.group(2))) if m else {}
for kv in sys.argv[2:]:
    k,v=kv.split('=',1); path=k.split('.'); o=d
    for p in path[:-1]: o=o.setdefault(p,{})
    o[path[-1]]=v
enc=html.escape(json.dumps(d,separators=(',',':')),quote=True)
if m: s=s[:m.start(2)]+enc+s[m.end(2):]
else: s=s.replace('</map>','    <string name="mew_studio_payload_1">'+enc+'</string>\n</map>')
open(f,'w').write(s); print(json.dumps({k:d.get(k) for k in ('hero','cards','nav')})[:300], json.dumps(d.get('details',{}))[:120])
