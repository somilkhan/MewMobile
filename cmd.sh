. /tmp/w/cmd/lib.sh
cd /tmp/apks && rm -rf new && gh run download 52837193240 -R somilkhan/MewMobile -n mew-cloudstream-full-debug -D new && ls new && adb install -r -g new/*.apk; cd /tmp/w/out/res
adb shell pm list packages | grep -iE "mew|nuvio"
adb logcat -c
adb shell monkey -p com.mew.mobile.debug -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 15
ui cur | head -30; shot a1
