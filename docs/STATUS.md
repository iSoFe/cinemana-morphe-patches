# STATUS - read together with docs/HANDOFF.md (section UPDATE v4)

Updated by Claude at the end of every stage. The user's tablet tests are the only proof that something works.
Repo version at this update: 1.24.1 plus stages 13 and 14.

## Details page (tablet landscape)
- WORKS (user screenshots): TMDb hero image; horizontal episode row (5 episodes + "عرض الكل") with real
  episode pictures.
- Known problems, deferred: hero crop and fade, slow hero loading.
- Debug code is still there: DebugLog.java and DEBUG=true in DetailsHero, EpisodesRow, EpisodeStills.

## Next stages
1. Hero content: TMDb logo title, info line, chips, description, buttons in the home banner style.
   Proposed to the user, waiting for his go.
2. Seasons and episodes heading (new design to be discussed), then cast and similar titles.
3. Cleanup: debug panel and DEBUG flags, TMDb attribution.
4. Later: card details on home, other tablet pages, bottom navigation capsule, patch settings screen, themes.

## Home banner
- Built and seen by the user. Not reported: final look with 20dp side fades, portrait, rating/year/genre line.

## Not confirmed on the tablet yet (ask the user)
- hold-to-speed, lock redesign, speed panel, bottom row arrangement, quality popup
- player settings panel (last version), top bar collapse on the home page
- label rename to "تخطي المشاهد الجريئة" (check SHORT_AR[4] in PlayerSettingsMenu.java)

## Stage 10: hero content column - built, NOT confirmed
- DetailsContent.java, called from DetailsHero.onBind (tablet landscape): inside video_info_top_actions, one column:
  TMDb logo (Arabic, else English, else title text), rating/year/season, category chips, description (3 lines),
  white play pill + round watch-later + round download. Original views hidden or moved; views counter hidden.
- To check: logo, the three buttons and their states, text updates after changing episode, scrolling, portrait unchanged.

## Stage 11: details buttons order - built, NOT confirmed
- Stage 10 seen by the user: logo title works, the three buttons work.
- Order chosen by him (right to left). Row 1: play, favourite heart, watch later, download.
  Row 2: likes|dislikes capsule (like first), then trailer. Age rating and scissors hidden. Full story, no tap.

## Open items noted by the user (later)
- Home banner "شاهد الآن" button does nothing (broke with the redesign: it forwards to a detached view). Fix.
- Main download button should download the whole series in order (heavy, near the end).
- He keeps his own list of other button and design problems.
- Rule: every redesigned button must keep the app's original function and state.

## Stage 12 (debug): details buttons report - built, NOT confirmed
- Buttons (heart, watch later, download, likes, trailer) disappeared in 1.24.0 (screenshot of the user).
  No single cause found by reading the code. DetailsContent.report() now prints in the debug panel, 2.5 s after the
  page is built: for each moved view its visibility (V/I/G), size and parent, plus the children of both button rows.
- Next: read the panel from a screenshot, then fix the real cause. Remove the report code with the other debug code.

## Stage 13: details buttons - built, NOT confirmed
- Debug panel v6 (user screenshot) showed: the details build ran twice; the second run found no add/download/likes/
  dislikes/trailer under the page root, so the first DetailsContent column (which holds the app's moved views) had been
  detached from the page. The heart was not found even in the first build (heart=false).
- Fix: the column is also kept on the page root (setTag COLUMN_KEY); when apply() finds no column in the host it puts the
  same one back instead of building a new empty one.
- Debug v7 prints: "apply: root/host/column found|none", "column: put back|built", "column detached by: <frames>" and, if the
  heart is missing, "heart kids: <children of the collapsing bar>".
- To check on the tablet: are heart, watch later, download, likes, trailer back? If not, send the v7 panel screenshot.

## Stage 14: details buttons rebuilt in isolated pieces - built, NOT confirmed
- Debug v7 (user screenshot, stage 13): build() of DetailsContent threw before reaching the "build:" log, so the column
  was attached with only logo/info/chips/description; the app's own buttons never moved (add/likes/trailer were still in
  their original parents, the download arrow floated in the hero). Version 1.23.0 had no such problem.
- Cause of the exception: not proven (heart / second row code added in 1.24.0 is the suspect).
- Now: the column is attached to the host FIRST; play, heart, watch later, download, likes, dislikes and trailer are each
  added in their own try/catch. A failing piece prints "FAIL <piece>: <exception> @<where>" in the debug panel (v8) and
  the others still show. detach() also ends a running view transition. Heart not found -> prints what the collapsing bar holds.
- Layout the user asked for: row 1 = play, heart, watch later, download; row 2 = likes|dislikes capsule, then trailer;
  age rating, scissors icon and likes_dislikes box hidden.
- To check: all buttons visible and working; if any is missing, send the panel screenshot (look for FAIL lines).
