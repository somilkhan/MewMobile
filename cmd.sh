source /tmp/w/cmd/lib.sh
P=com.mew.mobile.debug
try(){ prov=$1
adb shell am force-stop $P; adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 22
tapx "Search" 0; sleep 4; dump; cur=$(grep -o 'text="[A-Za-z]*" ' u.xml | sed -n 3p); echo "chip=$cur"
tapx "Bollyflix"; sleep 3; tapx "$prov"; sleep 12; texts 14 | tail -8
dump; b=$(python3 - <<'Q'
import re
s=open('u.xml').read()
for n in re.findall(r'<node [^>]*>',s):
  d=re.search(r'content-desc="([^"]*)"',n).group(1)
  if len(d)>25:
    a=list(map(int,re.findall(r'\d+',re.search(r'bounds="([^"]*)"',n).group(1)))); print((a[0]+a[2])//2,(a[1]+a[3])//2,d[:60]); break
Q
); echo "item $b"; adb shell input tap $(echo $b | cut -d' ' -f1,2); sleep 3
waitfor 'Play\|Resume' 60; texts 5
adb logcat -c; t0=$(date +%s); tap "Play" ; tap "Resume"
for i in $(seq 1 10); do sleep 9; s=$(( $(date +%s)-t0 )); echo "t=${s}s $(mp)"; [ $((i%5)) = 0 ] && shot /tmp/w/out/cs3v/${prov}_$i; done
diag "NuvioPlayerDiag.*(prepare begin|error attempt|firstFrame|READY|mpv_error)|MewSourceFailover|cs-load-links-result" 25
}
try VegaMovies
try Moviesmod
