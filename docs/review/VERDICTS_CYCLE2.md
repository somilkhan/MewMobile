# MewMobile design review: verdicts (cycle 2, 2027-01-02)

Reviewer: the independent design reviewer (I did not build these designs). The rubric and skills are the same as cycle 1, listed in `VERDICTS.md` under "Skills applied". The bar is unchanged: a design that is not clearly at least as good as the Default is not an ACCEPT.

## Evidence

- Code head: #106 `75e79eaa4`. APK run `53210502292` (versionName 1.2.0). Results on `ci/emu-out3` out commit `fd8159ef4`.
- Paths: `design_20270102/75e79eaa4/{phone 1080×2400@420, small 720×1280@320, tablet 1600×2560@320}/`.
- Every `log_*.txt` header carries `commit=75e79eaa4 apk_run=53210502292`. zero_byte is 0 on all three devices, and app_fatal is 0 in every chunk.
- I checked every screenshot I cite against its `HERO(dump…)` line or its uidump.

Not evidenced (these were excluded, not guessed):
- phone `cs_magazine` is wrong_screen (still loading).
- tablet `cs_classic`, `cs_cinematic`, `cs_magazine` and `cs_*_2` were not loaded.
- tablet heroes2 `hero_editorial` is wrong_screen.
- small `cs_poster_split_2.png` shows Home, not details. This is an unflagged wrong screen.
- `card_to_details_*` stays on Home on every frame on all devices, because the tap never opened details.
- small `persist_pick` is not_found (prefs stay `marquee`).
- `font130_details_cinematic*` is a loading spinner.

## New cross-cutting defects

- **X7 Missing title (Mew heroes).** When the artwork contains its own title, Cinematic and Filmstrip suppress the text title. Then the scrim, the fact row and the CTA cover that painted title, so the hero ends up with no readable title.
  - Evidence: `phone/hero_marquee.png` (Ramabanam), `phone/facts_marquee_6s.png` (The Remarried Empress: "View Details" sits on "arried Empress"), `phone/font130_marquee.png` (Police Complaint), `phone/a0_filmstrip_0s.png` (Sekiro).
  - It also fails the other way: `tablet/hero_marquee.png` and `small/hero_marquee.png` draw the text title and the painted one ("The Sheep Detectives" over "SHEEP DETECTIVES", "Widow's Bay" under "Bay"). That is X5.
  - Rule: rubric R3. impeccable critique-rubric "single focus". ui-ux-pro-max "measure the composed result".
  - Fix:
    1. Title resolution order: clearlogo (fit 70% of width × 22% of hero height) → textless backdrop (`include_image_language=null`) → text title.
    2. Suppress the text title only if the art region that holds the painted title is above the scrim and does not intersect the fact row or CTA bounds.
    3. Otherwise always draw the text title.
    4. Add a unit test per branch.
- **X8 "IMDB" shown as a certification.** Some items store `ageRating = "IMDB"`:
  - Default hero `phone/default_p3.png` (outlined "IMDB" badge next to "IMDb 7.4").
  - Cinematic facts `tablet/hero_marquee.png` ("Comedy · IMDB · IMDb 7.4").
  - Details `tablet/mig_details.png` ("Certification IMDB").
  - Fix: in the metadata mapper, accept a certification only if it matches a rating pattern (`G|PG|PG-13|R|NC-17|TV-(Y|Y7|G|PG|14|MA)|U|UA|A|\d{1,2}\+`, etc.). Drop rating-source names (IMDB/TMDB/MDBList), and add a test.
- **X9 Provider name shown as a genre.** `small/a0_filmstrip_0s.png` reads "2014 · Series · Comedy · Kitsu · IMDb 8.3". Kitsu is a metadata source, not a genre. Fix: filter source and add-on names out of `genres`.
- **X10 App-wide font scale is pinned.** `core/ui/Theme.kt:251` provides `Density(fontScale = 1f)`.
  - In every `font130_*` shot the status-bar clock grows but no app text changes. Compare `phone/font130_hub.png` with `hub_1.png`, and `font130_default.png` with `pair_default_p6.png`.
  - So the 130% check can't be judged for any design. This is not a per-design defect.
  - Rule: impeccable android "sp units… follow the system font-size setting".
  - Fix (owner decision, because it touches upstream theme code): clamp instead of pinning, with `fontScale = min(system, 1.3f)`. Then re-run the a11y pass.
- **Cycle-1 cross-cutting status:**
  - X1 type label: fixed. Series and Movie are correct in every Default and Mew dump I checked, for example `pair_default_p1..p8` and `facts_*`.
  - X2 fact row: fixed (`2026 · Series · Drama · TV-14 · IMDb 8.8`).
  - X3 separators: fixed in Mew surfaces (`2008–2013 · TV-MA · IMDb 9.0`). The upstream Classic and Cinematic details keep "2008 - 2013", which is inherited.
  - X4 status-bar scrim: fixed on Mew details (`phone/cs_poster_split_2.png`). On Home, content still scrolls under the clock with no scrim (`phone/row_centre_peek_end.png`, `row_top10_end.png`, `row_wall_end.png`); see Rows.
  - X6 chip: fixed on Mew heroes (text chip "All extensions ▾" in a header lane). On scrolled Home a 48dp icon-only circle still covers poster art and titles at the bottom-right (`phone/row_two_row_grid_end.png`).

## Verdicts

| Item | Screenshots (under `75e79eaa4/`) | Verdict | Reason and rule | Exact fix |
|--|--|--|--|--|
| **Default hero, phone** (kept provisional ACCEPT) | phone/default_p1..p4, pair_default_p1..p8 vs pair_original_p1..p8 | **ACCEPT** (layout). Data items go to the parity row. | The layout is the upstream two-row `HomeHeroMetaRows`: type·genre·year, then outlined age badge · IMDb, with the overview on and one CTA. No layout regression. | — |
| **Default hero parity vs Nuvio Enhanced** | phone/default_p3, default_full_meta_p2, pair_default_p5; tablet/hero_marquee | **REDESIGN** (data only) | 1. Age badge: correct for TV-14 and TV-MA, but shows "IMDB" (X8). 2. Status and language never appear on any of the 10 titles, even ended Bosch; Enhanced would show `TV-MA · ENDED` and the language. 3. Year: movies are right ("2026"), but ended series show one year: Bosch "2015", Signal "2016" (its own title says 2016-26), while details show "2008–2013". 4. Description on: yes. 5. `default_full_meta_p2` adds a third grey line "2 seasons" at about 60% white over bright art. Only that title has it, and its contrast is below 4.5:1 (ui-ux-pro-max contrast). | 1. X8. 2. Pass `status` and `language` from the enrichment into `MetaPreview` and prove it with one dump where they render. If CloudStream/TMDB lacks them, say so in the log. 3. Set `releaseInfo` to `first–last` (en dash) for ended series and `first–` for returning ones, matching details. 4. Move the seasons count into row 1 (`Series • Drama • 2016 • 2 seasons`, as upstream Original does) or drop it. |
| **Default hero, tablet** (cycle-1 re-shoot) | tablet/default_p1, default_p3 vs original_upstream_p1, pair_original_p3 | **ACCEPT** | Art and logo now load. The composition matches the upstream Original on the same run. The title touching the status bar is the same in Original, so it is inherited. | — |
| **Original banner, Poster-art, Showcase** (benchmarks) | phone+small/original_upstream_*, poster_art_p1/p2, showcase_p1/p2 | **ACCEPT** (unchanged) | They render as upstream. `phone/poster_art_p1` is black because the art was still loading, while `small/poster_art_p1` shows the same hero loaded. Finding for the owner: on tablet, Showcase truncates the title to "POLICE COMPLA…" and the buttons to "Vi…" / "S…" (`tablet/showcase_p1.png`, `p2`). Compare against 1.1.0 tablet; that is not Mew cycle-3 work unless it is a Mew regression. | — |
| **Cinematic / Marquee hero** | phone/hero_marquee, facts_marquee_6s/76s, font130_marquee; small/hero_marquee; tablet/hero_marquee, facts_marquee_76s | **REDESIGN** | Facts, type, chip lane, CTA size and tablet text width are fixed. But X7 leaves no title on phone in 3 of 3 shots, and X5 duplicates the title on small and tablet. On phone there is about 90dp of dead space between the CTA and the dots (`hero_marquee`). Rules: R3 title legibility, critique-rubric single focus. | X7, X8. Put the dots 16dp under the CTA. |
| **3D carousel / PeekCarousel hero** | phone/facts_peek_carousel_6s, a0_peek_carousel_0s/8s, mig_home; small/facts_peek_carousel_6s; tablet/facts_peek_carousel_76s, mig_home | **ACCEPT** | The active card is centred with both neighbours peeking, the chip is out of the art, the title is about 20sp and the fact row is `2026 · Series · Animation · TV-14 · IMDb 8.0`. The tablet layout is recomposed. Reduced motion passes (0s and 8s differ only in the clock). Non-blocking: in `phone/mig_home.png` the centre card is an empty black slot while the poster loads. Add a backdrop-tinted placeholder with the title. | — |
| **Filmstrip hero** | phone/a0_filmstrip_0s/8s, font130_filmstrip; small/a0_filmstrip_0s; tablet/a0_filmstrip_0s | **REDESIGN** | The cycle-1 clipping is fixed: 20dp start padding, the active thumbnail has a white outline and 12dp radius, and reduced motion passes. Remaining problems: X7 on phone (Sekiro has no title, and "SEKIRO" painted in the art sits under the CTA). X9 on small. `small/a0_filmstrip_0s.png` strip slot 2 is an empty dark box between thumbnails 1 and 3 (design-taste "remove empty slots"). | X7, X9. Thumbnails whose image fails: show a backdrop-tint placeholder with the 12sp title, or skip the item. |
| **Poster split details** | phone/tm_series_poster_split, tm_movie_poster_split, cs_poster_split, cs_poster_split_2; small/tm_series_poster_split; tablet/tm_series_poster_split | **ACCEPT** | X3 is fixed (`2008–2013 · TV-MA · IMDb 9.0` / `Drama · Crime`). X4 is fixed: the status-bar scrim over the scrolled poster is in `cs_poster_split_2`. The actions are labelled. Non-blocking: on tablet the single column runs about 1500px wide. Cap body text at 640dp (impeccable adapt "restructure, don't stretch"). Classic tablet has the same layout, so this is not a regression. | — |
| **Immersive sheet details** | phone/tm_series_immersive_sheet, cs_immersive_sheet_2; small/tm_series_immersive_sheet; tablet/tm_series_immersive_sheet | **ACCEPT** | The cycle-1 formula works: on phone and at 360dp, the hero, chevron, Play and the labelled action row all fit in the first viewport above the gesture bar. Non-blocking: in `cs_immersive_sheet_2` the scrolled title "Takkar" fades to about 15% while still mid-screen. Start the fade only once the title reaches the top bar. | — |
| **Magazine details** | phone/tm_series_magazine, tm_movie_magazine; small/tm_series_magazine; tablet/tm_series_magazine (phone cs_magazine NOT EVIDENCED) | **REDESIGN** (tablet only) | Phone and small pass. The serif title is bottom-left over the darkened band, one fact row `2008–2013 · SERIES · IMDB 9.0`, the 24×2dp rule, and no hard edge. On tablet the title block floats at about 50% of the height with about 700px of bare art above a 1500px-wide Play (impeccable adapt). | At ≥600dp: anchor the title block 24dp above Play, cap Play at 360dp and the actions at 480dp, start-aligned with the title. |
| **Cinematic details** (previously untested) | phone/tm_series_cinematic, tm_movie_cinematic, cs_cinematic; small/tm_series_cinematic; tablet/tm_series_cinematic | **ACCEPT** (inherited) | This is upstream `CinematicDetailHeader`, offered as a Studio choice. It renders as upstream: the network badge (AMC), the text title, "2008 - 2013" and outlined chips. The tablet single column is inherited. Do not restyle it in Mew. | — |
| **Classic details** (kept provisional ACCEPT) | phone/tm_series_classic, cs_classic, cs_classic_2 | **ACCEPT** | Unchanged from upstream. | — |
| **Colour field → Poster split** (migration) | tablet+phone/mig_details; log_a11y PREFS | **ACCEPT** | Stored `color_field` renders Poster split (`mig_details`) and is written back as `poster_split` (PREFS after_studio). | — |
| **Classic card** (previously untested) | phone/card_classic; Home rows in phone/row_*; pair_default_* | **ACCEPT** | The Default rows still show poster plus raw title, as in `studio_designs/cards_Classic`. | — |
| **Art only card** (kept provisional ACCEPT) | phone/card_art_only (+uidump) | **ACCEPT** | `contentDescription` is the sanitised title (log_cards: "Avengers: Doomsday", "King"…). | — |
| **Meta line card** (cycle-1 rejected) | phone/card_meta_line, card_meta_line_end; small/card_meta_line | **REDESIGN** | Still no second line on any card. The code builds `year · IMDb` from `mewMetaTokens`, but the row items carry neither, so the style looks like Classic with the title sanitiser. The pill clearance is fixed: the last row clears the pill in `card_meta_line_end`. | Fill the tokens for row items: use the enrichment cache that heroes already use, or parse the year from the release name. If neither is available, fall back to the type (`Series`). Prove it with a shot where at least 3 cards show `2026 · IMDb 6.5`. |
| **Backdrop title card** (cycle-1 rejected) | none in the 75e79eaa4 matrix | **NOT EVIDENCED** | No `card_backdrop_title` shot on any device. | Shoot phone, small and tablet. |
| **Caption overlay card** (previously untested) | phone/card_caption_overlay; small, tablet same | **REMOVE** → Art only | Every visible caption repeats the poster's own painted title ("King" over "KING", "Avengers: Doomsday" over the AVENGERS logo), which is X5 on every card. The accepted Art-only card already carries the title as `contentDescription`. Rule: critique-rubric minimal choices, design-taste "no duplicate content". | `CaptionOverlay` (and `Ambient`, which maps to it) → `ArtOnly` in `MewCardStyle.canonical()`, plus a migration test. |
| **Rows: Spotlight first, Two-row grid, Wall** | phone+small+tablet/row_spotlight_first*, row_two_row_grid*, row_wall*, row_wall_last* | **ACCEPT** | Each is visibly distinct. The last row clears the pill (`row_wall_last`). The tablet layout reflows to more columns rather than stretching. | — |
| **Rows: Centre peek** | phone/row_centre_peek, row_centre_peek_end; tablet/row_centre_peek_end | **REDESIGN** | At rest it looks the same as Classic and Expand-on-tap: the first poster is start-aligned and nothing is centred (compare `row_expand_on_tap_end`). | Snap the focused card to the centre: contentPadding = (width − cardWidth)/2, with the focused card at 1.0 scale and neighbours at 0.92 and 70% alpha. Use the spatial-default spring 0.9/700. If that's not worth it, REMOVE → Classic. |
| **Rows: Expand on tap** | phone/row_expand_on_tap* | **NOT EVIDENCED** | There is no tapped or expanded frame, so the rest state alone does not show the style. | Shoot the frame before the tap, the expanded frame, and one with animator 0. |
| **Rows: Top 10** | phone/row_top10, row_top10_end, row_top10_wall; small/tablet row_top10_end | **NOT EVIDENCED** (possible regression) | No rank numerals on any device, not even on "CineTmdb · Top Rated TV Shows". On ec5b577f5 the numerals rendered on the Home row. | Shoot a ranked row, then check that `RANKED_HINTS` still matches when the style is Top 10. |
| **Rows: headers and Home status bar** | phone/row_centre_peek_end, row_top10_end, row_two_row_grid_end | **REDESIGN** (minor, cross-cutting) | 1. Headers ellipsize at about 45% of the width ("CineTmdb · Top …") with free space before "See all". On tablet the full text fits. 2. With a Mew row style active, posters scroll under the clock with no scrim (X4). 3. The icon-only home-source circle covers poster art and titles (X6). | 1. Header width = row width − See-all width − 16dp, with 1 line. 2. Apply the X4 scrim to Home whenever a Mew hero or row style is active. 3. Hide the floating chip when the hero's header-lane chip exists, or on scroll-down, and show it again on scroll-up. |
| **Nav: Expanding label** (kept provisional ACCEPT) | phone/nav_expanding_{home,search,library}_a0; small and tablet nav_expanding_home_a0 | **ACCEPT** | One labelled selected segment moves across the tabs with animator 0. Consistent on phone, small and tablet. | — |
| **Nav: Split search** | phone/nav_split_search; small/nav_split_search; tablet/nav_split_search | **REDESIGN** | Labels were added, but they are clipped: "Librarv" (the descender is cut) and "SportsHuk" with the S clipped on both sides. Profile has no label. This is the same defect that got Minimal underline removed. Rules: mobile-android-design 4 and impeccable android "content never clipped". | Label 11sp Medium with a 16sp line height. Each item is ≥64dp wide and ≥48dp tall with no clip on the label. Use "Sports" as the short label. Add "Profile" under the avatar. |
| **Minimal underline → Expanding label** (migration) | phone/mig_home; log_a11y PREFS | **ACCEPT** | Stored `minimal_underline` renders Expanding label (`mig_home`, labelled Home segment). | — |
| **Feature card → 3D carousel** (migration) | phone+tablet/mig_home; persist_home_restart; log_a11y PREFS | **ACCEPT** | Stored `split_spotlight` renders and is saved as `peek_carousel` (migrationLevel 2). It survives force-stop on phone and tablet. On small, persist is not evidenced (not_found). | — |
| **Studio hub** | phone/hub_1..3, hub_end, mig_hub; small/hub_1; tablet/hub_1 | **ACCEPT** | The preview is cropped to the hero. It names the changed areas ("2 areas changed · Home hero · Details look"). "Mark all seen" matches the header weight, with one "New" chip and no dot. ≥48dp "Home hero ›". Tablet uses the two-pane settings layout, so it is recomposed. | — |
| **Studio style tiles** | phone/studio_hero_0, studio_hero_pick1, studio_details_0, s1, s2 | **ACCEPT** | Tiles are ≥140dp with the name underneath. Previews match the real pages for Poster split and Immersive sheet. The Magazine tile uses the poster where the page uses the backdrop, but it has the same structure. Non-blocking: the nav pill covers the "Style default / Short / Tall" chips at rest. Add bottom padding = pill height + 16dp + nav inset. | — |
| **Compare-with-Default** | phone/studio_hero_cmp_held vs studio_hero_cmp_released (md5 b8c24cdd vs d7305490), studio_hero_cmp_split_on/off, studio_details_cmp_split_on | **ACCEPT** | Held shows the Default with a "Default" badge. The held frame catches the crossfade with Cinematic still fading out (compose-animations: both trees visible during the overlap). Released restores Cinematic. The split view labels "Default | Yours". | — |
| **Motion, reduced motion** (Cinematic kept) | a0_filmstrip_0s/8s, a0_peek_carousel_0s/8s on all devices; card_to_details_* | **ACCEPT** (hero reduced motion); card→details **NOT EVIDENCED** | The image diff between 0s and 8s is only the status-bar clock on all 6 pairs. The card→details frames never leave Home. | Fix the harness tap (start the tap after the drag settles), then shoot frames t1–t3 and done. |
| **130% font** | font130_* | **NOT JUDGEABLE** | X10: the app pins fontScale to 1. | Owner decision, then re-run. |

## Cycle-3 list (only these go back to studio_engineer)

- **REDESIGN:**
  - Cinematic hero (X7, X8, dots gap).
  - Filmstrip hero (X7, X9, empty slot).
  - Default hero parity (data: X8, status and language, year range, seasons line).
  - Magazine details (tablet only).
  - Meta line card.
  - Centre peek row.
  - Row headers and Home scrim and floating chip.
  - Split search nav.
- **REMOVE:** Caption overlay card → Art only.
- **Shots only (NOT EVIDENCED):** Backdrop title card, Expand on tap, Top 10 (possible regression), card→details transition, phone `cs_magazine`, tablet `cs_*` and `hero_editorial`, small `cs_poster_split_2` and `persist_pick`.
- **Owner decision:** X10 font scale pin in `Theme.kt`, and the Showcase tablet truncation (check against 1.1.0).
- **ACCEPT:** Default hero phone and tablet, legacy benchmarks, 3D carousel, Poster split, Immersive sheet, Cinematic details, Classic details, Classic card, Art only card, Spotlight first, Two-row grid, Wall, Expanding label, all three migrations, Studio hub, style tiles, Compare-with-Default, and hero reduced motion.
