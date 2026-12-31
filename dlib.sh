source /tmp/w/cmd/lib.sh
P=com.mew.mobile.debug
D=/tmp/w/out/studio_designs; mkdir -p $D
s(){ adb exec-out screencap -p > $D/$1.png; echo "shot $1"; }
prof(){ for k in 1 2 3 4; do dump; grep -q 'content-desc="Profile"\|content-desc="Open navigation' u.xml && break; adb shell input keyevent 4; sleep 1.5; done; dump; if grep -q 'content-desc="Profile"' u.xml; then tapx "Profile" >/dev/null; else tap "Open navigation" >/dev/null; sleep 1.5; tapx "Profile" >/dev/null || tap "Profile"; fi; sleep 2; }
enh(){ prof; for i in 1 2 3 4; do adb shell input swipe 540 1900 540 800 300; sleep 0.7; done; tapx "Mew Enhanced" >/dev/null; sleep 3; }
page(){ enh; for i in 1 2 3; do adb shell input swipe 540 900 540 1900 300; sleep 0.5; done; for i in 1 2 3 4 5; do dump; grep -q "text=\"$1\"" u.xml && break; adb shell input swipe 540 1800 540 900 400; sleep 1.5; done; tap "$1" >/dev/null; sleep 3; }
# pick option by content-desc prefix "$1, " cycling Next style (first rewind)
pick(){ for j in $(seq 1 16); do dump; grep -q "content-desc=\"$1, [0-9]* of" u.xml && break; grep -q 'content-desc="Previous style"[^>]*enabled="true"' u.xml || true; tapx "Previous style" >/dev/null; sleep 0.5; done
  for j in $(seq 1 16); do dump; grep -q "content-desc=\"$1, [0-9]* of" u.xml && break; tapx "Next style" >/dev/null; sleep 0.6; done
  b=$(python3 - "$1" <<'Q'
import re,sys
s=open('u.xml').read()
for n in re.findall(r'<node [^>]*>',s):
  d=re.search(r'content-desc="([^"]*)"',n).group(1)
  if re.match(re.escape(sys.argv[1])+r', \d+ of \d+$',d):
    a=list(map(int,re.findall(r'\d+',re.search(r'bounds="([^"]*)"',n).group(1)))); print((a[0]+a[2])//2,(a[1]+a[3])//2); break
Q
); [ -n "$b" ] && { adb shell input tap $b; echo "picked $1"; } || echo "NOPICK $1"; sleep 1.5; }
home(){ dump; if grep -q 'content-desc="Home"' u.xml; then tapx "Home" >/dev/null; else tap "Open navigation" >/dev/null; sleep 1.5; tapx "Home" >/dev/null; fi; sleep 3; for i in 1 2 3 4 5; do adb shell input swipe 540 700 540 2000 200; sleep 0.4; done; sleep 3; }
F=/data/data/$P/shared_prefs/nuvio_enhanced_settings.xml
setp(){ adb shell am force-stop $P; adb shell cat $F > /tmp/es.xml; python3 /tmp/w/cmd/setp.py /tmp/es.xml "$@"; adb push /tmp/es.xml /data/local/tmp/es.xml >/dev/null; U=$(adb shell stat -c %u $F); adb shell "cp /data/local/tmp/es.xml $F && chown $U:$U $F && chmod 660 $F && restorecon $F"; }
launch(){ adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep ${1:-20}; }
top(){ for i in 1 2 3; do adb shell input swipe 540 700 540 2000 250; done; sleep 4; }
hs(){ setp "$@" >/dev/null 2>&1; launch 22; top; }
cwy(){ dump; python3 - <<'P'
import re;s=open('u.xml').read()
m=re.search(r'text="Continue Watching"[^>]*bounds="\[\d+,(\d+)\]',s);print(m.group(1) if m else 9999)
P
}
hs(){ setp "$@" >/dev/null 2>&1; launch 4; waitfor "Continue Watching" 45 >/dev/null; sleep 5
  y=$(cwy); if [ "$y" -lt 700 ]; then adb shell input swipe 540 900 540 2100 600; sleep 4; fi
  dump; grep -q "Finding stream source" u.xml && { adb shell input keyevent 4; sleep 3; echo WARN-played; }
  echo "cwY=$y -> $(cwy)"; }
up3(){ for i in 1 2 3; do adb shell input swipe 540 900 540 2100 500; sleep 1; done; sleep 3; }
hs(){ setp "$@" >/dev/null 2>&1; launch 4; waitfor "Continue Watching" 45 >/dev/null; sleep 8; up3; sleep 4; up3
  dump; grep -q "Finding stream source" u.xml && { adb shell input keyevent 4; sleep 3; echo WARN-played; }
  echo "cwY=$(cwy)"; }
onhome(){ dump; grep -q 'Home source' u.xml; }
fixhome(){ onhome || { adb shell input keyevent 4; sleep 3; onhome || { adb shell input keyevent 4; sleep 3; }; echo FIXED-back; }; }
sw(){ adb shell input swipe 540 $1 540 $2 ${3:-500}; sleep 2; fixhome; }
up3(){ for i in 1 2 3; do sw 900 2100; done; sleep 2; }
hs(){ setp "$@" >/dev/null 2>&1; launch 4; waitfor "Home source" 45 >/dev/null; sleep 8; up3; sleep 4; up3; echo "cwY=$(cwy)"; }
CF=/data/data/$P/shared_prefs/nuvio_home_catalog_settings.xml
sethero(){ adb shell am force-stop $P; adb shell cat $CF > /tmp/cs.xml; KEY=catalog_settings_payload_1 python3 /tmp/w/cmd/setp.py /tmp/cs.xml heroEnabled=$1 >/dev/null; grep -o 'heroEnabled[^,]*' /tmp/cs.xml; adb push /tmp/cs.xml /data/local/tmp/cs.xml >/dev/null; U=$(adb shell stat -c %u $CF); adb shell "cp /data/local/tmp/cs.xml $CF && chown $U:$U $CF && chmod 660 $CF && restorecon $CF" 2>/dev/null; }
dh(){ setp details.hero=$1 >/dev/null 2>&1; launch 4; waitfor "Home source" 45 >/dev/null; sleep 6; tapx "King (2026) Hindi Movie 480p | 720p | 1080p HDTC"; waitfor 'via Bollyflix\|Movie Details' 45; sleep 4; s details_$2; }
dh(){ hs details.hero=$1 >/dev/null; dump; if grep -q 'text="View Details"' u.xml; then tapx "View Details"; else tapx "Open details for" 0; fi; waitfor 'CloudStream\|Movie Details\|Series Details\|Cast' 45 >/dev/null; sleep 5; s details_$2; }
revive(){ adb get-state >/dev/null 2>&1 && return 0; echo REVIVE; pkill -9 -f qemu-system; sleep 3
  nohup $ANDROID_HOME/emulator/emulator -avd test -no-window -gpu swiftshader_indirect -noaudio -no-boot-anim -no-snapshot -memory 4096 -cores 4 > /tmp/emulator.log 2>&1 &
  timeout 300 adb wait-for-device; until [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = "1" ]; do sleep 3; done; adb root; sleep 3; adb wait-for-device; adb shell settings put secure immersive_mode_confirmations confirmed; sleep 20; }
