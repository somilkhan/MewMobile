. /tmp/w/cmd/lib.sh
adb shell input tap 317 895; sleep 1.2; shot r174a
sleep 3; ui cur | grep -iE "reinstall|working|On'|enabled|verified" | head; shot r174b
