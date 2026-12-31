adb logcat -d -v time | awk '$2>="02:53:00" && $2<="02:53:13"' | grep -a "( *6100)" | grep -avE "\tat |WebView|ConstraintSet|Compiler|chromium|cr_" | cut -c1-260 | head -60
