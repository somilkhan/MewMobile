. /tmp/w/cmd/lib.sh
adb logcat -d | grep -E "MewMobile|CloudStreamProvider|CloudStreamExtract|StreamsRepo" | grep -v "	at " | grep -iE "khd|hubcloud|extractor|link" | head -60 | cut -c1-400
