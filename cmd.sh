source /tmp/w/cmd/lib.sh
gh api repos/somilkhan/MewMobile/actions/artifacts/18289818337/zip > a.bin
if unzip -l a.bin | grep -q 'AndroidManifest.xml'; then mv a.bin app.apk; else unzip -o -q a.bin -d x; mv $(find x -name '*.apk'|head -1) app.apk; fi
adb install -r app.apk 2>&1 | tail -1; rm -rf app.apk x a.bin
adb shell dumpsys package com.mew.mobile.debug | grep -m1 lastUpdateTime
adb shell am force-stop com.mew.mobile.debug; adb logcat -c
adb shell monkey -p com.mew.mobile.debug -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
sleep 25; shot home; texts 14
tapx "Search" 0; sleep 3; dump; e=$(python3 -c "
import re;s=open('u.xml').read()
for n in re.findall(r'<node [^>]*>',s):
  if 'EditText' in n:
    a=list(map(int,re.findall(r'\d+',re.search(r'bounds=\"([^\"]*)\"',n).group(1))));print((a[0]+a[2])//2,(a[1]+a[3])//2);break")
echo edit=$e; adb shell input tap $e; sleep 1; adb shell input text "Interstellar"; adb shell input keyevent 66; sleep 45
shot search; dump; grep -o 'text="[^"]*Interstellar[^"]*"\|text="[^"]*· CS3[^"]*"\|text="Bollyflix[^"]*"\|text="MoviesDrive[^"]*"\|text="CineStream[^"]*"' u.xml | head -30
