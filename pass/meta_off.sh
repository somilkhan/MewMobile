# toggle OFF (default): Settings shot, Home hero, CloudStream details, series episodes; no source line expected
source /tmp/w/cmd/pass/mlib.sh; setmeta false; adb logcat -c
settoggle off; herosw off; csdetails off; csseries off; herotap off; echo "cslog off:" >> $L; cslog 12 >> $L
rm -f /tmp/inst_*  # next chunk (any owner) reinstalls its own APK
