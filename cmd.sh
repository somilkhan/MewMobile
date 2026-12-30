source /tmp/w/cmd/lib.sh
tapx "Clear search"; sleep 1; dump; e=$(python3 -c "
import re;s=open('u.xml').read()
for n in re.findall(r'<node [^>]*>',s):
  if 'EditText' in n:
    a=list(map(int,re.findall(r'\d+',re.search(r'bounds=\"([^\"]*)\"',n).group(1))));print((a[0]+a[2])//2,(a[1]+a[3])//2);break"); adb shell input tap $e; adb shell input text "Interstellar"; adb shell input keyevent 66; sleep 40
for i in 1 2 3; do dump; grep -q 'iMAX-BluRay' u.xml && break; adb shell input swipe 540 1800 540 900 400; sleep 2; done
tap "Interstellar (2014) iMAX-BluRay"; sleep 15; texts 4
adb logcat -c; tapx "Play"
for i in $(seq 1 8); do sleep 9; adb exec-out screencap -p > md$i.png; done
adb logcat -d -v time | grep -aE "NuvioPlayerDiag|cs-load-links-result" | grep -v "	at" | cut -c1-260 | head -12
