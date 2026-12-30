#!/bin/bash
set -x
adb wait-for-device
curl -sL https://dl.google.com/android/repository/platform-tools-latest-linux.zip -o /tmp/pt.zip && unzip -qo /tmp/pt.zip -d /tmp
/tmp/platform-tools/adb version
adb kill-server || true; sleep 2
(/tmp/platform-tools/adb -a -P 5037 nodaemon server > /tmp/adbserver.log 2>&1 &); sleep 8
/tmp/platform-tools/adb wait-for-device; /tmp/platform-tools/adb devices
/tmp/platform-tools/adb root || true; sleep 3; /tmp/platform-tools/adb wait-for-device
nohup cloudflared tunnel --no-autoupdate --url tcp://127.0.0.1:5037 > /tmp/cf.log 2>&1 &
for i in $(seq 1 30); do host=$(grep -o 'https://[a-z0-9-]*\.trycloudflare\.com' /tmp/cf.log | head -1); [ -n "$host" ] && break; sleep 2; done
echo "HOST=$host"
curl -s -X POST -H "Authorization: Bearer $GH_TOKEN" -H "Accept: application/vnd.github+json" \
  "https://api.github.com/repos/$GITHUB_REPOSITORY/statuses/$GITHUB_SHA" \
  -d "{\"state\":\"pending\",\"context\":\"emu-tunnel\",\"description\":\"${host#https://}\"}" | head -c 300
end=$((SECONDS+19500))
while [ $SECONDS -lt $end ]; do sleep 60; /tmp/platform-tools/adb devices | tail -n +2 | head -3; [ -f /tmp/stop ] && break; done
