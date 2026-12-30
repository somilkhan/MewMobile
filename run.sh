#!/bin/bash
set -x
adb wait-for-device
curl -sL https://dl.google.com/android/repository/platform-tools-latest-linux.zip -o /tmp/pt.zip && unzip -qo /tmp/pt.zip -d /tmp
/tmp/platform-tools/adb version
adb kill-server || true; sleep 2
(/tmp/platform-tools/adb -a -P 5037 nodaemon server > /tmp/adbserver.log 2>&1 &); sleep 8
/tmp/platform-tools/adb wait-for-device; /tmp/platform-tools/adb devices
/tmp/platform-tools/adb root || true; sleep 3; /tmp/platform-tools/adb wait-for-device
nohup bash -c 'while true; do bore local 5037 --local-host 127.0.0.1 --to bore.pub --port 52917; sleep 2; done' > /tmp/bore.log 2>&1 &
sleep 10; cat /tmp/bore.log
end=$((SECONDS+19500))
while [ $SECONDS -lt $end ]; do sleep 60; /tmp/platform-tools/adb devices | tail -n +2 | head -3; [ -f /tmp/stop ] && break; done
