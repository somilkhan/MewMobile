set -x
adb devices; adb shell getprop ro.build.version.sdk; adb shell wm size
mkdir -p /tmp/apks && cd /tmp/apks
gh release download pre-release -R recloudstream/cloudstream -p 'app-prerelease-release.apk' -O cs.apk --clobber && adb install -r -g cs.apk
adb shell settings put global window_animation_scale 0; adb shell settings put global transition_animation_scale 0; adb shell settings put global animator_duration_scale 0
adb shell pm list packages | grep -E "mew|lagradost|cloudstream"
