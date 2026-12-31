adb shell am force-stop com.mew.mobile.debug
adb shell du -sh /data/data/com.mew.mobile.debug/* 2>/dev/null | sort -h | tail -12
adb shell "cd /data/data/com.mew.mobile.debug && tar czf /sdcard/mewdata.tgz --exclude=./cache --exclude=./code_cache --exclude=./app_webview --exclude=./files/mpv_cache . " ; adb shell ls -la /sdcard/mewdata.tgz
mkdir -p /tmp/w/out/backup; adb pull /sdcard/mewdata.tgz /tmp/w/out/backup/mewdata.tgz >/dev/null; ls -la /tmp/w/out/backup
adb shell pm list packages -U | grep mew
