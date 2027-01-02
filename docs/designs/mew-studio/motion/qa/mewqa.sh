#!/usr/bin/env bash
# Mew motion QA helper — emulator/device harness for motion/ACCEPTANCE.md.
# Usage: PKG=com.mew.mobile.debug ./mewqa.sh <command> [args]
# Commands:
#   scale <0|0.5|1|2>        set all three animation scales (window/transition/animator)
#   powersave <0|1>          toggle battery saver (Lite "Auto" trigger)
#   haptics <0|1>            system "Touch feedback" (haptic_feedback_enabled)
#   font <1.0|1.3|2.0>       font scale
#   talkback <on|off>        enable/disable TalkBack (needs Android Accessibility Suite on the image)
#   scroll <n> [ms]          n upward swipes on the main list (content scrolls down), default 250 ms each
#   scrollup <n> [ms]        n downward swipes (content scrolls up)
#   hswipe <yFrac> <n> [ms]  n right-to-left swipes at y = yFrac*height (hero ≈ 0.25, first row ≈ 0.62)
#   idle <sec>               reset stats, wait, dump frame count (loop-stopped checks)
#   perf <name> <cmd...>     reset gfxinfo, run a mewqa sub-command, print summary line to stdout + results.csv
#   record <name> <sec>      screenrecord to ./rec/<name>.mp4 (max 180 s)
#   haptlog                  recent vibrations (API 31+: dumpsys vibrator_manager)
#   reset                    scale 1, powersave 0, haptics 1, font 1.0, talkback off
set -euo pipefail
PKG="${PKG:-com.mew.mobile.debug}"
ADB="${ADB:-adb}"
read -r W H < <($ADB shell wm size | awk -F'[ x]' '/Physical/{print $3, $4}')

cmd="${1:-}"; shift || true
case "$cmd" in
  scale)
    for k in window_animation_scale transition_animation_scale animator_duration_scale; do
      $ADB shell settings put global "$k" "$1"; done ;;
  powersave) $ADB shell settings put global low_power "$1" ;;
  haptics)   $ADB shell settings put system haptic_feedback_enabled "$1" ;;
  font)      $ADB shell settings put system font_scale "$1" ;;
  talkback)
    TB=com.google.android.marvin.talkback/com.google.android.marvin.talkback.TalkBackService
    if [ "$1" = on ]; then
      $ADB shell settings put secure enabled_accessibility_services "$TB"
      $ADB shell settings put secure accessibility_enabled 1
    else
      $ADB shell settings put secure enabled_accessibility_services '""' || true
      $ADB shell settings put secure accessibility_enabled 0
    fi ;;
  scroll)
    n="$1"; ms="${2:-250}"
    for _ in $(seq "$n"); do $ADB shell input swipe $((W/2)) $((H*75/100)) $((W/2)) $((H*30/100)) "$ms"; sleep 0.4; done ;;
  scrollup)
    n="$1"; ms="${2:-250}"
    for _ in $(seq "$n"); do $ADB shell input swipe $((W/2)) $((H*30/100)) $((W/2)) $((H*75/100)) "$ms"; sleep 0.4; done ;;
  hswipe)
    y=$(awk -v f="$1" -v h="$H" 'BEGIN{printf "%d", f*h}'); n="$2"; ms="${3:-220}"
    for _ in $(seq "$n"); do $ADB shell input swipe $((W*85/100)) "$y" $((W*15/100)) "$y" "$ms"; sleep 0.9; done ;;
  idle)
    $ADB shell dumpsys gfxinfo "$PKG" reset >/dev/null; sleep "$1"
    $ADB shell dumpsys gfxinfo "$PKG" | awk '/Total frames rendered/{print "idle_frames=" $4}' ;;
  perf)
    name="$1"; shift
    $ADB shell dumpsys gfxinfo "$PKG" reset >/dev/null
    "$0" "$@"
    out=$($ADB shell dumpsys gfxinfo "$PKG")
    tot=$(echo "$out" | awk '/Total frames rendered/{print $4; exit}')
    jank=$(echo "$out" | awk '/Janky frames:/{print $3; exit}')
    pct=$(echo "$out" | awk '/Janky frames:/{gsub(/[()%]/,"",$4); print $4; exit}')
    p50=$(echo "$out" | awk '/^50th percentile/{gsub(/ms/,"",$3); print $3; exit}')
    p90=$(echo "$out" | awk '/^90th percentile/{gsub(/ms/,"",$3); print $3; exit}')
    p99=$(echo "$out" | awk '/^99th percentile/{gsub(/ms/,"",$3); print $3; exit}')
    slow=$(echo "$out" | awk '/Number Slow UI thread/{print $5; exit}')
    line="$name,$tot,$jank,$pct,$p50,$p90,$p99,$slow"
    [ -f results.csv ] || echo "name,frames,janky,janky_pct,p50_ms,p90_ms,p99_ms,slow_ui" > results.csv
    echo "$line" | tee -a results.csv ;;
  record)
    mkdir -p rec; $ADB shell screenrecord --bit-rate 8000000 --time-limit "$2" "/sdcard/$1.mp4"
    $ADB pull "/sdcard/$1.mp4" "rec/$1.mp4" >/dev/null; $ADB shell rm "/sdcard/$1.mp4" ;;
  haptlog) $ADB shell dumpsys vibrator_manager | sed -n '/[Rr]ecent/,/^$/p' | head -60 ;;
  reset)
    "$0" scale 1; "$0" powersave 0; "$0" haptics 1; "$0" font 1.0; "$0" talkback off ;;
  *) sed -n '2,20p' "$0"; exit 1 ;;
esac
