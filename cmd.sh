source /tmp/w/cmd/dlib.sh
for f in nuvio_enhanced_settings.xml nuvio_meta_screen_settings.xml nuvio_player_settings.xml; do adb shell cat /data/data/$P/shared_prefs/$f | python3 -c "
import sys,re,html;s=html.unescape(sys.stdin.read())
for m in re.finditer(r'.{0,60}(?i:light|theme|palette|scheme).{0,40}',s): print('$f',m.group(0))
"; done
adb shell cmd uimode night
dh classic 01_Classic; dh cinematic 02_Cinematic; dh poster_split 03_Poster_split; dh immersive_sheet 04_Immersive_sheet; dh compact_banner 05_Compact_banner
