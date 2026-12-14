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
