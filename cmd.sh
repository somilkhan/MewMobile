source /tmp/w/cmd/lib.sh
dump; python3 - <<'P'
import re
s=open('u.xml').read()
for n in re.findall(r'<node [^>]*>',s):
  if 'EditText' in n or 'earch' in n: print(re.search(r'class="([^"]*)"',n).group(1), re.search(r' text="([^"]*)"',n).group(1), re.search(r'content-desc="([^"]*)"',n).group(1), re.search(r'bounds="([^"]*)"',n).group(1))
P
e=$(python3 -c "
import re;s=open('u.xml').read()
for n in re.findall(r'<node [^>]*>',s):
  if 'EditText' in n:
    a=list(map(int,re.findall(r'\d+',re.search(r'bounds=\"([^\"]*)\"',n).group(1))));print((a[0]+a[2])//2,(a[1]+a[3])//2);break")
echo "edit=$e"; [ -z "$e" ] && { tap "Search"; sleep 2; dump; e=$(python3 -c "
import re;s=open('u.xml').read()
for n in re.findall(r'<node [^>]*>',s):
  if 'EditText' in n:
    a=list(map(int,re.findall(r'\d+',re.search(r'bounds=\"([^\"]*)\"',n).group(1))));print((a[0]+a[2])//2,(a[1]+a[3])//2);break"); echo "edit2=$e"; }
adb shell input tap $e; sleep 1; adb shell input text "Interstellar"; adb shell input keyevent 66
sleep 45; shot s1; texts 40
