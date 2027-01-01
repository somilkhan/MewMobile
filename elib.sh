# design_20270102 helpers (studio_engineer). Source after qlib.sh/lst.sh/sz.sh.
# rev GPU MEM: (re)launch the AVD with the given GPU mode / RAM if adb has no device.
rev(){ local g=${1:-swiftshader_indirect} m=${2:-4096}; adb get-state >/dev/null 2>&1 && return 0; echo "REVIVE gpu=$g mem=$m $(date +%T)"; pkill -9 -f qemu-system; sleep 3
  nohup $ANDROID_HOME/emulator/emulator -avd test -no-window -gpu $g -noaudio -no-boot-anim -no-snapshot -memory $m -cores 4 > /tmp/emulator.log 2>&1 &
  timeout 300 adb wait-for-device; for i in $(seq 1 100); do [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = "1" ] && break; sleep 3; done
  adb root >/dev/null; sleep 3; adb wait-for-device; adb shell settings put secure immersive_mode_confirmations confirmed; sleep 15; echo "BOOTED $(date +%T)"; }
alive(){ adb get-state >/dev/null 2>&1; }
# background monitor: host RAM, qemu RSS, app PSS/graphics every 3 s -> $O/mon.txt
monstart(){ ( while true; do q=$(pgrep -f qemu-system | head -1); echo "$(date +%T) host_avail=$(free -m | awk '/Mem:/{print $7}')MB qemu_rss=$( [ -n "$q" ] && ps -o rss= -p $q | awk '{print int($1/1024)}')MB app=$(timeout 5 adb shell dumpsys meminfo $P 2>/dev/null | grep -E 'TOTAL PSS|Graphics:|GL mtrack|EGL mtrack' | tr -s ' ' | tr '\n' '|' | cut -c1-220)"; sleep 3; done >> $O/mon.txt 2>&1 ) & MONPID=$!; }
monstop(){ kill $MONPID 2>/dev/null; }
logstart(){ ( adb logcat -v time >> $O/logcat_$1.txt 2>&1 ) & LOGPID=$!; }
logstop(){ kill $LOGPID 2>/dev/null; grep -aE "FATAL|AndroidRuntime|lowmemorykiller|OpenGLRenderer|hwui|gralloc|EGL|Fence|goldfish|SurfaceFlinger.*rror" $O/logcat_$1.txt | grep -v "^\s*at " | tail -60 > $O/logcat_$1_key.txt; }
ver(){ adb shell dumpsys package $P | grep -m1 versionName | tr -d ' '; adb shell dumpsys package $P | grep -m1 lastUpdateTime | tr -d ' '; }
fatal(){ echo "FATAL=$(adb logcat -d | grep -c 'FATAL EXCEPTION')"; adb logcat -d | grep -A8 'FATAL EXCEPTION' | head -30; }
gfx(){ adb shell dumpsys gfxinfo $P 2>/dev/null | grep -E "Total frames|Janky|Total GPU memory|GPU Memory|Texture|Layer|Buffer|Other|Total" | head -30; }
