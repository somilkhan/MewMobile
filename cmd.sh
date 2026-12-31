source /tmp/w/cmd/dlib.sh
adb wait-for-device; sleep 5
for f in $(adb shell ls /data/data/$P/shared_prefs/); do adb shell cat /data/data/$P/shared_prefs/$f | python3 -c "
import sys,re,html;s=html.unescape(sys.stdin.read())
for m in re.findall(r'[\"\']?[A-Za-z_]*([Tt]heme|[Dd]ark|[Aa]moled|[Aa]ppearance)[A-Za-z_]*[\"\']?\s*[:=>][^,<]{0,40}',s): pass
for m in re.finditer(r'[\w]*(?:[Tt]heme|[Dd]arkMode|[Aa]moled|[Aa]ppearance)\w*[\"\']?\s*[:=>]\s*[^,<]{0,40}',s): print('$f',m.group(0))
"; done
dh(){ setp details.hero=$1 >/dev/null 2>&1; launch 4; waitfor "Home source" 45 >/dev/null; sleep 6; tapx "King (2026) Hindi Movie 480p | 720p | 1080p HDTC"; sleep 9; s details_$2; }
dh classic 01_Classic; dh cinematic 02_Cinematic; dh poster_split 03_Poster_split; dh immersive_sheet 04_Immersive_sheet; dh compact_banner 05_Compact_banner
