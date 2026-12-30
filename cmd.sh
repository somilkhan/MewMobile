. /tmp/w/cmd/lib.sh
adb shell input tap 1200 300; sleep 1; ui a | grep -E "/|Playback" | head
sleep 8; adb shell input tap 1200 300; sleep 1; ui b | grep -E " / " 
# seek: tap at 60% of seekbar
adb shell input tap 1440 865; sleep 6; adb shell input tap 1200 300; sleep 1; ui c | grep -E " / "
shot s1
adb logcat -d | grep -iE "requestHeaders|User-Agent|Player/|HttpDataSource|InvalidResponseCode|PlaybackException" | tail -25
