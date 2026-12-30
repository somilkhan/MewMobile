. /tmp/w/cmd/lib.sh
ui cur >/dev/null; tapt "Continue Without" cur 6
ui cur | head -25
ui cur >/dev/null; tapt "Manage Profiles" cur 3; ui cur >/dev/null; tapt "Add Profile" cur 3; ui cur >/dev/null
tapt "Profile name" cur 1; text "Tester"; adb shell input keyevent 111; sleep 1; ui cur >/dev/null
tapt "Create Profile" cur 3; ui cur >/dev/null; tapt "Done" cur 2; ui cur >/dev/null; tapt "Tester" cur 10
ui cur >/dev/null; tapt "Skip" cur 3
ui cur | head -40; shot b1
