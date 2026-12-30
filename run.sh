#!/bin/bash
set -x
adb root || true; sleep 3; adb wait-for-device
adb push /tmp/hostkey.pub /data/misc/adb/adb_keys || true
adb shell setprop persist.adb.tcp.port 5555 || true
nohup bash -c 'while true; do bore local 5555 --to bore.pub --port 41237; sleep 2; done' > /tmp/bore.log 2>&1 &
sleep 15; cat /tmp/bore.log; adb devices
end=$((SECONDS+19500))
while [ $SECONDS -lt $end ]; do sleep 60; adb devices | tail -n +2 | head -3; tail -2 /tmp/bore.log; [ -f /tmp/stop ] && break; done
