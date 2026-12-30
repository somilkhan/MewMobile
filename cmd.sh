set -x
adb devices; adb shell getprop ro.build.version.sdk
mkdir -p /tmp/apks && cd /tmp/apks
gh run download 52634478541 -R somilkhan/MewMobile -D base 2>&1 | tail -2; find base -name '*.apk'
gh release download pre-release -R recloudstream/cloudstream -p 'app-prerelease-release.apk' -D cs --clobber; ls -la cs
adb install -r -g "$(find base -name '*.apk' | head -1)" 
adb install -r -g cs/app-prerelease-release.apk
adb shell pm list packages | grep -E "mew|lagradost|cloudstream"
adb shell settings put global window_animation_scale 0
