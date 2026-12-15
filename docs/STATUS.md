# STATUS - read together with docs/HANDOFF.md

Updated by Claude at the end of every stage. The user's tablet tests are the only proof that something works.

## Home banner (current work)
- Full width, 74% of screen height in landscape, fades into the page, title/details/description, white watch button, centered small dots.
- One banner per swipe (PagerSnapHelper). Side fades reduced from 40dp to 20dp: built, NOT confirmed.
- Not reported yet: portrait look, swipe feel, rating/year/genre line.

## Not confirmed on the tablet yet (ask the user)
- hold-to-speed, lock redesign, speed panel, bottom row arrangement, quality popup
- player settings panel (last version), top bar collapse on the home page
- label rename to "تخطي المشاهد الجريئة" (check SHORT_AR[4] in PlayerSettingsMenu.java)

## Next
- banner fine tuning from screenshots, then card details, other tablet pages,
  bottom navigation capsule, patch settings screen, themes/colors

## Details page redesign (tablet landscape only) - see TMDb plan in chat
- Stage 1 built, NOT confirmed: DetailsHero.java + DetailsHeroPatch.kt (hook: kl1.i, hero height 52% of screen, TMDb backdrop w1280 fades over the poster, cache in prefs + cache dir, fallback = poster).
- To check on the tablet: image appears, fade, hero height, page without internet, series vs movie, back and reopen.
- Later: TMDb attribution (last step), episode images, page layout, cast, themes.

## Stage 2 (episodes row) - built, NOT confirmed
- Hero image patch (stage 1) gave no visible change on the tablet; parked with default=false until the episodes test says whether the hook approach works on the details page.
- EpisodesRow.java + EpisodesRowPatch.kt: hook uj1.i (binding of fragment_internal_season), horizontal LinearLayoutManager, each episode item rebuilt as a 270x152 card (views moved into it). Tablet landscape only. DEBUG toasts inside (EpisodesRow.DEBUG).
- Toasts to expect on opening a series: hook reached / horizontal OK / first card built.

## Stage 2c - NOT confirmed
- Episodes hook confirmed working (toast "hook reached"). Horizontal layout failed because R8 removed LinearLayoutManager(Context,int,boolean); now uses LinearLayoutManager(int,boolean).

## Stage 3 + hero back - NOT confirmed
- Episodes row confirmed working on the tablet (horizontal cards, 5 visible).
- New EpisodeStills.java: each card gets its own TMDb picture (show id from IMDb id, one request per season, cached); EpisodesRow adds a picture layer per card and calls EpisodeStills.attach.
- Hero image patch (DetailsHero) switched back on (default=true); DEBUG toasts added to it too.
- Toasts: "DetailsHero: hook reached / tablet landscape, imdb=.. / image shown"; "EpisodeStills: .. S1E1 / image shown". Remove (DEBUG=false) once confirmed.

## Debug panel (temporary)
- Toasts queued up and only the first was seen, so all debug messages now go to DebugLog.java: a small black panel at the top-left of the screen listing the last steps (tap to hide). Remove with the DEBUG flags once the details page work is confirmed.
- Stage 3 result so far: only "DetailsHero: hook reached" was seen; hero and episode pictures unchanged.

## Hero image: finding the video (NOT confirmed)
- Panel showed: hero hook ok, tablet landscape ok, but imdb=null. The details binding keeps the video in its view model (jl1.h0 -> u15, getter v() returns VideoModel); DetailsHero now reads it through that getter.
- Episode pictures confirmed working: "EpisodeStills: tt0944947 S1E1" then "image shown".

## Hero and episode pictures: look fixes (NOT confirmed)
- Hero: 60% of screen height, picture scaled to the width and cropped from the top, fade into colorPrimaryDark over its lower 60%. (The app's own fade lives inside the poster view and was hidden by the new picture; the page content also overlaps the hero by 140dp.)
- Episode pictures were logged as shown but invisible: the poster has elevation 8dp, so the new picture layer now has elevation 9dp.
