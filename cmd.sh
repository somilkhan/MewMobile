source /tmp/w/cmd/dlib.sh
adb wait-for-device; adb shell getprop sys.boot_completed
for o in classic:Classic meta_line:Title_under caption_overlay:Caption_overlay ambient:Glass backdrop_title:Backdrop progress:Progress info_card:Info_card art_only:Art_only; do
  hs hero.style=classic cards.style=${o%%:*}; adb shell input swipe 540 1700 540 700 800; sleep 3; s cards_${o#*:}
done
