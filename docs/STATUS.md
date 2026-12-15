# STATUS - read together with docs/HANDOFF.md (section UPDATE v4)

Updated by Claude at the end of every stage. The user's tablet tests are the only proof that something works.
Repo version at this update: 1.22.3.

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
