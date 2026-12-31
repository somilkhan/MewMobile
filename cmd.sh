source /tmp/w/cmd/lib.sh
gh api repos/somilkhan/MewMobile/actions/artifacts/18297250463/zip > a.zip && unzip -o -q a.zip && ls
adb install -r -g $(ls *.apk | head -1) 2>&1 | tail -1
P=com.mew.mobile.debug
adb shell am force-stop $P
git -C /tmp/w/out show origin/ci/emu-out3:backup/mewdata.tgz > d.tgz 2>/dev/null || (cd /tmp && git clone -q --depth 1 -b ci/emu-out3 https://x-access-token:$(gh auth token)@github.com/somilkhan/MewMobile.git eo && cp eo/backup/mewdata.tgz $OLDPWD/d.tgz)
ls -la d.tgz
adb root >/dev/null; sleep 3
adb push d.tgz /data/local/tmp/d.tgz >/dev/null
U=$(adb shell pm list packages -U $P | grep -o 'uid:[0-9]*' | cut -d: -f2); echo uid=$U
adb shell "cd /data/data/$P && tar xzf /data/local/tmp/d.tgz && ls" 
adb shell "chown -R $U:$U /data/data/$P && restorecon -R /data/data/$P"
adb shell ls /data/data/$P
adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 15
shot /tmp/w/out/cs3v/home_restored; texts 30
