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
