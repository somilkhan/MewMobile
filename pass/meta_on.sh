# toggle ON via the Settings switch (UI), then the same screens; source line + add-on title expected
source /tmp/w/cmd/pass/mlib.sh; setmeta false; launch 6; settoggle off tap; adb logcat -c
herosw on; csdetails on 12; csseries on; herotap on; echo "cslog on:" >> $L; cslog 20 >> $L
rm -f /tmp/inst_*  # next chunk (any owner) reinstalls its own APK
