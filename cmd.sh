source /tmp/w/cmd/dlib.sh
revive; tail -5 /tmp/emulator.log
KEY=enhanced_settings_payload_1 setp streamingShowcaseVideoPreviewEnabled=false cinematicDetailHeaderEnabled=true >/dev/null 2>&1
dh classic 02_Cinematic
KEY=enhanced_settings_payload_1 setp cinematicDetailHeaderEnabled=false >/dev/null 2>&1
dh poster_split 03_Poster_split; dh immersive_sheet 04_Immersive_sheet; dh centred_logo 06_Centred_logo
