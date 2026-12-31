source /tmp/w/cmd/lib.sh
P=com.mew.mobile.debug
open(){ prov=$1
adb shell am force-stop $P; adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 22
tapx "Search" 0; sleep 4; adb shell input tap 513 346; sleep 3; tapx "$prov"; sleep 12
adb shell input tap 197 731; sleep 3; waitfor 'Play\|Resume' 60; texts 4
adb logcat -c; t0=$(date +%s); tap "Resume"; tap "Play"
for i in $(seq 1 14); do sleep 8; s=$(( $(date +%s)-t0 )); m=$(mp); echo "t=${s}s $m"; case "$m" in PLAYING*) break;; esac; done
sleep 8; echo "before seek $(mp)"; shot /tmp/w/out/cs3v/${prov}_play
adb shell input tap 1200 540; sleep 1; for k in 1 2 3 4 5 6; do adb shell input tap 1557 525; sleep 0.4; done; sleep 8
echo "after seek $(mp)"; adb shell input tap 1200 540; sleep 1; shot /tmp/w/out/cs3v/${prov}_seek; sleep 8; echo "later $(mp)"
diag "NuvioPlayerDiag.*(prepare begin|error attempt|firstFrame|READY|mpv_error|seek)|MewSourceFailover|cs-load-links-result" 25
}
open VegaMovies
open Bollyflix
