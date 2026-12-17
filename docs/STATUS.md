# STATUS - read together with docs/HANDOFF.md (section UPDATE v4)

Updated by Claude at the end of every stage. The user's tablet tests are the only proof that something works.
Repo version at this update: 1.24.7 plus stage 19 (CI sets the next number).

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

## Stage 12: details column made fail-safe - built, NOT confirmed
- After stage 11 the heart, watch later, download and likes were gone from the page (only the play pill showed).
  Likely cause (not proven): the first build failed half way after taking the app's views out of their place.
- Now the column is added first, each part is moved in its own try/catch, and any error is written on the debug
  panel as "DetailsContent <part>: <error>". If the user still sees parts missing, read those lines first.
- Open a title again after installing (views taken by the old code are only restored by re-opening the page).

## Stage 13: heart and trailer could not be moved - built, NOT confirmed
- Debug panel after stage 12: heart and trailer failed with "already has a parent"; likes, download and watch later moved fine.
  Probable cause: those two views had an animation or layout transition, so removeView left them attached.
- detach() now stops animations and layout transitions first, then removes; if a view is still attached it throws
  with the parent's class name (read it on the debug panel).
- Open item: the "الأقسام" (categories) page showed a long message the user could not capture. Ask him to record
  the screen or take a screenshot at once, or read it out; check first whether it is the app's own error.

## Stage 14: login diagnostics (temporary) - built, NOT confirmed
- Login with Google spins for ever, also in the original 5.3.3 (user-tested; the patched app signed in fine earlier
  the same day, so it is not the patches or the signature). Happens on and off for years, also with new accounts;
  the Cinemana website login works. The app does not run with a VPN on (probably an IP check).
- How the app signs in (found in the APK): the Google account picker, then GoogleLogin.handleGoogleSigninResult
  POSTs to https://www.googleapis.com/oauth2/v4/token with the server auth code and a client id and secret taken
  from the Shabakaty server (ClientInformation). onResponse never checks the reply: an error reply gives an empty
  access token; onFailure calls onGoogleLoginFail. Nothing shows a message.
- LoginDebug.java + LoginDebugPatch.kt (default on, REMOVE later): toasts and panel lines "login 1: account chosen",
  "login 2: Google replied Response{protocol=..., code=...}" or "login 2: request failed <exception>".
- Reading: no "login 1" = the picker never returns; code=200 = Google accepted, look at the Shabakaty step next;
  code=400/401 = Google rejected the client id/secret or the code; "failed" = network.

## Stage 15: login diagnostics, second half - built, NOT confirmed
- Stage 14 result (user): "login 1: account chosen" and "login 2: Google replied code=200", then the circle
  spins for ever. So Google's token step is fine; the hang is in the Shabakaty part.
- Chain in the APK: UserNetworkManager.loginUsingGoogle -> getIdentityTokensUsingGoogle (account.shabakaty.com)
  -> onResponseLogin -> fetchUserInfoByToken (cinemana.shabakaty.com/api/info/userInfo) -> onResponseUserInfo.
  Errors: onErrorLogin calls loginResult(false), onErrorUserInfo similar.
- New messages: "login 3: Shabakaty token reply ..." / "login 3: ... error ...", "login 4: user info reply ..." / "error ...".
- Reading: nothing after login 2 = the token request hangs (no reply, no error); login 3 ok and no login 4 =
  the user info request hangs; an error line names the exception (timeout, HTTP code).

## Stage 16: login diagnostics, third part - built, NOT confirmed
- Stage 15 result (user): login 1 ok, login 2 Google code=200, login 3 Shabakaty token reply code=200
  (https://account.shabakaty.com/core/connect/g...). The line was cut in his copy, so login 4 is unknown.
- Theory: the token reply is 200 but its body cannot become a TokenResponse (null or missing fields), so
  onResponseLogin throws inside the Rx chain and the error is swallowed (RxJava "UndeliverableException"
  handler), which leaves the spinner on for ever.
- New messages: "login 3: ... body present / BODY EMPTY" and "login 3b: asking for user info, access token length N
  / NO ACCESS TOKEN". If 3b never shows, onResponseLogin threw before fetchUserInfoByToken.

## Stage 17: login diagnostics, copyable log + lost errors - built, NOT confirmed
- Stage 16 result (user): login 1, login 2 (code=200), login 3 (code=200, "body present"); no "login 3b" seen
  (he cannot copy the messages fast enough, so it may have been missed) and the spinner never stops.
- LoginDebug now keeps a log and copies the WHOLE log to the clipboard after every message: the user only
  has to paste it into the chat.
- New: hook on kv4 (RxJava UndeliverableException constructor, p1 = the lost error): "rx lost error: <exception> |
  <3 stack frames>". If onResponseLogin throws, this should name the exception and the line.
- Note: RxJava treats NullPointerException, IllegalState etc. as "bugs" and sends them to the thread's uncaught
  handler instead; if nothing shows here, look there next.

## Handoff to a new chat (15 December 2026)
- HANDOFF.md has a new section "UPDATE v5" at the top. Latest build steps: stage 11 (button order), 12 (fail-safe),
  13 (detach fix), 14-17 (login diagnostics). The user is testing stage 13 and 17 and will send the results.

## Stage 18: login, what happens after "login 4" - built, NOT confirmed
- Stage 17 result (user): login 1, 2 (Google 200), 3 (token reply 200, body present), 3b (access token length 1489),
  4 (user info reply 200); then nothing, no "rx lost error", circle spins for ever.
- APK reading: onResponseUserInfo -> UserManagement.saveAccountToDevice (returns NULL when getToken() is null, and
  then onResponseUserInfo silently returns) -> Completable that saves name, id, email, token ... on the device ->
  on completion loginResult(true) -> updateState(LOGGED_IN) -> UserManagement$loginResult$1.run tells the screen.
  The error consumer UserManagement$loginResult$2.accept(Throwable) is an EMPTY method (errors vanish).
- New messages: login 5 (saving, with "TOKEN IS NULL" or "token present" and only lengths of name/sub/email),
  5b (save failed), 6 (saved), 7 (loginResult(bool)), 7b (login state save failed), 8 (screen told), and
  "rx error: ..." for everything that passes through RxJavaPlugins.onError (xv3.b).
- Reading: 4 then nothing = saveAccountToDevice not reached; 5 with TOKEN IS NULL = the silent return;
  5 then 5b/rx error = the exception names the cause; 5 then 6 then 7, no 8 = login state save hangs or failed.

## Login problem: SOLVED (15 December 2026)
- Cause: a CLONE of the original Cinemana was installed next to the patched app. The clone owned the Android account type
  com.shabakaty, so Android refused the patched app: SecurityException "cannot explicitly add accounts of type com.shabakaty"
  (seen in the stage 18 log at step 5b). The app's Rx chain swallows that error, so the circle spun for ever.
- The user deleted the clone and sign-in worked at once. Not the patches, not the signature. GmsCore support stays.
- If a clone is installed again for comparing, sign-in will fail again while it is there.

## Stage 19: details rows, watch-later icon, flash fix, LoginDebug removed - built, NOT confirmed
- LoginDebug.java and LoginDebugPatch.kt are deleted (the stage 14-18 notes above are history). PATCHES.md, README.md and
  patches-list.json are regenerated by the release, they are not edited by hand.
- DetailsContent: both button rows are in one block of 440dp. Row 1: play pill (takes the free width), heart, watch later,
  download. Row 2: three capsules of 44dp: likes|dislikes, trailer (full label "مشاهدة الإعلان"), subscribe. The subscribe
  view moved here from the episodes heading and keeps its text, bell and state. If the app hides it (movies), the others share.
- Watch later: the app's view sits inside a circle and is centred by the circle (the plus was drawn at the top edge).
- Flash after like/dislike: a pre-draw listener hides the old views again before the frame is drawn.
- To check: old views flash after like/dislike, the plus (and the tick) centred, the three capsules fit and line up with row 1,
  subscribe text and colour for subscribed/not subscribed, a movie page (no subscribe), debug panel lines "DetailsContent ...".
- The "rx error NoSuchElementException r15.accept" lines come from the app's own details view model; LoginDebug only showed them.

## Stage 20: flash of old views, trailer label - built, NOT confirmed
- Stage 19 result (user screenshot): the old views still flash after like, dislike, watch later and download.
  The screenshot shows the app's ORIGINAL views: season/episode text in the middle of the screen, the old short story
  and the age-rating border over the episodes heading. So hiding them with GONE (the stage 19 guard) is not enough.
- DetailsContent.hideOldViews: each old view is now also 1x1 px, margins 0, alpha 0 (besides GONE). The constraints stay,
  so the views below do not move. The pre-draw guard is registered on the window observer taken when the column
  attaches (before: root.getViewTreeObserver(), which can be another observer after a re-attach).
- Trailer capsule: the word "مشاهدة" is cut, only "الإعلان" stays (TextWatcher, because the app sets the text again).
- To check: no flash after like, dislike, +, heart, download; nothing below moved; trailer label.
- If it still flashes: ask for a screen recording and log "DetailsContent ghost <name>" lines on the debug panel.

## Stage 21: subscribe slot - built, NOT confirmed
- User report: on tapping subscribe the button vanishes, the trailer capsule grows into its place, and a moment later
  subscribe comes back red (subscribed). Cause (from the code, not proven on the tablet): the row shares its width by
  weight, so when the app hides the view during the request the others take the space.
- DetailsContent.addSubscribe: the subscribe view sits in a FrameLayout slot (weight 1). The slot opens when the view is
  first VISIBLE and then stays, so nothing jumps. A movie (subscribe never shown) keeps the slot closed and the other
  capsules share the width. Column.keepSubscribeSlot runs in the pre-draw guard and in refresh().
- To check: tap subscribe and unsubscribe, the trailer capsule must not move; the subscribe slot may be empty for a moment
  while the app waits for the server; a movie page has no empty slot.

## Stage 22: backdrop behind the whole page - built, NOT confirmed
- Stages 20 and 21 confirmed by the user (flash gone, trailer label, subscribe slot).
- User's design wish: the cinematic picture starts at the top of the page and ends where it naturally ends (no fixed
  boundary, nothing cut), a soft fade at its bottom, and a dark side on the right so texts and buttons stay clear.
- How the old hero worked: the app's top bar (AppBarLayout) is set to 60% of the screen; the TMDb picture is scaled to the
  width and cropped to that height (about a third of it is lost), then a fade covers the lower 60% of the bar, so the picture
  is only clear in the top ~24% of the screen. The content is in a NestedScrollView with ScrollingViewBehavior and
  behavior_overlapTop=140dp, so its position follows the bar height: a taller bar would push the content off the screen.
- New: DetailsBackdrop.java. A layer (picture + side dark + bottom fade) is added at index 0 of video_info_root, behind the bar and
  the content. Height = width * picture ratio (16:9 gives about 90% of the screen), capped at the screen height. Bar height
  (60%) and content position are unchanged. The layer follows the content: translationY = appbar.getTop() - paddingTop - scrollY.
  The app's poster and its fade overlay are faded out once the picture is shown and held at alpha 0 by a pre-draw guard; the app bar
  background, elevation and state animator are cleared. A title without a TMDb picture keeps the app's poster.
- DetailsHero: pageColor() and load() are package-private now, and apply() calls DetailsBackdrop.apply() right after sizeHero().
  If it returns false the older overlay code runs. The older code stays for that fallback.
- Not tested: compiled only against small stubs here (no Android SDK). Debug panel lines start with "DetailsBackdrop".
- To check: picture from the top edge to a soft bottom, dark right side behind the texts and buttons, content did not move, scrolling moves
  the picture with the content, the collapsed top bar, a title without a TMDb picture, rotating to portrait (must stay the app's design).
- Next idea after this (user wants to compare): the picture fixed in place while the content scrolls over it.

## Stage 23: backdrop follows the content - built, NOT confirmed
- User report on stage 22: scrolling up, the picture leaves first while the title column and buttons stay; then a cut and stop;
  then both move together. His wish: picture and information rise at the same time from the first touch.
- Cause (from the code, not seen on the tablet): the layer was moved by appbar.getTop() - scrollY, but the content is positioned by
  AppBarLayout$ScrollingViewBehavior (bar bottom minus an overlap of 140dp that shrinks while the bar collapses; the collapsing bar
  also has the app's own scrollInterpolator). During the bar's collapse the picture and the content moved at different speeds.
- DetailsBackdrop.follow(): the layer now moves by the real position change of the page content
  (scroll view top + its child top - scrollY), measured against the position at rest. The old rule is the fallback until the rest
  position is known. One debug line "DetailsBackdrop follow: content moved X px, the old bar rule gave Y px" shows the difference once.
- To check: scroll up slowly and fast, scroll down again, the picture and the title column move together from the first touch,
  no cut, release and fling, another title, rotating to portrait (unchanged).
- If it still lags: the content itself is what waits, and then the top bar's collapse (scroll flags) is the thing to change.

## Stage 24: no top bars on the details page, one-to-one collapse, rest baseline - built, NOT confirmed
- Stage 23 result (user): the debug line said "content moved 207 px, old bar rule 0 px". That was measured at page open: the rest
  position had been captured BEFORE the top area was resized to 60%, so the picture was pushed 207 px down (black strip on top) and
  came back later. Now the baseline follows the content while the page is at rest (scrollY 0, top area open) and freezes when scrolling starts.
- The cut/stop when scrolling up a little: the collapsing top area has layout_scrollInterpolator = pathInterpolator(1,1,0.7,1)
  (res/anim video_info_poster_interpolator): it jumps almost to the end and then stalls while the finger keeps consuming scroll.
  With the area enlarged to 60% the stall is long. DetailsBars removes the interpolator (type search: a field of type Interpolator in the
  collapsing toolbar's layout params), so the area collapses one to one.
- Bars (user asked): two different bars exist. (1) The page's own video_info_toolbar (colorPrimary, alpha 0 -> solid while collapsing):
  hidden (GONE), held by a pre-draw guard. (2) The section bar main_app_bar (title and back arrow) belongs to the section root layouts
  (Home, Search, Categories, Profile: layout main_toolbar included in fragment_*_root), NOT to the details page. It is hidden only while
  a details page shows and restored when the page is left; if it was already hidden (Home patch) it is left alone.
  Tablet landscape only. Back arrow is gone with it: the system back gesture still works.
- To check: open a title from Home, from Search and from Categories (bars, then back: the section bar must return), no black strip at the top
  when the page opens, scroll up a little and down again (no stall), the picture moves with the title column.

## Stage 25: no top area on the details page, outside bars hidden - built, NOT confirmed
- User test of 1.25.2 (4 screenshots, opened from Search): scrolling up, a dark colour band grows from the middle of the page
  (its lower edge was at y=418, then y=270 in the screenshots), at the end the colour goes away but a strip stays at the top and
  everything that scrolls under it is cut at its lower edge (the logo was cut). The title + back arrow bar is still showing, so the
  bar that stage 24 tried to hide is not the one he sees. The user is fine with removing that bar completely.
- Cause (from the code and the screenshots, not seen on the tablet): the collapsing top area (video_info_appbar, 60% high) paints its
  content scrim while it shrinks, then stays pinned as a strip; the scroll view (ScrollingViewBehavior) is laid out BELOW it, so it cuts the content.
- DetailsFrame.apply (new): the scroll view's behaviour is set to null (found by what the field holds: a value whose class name ends with
  ScrollingViewBehavior), nested scrolling is off (the top area can no longer eat scroll distance), the scroll view gets a top padding
  = 60% of the screen height - 140dp (exactly where its top used to be) with clipToPadding=false, the top area is GONE (held by the pre-draw
  guard). If the behaviour field is not found nothing is changed and the old code path stays. Debug panel: "DetailsFrame: ...".
- DetailsBars rewritten: besides the page's own toolbar, every Toolbar / AppBarLayout of the window that is not the page (matched by class name
  ending in Toolbar or AppBarLayout, outermost one) is made INVISIBLE (not GONE, so the layout does not move) while a details page shows,
  re-checked every 15 frames, restored when the last details page is left. A shared counter handles page A -> page B. Debug panel line:
  "DetailsBars: bars hidden while this page shows: <class#id>" (shows which bar it was).
- DetailsBackdrop.follow(): when the page is flat the picture moves by -scrollY only (one to one). The older rules stay as the fallback.
- Compiled only against small stubs here (no Android SDK).
- To check: scroll up slowly: no dark band, nothing cut, picture and text rise together; the title/back arrow bar is gone (system back works);
  scroll to the end (episodes, cast), back to the top; leave the page: the section bar must come back; open another title from a
  similar-titles row; Home, Search, Categories, Profile as the starting point.
- If the bar is still showing: the panel line tells which bars were found; if there is no such line, the bar is not a Toolbar/AppBarLayout.

## Stage 26: hide the floating title and back arrow by position - built, NOT confirmed
- Stage 25 result (user): the page is "very nice and tidy", the colour band and the cut are gone. One thing left: the title and the back arrow
  float at the top and stay above everything (above the episodes) wherever he scrolls. He first asked to pin them (visible only at the top
  of the page), then said: if that is not possible, remove them. Removing was chosen.
- Why stage 25 did not hide them (not known for sure): the class based sweep (Toolbar / AppBarLayout, outside the page) is in place but the
  title and arrow still show, so they are not hidden by it. The details layout itself has no such view (only video_info_toolbar, alpha 0, hidden);
  the bar of the section (layout main_toolbar: AppBarLayout main_app_bar > Toolbar main_nav_toolbar, scrollFlags) is drawn after the page
  container, which is why it floats above the content.
- DetailsBars.Watcher.sweepTop (new): besides the class sweep, any visible TextView / ImageView outside the page, not inside a list (RecyclerView,
  ListView, ViewPager), at most 72dp high, that overlaps the top 100dp of the page (screen position of the page root) is made INVISIBLE, held by
  the pre-draw guard and swept again every 15 frames, restored when the last details page is left (shared HIDDEN list).
- Debug panel line (once): "DetailsBars: bars hidden while this page shows: <class#id(text)>". It names what was hidden, so if something else
  disappears or the title is still there, that line tells which view it is.
- Pinning (title visible only at the top of the page) was not built: if wanted, the same views could be moved by -scrollY like the picture.
- To check: open a title from Search, Home, Categories: no title, no arrow, at the top and while scrolling; leave the page: the section bar and
  everything else comes back; open another title from the similar row; system back gesture works.

## Stage 27: find the floating title and back arrow - built, NOT confirmed
- Stage 26 result (user, debug panel pasted): the title and the back arrow still float over the details page (they neither
  disappear nor stay pinned at the top). The panel showed DetailsHero, DetailsFrame, DetailsBars (one to one), EpisodesRow
  lines but NO "DetailsBars: bars hidden ..." line, so the class sweep and the position sweep found nothing (or the line was
  cleared when he tapped the panel to hide it; loggedBars was static, once per process).
- Page opened from a title without an IMDb link: "DetailsHero: tablet landscape, imdb=null kind=2".
- New: DetailsBars.dumpTop (once per page, after 25 frames): "TOP <view> y= h= alpha= in <parents>" for every TextView/ImageView
  that draws in the top 180dp of the screen, inside the page too. "bars hidden" is now reported once per page.
- DebugLog: keeps 80 lines, shows the last 14, long press on the panel copies all lines to the clipboard, tap hides.
- Next: read the TOP lines, find which view is the title / back arrow (class, id, parents) and hide or pin that exact view.

## Stage 28: hide the section bar by its id - built, NOT confirmed
- Stage 27 dump (user, opened from a title without IMDb link): two views draw over the details page:
  AppCompatTextView (the title) and an obfuscated image button class "ja" (the back arrow), both y=24..88dp, both in
  Toolbar#main_nav_toolbar < AppBarLayout#main_app_bar < CoordinatorLayout < FragmentContainerView#fragment_container
  < ConstraintLayout < ContentFrameLayout#content < FitWindowsLinearLayout#action_bar_root.
- The class based sweep (stages 25/26) had not hidden them although they are a Toolbar inside an AppBarLayout; the reason is
  not known (it logged nothing). Now DetailsBars.Watcher.sweepNamed finds every view with id main_app_bar in the window
  (not an ancestor of the page) and makes it INVISIBLE (the layout keeps its place), held by the pre-draw guard, restored
  when the last details page is left. Debug panel line: "DetailsBars: bars hidden while this page shows: AppBarLayout#main_app_bar".
- To check: no title and no arrow on the details page (top, scrolled, after scrolling back), the section bar is back after
  leaving the page (Search, Categories, Home, Profile), another title from a similar row, rotating to portrait.
- If an empty band is left at the top of the page, the bar's space has to be removed too (GONE would move the layout).

## Stage 30: episode cards - built, NOT confirmed
- Decisions (user, 16 December): the series name is removed from every card; "الحلقة N" (the app's episode title view) is the main
  text, big and bold, in the row with the download button (unchanged); the duration under it, clearer; the red play button is removed
  (tapping the card plays the episode: the card's own click listener runs the same action as the button, found in the binding x52);
  the row keeps the card size (card 5 is reached by scrolling); swipe between seasons is turned off on tablet landscape so the
  swipe belongs to the episodes (ViewPager2 video_info_seasons_view_pager.setUserInputEnabled(false); the season chips still switch).
- "عرض الكل" (the old vertical list) is left alone for now, by decision.
- Names in the item layout (swapped by meaning): video_info_episode_number = series name (12sp), video_info_episode_title = "الحلقة N".
- The red play button is the FIRST of the two unnamed picture overlays of the item (binding_4); the second is the "watched" mark.
- To check: cards show big "الحلقة N" + duration + download, no series name, no red button; tap plays the episode; the watched mark still
  shows on watched episodes; swipe on the row scrolls to card 5 and further; no season change by swiping; chips change season; debug
  panel line "EpisodesRow: season swipe off".

## Stage 31: tap on the picture plays again, episode title smaller - built, NOT confirmed
- User test of stage 30: the "الحلقة N" title is far too big (wanted 10 to 20% smaller); tapping the picture does nothing.
- Cause of the dead picture (my mistake in stage 30): I left out the app's play overlay (binding_4) believing the card's own click
  played the episode. Decoded from the item binding x52 (listeners): binding_4 (first unnamed SimpleDraweeView, fills the picture,
  elevation 12dp) -> lm0 id 2 -> c41.y0(video) = PLAY; the item root and binding_5 (second overlay) -> lm0 id 3 -> pk.a(video, poster)
  = open the episode's page. So: picture = play, text area below = the episode's page (likes etc.), which is what he wants.
- Now binding_4 stays in the card with alpha 0 (the red icon is hidden, the view still takes the tap). The text area needs no change:
  it is not clickable itself, so the tap reaches the item root. Title 20sp -> 17sp (15% smaller).
- To check: tap the picture of an unwatched and of a watched episode (plays); tap "الحلقة N" / the duration (opens the episode's page,
  likes visible); the download button still works; a watched episode: if the picture tap opens the page instead of playing, the second
  overlay (binding_5, id 3 = open page) is covering it: then it has to be made non-clickable.

## Stage 32: selection frame outside the picture, duration next to the title - built, NOT confirmed
- Stage 31 confirmed by the user: tap on the picture plays, tap on the info below opens the episode's data (what he wanted).
- The white frame he saw is the app's own "selected episode" view (video_info_episode_poster_selected_border, a white CardView, visible
  only for the selected episode). In stage 30 it was inside the rounded, clipped picture card, so the corners were cut and square.
- User wishes: the frame outside the picture, a real rounded frame around it, still white; the duration on the title's line
  ("الحلقة 3 • س و9 د"), any nicer idea welcome.
- Now: card = frame box (270x152dp) > [border view with its background replaced by a white rounded shape, radius picture+3dp, elevation 0]
  + [picture card inset by the ring, 3dp, picture corner radius 10dp]. The border view is still the app's own view, so the app's
  visibility logic keeps deciding which episode is framed. Row = title (max 150dp) + duration (13sp, grey, with a small dot drawn as its
  start compound drawable: it vanishes with the text) + spacer + download button; the separate duration line is gone, so the cards are shorter.
- To check: select an episode (open its data, come back): the white ring surrounds the picture with round corners, other cards show none;
  the picture is 6dp narrower and 6dp lower than the card; "الحلقة 3 • 1س 9د" on one line; long numbers do not push the download button out;
  tap on the picture still plays, tap on the line opens the data; episodes without duration show no dot.

## Stage 33: cast and related titles — implemented, NOT built or confirmed
- User chose the horizontal design after seeing the UI models. Tablet landscape only.
- New default patch DetailsSectionsPatch and extension DetailsSections. The actors recycler uses its existing adapter
  with a horizontal LinearLayoutManager: 7.5 actor cards across the available width, circular square portraits and a
  two-line name. "الكادر والطاقم" becomes "طاقم التمثيل", the redundant "الممثلين" label is hidden.
- APK evidence: res/Z0.xml uses a vertical GridLayoutManager with spanCount=4, and res/HT.xml / AH.xml use a fixed 64dp
  image height and a stretched width. t52.i reads ob4.v (staffImgThumb); StaffsInfoMapperImpl maps ob4.u to staffImg
  and ob4.w to staffImgMediumThumb. Choose the original URL, then medium, then existing thumbnail if absent.
  No added network API; original Fresco pipeline. FocusCrop at (0.5,0.32) reduces top-of-head cropping.
  Replace the chair placeholder with the app's profile drawable; don't replace actual images.
- Director and writer: original labels and flexboxes moved into two equally weighted columns on a single row.
  The comments button's constraint follows the new row; original staff profile links untouched; an empty column collapses.
- Related: original b35 binding and adapter, horizontal scroll; poster width matches HomeLayout's 5.5 cards
  (same screen-width formula, 16dp combined margin, original rounded poster/rating/title/year/category).
  fo3.a applies take(limit) to supplied lists: bypass that limit only for the details' related recycler and only when
  the supplied list exceeds it and horizontal setup succeeds. All supplied titles scroll in one row, no new data requests.
  The app's original "عرض الكل" button moves into the heading, original action unchanged; its own visibility remains.
- To check: scroll both rows; photos (face clear, no neck-only crop, placeholder); open an actor profile; credits with
  one/multiple/missing staff; tap related title and View All, navigate back; film/no cast; portrait unchanged.
  Debug messages start with DetailsSections. Full Gradle build unavailable here (distribution download blocked);
  only local source/script checks. CI + tablet test are required.

## Stage 33 build fix
- GitHub Actions failed at compileReleaseJavaWithJavac because LayoutTransition.cancel() is unavailable in the Android SDK.
  Removed that call and used the proven DetailsContent.detach() pattern (disable the layout transition; clear animations;
  cancel the view property animation; endViewTransition before and after removal). No design changes.
- CI must build again; tablet test remains unconfirmed.

## Stage 34: shared TMDb identity and progressive artwork — implemented, not tablet-confirmed
- Scope: tablet landscape details/episodes; Stage 33 cast and related sections unchanged.
- A single TmdbImages resolver uses the series identity on the page, not each selected episode's IMDb ID.
  Resolve IMDb series/movie matches or the parent show_id of an IMDb episode. If not found, search by exact
  normalized English/Arabic title and year (reject ambiguous matches). No hard-coded per-title mapping.
- Reuse the same canonical TMDb ID for backdrop and Arabic/English logo (one details request with appended images),
  and season stills (one request per season); coalesce concurrent requests, separate hero/logo workers from episode workers,
  cache successful mappings/data and bounded local image disk/memory cache. New cache namespace ignores Stage 32 misses;
  no week-long negative lookup cache. Failures leave the app image/text visible; subsequent bindings can retry artwork.
- Episode item binding x52.i verified in APK (29 registers) and uses a range invoke; catches reused cards as well as child
  attachment. Stale asynchronous callbacks are discarded by series/season/episode identity. Missing still uses the
  series backdrop when available, then the existing original card image. No click changes.
- Stable 96dp title area shows text immediately and swaps to logo in place. A muted image placeholder sits in the hero
  and episode cards only; no waiting for network before the page appears. Fixed 16:9 hero area and one initial pre-draw
  guard reduce flicker. Original poster URL is fallback on hero lookup/download failure.
- Offline fixture tests passed for stable identity, episode show_id mapping, exact title/year matching, ambiguity rejection
  and in-flight deduplication. Java resolver/card code checked against local API stubs (not a real Android compilation).
  CI and actual tablet/network tests still needed. Test Oops! I'm in Jail, Beauty and Mr. Romantic (episode 1 -> 2 -> 3),
  scroll/recycle cards, missing images, Arabic and English logos, a film and a second title, offline and cached revisit.
  New diagnostic lines start with TMDb34.

## After Stage 34: user feedback and agreed roadmap (not implemented)
- Tablet report: cast appears prematurely in the middle of the details page and shifts down after data arrives;
  image placeholders alone did not prevent the layout jump. The full expanding description is a suspected contributor,
  not yet a confirmed root cause. Next: stabilize the initial hero/actions/episodes/sections geometry.
- Proposed UX: default story to two readable lines, with a subtle fade toward the next line only when more text exists.
  Tap the story to expand/collapse; short stories have no fade or expansion affordance. Reserve the collapsed layout
  while the story arrives; only deliberate expansion may push the lower sections down. Preserve normal scrolling and
  existing actions. Verify delayed binding, episode changes, film/series navigation and both tablet orientations as applicable.
- Future separate stage, explicitly deferred until UI issues are resolved and user approves: Cloudflare Workers + KV
  for shared TMDb identity/metadata/artwork URL caching; fetch images directly from TMDb's image CDN. Keep the API
  credential server-side, use TTLs/revalidation, avoid persistently caching errors, and verify free-plan quotas and API terms
  before implementation. Do not mirror binary images into KV. Aim to remove the patch's persistent local artwork cache
  at that stage (small bounded in-memory cache remains an option). Never change or clear Cinemana's original app cache.

## Stage 35: stable information layout and expandable story
- Same tablet-landscape scope as Stage 34. No cache or TMDb request changes.
- APK evidence: kl1.i (offset 1856) sets jl1.N's ViewGroup visibility; jl1.N is the original
  hero/actions host. Stage 34 also returned before building the layout when media was absent.
  Stage 35 builds the UI on the first posted binding or pre-draw, without waiting for TMDb or
  an IMDb ID. The host is kept visible by the existing pre-draw guard; action buttons reserve
  their area while the model is unknown. The backdrop layer reserves its existing size even
  before identity is known. Metadata and category rows retain their collapsed allocation.
- CollapsibleStory measures the full wrapped text but reserves a constant 2.65-line slot.
  Two lines readable; the available part of line three fades using an alpha mask (not a solid
  dark rectangle over the hero). Tap to expand/collapse only for an overflowing story.
  Short/empty stories reserve the same height without a fade or tap affordance.
  Same-title rebinds retain expansion; a new title resets it.
- Known TV title: reserve the native episodes heading, 48dp season tab row and 266dp season
  page (existing 152dp card plus text/actions/margins and native View All or header room).
  Font-scale adjustments; movie restores native heights. A GONE season slot becomes
  INVISIBLE until the original binding shows it; no adapter or click replacement. While the
  title type is unknown, the lower sections are temporarily concealed (up to 1.4 seconds,
  fail open). Truly absent sections and later data availability may still affect lower rows.
- Verify with cold page load, cached revisit, short/long/empty plots, rapid episode/title
  change, tap-expand/tap-collapse, films vs series, native View All and cast/related scrolling.
  Full Android CI and tablet visual tests still required.
- Cloudflare Workers + KV deferred until explicitly approved; original Cinemana cache untouched.
- Local stub-based Java behavior tests passed for empty/short/two-line/overflow stories,
  fade only when collapsed, expansion/collapse, same-text rebind and reset, TV slot
  reservation/native visibility, movie restoration and unknown-title timeout. This is not
  Android rendering verification. Full Gradle build attempt was blocked downloading the distribution.

## Stage 36: native scroll routing and movie duration
- User confirmed Stage 35 works well on the tablet; artwork/logo fetching remains slow. Reported
  intermittent vertical scroll interruption, sometimes in one direction, cured by lifting the finger
  and starting a fresh gesture. Seen on more than one device/context. This is a suspected touch
  routing issue, not a proven crash; no relevant DebugLog line was reported.
- APK/source evidence: EpisodesRow installed a custom View.OnTouchListener that called
  requestDisallowInterceptTouchEvent(true) on DOWN, before knowing the gesture direction, toggled
  it during MOVE and did not release on UP/CANCEL. RecyclerView's own onInterceptTouchEvent /
  onTouchEvent already perform native touch arbitration. Remove the custom interception logic,
  disable nested scrolling on the horizontal episode RecyclerView (cast/related already did so)
  and on the internal season-pager RecyclerView when ViewPager2 user swipe is disabled. Keep all
  original episode taps, native horizontal flings and season-chip actions. No global touch hooks.
- DetailsFrame now remembers flattened scroll views individually via weak keys, so leaving one
  details page for another and returning does not lose that page's flattened state.
- Movie information now displays its actual runtime, compact hours/minutes (e.g. 1h 42m or
  1س 42د), never the native season-zero text. APK n15.i reads VideoModel.duration and delegates
  to gm4.d, whose duration arithmetic divides by 3600/60; the source value is seconds.
  Only TV shows show the original season/episode label (including real season-zero specials).
  Omit missing/invalid/zero movie durations instead of inventing a value. No new API requests.
- Local Java metadata tests passed: Arabic/English durations, invalid/missing values, movie vs TV,
  unknown identity. Actual touch performance still needs tablet/phone hardware verification.
- Test: vertical gestures starting from episode cards, cast, related, description, buttons and
  background, both directions, rapid alternating/fling gestures, horizontal rows and selection,
  navigating to another title and back. Film duration vs known runtime, series season/episode text.
- Deferred: the one-button season dropdown with episode-information selection/resume behavior
  (design discussed, requires native watching-history inspection); external Cloudflare Workers + KV
  cache still deferred. No cache or artwork changes in Stage 36.

## Stage 37: season dropdown, episode-information selection, votes and story
- Scope stays tablet landscape. Reuse the native episodes heading as a single 42dp rounded
  season button, 10dp top gap; remove the standalone Episodes label, collapse the native
  TabLayout to zero height without removing it or its pager mediator. Popup is scrollable,
  theme-relative, with checked selected season. Native season ViewPager2/card adapters remain.
- Confirmed on APK: l15.i (22 registers) reads k15.O LiveData -> tj.b (all episode models,
  distinct season strings) and k15.P -> current VideoModel. sz3.h creates season index+1.
  Patch the existing hero patch with a range-invoke hook at l15.i entry; refresh after original
  binding. Also capture jl1.g0 on the parent details binding. Unrepresentable season numbering
  (e.g. special season 0 or gaps) falls back to original native tabs instead of selecting a wrong page.
- Native q25.s is watched, q25.x is videoProgress (ms, confirmed VideoModel.p), available on the
  episode models when the original app has loaded history. Highest numbered reached episode:
  incomplete -> itself; complete -> next available episode; completed final -> final;
  no history -> first available episode. No extra requests, local history or playback changes.
  This is progression order, not watch timestamp order (no timestamp exposed here).
- Stage 37 attempted to use d15.l2(VideoModel) for episode information. This was incorrect:
  both the same-episode branch and the different-episode observer invoke o2 (play).
  See Stage 38 below for the corrected native name/duration information route.
  Automatic entry resume remains deferred.
- Votes <=10,000 stay exact, larger values retain existing K/M formatting. Story reserves a
  full three-line slot; 1–3 actual wrapped lines are readable without fade/tap. Four or more
  fade line three and toggle full text on tap. Original cache and artwork requests untouched.
- Local test fixtures passed (stub-based, NOT Android UI): native-like two-season binding/pager,
  partial history, finished->next, first episode, current-ID guard only (the different-ID fixture was incorrect; see Stage 38), movie restore, story 1/2/3 vs 4 lines and expand/collapse, vote threshold.
  Check real CI and tablet: single/multi-season, multi-digit season, rapid reselect, same episode
  must never launch player/quality dialog, status refresh, popup placement, scrolling, movies,
  short/long plots and exact 10,000. External cache remains deferred.


## Stage 38: season information only and scroll gesture arbitration
- User reported Stage 37 selected seasons launched the player, and the earlier intermittent
  vertical touch interruption returned. Confirmed in APK: x52 play route -> c32.y0 -> d15.l2
  calls o2 immediately for the same ID, or via d15$c.onChanged for a different ID.
  The native card text/root uses x52.d branch 3 -> pk.a -> c32.a(VideoModel,View).
  This sets the selected model, calls u15.q(false) to refresh information and notifies
  the adapter. Its z05 observer dismisses the native progress dialog, never invokes o2.
- Find the attached native season fragment through its episodes recycler and jl3.b, verify
  its parent is the current d15, then invoke c32.a; retain pager and resume policy.
  If no attached fragment is ready, switch the pager and retry up to six times (75 ms),
  cancelling on a new selection, navigation away, or changed live episode ID. No play fallback.
- Touch: verified that native RecyclerView intercepts DOWN while settling and can lock
  all ancestors prior to gesture direction being known. Add scoped NestedScrollView hooks
  only for flattened details views: observe direction, release/deny premature or vertical
  lock requests, keep true horizontal locks, stop a touched details row's settling fling
  on DOWN using verified package-private setScrollState(0). No global behavior change,
  no new child touch listener, no design/cache changes. The observed APK mechanism is
  plausible, but the user's intermittent touch issue is not proven resolved on hardware.
- Tests: Java fixture now accurately treats *both* d15.l2 branches as playback; verifies
  native info dispatch, consecutive selection, same ID, first, resume, completed->next,
  delayed attached fragment, and zero play calls. Touch fixtures cover settling,
  undecided/vertical/horizontal direction, next gesture and unrelated root. Stage 37
  vote/story regression fixtures retained. Gradle distribution unavailable in this environment;
  CI and actual tablet must verify app build and touch. Test vertical swipes in both directions,
  particularly directly after a horizontal fling in episodes/cast/related, and compare
  title/time vs poster clicks and switching seasons. Debug traces start Details38 / Season38.
- External cache and automatic entry resume still deferred.


## Stage 39: edge stretch and hidden header touch isolation
- User confirmed Stage 38 season switching is resolved. Remaining touch issue is more
  reproducible after scrolling to the final related titles area: a gesture toward the top
  can fail until reversing direction within the same gesture. Do not change season selection.
- The supported APK's NestedScrollView uses EdgeEffect.onPull/onAbsorb (legacy API),
  without modern stretch-distance handling. Its h() clears both edges in NEVER mode.
  In the flattened details scroll only, turn overscroll off and clear already-created
  native edge effects. Normal scroll range, fling and horizontal rows remain unchanged.
- Decompiled CoordinatorLayout.getTopSortedChildren/performIntercept: the native code
  enumerates all children including GONE ones; a hidden app bar still has its default
  HeaderBehavior and can intercept using stale bounds. Detach it fully, plus use the
  native CoordinatorLayout$f.b(Behavior) setter for the scroll behavior instead of a
  raw field write. Verify behaviorResolved remains true even when the field is already
  null, so the default does not get reattached. The existing hidden header and padding
  remain unchanged visually. Repeat the isolation on any details rebind.
- Both mechanisms exist in the APK; which caused the reported physical gesture fault
  remains unconfirmed. Fixture tests cover native setter/detach, resolved flags,
  edge mode/clear, rebind, and isolation from other screens, plus Stage 38 tests.
  Real Android CI and tablet testing still required. Specifically scroll down to the
  related section, stop, then try to scroll back up without first pushing further down;
  repeat on blank space and on poster cards. If it still fails, capture whether it
  occurs only over a row or also over non-row space. No artwork, cache or design edits.


## Stage 40: transparent status bar and banner actions
- Stage 39 user reports no touch interruption so far; no additional details-scroll or
  season changes. User requested status bar transparency across the entire app, a fix
  for the home banner Watch Now, and a rounded + button for the same watch-later list
  already available on the details page.
- Default Transparent status bar patch hooks CinemanaApplication.onCreate (24 registers;
  range invoke), registering activity lifecycle callbacks. Status color is transparent,
  no status contrast scrim on API 29+, and status/nav visibility and icon appearance
  are retained. Regular Cinemana windows extend layout behind the status bar while
  reserving a safe top content inset; the redesigned tablet home and landscape details
  display their artwork behind it instead. Native player/splash immersive modes and
  external SDK activity layout flags stay unchanged; their status color is transparent
  when the system bar is shown. Check settings/login/search/category screens and both
  orientations for top overlap, and player for unchanged fullscreen behavior.
- APK-confirmed watch route: m52.d(2,View) -> SliderView.g -> fu1$d.g -> vt1.P; fu1$d
  passes the supplied view's parent and vt1.P looks up VideoThumb there, then navigates
  with LAUNCH_PLAYER_ARG=true. The old redesign forwarded a detached button, whose
  parent was null. Use the attached overlay directly under the item root (not the new
  action-row button) and the current native binding/model. No custom player launch.
- Rounded translucent 48dp watch-later button next to Watch Now (tablet redesigned
  banner, portrait and landscape). Uses native vt1.c2 -> tu1.i (ox4 use cases) and native
  UserManagement login check; if logged out, use vt1.q(login_message), no request.
  For a logged-in user, construct a short-lived native mj(current VideoModel) and lx4$c,
  set the desired status then use its b() request, exactly like n15.d, and the native
  xk.b subscription. Native status q25.w == "1" means added. Confirm state on native
  success, roll back on error; guard duplicate clicks using stable nb; clear pending if
  a lifecycle-disposed request never calls back. A new m52.i post-binding hook updates
  the current item's button even when a recycled banner has the same title. No new
  list, API, persistent cache, account changes, or login bypass.
- Stub Java tests: attached watch source, detached rejection, logged-out flow, add/remove,
  failure rollback, recycled model and callback; status transparency/flag preservation,
  immersive preservation, normal inset -> artwork -> normal; Stage 38/39 regression
  fixtures. Script tested against isolated Stage 39 clone. Full Android/Gradle build and
  device sign-in/list confirmation still needed. External cache remains deferred.

## Stage 41: View All episodes (model 4)
- Landscape tablets only (smallest width >=600dp). The native f91 external-season
  bottom sheet keeps its original dialog navigation and adapter (d41), with 2-column
  vertical GridLayoutManager, native season label restyled as rounded dropdown, back
  control, series name, compact 16:9 stills, title and duration stacked, original
  download view, selection ring, native watched overlay and progress bar.
- c32.k captures the unfiltered u15.v -> tj.b list before the existing native season
  filter. The snapshot is short-lived, matched by episode ID and not stored to disk.
  f91.onViewCreated captures it and posts UI setup after native adapter creation.
  The dropdown changes m91.j; lj1.i observes that LiveData and fo3.a updates the
  native adapter. Season selection in this dialog does not start playback or dismiss.
- Reuses native x52 binding views and click listeners, not synthesized play actions.
  f91.a sends jt3(1,model) and closes the sheet; b32.onChanged routes to c32.a
  (information). f91.y0 sends jt3(2,model); b32 routes to d15.l2 (playback).
  f91 download callbacks are unchanged. Information result synchronizes the existing
  season pager without invoking play. TMDb stills retain the existing bounded image
  resolver, with series context copied from the details view.
- No new touch interception, cache persistence, or changes to phones/portrait.
  External cache proposal remains deferred. No changes to the Stage 40 banner.
- Static APK verification: both external-season layout variants, GridLayoutManager
  constructor / RecyclerView.setLayoutManager and t0, native result and adapter callbacks
  checked. Java fixture compiled modified card, selector and sheet implementation;
  fixture passed two columns, season switching, original download listener identity,
  tablet portrait and phone guard. Installer dry-run applies and repeat run is idempotent.
  Real tablet APK build and interactive test remain required; Gradle download blocked
  in authoring environment.
- Tablet checks: open View All on several seasons; check both columns scroll, tap
  episode text/time (return to details with correct episode, no playback), tap picture
  (player), try download, change season without leaving dialog, then select an episode
  from that season; verify selection frame, watched/progress and native back. Compare
  phone and portrait with Stage 40. Capture AllEpisodes41 debug lines if a problem occurs.

## Stage 42: View All episode image layer fix
- User confirms Stage 41 opens correctly with two columns and eight seasons, but
  every card shows the native series poster instead of the TMDb still or backdrop.
- Verified original item_video_info_episode (res/St1.xml) in Cinemana 5.3.3:
  poster elevation 8dp, progress 10dp, play and watched overlays 12dp.
  Stage 41 set the TMDb image elevation to 0dp in the grid. Its image was therefore
  drawn underneath the native poster even if the resolver returned the correct bitmap.
- Restore 9dp to the TMDb ImageView for both layouts. The original poster remains
  beneath as the last fallback, and progress/play/watched views remain above.
  The existing resolver prioritizes the episode still, then the series backdrop.
  No new fetching, cache, touch handling, native callbacks or season/layout changes.
- Verified APK layer ordering and installer application/idempotence in an isolated
  Stage 41 clone. Device verification: open View All with images, then change season
  and scroll; confirm distinct stills and backdrop fallback, image tap playback,
  text information and original download. No device or full Android build here.

## Stage 43: TMDb identity resolver
- User log repeatedly showed "resolve Oops! I'm in Jail -> no unambiguous match".
  The Stage 42 layer fix is unrelated: the shared resolver could not identify the
  TV series. The native image fallback is not proof of a successful TMDb lookup.
- User supplied https://www.themoviedb.org/tv/301874; cross-checked the 2025 series
  against https://creditsrolled.com/shows/oops-im-in-jail (its TMDb/IMDb links
  identify tv/301874 and tt38628094). Exact media guard: TV, verified IMDb ID OR
  exact normalized English/original title and 2025. This bypasses old identity
  entries, not the actual TMDb season, still, logo or backdrop requests.
- Generic resolver still tries IMDb first and validates exact title/year;
  searches custom localized titles and punctuation-free variants (max six
  searches); after exact match fails, checks official alternative_titles for
  at most four year-compatible candidates; rejects ambiguous matches. No
  popularity-only guessing. Normalizes accents and typographic punctuation.
- A bounded memory-only negative cache suppresses repeat failed lookups for
  120s (15s on incomplete/network failures). Still loader skips a second
  resolve on a failed identity. No new local image or persistent cache;
  existing still/backdrop/clear logo workflow unchanged.
- Tests: Java fixture compiled actual resolver and tested exact/curly title,
  IMDb, wrong year/type rejection, accent aliases, unrelated alias rejection,
  query fallback, direct resolution; installer applies and repeats cleanly.
  Live TMDb API and device not available in authoring environment; test actual
  stills on the tablet. Expected debug: verified TV identity -> 301874 once.

## Stage 44: generic TMDb identity resolution (no per-title overrides)
- User clarified the previously reported TV title was only an example. Removed
  its entire manual title/IMDb/TMDb mapping and diagnostic. No hardcoded title or
  media ID in the active resolver.
- General algorithm: native IMDb references first (/find also maps an episode
  IMDb ID to its series), then exact normalized title with movie/TV-specific year
  filter, then bounded localized/punctuation-free title queries. When necessary,
  use official alternative_titles AND translations, not popularity. Reject
  ambiguous or incomplete weak matches. For a distinctive unique verified title
  allow a one-year release discrepancy; later TV seasons can use the actual
  series air-date span and season count instead of treating the selected
  episode's year as the first-air year.
- Page and item models merge only when their series/title identity agrees, retain
  at most two native IMDb IDs and six title aliases, and use the native series
  ID as a cache namespace, never as a TMDb ID. Versioned identity keys force a
  fresh automatic lookup once; the existing image and response caches, size and
  expiry policies remain unchanged. Failed lookup throttling is memory-only.
- Tested the actual resolver against deterministic mock TMDb responses: TV
  episode IMDb -> show, movie, punctuation variant, localized translation,
  nearby year, duplicate title rejection, multi-season year, invalid span,
  no-match. Fixture IDs deliberately arbitrary; no live API or tablet test.
  Installer tested twice on isolated Stage 43 clone. Device test multiple
  films and series; verify the generic diagnostic includes [IMDb], [title/year
  filter], or other matching method and correct artwork.

## Stage 45: landscape tablet season download
- Replaces only the upper TV download control with a centered rounded RTL
  picker (two columns, all selected initially, select/deselect all, common
  quality and download selected). Movie/portrait and per-episode controls
  stay native; the redesigned single-episode quality sheet is deferred.
- Reads real episode models for the selected season; sorts by actual episode
  number and de-duplicates IDs. Fetches each episode's native metadata/qualities
  using an isolated native view model; calls the existing native quality
  callback and permission/download flow. No new network endpoints or media cache.
- Exact quality or highest available lower resolution; never a higher tier.
  If no acceptable quality is available, skip and report it in the final count.
- Native download status is checked before and after fetching each episode and polled
  until COMPLETED. Existing active downloads are observed instead of duplicated;
  existing completed episodes are skipped. A native error/pause/unknown state
  stops the remaining batch. The current transfer is not cancelled on stop.
- Keep the details page attached while the queue runs; leaving it stops pending
  transfers while the current native download continues. No persistent queue.
- Tested policy rules, compiled the Java implementation against Android API stubs,
  and tested installer repeat on an isolated Stage 44 clone.
  Real device transfer, UI and patched APK build still need verification.

## Stage 46: season download hotfix
- Stage 45 device log reported NoSuchMethodException before any download.
  A never-downloaded episode normally yields a null DAO result; the original
  reflective resolver rejected all null arguments, including ResultKt's
  throwOnFailure(Object). Accept null for reference parameters and treat a
  null status record as successful absence, for both immediate and resumed
  coroutine returns. Keep the strict native COMPLETED gate.
- Preserve the original 48dp circular hero action; render a crisp centered
  arrow and full-circle tap target without the extra nested background.
  Restore the native control for non-tablet-TV views.
- Move the quality selector beside the main download action in the footer.
  Bulk selection skips per-item footer recomputation and jumps native checkbox
  drawables to their final state. No layout animation on selection.
- Debug output now identifies preparation/native start/completion and names
  the failing reflective method when available, without dumping URLs or IDs.
- Tested the actual batch class using mock native API classes and Android
  stubs: immediate and suspended null results, metadata/quality, 1080->720,
  no next transfer until native COMPLETED, and the original quality hook
  ignored outside the batch. Installer applies/repeats on Stage 45.
  Native device downloads and real Android rendering remain unverified.

## Stage 47: season download background metadata
- Stage 46 device log confirmed a null record now reaches hydration, but native
  metadata fetching threw NetworkOnMainThreadException. Move native view model
  creation, metadata source, qualities source, native combine and Rx subscribe
  to a dedicated background worker. Do not change StrictMode or network APIs.
- Capture native repository references on the main thread; post success/error
  back to the main handler before modifying the batch, querying the next state,
  or invoking the original native quality/download callback.
- One cancellable request per episode. Timeout/stop invalidates callbacks,
  interrupts the worker when still pending and disposes late subscriptions.
  Native COMPLETED remains the only signal that advances an active transfer.
- Tested actual batch code with Android/native stubs rejecting repository and
  subscription calls on the test UI thread. Three sequential downloads, lower
  quality selection, main-thread native callback, timeout and late disposal
  passed. Installer applies and repeats on an isolated Stage 46 checkout.
  Actual device transfer and patched APK build are still untested.

### Stage 47 build follow-up
- GitHub Actions release log failed while resolving the settings/plugin
  classpath, before Java compilation: Kotlin stdlib, Guava and other Maven
  dependencies were searched only in Gradle Plugin Portal and Google Maven.
- Added Maven Central to pluginManagement.repositories. No dependency version,
  app feature or download behavior changes. Installer tested against Stage 47;
  rerun the GitHub release to verify remote dependency resolution.

## Stage 48: use the original episode download handler
- Stage 47 logs showed a synthetic native quality callback returned but the
  original Downloads list stayed empty. Device reports also confirmed a fixed
  quality menu excluded genuine 240p and 2160p choices.
- Replace the synthetic isolated VideoModel/IdleDownloadScope path with
  the exact original episode button handler d15.n2(VideoModel,DownloadButton).
  For a different selected episode this lets the real native u15 details
  pipeline finish, and d15 initializes the genuine scope/button callbacks.
  Match the native quality picker by expected episode ID and fragment, then
  select the closest permitted quality via the original callback after those
  initializers complete. Ordinary single downloads are not intercepted.
- Quality menu uses the first selected episode's real native transcode list
  (the hydrated current model or authenticated q15.a request on a worker).
  No hardcoded tiers. Selection refreshes when the first selected episode
  changes; each subsequent episode uses its own actual native quality list
  and exact-or-lower fallback.
- Wait for native DAO record before saying the episode is downloading; if no
  record appears in 30 seconds, report a start failure instead of pretending
  a transfer is in progress. Poll completion even when the user views Downloads.
  If the details page is detached when the next episode is due, retain the
  batch and pause new starts until the matching page is rebound/reopened.
  Native existing transfer continues. This is not a persistent background
  service; killing the app loses the remaining in-memory batch.
- Mock native API test: asynchronous actual handler, callback after scope
  initialization, absent record, completion gate, pause/resume, real six
  resolutions. Compiled against Android stubs; device and real APK build
  still required. Stage 47 build follow-up is the tested baseline.

## Stage 49: concurrent season downloads and progress
- Keep Stage 48's proven native episode handler and real quality lookup;
  only one native preparation/quality callback may be in flight at a time.
  Launch up to three selected episode transfers, with at least 3000 ms
  between native starts. Wait for native registration before the next start.
  Refill a freed slot without waiting for the other two to finish.
- Track independent native DAO records. The APK's DownloadItem.toString
  confirms fields t = progressBytes, y = sizeBytes, z = status.
  Show real per-episode bytes/percentage (unknown size stays unknown),
  completed count, and mean of per-episode percentages. No fake progress.
- Centered compact progress dialog opens immediately, can hide/reopen during
  the batch, and stays visible on completion. Waiting, countdown, native
  pending/retry, completed, cancellation and error states are distinct.
  Stop remaining cancels waiting jobs, not already preparing/native transfers.
- Preserve the selection layout, reserve fixed footer space and cap only the
  scrollable episode list. Add anchored rounded quality popup.
- Detached details page pauses new native starts; registered transfers
  continue and the queue resumes on return. No background service or
  changes to the original downloader. Future settings for quality, delay
  and concurrency remain deferred.
- Tested via native/Android stubs with virtual clock, exact 3 s spacing,
  three occupied slots, real byte fields, aggregate, hide/reopen, detached
  resume, stopping remaining, and completion. Device rendering and actual
  concurrent transfer remain to be verified.

## Stage 50: start gap on file progress and native pause/resume
- First episode invokes the Stage 48 native handler immediately. Start the
  configurable-in-future 5000 ms gap only after observing actual downloaded
  bytes (or new bytes after a resume), not the quality callback. Three batch
  transfer slots remain; registration/preparation is serialized.
- Device screenshots showed a transient DB ERROR while native download
  continued. Read FileDownloadList / FileDownloadServiceProxy running state
  and byte counters for the same native task ID. Continue polling on ERROR,
  WARN, UNKNOWN and DB polling errors. A sustained non-running error becomes
  retryable, not terminal. Confirm completion only from native COMPLETED.
- Row pause/resume and batch pause/resume buttons use the original
  ey0.d(int) pause and ey0.i(int) retry/resume on the existing pw0.r task ID.
  APK disassembly verifies native PauseDownloadBR uses that manager; ey0.i
  rejects running tasks and recreates the transfer with the original saved
  URL/path/task ID. Resolve the injected manager as in PauseDownloadBR, with
  vy0.a fallback. No clearing or deletion of downloaded files.
- Pause waiting jobs locally; a preparing/registration job pauses after the
  native ID appears. Resume waits for a free slot. Native pause confirmation
  is observed before claiming paused. Keep the progress dialog and original
  download list. Device testing still needed for native service behavior and
  tablet rendering; navigation restriction from Stage 49 remains.
- Virtual-clock native/Android mock test checks immediate first request,
  no second launch before actual bytes + 5s, three slots, persistent stale
  error overridden by live engine, same-ID single/all pause/resume, and no
  duplicate native request. Installer verified on Stage 49.

## Stage 51: compact original single-episode quality menu
- Tablet landscape only: compact 104dp scrollable list anchored above the
  individual episode arrow (below if more room). Same actual qualities as the
  original chooser, including 240p/2160p when available. No confirm button.
- The original wx1.a quality callback starts the download on selection;
  outside dismissal invokes the original cancel callback. If the anchor is
  unavailable, replay the original chooser. Movies and portrait unchanged.
- SeasonDownload.autoQuality remains first, so Stage 50 queue, controls and
  original download records are unchanged.
- Local Java mock tests: actual options, deferred initialization, selection,
  cancellation, duplicate guard, original fallback, and Stage 50 regression.
  Full Android build and tablet testing still needed.

## Stage 52: shared compact movie and episode quality menu
- Reuse Stage 51's exact Menu class, dimensions, colors, labels, scrolling,
  selection and dismissal. For native movie kind 1 and the d15 details
  fragment, accept only video_info_download; position above its visible
  DetailsContent circle when attached, otherwise above the native button.
- APK evidence: d15.u uses j2, constructs d15$b with the original button
  and calls he0.p; the initializer attaches the button through
  DownloadActionsHandlerScope.n (field u). The same IdleDownloadScope
  chooser and original wx1.a(Quality) callback are used.
- No change to episode menu, movie/episode download engine, batch precedence,
  portrait/phone behavior or other quality controls. Original fallback if
  anchor/qualities unavailable. Logs now use DownloadQuality52.
- Mock tests passed: movie and episode identical menu dimensions, native
  quality identity and immediate callback, 4K, full-circle anchor, cancellation,
  non-target and portrait fallback, Stage 51 and Stage 50 regression.
  Android APK build and real tablet UI/download verification remain necessary.

## Stage 53: landscape tablet categories grid
- User approved exactly four cards per row, two full visible rows (eight
  cards), vertical scroll for the rest. No other category redesign.
- Native APK: CategoriesFragment bx.onViewCreated sets adapter ax on mi1.M.
  FragmentCategoriesBindingImpl ni1.i calls fo3.c(RecyclerView, Integer(2))
  with v0/v1. The shared adapter uses native GridLayoutManager.P1 (span
  count; field X). Only that specific binding call is adjusted by the patch.
- Native category item res/OR.xml has CardView match width/wrap height,
  8dp margins and SimpleDraweeView 1.6 aspect ratio constrained to all four
  sides, plus the original label/gradient/click foreground. Calculate the
  card height from half the measured recycler viewport minus native padding
  and item margins. Disable only the image aspect ratio and set image height
  to match constraints so it fills the resized card. Preserve existing
  images, Fresco scale and gradient, labels, ordering and native clicks.
- Keep the original adapter, manager and vertical scroll. Apply to visible
  and newly attached cards, reflow on viewport changes; restore native span,
  card size and image aspect on rotation to portrait. Phones unchanged.
- Stub Java tests passed for four spans, two rows including margins, native
  click, viewport resize, new/recycled cards, landscape->portrait->landscape
  and small-screen gating. APK call/field/method signatures checked directly.
  Full Gradle build attempted but wrapper download failed (network unreachable).
  GitHub Actions and actual tablet rendering/scrolling still need verification.

## Stage 54: integrated landscape tablet categories sidebar
- Supersedes the Stage 53 standalone category-card grid in landscape tablet
  mode; Stage 53 remains as the fail-safe native list if embedding fails.
  Phone/portrait UI and bottom navigation are unchanged.
- User's HTML design: right sidebar (24%), real category list, media type,
  sort direction, country/language and sort-by, with the selected category
  and native results on the left. Four portrait posters per row on wider
  panes, three on smaller panes. Preserve native poster aspect (~0.66);
  center/limit tile widths to show two rows when viewport height permits.
- Native category objects are taken directly from adapter ax/ej.a, never
  recreated or sourced from the demo. The real ox CategoryDetailsFragment
  is hosted in bx's child FragmentManager, using CATEGORY_ITEM_ARG and
  local replace (no second category navigation destination or back stack).
  A new native rx ViewModel is scoped to each category; country/language
  options are derived from NewCategoryItem.A through native rx.q, sort
  options from rx.o/p, and media tabs from the original TabLayout.
- Original native PowerSpinnerView objects and tab/pager are reused, with
  the native sorting direction adapter's c(index) callback for segments.
  If the direction segments cannot bind, the native spinner remains usable.
  The actual native ux work fragments, rk adapter, original clicks, long
  clicks, loading/error/retry, pagination and request path jx.a are retained.
  Only the embedded results RecyclerView gets the responsive span override.
- Verified against the 5.3.3 APK's DEX: bx/ox/ux lifecycle methods,
  ni1/pi1 bindings, manager q.I/T, BackStackRecord a.f (replace op=2),
  a.q (remove op=3), a.e (commitNow), ox argument and native binding fields,
  TabLayout.j, fo3.c and GridLayoutManager.P1. Native item_base_video
  (res/xg.xml and res/yG.xml) uses a portrait poster.
- Java mock compilation and simulated category selection, real category
  argument/filter isolation, direction callback, duplicate selection,
  4/3-column grid, portrait/landscape and phone fallback passed. Gradle
  wrapper download is blocked by network; full patch/Android APK build and
  real tablet verification are still required. Test different categories
  and filters, scrolling/pagination, a poster click, back navigation,
  rotation and fast switching on device.

### Stage 54 build follow-up
- GitHub Actions compileKotlin failed at CategoriesGridPatch.kt:37 because
  the nested TabLayout class descriptor had two backslashes before the dollar
  sign. Kotlin interpreted the dollar sign as interpolation of unresolved f.
- Corrected to the literal escaped dollar sign in the descriptor. No UI or
  native behavior changes. Local installer checks passed; CI build pending.

### Stage 54 runtime follow-up: correct fragment root and persistent crash reports
- User observed a crash about a second after entering categories in both
  orientations. DEX confirms that onViewCreated in bx overwrites p1 with
  mi1.M (RecyclerView) and in ox/ux overwrites p1 with a spinner/work list.
  Stage 54 erroneously passed that reused register as the root at method exit,
  allowing a custom child to be inserted directly into the native RecyclerView.
- Pass only the preserved fragment register p0, resolving Fragment.getView()
  inside the hook. Reject stale/wrong roots and do not insert layout in an
  ordinary portrait view. Preserve true landscape child restoration.
- CrashLog retains the previous uncaught exception handler and stores a bounded
  diagnostic stack trace in a private pending file. On next launch, exports
  to Download/Cinemana-Morphe/Cinemana-Morphe-crash-*.txt via MediaStore on
  Android 10+. Pending file is kept if export fails. Long-press debug overlay
  still copies the log and additionally exports Cinemana-Morphe-debug-*.txt.
  Logs contain limited recent extension events with basic URL/token redaction;
  no background upload or network access. Native/OS fatal crashes might not
  reach the Java exception handler.
- Mock tests: fragment root instead of recycled RecyclerView argument, portrait
  native root unchanged, native category/filter switching and responsive span,
  throwable persistence, chaining original handler, bounded/redacted events,
  MediaStore export on relaunch. Real crash trace and device test pending.

### Stage 55: integrated category browser stability and automatic process diagnostics
- Avoid Stage 53's hierarchy/resizing listeners on the original hidden category list.
  Preserve four-column native landscape fallback; leave phones/portrait untouched.
- The native shared AppBar was fighting the existing HomeLayout collapse hook.
  Suppress hj.f2 only for landscape bx and the embedded ox, collapse the bar once
  and restore its prior geometry on detach/portrait/fallback.
- Never force poster width to fit two rows; keep native aspect ratio and padding.
  Use 5 columns at >=720dp of actual content width, 4 at >=530dp, otherwise 3.
  Scroll normally rather than compressing cards.
- Keep the real adapters, category arguments, filters and country choices. Update
  only the selected sidebar row; redundant binding/layout callbacks no longer
  rebuild the category list. Hide stale results immediately, coalesce rapid
  taps for 80ms, and instantiate the actual category fragment once per choice.
- DEX: ViewPager2.d(I,Z) controls smooth switching; turn it off only for the
  marked pager and disable pager swipe. rx$a calls ox.L() which selects tab 1
  after a response: suppress that automatic selection in the embedded browser.
  Actual server-side wrong-type content still requires device logs to diagnose.
- Automatically capture real own-process logcat (including emitted exceptions
  and stack traces) plus extension events from application initialization.
  Update Download/Cinemana-Morphe/Cinemana-Morphe-live.txt every five seconds
  when changed, in place, using a saved MediaStore URI, with a private backup.
  Bound to 600 process lines, 100 extension lines; basic credential/URL redaction.
  No network upload. Device permissions may limit logcat; Java crash reports
  still export on next launch and include recent process lines.
- Java stub tests, installer and idempotency checks are local; actual Android
  rendering, server data and Gradle/APK CI are not verified here.

### Stage 56: floating bottom navigation and fixed categories viewport
- The pinned APK's activity_home (both resource variants) places the native
  home_bottom_nav below fragment_container, with the content bottom constrained
  to the navigation bar top. The categories root is separately inside a
  CoordinatorLayout whose NavHost uses AppBarLayout.ScrollingViewBehavior.
  This can offset the integrated page even when the old toolbar has zero height.
- On landscape tablets, style the actual BottomNavigationView as a centered
  56dp-high rounded, translucent capsule, up to 360dp wide, 10dp above the
  activity bottom. The width is capped at 48% of available width. No blur,
  added animation, fake buttons, changed menu, or modified native navigation.
  Restore the original width/height/background/tint/elevation on portrait;
  phones and system navigation are untouched.
- Only the integrated category browser may extend the activity's existing host
  to the bottom, because its sidebar lies outside the capsule and the work
  RecyclerViews receive a scroll-safe bottom inset (74dp, only while floating).
  Preserve original host constraints for other screens so no original actions
  become obscured. Detach the categories NavHost's old AppBar scrolling
  behavior while the browser is active; restore it on leave/fallback/rotation.
  The sidebar remains independently scrollable above its fixed native filters.
- One inexpensive global layout observer on the native activity parent checks
  orientation, visibility and actual width; mutate layout only when changed.
  No per-frame blur or animation. Existing Stage 55 process log is untouched.
- Local Java mock tests cover native capsule sizing, host constraints, scroll
  inset, portrait/landscape restoration, hidden category handling, old behavior
  restoration, and Stage 55 category selection. Actual Android UI/CI unverified.

### Stage 57: category performance, fixed headings and global floating navigation
- Stage 56 device process log confirms repeated skipped frames on the main thread.
  The pinned APK's embedded category work RecyclerView and its include both used
  wrap_content. Their existing top/bottom constraints now define a bounded height,
  preserving viewport recycling; disable nested scrolling and item animations only
  for the embedded grid. Record viewport dimensions and attached child count.
- Keep category and results headings independent of vertical scrolling. Limit the
  sidebar to nine visible category rows (fewer if available height requires it),
  preserving the actual native country, sorting and media filters.
- Align the real pager with the selected native tab (film index 0, TV index 1);
  use absolute pager geometry with RTL content. On marked embedded grids, reject
  explicit mismatched native VideoModel kinds while retaining unknown kinds and
  preserving native queries, pagination and click actions.
- The real landscape tablet bottom navigation capsule now floats across the
  native HomeActivity destinations. Extend content to the bottom; reserve a
  reversible safe scroll inset without painting a full-width navigation strip.
  Portrait and phone layouts keep their native bounds.
- Retain Stage 55 automatic live process logging. On-device frame rate, layout
  and server results must still be validated. Java mock tests and the installer
  are local checks, not a complete Kotlin/Gradle/APK build.

### Stage 58: native category scroll and pagination stabilization
- Stage 57's device log showed SplineOverScroller jank and the prior viewport
  diagnostic ran before real measurement. Log after positive layout dimensions
  and on major item-count changes instead, with recycled child and item counts.
- Verified pinned APK eo3.onScrolled checks the last visible item but ignores
  scroll direction and can fire on layout-only callbacks, including on the
  adjacent ViewPager page. Gate pagination to the actually selected measured
  category grid, reject reverse motion and scrollable layout-only events, and
  throttle duplicate requests for the same count for 1.5 seconds. Small pages
  may fill the viewport without a user gesture. Native server requests and
  other RecyclerViews are unchanged.
- Verified pinned APK ej.e computes DiffUtil synchronously. Only marked native
  category rk adapters use exact append/tail removal notifications, skip
  equivalent lists, and use a normal refresh for large non-prefix replacements
  (150+ items); keep native DiffUtil for small other changes. Preserve data
  binding, card click actions, and the original adapter.
- Remove Stage 57's direct internal-pager scroll and nested scroll overrides;
  restore flexible RecyclerView measurement with no item animations, retain
  bounded native constraints and fixed headings, existing sidebar and capsule.
- Local Java mocks cover pagination direction, offscreen page, duplicate retry,
  append, removal, no-op and large replacement, plus scope/rotation and previous
  installer behavior. Device/Gradle CI validation is still required.
