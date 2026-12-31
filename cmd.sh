source /tmp/w/cmd/lib.sh
D=/tmp/w/out/studio_settings_v2; mkdir -p $D
s(){ adb exec-out screencap -p > $D/$1.png; echo "shot $1"; }
P=com.mew.mobile.debug
mkdir -p /tmp/dl2; cd /tmp/dl2; gh api repos/somilkhan/MewMobile/actions/artifacts/18299698507/zip > a.zip && unzip -o -q a.zip; adb install -r /tmp/dl2/$(ls /tmp/dl2 | grep apk | head -1) 2>&1 | tail -1; cd $D/../res
adb shell am force-stop $P; adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 22
tapx "Profile"; sleep 2; for i in 1 2 3 4; do adb shell input swipe 540 1900 540 800 400; sleep 1; done
tapx "Mew Studio"; sleep 4; s a_hub_top; texts 30 | cut -c1-80
