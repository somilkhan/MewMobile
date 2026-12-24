#!/usr/bin/env bash
# Emulator step runner for Mew. Steps come from $MEW_STEPS, one per line:
#   wait <seconds>          shot <name>          dump <name>
#   tap <x> <y>             tapText <visible text or content-desc substring>
#   type <text>             key <BACK|HOME|ENTER|...>
#   swipe <x1> <y1> <x2> <y2>   restart             assertText <text>
# Never clears app data; the emulator is disposable.
set -uo pipefail
OUT=emulator-out
PKG=com.mew.mobile.debug
mkdir -p "$OUT"
APK=$(find apk -name '*.apk' | head -1)
echo "APK: $APK"
adb logcat -c || true
(adb logcat -v time > "$OUT/logcat.txt" 2>&1 &)
adb install -r -g "$APK" | tee "$OUT/install.txt"

shot() { adb exec-out screencap -p > "$OUT/$1.png"; echo "shot $1"; }
dump() { adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb pull /sdcard/ui.xml "$OUT/$1.xml" >/dev/null 2>&1; }
launch() { adb shell monkey -p "$PKG" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; }
tap_text() {
  dump _tap
  local xy
  xy=$(python3 scripts/device-test/find_node.py "$OUT/_tap.xml" "$1") || { echo "tapText: '$1' not found"; FAILS=$((FAILS+1)); return; }
  adb shell input tap $xy; echo "tapText '$1' -> $xy"
}
FAILS=0

STEPS="${MEW_STEPS:-}"
if [ -z "$STEPS" ]; then
  STEPS=$'wait 2\nshot 00_launch\nwait 6\nshot 01_after_8s\nwait 10\nshot 02_after_18s\ndump 02_after_18s'
fi

START=$(date +%s)
launch
# Steps are read from fd 3: adb reads stdin and would otherwise swallow the remaining steps.
while IFS= read -r line <&3; do
  [ -z "$line" ] && continue
  cmd=${line%% *}; arg=${line#* }
  case "$cmd" in
    wait) sleep "$arg" ;;
    shot) shot "$arg" ;;
    dump) dump "$arg" ;;
    tap) adb shell input tap $arg ;;
    tapText) tap_text "$arg"; sleep 2 ;;
    type) adb shell input text "$(printf '%s' "$arg" | sed 's/ /%s/g')" ;;
    key) adb shell input keyevent "KEYCODE_$arg" ;;
    swipe) adb shell input swipe $arg 400 ;;
    restart) adb shell am force-stop "$PKG"; sleep 1; launch ;;
    assertText) dump _assert; python3 scripts/device-test/find_node.py "$OUT/_assert.xml" "$arg" >/dev/null && echo "assert ok: $arg" || { echo "ASSERT FAILED: $arg"; FAILS=$((FAILS+1)); } ;;
    *) echo "unknown step: $line" ;;
  esac
done 3<<< "$STEPS"

echo "elapsed=$(( $(date +%s) - START ))s failures=$FAILS" | tee "$OUT/summary.txt"
adb shell pidof "$PKG" >/dev/null && echo "app process alive" | tee -a "$OUT/summary.txt" || echo "APP NOT RUNNING (crash?)" | tee -a "$OUT/summary.txt"
grep -E "FATAL EXCEPTION|ANR in" "$OUT/logcat.txt" | tee "$OUT/crashes.txt" || true
sleep 1
exit 0
