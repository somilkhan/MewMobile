ODIR=qa_20270101; source /tmp/w/cmd/qlib.sh; source /tmp/w/cmd/lst.sh
revive
trytitle "Inception" "MoviesDrive · CloudStream" inception_md
mp | grep -q PLAYING || trytitle "The Dark Knight" "VegaMovies · CloudStream" tdk_vega
adb logcat -d | grep -c "FATAL EXCEPTION"
