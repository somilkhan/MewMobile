. /tmp/w/cmd/lib.sh
adb shell am start -a android.intent.action.VIEW -d "cloudstreamrepo://raw.githubusercontent.com/phisher98/cloudstream-extensions-phisher/builds/repo.json" com.lagradost.cloudstream3.prerelease; sleep 6
ui cur >/dev/null; tapx "Open repository" cur 8
ui cur >/dev/null; tapx "Search" cur 2
adb shell input text "4KHD"; sleep 3
ui cur | head -20
