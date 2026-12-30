#!/bin/bash
set -x
adb root || true; sleep 3; adb wait-for-device
adb push /tmp/hostkey.pub /data/misc/adb/adb_keys || true
adb shell 'setprop service.adb.tcp.port 5557; setprop ctl.restart adbd' || true
sleep 6; adb wait-for-device; adb root || true; sleep 3; adb wait-for-device
adb forward tcp:7001 tcp:5557
adb forward --list
nohup bash -c 'while true; do bore local 7001 --to bore.pub --port 41237; sleep 2; done' > /tmp/bore.log 2>&1 &
sleep 15; cat /tmp/bore.log; adb devices
end=$((SECONDS+19500))
while [ $SECONDS -lt $end ]; do sleep 60; adb devices | tail -n +2 | head -3; adb forward --list | grep -q 7001 || adb forward tcp:7001 tcp:5557; [ -f /tmp/stop ] && break; done
