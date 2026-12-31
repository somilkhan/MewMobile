source /tmp/w/cmd/dlib.sh
revive; adb shell pm list packages | grep mew
adb shell ls -R /data/data/$P/files 2>/dev/null | grep -i -E "datastore|\.pb|theme" | head
KEY=enhanced_settings_payload_1 setp cinematicDetailHeaderEnabled=true >/dev/null 2>&1
dh classic 02_Cinematic
KEY=enhanced_settings_payload_1 setp cinematicDetailHeaderEnabled=false >/dev/null 2>&1
dh poster_split 03_Poster_split; dh immersive_sheet 04_Immersive_sheet; dh centred_logo 06_Centred_logo
