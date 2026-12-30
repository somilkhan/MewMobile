set -x
. /tmp/w/cmd/lib.sh
adb shell wm size; adb shell getprop ro.build.version.sdk
mkdir -p /tmp/apks && cd /tmp/apks
[ -f base.apk ] || { gh run download 52634478541 -R somilkhan/MewMobile -D base && cp base/*/*.apk base.apk; }
[ -f cs.apk ] || { gh release download pre-release -R recloudstream/cloudstream -p 'app-prerelease-release.apk' -O cs.apk; }
adb install -r -g cs.apk
adb install -r -g base.apk
adb shell settings put global window_animation_scale 0; adb shell settings put global transition_animation_scale 0; adb shell settings put global animator_duration_scale 0
cd /tmp/w/out/res
adb shell monkey -p com.mew.mobile.debug -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 12
ui cur >/dev/null
for i in 1 2 3; do grep -q "Continue Without" cur.xml && break; adb shell input swipe 540 1800 540 600 300; sleep 2; ui cur >/dev/null; done
tapt "Continue Without" cur 5; ui cur > /dev/null
tapt "Manage Profiles" cur 3; ui cur >/dev/null; tapt "Add Profile" cur 3; ui cur >/dev/null
tapt "Profile name" cur 1; text "Tester"; adb shell input keyevent 111; sleep 1; ui cur >/dev/null
tapt "Create Profile" cur 3; ui cur >/dev/null; tapt "Done" cur 2; ui cur >/dev/null; tapt "Tester" cur 10
ui f1; shot f1
