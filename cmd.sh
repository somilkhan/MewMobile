. /tmp/w/cmd/lib.sh
cd /tmp/apks && gh run download 52837202989 -R somilkhan/MewMobile -n androidApp-full-debug.apk -D new && ls -R new | head && adb install -r -g $(find new -name '*.apk' | head -1); cd /tmp/w/out/res
adb shell pm list packages | grep -iE "mew|nuvio"
adb shell wm size 1080x2340; adb shell wm density 440; sleep 2
adb logcat -c
P=$(adb shell pm list packages | grep -iE "mew" | head -1 | cut -d: -f2 | tr -d '\r'); echo "PKG=$P"
adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 15
ui cur | head -30; shot a1
