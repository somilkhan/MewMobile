# v3 Settings proof: toggle row OFF, UI tap -> ON (prefs checked), relaunch -> still ON (persisted)
source /tmp/w/cmd/pass/mlib.sh; setmeta false; launch 6; settoggle off tap
adb shell am force-stop $P; launch 6; settoggle on_persisted; metaprefs
# ON: series episode list (meta_on series_on_eps did not scroll): open a hero Series, scroll past the overview
heroopen eps_on Series 20; detok eps_on; herotxt eps_on; echo "SRC eps_on: $(srcline)" | tee -a $L; s eps_on_top
for k in 1 2 3; do up; done; sleep 2; s eps_on_list; dump; grep -o 'text="[^"]*"' u.xml | head -40 | sed "s/^/EPS on /" >> $L
setmeta false; rm -f /tmp/inst_*
