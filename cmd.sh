source /tmp/w/cmd/dlib.sh
adb shell cat /data/data/$P/shared_prefs/nuvio_home_catalog_settings.xml | python3 -c "import sys,re,html;s=html.unescape(sys.stdin.read());[print(m) for m in re.findall(r'.{0,60}[Hh]ero.{0,60}',s)]"
adb shell cat $F | python3 -c "import sys,re,html;s=html.unescape(sys.stdin.read());[print(m) for m in re.findall(r'.{0,40}([Tt]heme|[Ll]ight|mew_studio_payload).{0,200}',s)]; print(re.findall(r'mew_studio_payload_1\">(.*?)<',s,re.S))"
