. /tmp/w/cmd/lib.sh
mkdir -p /tmp/apks && cd /tmp/apks
[ -f cs.apk ] || gh release download pre-release -R recloudstream/cloudstream -p 'app-prerelease-release.apk' -O cs.apk
[ -d new ] || gh run download 52837193240 -R somilkhan/MewMobile -n mew-cloudstream-full-debug -D new
adb install -r -g cs.apk; adb install -r -g new/*.apk; cd /tmp/w/out/res
for k in window_animation_scale transition_animation_scale animator_duration_scale; do adb shell settings put global $k 0; done
adb logcat -c
adb shell monkey -p com.mew.mobile.debug -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 15
ui cur >/dev/null; tapt "Continue Without" cur 8
adb get-state; ui cur | head -25; shot b1
