. /tmp/w/cmd/lib.sh
adb logcat -d | grep -E "CS3ExoPlayer: playerError" | grep -oE "message=.{0,160}|errorCode.{0,60}|Response code: [0-9]+" | sort | uniq -c | head
adb logcat -d | grep -E "Response code|InvalidResponseCode|HttpDataSource" | cut -c1-200 | sort | uniq -c | head
