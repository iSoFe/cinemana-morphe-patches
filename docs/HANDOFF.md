# UPDATE v3 (December 2026) - READ FIRST
This section replaces anything older below about the home banner (sections 5, 6.2, 10 stage 1, 12).

## How the user works
Iraqi Arabic, short answers. ONE paste-ready Termux block per stage. Never say it works unless he confirmed it.
For design he lets you decide: he wants a professional, cinematic, elegant look.
To continue in a new chat he attaches a fresh repo zip and Cinemana-5_3_3.apk.

## Home banner now (HomeLayout.java + HomeLayoutPatch.kt)
- Edge to edge (he saw a rounded card first and left the choice to Claude). No border.
- Landscape: banner 0.74 of screen height, image the top 0.64. Portrait: image 16:9 plus 90dp.
- The app's fitXY image scaling is unchanged.
- BannerShade: bottom fade into the page color, side fades 20dp, corner shade behind the text.
- Text: title 36sp/30sp, meta 14sp, description 16sp (4 lines landscape, 3 portrait), max width 560dp.
- White 48dp watch button, outlined play icon in the accent color.
- NOT added: "+" (add to list) button, no ready hook found from the banner; 4K tag, quality data not verified.
- Dots: app's com.rd.PageIndicatorView restyled (radius 3, padding 7), centered over the banner.
- Swipe: patch replaces LinearSnapHelper (androidx/recyclerview/widget/r) with PagerSnapHelper (.../y)
  in the SliderView constructor. This also affects phones.

## Internals found in 5.3.3
- Page root tag id "dataBinding" holds the binding (m52 extends h42); its VideoModel field is the video.
- VideoModel field names are kept: arTitle, enTitle, arContent, year, stars (the app calls it rating;
  shown as "IMDb", not verified), rate, categories (Category.arTitle/enTitle).

---

# HANDOFF (v2) - Cinemana + Morphe patches project (continue in a NEW chat)

> Written by Claude at the end of the SECOND long conversation, for the next Claude instance that continues with the
> same user. This file REPLACES the first HANDOFF.md (which stopped at repo v1.11.0).
> You have no memory of the previous chats: this file + the attached files are all you have.
> Treat what is written here as accurate, but VERIFY against the attached repo before relying on a detail.
> Where it says "UNCONFIRMED" the user never told us whether it works: ask him, do not assume.

---------------------------------------------------------------------------------------------------
## 0. What you should do first

1. Make sure you can run code (bash/python) and read uploaded files. If the zip attachments cannot be opened,
   tell the user to enable "Code execution and file creation" in Settings of this account, then continue.
2. Unzip the attachments:
   - `cinemana-morphe-patches*.zip` - the user's patches repo, the source of truth for current code (must be the
     LATEST one; the old v1.11.0 zip is outdated. If the zip in the chat looks old, tell him how to make a fresh one,
     see section 13).
   - `Cinemana-5_3_3.apk` - the app.
   - `analysis-tools.zip` -> `tools/cinetools.py` for inspecting the APK (section 9).
   - `localplayr*.zip` - his own Jetpack Compose player app, used as DESIGN reference (section 8).
   - optional: screenshots of his own web app (WekDrama) and of the Cinemana website, used as home page design reference.
3. Look at the repo (file list, the Kotlin patches, the Java extension files) and compare with section 5.
4. Reply in **Iraqi Arabic dialect**, SHORT (3-6 lines): confirm you understood where we are, mention the main
   pending items (section 5 "UNCONFIRMED" and section 10), then ask: **"شنو التعديلات اللي تريدها؟"**
   (one question only). Do NOT start building anything until the user says which stage/feature.

---------------------------------------------------------------------------------------------------
## 1. The user and how to work with him

- Iraqi, writes in Iraqi Arabic. Often DICTATES by voice, so messages can be long, run-on, have
  recognition errors, be in romanized Arabic or even come out in English. Example: he wrote "emulator" meaning the
  PLAYER (المشغّل); "ليكويد جلاس" etc. Confirm your reading of a strange word in one short line, then proceed.
- Reply in Arabic (Iraqi dialect, Arabic script) even if a message comes out in English: he asked for Iraqi Arabic
  explicitly. Technical identifiers in English.
- Style that worked: warm, direct, concise; short headings; honest about uncertainty; a "تنبيهات" (caveats) section;
  end with ONE clear question or next step. No hype, no excessive apology; own a mistake in one sentence and fix it.
- **Do exactly what he asked.** Past mistake: he asked for a Morphe *patch*, Claude delivered a modded *APK*.
  If you see a better alternative, explain and ask - never substitute silently.
- **Respect "discussion only"**: when he says "نناقش / لا تشتغل / مجرد سؤال", do not write code.
- He prefers **small stages**, each testable on his device, and ONE paste-ready Termux block per stage.
  Never claim something works unless he confirmed it or a build log proves it. Say plainly: "ما بنيته ولا جربته".
- When he says "اعتمد لي / شوف لك الأفضل" he wants YOU to decide using global standards (Netflix/Disney style sizes etc.)
  and tell him what you chose. He does NOT want his own apps copied: "ما أريد Cinemana تتحول لنسخة من تطبيقي".
- He gives screenshots sometimes (tablet screenshots in portrait/landscape) and can paste GitHub Actions logs.
  When something does not work and you cannot see the app, ask for a screenshot of the tablet screen.
- He gets frustrated by repeated failures ("نفس الخرا") and by long unexplained text. When a fix fails: say what the
  real cause was (from the code), fix it, and keep the answer short.
- Boundaries: personal/family customization of an app he is entitled to use is fine. Do NOT help bypass
  subscriptions, paywalls, DRM, or license checks, and no malware.
- Your sandbox has NO network and NO `javac`: you cannot compile or test anything. Write Java/Kotlin carefully
  (review braces, imports, anonymous classes). Errors come back as GitHub Actions log lines (`e: ...kt` / `error:`).

---------------------------------------------------------------------------------------------------
## 2. The project goal

Cinemana (package `com.shabakaty.cinemana`, v5.3.3, by Shabakaty, Baghdad) is an Arabic streaming app that only
works on the user's ISP. The company stopped maintaining it. The user wants his OWN Morphe patch bundle that
customizes this app, installed as a **normal patched APK** (NOT root-mount) that he can give to family, with Google
sign-in through **MicroG-RE**. He uses a TABLET (Xiaomi Pad) mostly; originally the app was portrait-locked and the
design is poor on tablets. Work so far: player features, then a big player UI redesign, then the tablet home page.
Next big goals: finish the home redesign, other pages, a patch settings screen with user options, themes/colors.

---------------------------------------------------------------------------------------------------
## 3. Environment

- Device: a Xiaomi tablet, Android 14, rooted but root is NOT part of the plan. MicroG-RE installed.
- Morphe Manager (patcher 2.8-2.9). Patch source: `https://morphe.software/add-source?github=iSoFe/cinemana-morphe-patches`.
- Termux with `git`, `gh` (authenticated), repo at `~/cinemana-morphe-patches`. Files in `~/storage/downloads`.
- GitHub user `iSoFe`; repo `iSoFe/cinemana-morphe-patches` (public, GPLv3, from `MorpheApp/morphe-patches-template`).
- The user CANNOT build locally: Actions builds (semantic-release + Gradle). Loop: write code -> user pushes with our
  Termux block -> Actions builds -> user updates the source in Manager -> tests on tablet -> reports back.

### CI behaviour
- A push to `main` with `feat:`/`fix:` triggers a release. `chore:`/`docs:` do not. Always `git pull --rebase origin main`
  before pushing (bot commits appear).
- Harmless red at the very end: `'origin/dev' is not a commit` (no dev branch). The release is already published.
- Transient: `429 Too Many Requests` from repo.maven.apache.org at the first step. Re-run:
  `gh run rerun "$(gh run list --limit 1 --json databaseId --jq '.[0].databaseId')" --failed`
- Real code errors: lines starting `e: ` (Kotlin) or `error:` (Java). Ask for those lines.
- Java "deprecated API" notes are harmless.

---------------------------------------------------------------------------------------------------
## 4. Repo layout (current, from the second chat; verify in the attached zip)

```
extensions/extension/src/main/java/app/template/extension/
    OrientationUnlocker.java   static unlock(Activity)
    PlayerLock.java            lock button + overlay + unlock pill
    SwipeGestures.java         volume/brightness swipes, 150% boost, HUD pill
    HoldSpeed.java             hold-to-speed via structural reflection
    SpeedPanel.java (+ a small shared speed helper)   speed button + ruler panel (glass)
    PlayerSheets.java          quality + subtitles buttons (bottom row); also calls PlayerSettingsMenu.attach
    QualityMenu.java           small quality popup above the quality button (falls back to the app's sheet)
    PlayerSettingsMenu.java    redesigned player settings panel (replaces the click of the `settings` button)
    HomeLayout.java            tablet home page: banner height, poster size, top bar removal
patches/src/main/kotlin/app/template/patches/cinemana/
    UnlockScreenOrientationPatch.kt, SwipeGesturesPatch.kt, HoldSpeedPatch.kt, gms/*
    PlayerLockPatch.kt         owns the bottom-row layout rework (guidelines, left/right groups) + lock button
    SpeedPanelPatch.kt         speed button (resource) + hook
    PlayerSheetsPatch.kt       quality/subtitles buttons (resource) + hook
    HomeLayoutPatch.kt         hooks only (no resource edits at the moment)
```
- Extension package `app.template.extension`; JVM prefix `Lapp/template/extension/`. All patches use
  `compatibleWith(COMPATIBILITY_CINEMANA)` (only 5.3.3). Patches reference the extension with
  `extendWith("extensions/extension.mpe")`.
- **Kotlin top-level `private object` names must be unique across the package** (they become classes): every patch file
  uses its own prefix (e.g. `PlayerSheetsOnResumeFingerprint`, `HomeSliderFingerprint`). A duplicate causes a build error.

### The standard "one command" (keep using it)
One pasteable subshell with `set -e`; discover the extension dir and package dynamically; quoted heredocs; replace
placeholders with `sed`; guard against missing/duplicated files; commit with `feat:`/`fix:`; push.

```bash
(
set -e
cd ~/cinemana-morphe-patches
git pull --rebase origin main
OU=$(find extensions -name 'OrientationUnlocker.java' -not -path '*/build/*' | head -1)
[ -n "$OU" ] || { echo "ERROR: OrientationUnlocker.java not found"; exit 1; }
D=$(dirname "$OU")
PKG=$(grep -m1 '^package ' "$OU" | sed 's/package \(.*\);/\1/')
CLS=$(echo "$PKG" | tr . /)
K=patches/src/main/kotlin/app/template/patches/cinemana
cat > "$D/Foo.java" <<'JAVA_EOF'
package __PKG__;
...
JAVA_EOF
sed -i "s|__PKG__|$PKG|" "$D/Foo.java"
cat > $K/FooPatch.kt <<'KT_EOF'
private const val EXTENSION_CLASS = "L__CLS__/Foo;"
...
KT_EOF
sed -i "s|__CLS__|$CLS|" $K/FooPatch.kt
git add -A
git status --short
git commit -m "feat(player): ..."
git push origin HEAD
)
```
Techniques used: overwrite a whole file with `cat >` when many changes; insert one line into an existing Java file with
`sed -i '/anchor/a\ ...'` (guard first with `grep -c` that the anchor occurs exactly once); Arabic strings in Java as
`\uXXXX` escapes (generate them with python3 in your sandbox; never put `\u` in Java comments).

---------------------------------------------------------------------------------------------------
## 5. Patch inventory and STATUS

| Patch (Manager name) | What it does | Status |
|---|---|---|
| GmsCore support | Google sign-in through MicroG-RE. | **Works** (confirmed). |
| Unlock screen orientation | Manifest `fullSensor` + runtime unlock in 6 activities. | **Works** (confirmed). |
| Swipe gestures | right half volume (150% boost via LoudnessEnhancer), left half brightness (below min = auto). Glass HUD pill. | **Works** (confirmed). |
| Hold for speed | `onLongPress` replaced; 2.0x while holding; pill. | UNCONFIRMED (no test result reported). |
| Player lock button | lock hides controls, overlay eats touches, tap shows an unlock pill, pill unlocks. Lock sits in the left group of the bottom row. | UNCONFIRMED. |
| Speed panel (S2) | speed button + glass panel with ruler (0.25..2). | UNCONFIRMED. |
| Quality + subtitles buttons | `player_quality` / `player_subtitles` buttons in the bottom row; they run the same action as the matching row of the app's settings sheet (found by title). | **Works** (user: "اشتغل بدون مشاكل"). |
| Bottom row arrangement | LEFT: subtitles, speed, lock. RIGHT: settings, orientation toggle, quality. The `settings` button moved from the top to the bottom row; the episodes button (`player_episodes`) pinned top-right. Time labels/seek bar row above. | Built; UNCONFIRMED visual result. |
| Quality popup | tapping quality opens a small glass popup above the button listing qualities; picks via the controller's own method; falls back to the original sheet. | Built; UNCONFIRMED. |
| Player settings panel | design "A" (rows). Replaces the click of the `settings` button; reads the items of the app's own settings sheet and shows: zoom tabs (متناسق/ممتلئ), rows (quality, subtitles, speed, seek period) with value badges, switches last; sub-pages inside the panel; panel sits right above the seek bar row, centered on the settings button; controls stay visible while open (calls controller `D()` every second); short labels; falls back to the original sheet on any failure. | Went through 2 rounds of user feedback and fixes. Last version UNCONFIRMED. |
| Label rename | Switch label wanted: **"تخطي المشاهد الجريئة"** (replaces the skip-scenes label). A sed command was given; user never confirmed running it. Check `SHORT_AR[4]` in `PlayerSettingsMenu.java`. | PENDING. |
| Home layout for tablets | only when `smallestScreenWidthDp >= 600`, portrait AND landscape: banner height, bigger poster cards, top bar removed. | Cards size and landscape banner: **confirmed good**. Portrait banner: user not sure. Top bar: logo vanished but an empty bar strip stayed; the last fix (collapse to height 0) was given; user then said "وضعنا تمام" - ask him to confirm the strip is gone. |

---------------------------------------------------------------------------------------------------
## 6. Cinemana 5.3.3 internals (reverse engineering results)

R8 obfuscated most classes (`s64`, `ad3`, `q10`, `ed3`...) but kept: activity names, `com.shabakaty.cinemana.player.*`,
`com.shabakaty.cinemana.ui.home_fragment.*` view classes, resource NAMES (file paths are shortened, e.g. `res/y_.xml`).
Because the build is pinned to 5.3.3, a few obfuscated names (`ed3`, `jd3`, `pl4`...) are stable and were used in
analysis, but the extension code finds things by SHAPE or by resource name where possible.

### 6.1 Player (see first handoff facts; still valid)
- `CinemanaPlayerView` (gestures: onDoubleTap, onScroll [hooked], onLongPress [replaced], onSingleTapConfirmed, onTouchEvent).
- `CinemanaPlayerControllerView`: `D()` = restart the auto-hide timer (dispose + start 4 s timer), `c()` = old open-settings
  (called only from onLongPress), private `getSettingsBottomSheetList()` builds the settings sheet builder (`on$a`),
  `q(on$a)` shows a sheet, `b(Quality)` applies a quality, `getVideoModel()`, `F()` show controls.
  `ed3.d` is set to the controller in `VideoPlayerActivity.onResume` (the controller implements the interface `sd3`).
- Layout `cinemana_playback_control_view` (file `res/y_.xml`): ids `settings` (SimpleDraweeView, was top-right),
  `player_episodes` (was anchored to settings), `toggle_orientation`, `time_current`, `time`, `player_playback_seek_bar`,
  guidelines `guideline`, `guideline4`. Our guidelines: `player_buttons_guideline` (28dp from bottom),
  `player_seek_end_guideline`, `player_orientation_end_guideline` (50dp), `player_settings_end_guideline` (92dp),
  `player_settings_top_guideline`, `player_episodes_bottom_guideline`, `player_episodes_end_guideline`.
  `@drawable/ripple` is a bounded circular ripple.
- **Settings sheet structure** (all in `com.shabakaty.downloader.*`, obfuscated): `getSettingsBottomSheetList()` returns a
  builder `on$a` whose list field holds items:
  - `pl4` = a row: fields `a` Drawable icon, `b` title String, `c` callback (an object with `invoke()`), `d` value String,
    `e` boolean selected. A NAV row's callback is an `ed3$b` wrapper holding an inner action (`jd3` quality, `nd3` subtitles,
    `kd3` zoom, `ld3` seek period, `hd3` speed...) whose `invoke()` returns the sub-list builder WITHOUT showing it.
    An OPTION row's callback applies the choice directly (speed/zoom/seek/quality) and does not need the sheet.
  - `aj4` = a switch: field `a` listener (`invoke(Object)` taking a Boolean), `b` checked, `c` title.
  - `kc3` = a note/header (one String).
  - Root list order: quality, subtitles (only if the video has subtitles), zoom (title res `scale`; sub-list = 2 options
    `fit` / `zoom`), seek period (5..60 s), speed (0.25, 0.5, 0.75, 1, 1.25, 1.75, 2), then switches
    (`parental_skipping` only if the video has the flag, `auto_play_next_episode_txt` only for series).
  - String resource names used for matching: `video_quality`, `subtitles_txt`, `playback_speed_txt`, `seek_period_txt`,
    `scale`, `fit`, `zoom`, `parental_skipping`, `auto_play_next_episode_txt`.
- Quality model: `VideoModel` fields `qualities` (List) and `wantedQuality`; `Quality` fields `name`, `url`, `resolution`.

### 6.2 Home (HomeActivity)
- Activity layout holds: service banner, a fragment container, a touch-detector view, a `BottomNavigationView`
  (Material; home, categories, search, my account), a cast FAB.
- `fragment_home_root` (res/gR.xml): CoordinatorLayout = `home_fragment_container` + `<include main_toolbar>`.
  `main_toolbar` = `AppBarLayout` id `main_app_bar` (has a tag string `main_app_bar_layout_tag`, scrollFlags) with
  `main_nav_toolbar` inside. The same toolbar layout is included by other screens.
- `fragment_home`: one RecyclerView `home_page_main_recycler`. Its adapter is **`yt1`**; `yt1.onBindViewHolder` calls the row
  views: `SliderView.setSliderItem(...)` for the banner, and for rows `HorizontalScrollVideosView.setVideos(List)`,
  `setTitle(String)` and `u()` (builds the row; **`setAdapter` is NOT called by the home list - hooking it did nothing**).
- Banner `item_slider` (res/Y2.xml): root ConstraintLayout `layout_height=180dp`; image `videoThumb` is a Fresco view with
  `actualImageScaleType=0` (= fitXY, stretches); title/description views exist but are visibility GONE; a "watch now" button.
  `item_slider_view`: `SliderView` (RecyclerView subclass) + page indicator. The adapter is `uu1` (extends `ej`).
- Poster cards: the rows use `jj` (BaseHorizontalVideosAdapter, extends `ej`) with layout **`item_base_video_horizontal`**
  (two resource variants exist: res/Kg.xml and res/Tx.xml). Its poster `videoThumb` has a FIXED `layout_width=105dp`
  (aspect ratio 0.66), root width wrap_content, title is single line marquee. That is why changing the root width did nothing;
  the fix resizes the `videoThumb` view at runtime.
- `is_tablet` bool resource exists (false by default), so the app has some tablet handling.
- A GONE view keeps its old bounds and a CoordinatorLayout content stays below them: to remove the app bar we set its
  height to 0 and visibility INVISIBLE (and keep re-applying on layout changes). A row/slider is bound BEFORE it is attached
  (`getParent()` is null in the hook), so anything that walks parents must be posted with `view.post(...)`.
- Hooks: `SliderView.setSliderItem` index 0 -> `HomeLayout.onSlider(View)`; `HorizontalScrollVideosView.u` index 0 ->
  `HomeLayout.onRow(View)`. `HomeLayout` resizes children with a `ViewGroup.OnHierarchyChangeListener` on the slider
  RecyclerView and on the row's `videos_recycler` RecyclerView (layout size is read at child-add time, after bind).
- Current numbers (all in constants at the top of `HomeLayout.java`): banner height = 50% of screen height in landscape,
  = width * 9/16 in portrait; posters visible = 5.5 (landscape) / 3.6 (portrait); card horizontal margins 16dp.

### 6.3 Account page and app Settings (investigated, NOT modified yet)
- Account page layout `fragment_profile` (two resource variants: res/DU.xml and res/aj1.xml - probably tablet/landscape):
  rows built from `profile_item_layout` includes (notifications, subscriptions, downloads, favorites, app settings, help),
  then `profile_share` (LinearLayout "Share the app") and `profile_discover_more` (CardView "Discover more apps"), then logout
  (constrained to the bottom of `profile_discover_more`). The user decided to LEAVE the share/discover sections as they are for now.
- App settings = `SettingsActivity` (Toolbar + navigation fragment container); `fragment_settings_list` is a list of cards
  (two variants: res/3C.xml and res/G-.xml); the "general" page is `fragment_app_settings`.
- Any layout edit must consider that these screens have several resource variants.

### 6.4 Other facts still valid
Root-mount note irrelevant. `getDecorView()` too early crashes -> hooks use `onResume` + retry. Cinemana version change =>
re-verify every fingerprint with `tools/cinetools.py`.

---------------------------------------------------------------------------------------------------
## 7. Code idioms that COMPILED in this repo (Morphe patcher 2.8/2.9)

Do not invent signatures: copy these forms.

```kotlin
import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceXml
import app.template.patches.shared.Constants.COMPATIBILITY_CINEMANA

private object MyFingerprint : Fingerprint(definingClass = "Lcom/shabakaty/cinemana/player/VideoPlayerActivity;", name = "onResume")

// resource edit (layout): only these calls are known to work
resourceXml("res/layout/cinemana_playback_control_view.xml").use { layout ->
    val e = layout.elements().firstOrNull { it.attribute("android:id")?.endsWith("/settings") == true }
        ?: throw PatchException("not found")
    e.setAttribute("app:layout_constraintEnd_toEndOf", "@id/some_guideline")    // overwrite an existing attribute
    layout.root.appendChild("ImageView") { setAttribute("android:id", "@+id/x") /* ... */ }
}
// instance method hook, p0 = this:
MyFingerprint.method.addInstruction(0, "invoke-static {p0}, $EXTENSION_CLASS->attach(Landroid/app/Activity;)V")
// patch with a hidden resource sub-patch
private val resPatch = patch { dependsOn(otherPatch); execute { /* resourceXml ... */ } }
val myPatch = patch(name = "...", description = "...", default = true) {
    compatibleWith(COMPATIBILITY_CINEMANA); dependsOn(resPatch); extendWith("extensions/extension.mpe"); execute { ... }
}
```
Facts learned: there is NO known way to REMOVE an attribute (only overwrite with another value): when moving a view,
overwrite the SAME attribute names (e.g. use a guideline id as the new target instead of adding a conflicting one).
Forward references like `@id/x` to an id defined later with `@+id` are fine. Selecting an `<include>` element is
untested. Creating new resource files in `values-sw600dp` etc. is untested (API unknown): prefer runtime code in the
extension for sizing. A hook on a 3-unit method is fine at index 0. Java extension: plain Android SDK only (no
androidx at compile time) -> use reflection for obfuscated app classes; wrap everything injected in `try/catch(Throwable)`;
anonymous classes, no lambdas; API 21+; keep Arabic as `\uXXXX`.

---------------------------------------------------------------------------------------------------
## 8. Design references

### 8.1 His player app `localplayr` (Compose; files in app/src/main/java/com/example)
`player/PlayerWidgets.kt`: `PlayerQuickSettingsPanel` (~line 1006; side panel right, glass `#F214141D`, border, corner 20dp,
width ~296-340dp; header with title + circular close; a segmented "display mode" selector (filled tabs); 2-column
square tiles; a card of rectangular nav rows with icon/title/badge/chevron), `SubtitleStylePanel`, `SwipeHudPill`,
`HoldSpeedPill`, `SpeedRulerBar`. Tokens: glass `#15151C`, border 0.75dp `#24FFFFFF`, accent purple `#9D7BFF`, amber
`#FFB74D`, text white.
**The user chose design A for Cinemana's settings: rows (not tiles), tabs for zoom, switches last.** Colors: the accent
should become configurable later (see 10): keep colors in ONE place when you touch the extension classes
(currently `ACCENT` etc. are duplicated as constants in several classes).

### 8.2 Home page references
- His own Telegram mini web app "WekDrama" (screenshots): full-screen hero banner with large title, one-line meta,
  genres, 2-line description, buttons, pager dots; section headers with an accent bar; big portrait posters with the title
  under them and a dim sub line (country, year); floating pill bottom navigation. He does NOT want it copied exactly.
- Cinemana WEBSITE (cinemana.shabakaty.com/home; screenshots): hero banner with title, green rating badge, description,
  red "Watch now" pill + add to list + trailer buttons, a strip of small landscape thumbnails under the banner for switching;
  rows with 6 posters in landscape, title up to 2 lines, IMDB badge, year + genre line, a red scroll indicator below the row;
  dark navy background + red accent.
- His wishes for the app home: banner about half the page (the next section partly visible), no top bar so the banner starts
  at the very top, bigger poster cards (title readable), keep section headers as they are, banner keeps ONLY the "Watch now"
  button (restyle it, no extra buttons for now), tablet only but BOTH orientations, phones unchanged for now, bottom nav
  capsule LAST (close buttons together; no liquid-glass requirement).

---------------------------------------------------------------------------------------------------
## 9. Tools in `tools/`

`python3 tools/cinetools.py <apk> <command>`: `manifest`, `res-find <substr>` (lists id/name/type/file; empty substring
lists all), `layout <res/path.xml> [--all]` (`--all` shows every attribute), `classes <prefix>`, `class <Ldesc;>`,
`dis <Ldesc;> <method>`, `callers <method> [Lclass;]` (note the argument order: method first), `find-method <name>`,
`strings <regex>`, `sig`. Flow to find a hook: `res-find` -> `layout` -> `classes`/`class` -> `dis` -> `callers`.
Check `regs/ins` before injecting smali. Use `callers` to prove a method is really called (that is how we learned
`HorizontalScrollVideosView.setAdapter` is never called by the home list).

---------------------------------------------------------------------------------------------------
## 10. Roadmap / what is left

Decisions already made (do not re-ask):
- Settings panel design A; quality popup small above the button; bottom row arrangement as in section 5.
- Home: tablets only (both orientations); numbers in 6.2; top bar removed on the home screen; banner restyle keeps one button.
- Bottom navigation capsule goes last. Section headers/"عرض الكل" stay (maybe an accent bar).
- Account page share/discover sections stay untouched for now.
- User does not want to be locked to one color: colors/themes should become user-selectable (see below).

Remaining stages (suggested order; ask him):
1. **Banner redesign** (recommended next): dark gradient at the bottom, big title, one meta line (type/year/country if the data
   has it), 2-line description, rating if available, restyled "Watch now" button. Title/description views already exist in
   `item_slider` but are GONE; check whether the adapter (`uu1`/`ej`, data binding) fills them before promising anything.
   Banner image uses fitXY: a different height changes distortion; the user rejected changing the scale type to centerCrop
   ("don't change how the image fills") - keep fitXY unless he asks.
2. **Card details**: title up to 2 lines, rating/year/genre under the poster, section header accent bar (`item_base_video_horizontal`
   has two resource variants; prefer runtime code in `HomeLayout`).
3. **Other pages for tablets** (categories, search, my account, video details), portrait + landscape. Ask for screenshots first.
4. **Bottom navigation capsule** (Material BottomNavigationView; rounded floating look, buttons close together; add bottom
   padding to content so it does not cover the last row).
5. **Patch settings screen**: entry preferably as a card inside the app's own Settings list (Morphe style) OR a row on the
   account page above "share/discover" (he is undecided). The page itself uses the app's look (our own Activity registered in the
   manifest, or a full-screen dialog), values in SharedPreferences read by the extension classes at use time.
   Candidate options (to be discussed with him, he said contents come later): menu design new/original (settings panel +
   quality popup; code-level so switchable), gesture/volume/brightness sensitivity and edge margin, boost 150% on/off, auto
   brightness on/off, hold-speed value and on/off, allow swipe while locked, show/hide bottom-row buttons, theme/accent color.
   NOT switchable at runtime: the resource-level layout changes (bottom-row arrangement, time labels) - only hide buttons.
6. **Themes / colors**: the app mostly uses theme attributes (a rough scan: 198 attribute references vs 62 direct @color in the
   first 400 layouts) so several ready-made themes are feasible via theme overlays applied at start (needs restart);
   a fully free color picker for the WHOLE app is not guaranteed. A free accent color for OUR OWN components is easy.
7. Smaller items: double-tap skip override (S5), disable trackers, remove extra permissions, "MicroG-RE missing" dialog,
   push notifications via GmsCore, backup of the Manager signing keystore (remind him once).

---------------------------------------------------------------------------------------------------
## 11. Lessons / pitfalls

1. Do exactly what was asked; ask before substituting.
2. Verify with the tools, never from memory: obfuscated names change; we hooked `setAdapter` first and it was never called -
   use `callers` to confirm a hook point is on the real execution path.
3. A view is bound before it is attached: do not walk parents in the bind hook; post to the view.
4. A GONE view keeps its bounds; collapse the size to 0 instead of relying on GONE.
5. Changing a container's width does not change a child with a fixed dp width: inspect the item layout (here `videoThumb` 105dp).
6. Resource files can have several variants; edit all or use runtime code.
7. Sandbox has no network and no javac: say "ما بنيته ولا جربته", list precise things to test, ask for the screenshot/log.
8. Do not flood him with options: one recommendation + one question. Keep each stage small.
9. Keep `catch (Throwable)` around everything injected: a crash in a hook crashes Cinemana.
10. His dictated messages can have recognition errors ("emulator" = player). Confirm intent when a request seems odd.
11. First check whether a CI failure is the 429 / `origin/dev` noise before suspecting code.

---------------------------------------------------------------------------------------------------
## 12. Your first reply (template, in Iraqi Arabic)

"وصلتني الحزمة وقرأتها. وصلنا لهذا الحد: الصف السفلي بالمشغّل وزرا الجودة والترجمة، قائمة الجودة الصغيرة، قائمة الإعدادات
الجديدة، وصفحة التابلت الرئيسية (بنر وبطاقات وإخفاء الشريط العلوي) اللي أكدت إنها تمام. بقت أمور ما تأكدنا منها وتغيير
عبارة "تخطي المشاهد الجريئة". والمراحل الجاية: تصميم البنر، تفاصيل البطاقات، صفحات التابلت الثانية، كبسولة التنقل، وصفحة
إعدادات الباتش والثيمات. شنو التعديلات اللي تريدها؟"
(adapt after inspecting the repo; keep it that short.)

---------------------------------------------------------------------------------------------------
## 13. How the user makes a fresh repo zip (for the next chat)

In Termux:
```bash
cd ~/cinemana-morphe-patches && git pull --rebase origin main \
 && git archive --format=zip -o ~/storage/downloads/cinemana-morphe-patches-latest.zip HEAD \
 && ls -la ~/storage/downloads/cinemana-morphe-patches-latest.zip
```
Attach: HANDOFF.md, START_MESSAGE.txt, cinemana-morphe-patches-latest.zip, analysis-tools.zip, Cinemana-5_3_3.apk, the
localplayr zip (and, if he has them, the WekDrama and Cinemana-website screenshots).
