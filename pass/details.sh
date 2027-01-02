# Details heroes (cycle 3): CloudStream (Home card) + TMDB series (1396, ended) + TMDB movie (27205) per style.
# 75e79eaa4: tablet cs_classic/cinematic/magazine stayed on the loading spinner for 180 s (the first CloudStream
# details load is slow), and the check /CloudStream/ also matched Home shelf titles (small cs_poster_split_2 = Home).
# Now: one warm-up open of the same card (up to 300 s), and every cs_* shot must show the details Back button.
setp hero.style=classic rows.style=classic cards.style=classic nav.style=classic details.hero=classic >/dev/null; legacy default
home0 5; homecard2; waitfor 'content-desc="Back"' 30 >/dev/null; waitfor 'CloudStream' 300 >/dev/null; herotxt cs_warmup; adb shell input keyevent 4; sleep 3
for h in classic cinematic poster_split immersive_sheet magazine; do setp details.hero=$h >/dev/null
  # DH-01 Cinematic is legacy-mapped: the details screen reads enhanced cinematicDetailHeaderEnabled, not the Studio payload
  [ $h = cinematic ] && sete cinematicDetailHeaderEnabled=true >/dev/null || sete cinematicDetailHeaderEnabled=false >/dev/null
  home0 5; homecard2; waitfor 'content-desc="Back"' 30 >/dev/null
  for k in $(seq 1 60); do dump; grep -q 'content-desc="Back"' u.xml && grep -q 'CloudStream' u.xml && break; sleep 4; done
  sleep 4; sv cs_$h 'content-desc="Back"' 'CloudStream'; herotxt cs_$h; up; sv cs_${h}_2 'content-desc="Back"'
  tmdb series/1396; herotxt tm_series_$h; sv tm_series_$h 'content-desc="Back"'
  [ $h = cinematic -o $h = magazine -o $h = poster_split ] && { tmdb movie/27205; herotxt tm_movie_$h; sv tm_movie_$h 'content-desc="Back"'; }; done
setp details.hero=classic >/dev/null; sete cinematicDetailHeaderEnabled=false >/dev/null
