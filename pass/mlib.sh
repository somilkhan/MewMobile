# cs3-addon-metadata pass helpers (cs_metadata_engineer). Sourced after plib.sh.
for f in /tmp/inst_*; do [ "$f" = "/tmp/inst_$RUN" ] || rm -f "$f"; done  # never leave another APK marker valid
MF=/data/data/$P/shared_prefs/mew_cloudstream_addon_metadata.xml
cslog(){ adb logcat -d -v time | grep -aE 'CloudStreamAddonMeta|CloudStreamHeroMeta|AndroidRuntime' | cut -c1-220 | tail -${1:-12}; }
metaprefs(){ echo "PREFS $(adb shell cat $MF 2>/dev/null | grep -o 'mew_cs_addon_metadata_enabled[^/]*' || echo absent)" | tee -a $L; }
# force the stored toggle (cold process) to $1=true|false
setmeta(){ adb shell am force-stop $P; printf '<?xml version="1.0" encoding="utf-8" standalone="yes" ?>\n<map>\n    <boolean name="mew_cs_addon_metadata_enabled" value="%s" />\n</map>\n' $1 > /tmp/mf.xml
  adb push /tmp/mf.xml /data/local/tmp/mf.xml >/dev/null; U=$(adb shell pm list packages -U $P | grep -o 'uid:[0-9]*' | cut -d: -f2)
  adb shell "cp /data/local/tmp/mf.xml $MF && chown $U:$U $MF && chmod 660 $MF && restorecon $MF"; adb shell "find /data/data/$P -name cloudstream_hero_metadata.json -delete" 2>/dev/null; metaprefs; }
# Settings > CloudStream, scroll to the toggle, shoot; tap it when $2=tap
settoggle(){ toprof; findup 'text="CloudStream"' 10; tq "CloudStream"; sleep 4; findup 'Use add-on metadata for CloudStream titles' 14
  sv settings_toggle_$1 'Use add-on metadata for CloudStream titles'
  [ "$2" = tap ] && { tapx "Use add-on metadata for CloudStream titles" >/dev/null || tap "Use add-on metadata"; sleep 2; metaprefs; s settings_toggle_after_tap; }; }
srcline(){ dump; grep -o 'text="Metadata: [^"]*"' u.xml | head -1 || true; }
# hero right after first paint and again after the background swap; logs text + bounds per state
herosw(){ home0 3; herotxt hero_$1_t0; s hero_$1_t0; sleep 35; anr; herotxt hero_$1_t35; s hero_$1_t35; heropages hero_$1 3; }
# CloudStream details from the first CloudStream Home shelf card
csdetails(){ home0 5; homecard; waitfor 'CloudStream' 90 >/dev/null; sleep ${2:-8}; anr; sv det_$1 'CloudStream'; herotxt det_$1
  scrollto 'Metadata: \|Cast\|Episodes\|Season' 5; echo "SRC det_$1: $(srcline)" | tee -a $L; s det_$1_2; }
# series episode list from search (CineStream provides IMDb ids)
csseries(){ tosearch; search "${2:-Breaking Bad}"; sleep 20; anr; rowcard "${3:-CineStream · CloudStream}"; waitfor 'CloudStream' 90 >/dev/null; sleep 10; anr
  sv series_$1 'CloudStream'; herotxt series_$1; echo "SRC series_$1: $(srcline)" | tee -a $L
  scrollto 'Season 1\|S1\|Episode 1\|E1' 8; sleep 2; s series_$1_eps; dump; grep -o 'text="[^"]*"' u.xml | grep -iE 'episode|^text="[0-9]+\.|S[0-9]+E[0-9]+|Season' | head -12 | sed "s/^/EPS $1 /" >> $L; }
# hero tap -> same CloudStream details route
herotap(){ home0 30; anr; s herotap_$1_before; adb shell input tap $((W/2)) $((H*30/100)); sleep 12; anr; dump
  grep -q 'CloudStream' u.xml && echo "HEROTAP $1 -> CloudStream details" >> $L || echo "HEROTAP $1 -> not CloudStream details" >> $L; herotxt herotap_$1; s herotap_$1_details; echo "SRC herotap_$1: $(srcline)" | tee -a $L; }
