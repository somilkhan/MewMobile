# v3 Settings proof: toggle row OFF, UI tap -> ON (prefs checked), relaunch -> still ON (persisted), then reset OFF
source /tmp/w/cmd/pass/mlib.sh; setmeta false; launch 6; settoggle off tap
adb shell am force-stop $P; launch 6; settoggle on_persisted; metaprefs
setmeta false; rm -f /tmp/inst_*
