# CloudStream details get up to 180 s to show their provenance line (90 s timed out on 75e79eaa4 phone/tablet)
# Details heroes: CloudStream (Home card) + TMDB series (1396, ended) + TMDB movie (27205) per style
setp hero.style=classic rows.style=classic cards.style=classic nav.style=classic >/dev/null; legacy default
for h in classic cinematic poster_split immersive_sheet magazine; do setp details.hero=$h >/dev/null
  # DH-01 Cinematic is legacy-mapped: the details screen reads enhanced cinematicDetailHeaderEnabled, not the Studio payload
  [ $h = cinematic ] && sete cinematicDetailHeaderEnabled=true >/dev/null || sete cinematicDetailHeaderEnabled=false >/dev/null
  home0 5; homecard
  waitfor 'CloudStream' 180 >/dev/null; sleep 5; sv cs_$h "CloudStream"; up; s cs_${h}_2
  tmdb series/1396; herotxt tm_series_$h; s tm_series_$h
  [ $h = cinematic -o $h = magazine -o $h = poster_split ] && { tmdb movie/27205; herotxt tm_movie_$h; s tm_movie_$h; }; done
setp details.hero=classic >/dev/null; sete cinematicDetailHeaderEnabled=false >/dev/null
