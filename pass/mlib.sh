# cs3-addon-metadata pass helpers (cs_metadata_engineer). Sourced after plib.sh.
for f in /tmp/inst_*; do [ "$f" = "/tmp/inst_$RUN" ] || rm -f "$f"; done  # never leave another APK marker valid
MF=/data/data/$P/shared_prefs/mew_cloudstream_addon_metadata.xml
cslog(){ adb logcat -d -v time | grep -aE 'CloudStreamAddonMeta|CloudStreamHeroMeta|AndroidRuntime' | cut -c1-220 | tail -${1:-12}; }
metaprefs(){ echo "PREFS $(adb shell cat $MF 2>/dev/null | grep -o 'mew_cs_addon_metadata_enabled[^/]*' || echo absent)" | tee -a $L; }
# force the stored toggle (cold process) to $1=true|false
setmeta(){ adb shell am force-stop $P; printf '<?xml version="1.0" encoding="utf-8" standalone="yes" ?>\n<map>\n    <boolean name="mew_cs_addon_metadata_enabled" value="%s" />\n</map>\n' $1 > /tmp/mf.xml
  adb push /tmp/mf.xml /data/local/tmp/mf.xml >/dev/null; U=$(adb shell pm list packages -U $P | grep -o 'uid:[0-9]*' | cut -d: -f2)
  adb shell "cp /data/local/tmp/mf.xml $MF && chown $U:$U $MF && chmod 660 $MF && restorecon $MF"; adb shell "find /data/data/$P -name cloudstream_hero_metadata.json -delete" 2>/dev/null; metaprefs; }
# Settings > Content & Discovery > CloudStream, scroll to the toggle, shoot; $2=tap turns it on via the UI
# (v2: enhanced has no "CloudStream" row on the Profile root; meta_off 81f6828ca NOTFOUND 'CloudStream')
settoggle(){ toprof; findup 'Content &amp; Discovery' 10; tq 'Content &amp; Discovery'; sleep 3; findup 'CloudStream / CS3' 6; tq "CloudStream / CS3"; sleep 4  # row label is compose_settings_page_cloudstream
  findup 'Use add-on metadata for CloudStream titles' 14; sv settings_toggle_$1 'Use add-on metadata for CloudStream titles'
  [ "$2" = tap ] && { tq "Use add-on metadata for CloudStream titles" || tap "Use add-on metadata"; sleep 2; metaprefs; s settings_toggle_after_tap
    adb shell cat $MF 2>/dev/null | grep -q 'value="true"' || { echo "UI-TAP-FAILED -> prefs fallback" | tee -a $L; setmeta true; }; }; }
srcline(){ dump; grep -o 'text="Metadata: [^"]*"' u.xml | head -1 || true; }
# hero right after first paint and again after the background swap
herosw(){ home0 3; herotxt hero_$1_t0; s hero_$1_t0; sleep 35; anr; herotxt hero_$1_t35; s hero_$1_t35; heropages hero_$1 3; }
# swipe hero pages until one shows the type chip $2 (Series|Movie), then "View Details" (same navigation as a user)
# (v2: a centre tap on the enhanced Default hero does not navigate; meta_off herotap stayed on Home)
heroopen(){ local k; home0 ${3:-5}; for k in 1 2 3 4 5 6 7 8 9; do dump; python3 - "$2" $H <<'P' && break
import re,sys
s=open('u.xml').read(); H=int(sys.argv[2])
ok=any(int(m.group(1))<H*0.6 for m in re.finditer(r'text="'+sys.argv[1]+r'"[^>]*bounds="\[\d+,(\d+)\]',s))
sys.exit(0 if ok else 1)
P
    adb shell input swipe $((W*85/100)) $((H*28/100)) $((W*12/100)) $((H*28/100)) 500; sleep 3; done
  herotxt heroopen_$1; s heroopen_$1_hero; tq "View Details" || echo "NOTFOUND View Details" >> $L; sleep 14; anr; }
# details: must have left Home (no "Continue Watching" + "View Details" pair) and show a Play/Resume action
detok(){ dump; grep -q 'text="View Details"' u.xml && { echo "WRONG-SCREEN $1 still on Home" | tee -a $L; WRONG=$((WRONG+1)); return 1; }; sv $1 'text="(Play|Resume|Watch now|Sources)'; }
csdetails(){ heroopen movie_$1 Movie ${2:-5}; detok det_$1; herotxt det_$1; dump; grep -o 'text="via [^"]*"' u.xml | head -2 | sed "s/^/VIA det_$1 /" >> $L
  scrollto 'Metadata: \|Cast\|More like' 5; echo "SRC det_$1: $(srcline)" | tee -a $L; s det_$1_2; }
csseries(){ heroopen series_$1 Series 5; detok series_$1; herotxt series_$1; dump; grep -o 'text="via [^"]*"' u.xml | head -2 | sed "s/^/VIA series_$1 /" >> $L
  scrollto 'Metadata: ' 4; echo "SRC series_$1: $(srcline)" | tee -a $L
  scrollto 'Episode 1\|E1\b\|S1 E1\|Season 1' 8; sleep 2; s series_$1_eps; dump; grep -o 'text="[^"]*"' u.xml | grep -iE 'episode|S[0-9]+ ?E[0-9]+|Season|^text="[0-9]+\. ' | head -12 | sed "s/^/EPS $1 /" >> $L; }
