. /tmp/w/cmd/lib.sh
adb logcat -c
tap 425 2216 3
ui cur | head -15
tapt "Search" cur 1
ui cur >/dev/null; grep -o 'class="android.widget.EditText"[^>]*' cur.xml | head -2
