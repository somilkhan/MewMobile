source /tmp/w/cmd/lib.sh
mkdir -p /tmp/w/out/cs3_e2e; 
adb shell am force-stop com.mew.mobile.debug
gh api repos/somilkhan/MewMobile/actions/artifacts/18294738942/zip > a.bin
if unzip -l a.bin | grep -q 'AndroidManifest.xml'; then mv a.bin app.apk; else unzip -o -q a.bin -d x; mv $(find x -name '*.apk'|head -1) app.apk; fi
adb install -r app.apk 2>&1 | tail -1; rm -rf app.apk x a.bin
adb shell monkey -p com.mew.mobile.debug -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 25
adb shell content insert --uri content://settings/system --bind name:s:user_rotation --bind value:i:0 2>/dev/null
shot st_home; texts 8
tapx "Profile"; sleep 3; texts 30 | cut -c1-80; shot st_profile
