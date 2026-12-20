# Lede handover: new app icon, Icon opening, top card looks (19 Dec 2026)

## Status on 20 Dec 2026 (laptop, Duet thread): built, installed once, extended

This section is newer than the rest of the note; where they differ, this one is right.

**Since 20 Dec evening:** `lede-icon-build` is merged into `main` and deleted (GitHub has only `main` and the
owner's `lede-test`). The worktree `D:\Repos\Lede-icon` is on `main`; read "branch `lede-icon-build`" below as history.
Open on the phone (20 Dec, 23:01): the Nightly showed fresh data (other feeds, no AI model, light tile look) with the
same install; not caused by an install here (all `adb install -r`); the owner was told and nothing was changed.

- **Built on the laptop.** Worktree `D:\Repos\Lede-icon`, branch **`lede-icon-build`** (pushed). Base: `757e8b5c` (Add feeds
  step 8) + `67b901e4` (the fixes that were on the phone as "r36"), then the six icon commits and the two top card
  commits cherry-picked. Everything compiled on the first try; no fixes were needed.
- **One clash, settled:** the top card commits clashed with the Duet thread in `FeedsBanner.kt` and `FeedsPage.kt`.
  The old Greeting card and `TopCardNumbers` are gone (replaced by `HomeHero`); the Duet thread's
  `syncing` parameter (the Art card animates while a sync runs) is kept.
- **Installed over Nightly** on 19 Dec at 23:41 (APK "icon1": the eight commits, nothing else). Data kept. The
  owner looked at it himself; the phone checks listed under "Not done / to check" below were not run by a session.
- **Second round, commit `2957392f`** (owner, 20 Dec; mock-ups in `D:\Repos\_scratch\lede-mockups-2026-12-20\`):
  - The "Brief You" look is named **Greeting** in Settings ("A greeting and the count in a cookie"). It is still
    Brief You's card; the credit in `HomeHero.kt` and Help stays. The enum value was already `Greeting`, so the
    saved choice carries over.
  - **Glass for all three looks:** with Glass effect on, Greeting and Plain frost like Lede art (see-through fill,
    pale rim, top light, grain, one sheen per tap). Shared code: `CardGlassLight` in `brief/feeds/FeedsBannerArt.kt`.
    Nothing changes with Glass off.
  - **Classic's Greeting card moves a little:** the line under the folder's name is straight and draws once when
    the card appears and after a sync (`lineDraw` in `HomeHero.kt`). The count already rolled and the words already
    faded in Classic.
  - **Classic's Icon opening gains Signal's moment** (`IconOpening(signal = true)`, about 2.9 s): ripple, the icon
    steps left, "Lede", the swish and the curves are drawn beside it, "News, understood." shows, then icon and name
    glide to the Feeds logo. Expressive keeps the plain Icon opening (2.35 s). "By style" is unchanged.
  - **Feeds page settings:** the Filter bar's Style and Horizontal padding rows are removed (Bar & buttons sets
    both, for Feeds and the lists together). Tonal elevation stays; the section hides in E-ink.
- **One branch from 20 Dec:** the owner asked to combine the builds, so the Duet thread's work continues on
  `lede-icon-build` too (its Reddit fix, the loading line under a card that stops when a site refuses the preview,
  is added here). Branch `claude/project-thread-hb7am2` ends at `54bc4d5f` (the same fixes, local only). On 20 Dec the
  worktrees `D:\Repos\Lede-reading`, `Lede-build` and `Lede-daynight` were removed (their branches stay); the
  folders left are `D:\Repos\Lede` (the owner's) and `D:\Repos\Lede-icon` (this work).
- **Seen on the phone (20 Dec, APK "icon3"):** Classic's combined opening, the Greeting name, the Greeting card in
  Classic, the Filter bar section, the Reddit loading line and the Motion tile; then with Glass on, the frosted Plain
  and Greeting cards, and the Greeting card in Expressive (cookie, round card) and E-ink (paper card, ink outline,
  square block). Not seen: the Classic line draw (the card said "over 700 waiting", which names no folder to underline),
  and the launcher-side checks (themed icon, widget tile, notification icon, shortcuts gone, share mark, Listen art).
- **Settings clean-up, commits `fb5ebfef` and `2541e5ce`** (owner, 20 Dec; board
  `D:\Repos\_scratch\lede-mockups-2026-12-20\settings-cleanup-mockup.png`, approved as "use your picks"):
  - One place for each setting: Pull from bottom and Always expand left List defaults (they are on Gestures and
    Feeds page); Sort unread articles left Gestures (it is on List defaults); Troubleshooting lost Back up / Restore
    settings (Backup & move → Settings only has them) and Saved AI summaries (Help & info → App clears the same ones).
  - One name for each thing: AI model's "Summary language" is "AI writes in" (as on Languages); Help & info's
    "Summaries" is "Saved AI summaries"; "Tonal elevation" is "Colour tint"; the Lists page is "List defaults";
    "Usage" is "Gestures". Other languages' translations still carry the old words (English is what the app shows).
  - Settings home regrouped: Look & feel = Color & style, Feeds page, Bar & buttons, Gestures, Widgets; Feeds =
    Refresh & accounts, Startup & alerts, Filters; Reading & AI unchanged; You = Reading stats, Backup & move,
    Help & info, Advanced. The list, tile and flat looks use the same order (`brief/ui/SettingsHome.kt`).
  - Settings search (`brief/search/SettingsIndex.kt`, edited by hand; do not run `tools/settings_index.py`):
    entries for removed rows dropped, about 40 paths brought up to date, stale Color & style results for List
    defaults and Bottom bar removed.
  - Seen on the phone (APK "icon5"): the new groups, Gestures without Sort unread, "Saved AI summaries" in Help &
    info, "AI writes in" on AI model, and search for "sort", "list", "bar", "writes". Not seen: List defaults and
    Troubleshooting themselves (Advanced is locked on the owner's phone), and "Colour tint".
- **Launcher checks (20 Dec, on the phone):** the new launcher icon on the home screen; the long-press menu has no
  Lede shortcuts (only the launcher's own items; `dumpsys shortcut` agrees); Share as a picture works (the sheet's
  thumbnail is too small to judge the mark). Not seen: themed icon (the owner's launcher shows full-colour icons),
  notification icon (no Lede notification was showing), Listen artwork (would need audio).
- **Widget previews, commits `8f9176ed` and `75c4ba18`** (owner: "the widgets can show a small preview while on the
  selection screen"; board `widget-previews-mockup.png`): each of the seven widgets has `android:previewLayout`
  (`res/layout/lede_widget_preview_*.xml`, Android 12+; older phones keep the icon), made-up stories, colours from
  `lede_wp_*` (system palette on 12+, `values-night*` for dark). Each sample is fitted to its widget's default size
  (Reading week and Worth reading are one row, Listen is stacked); widget sizes are unchanged. Article card has its own
  description, "One story with its picture". Seen on the phone (APK "icon7"), all seven, at night only.
- Decision 10 below still calls the look "Brief You"; read it as "Greeting".

For Claude Duet (or anyone picking this up). Everything here was decided by the owner (Anshul) in the thread "Design a new Lede app icon". All code below was written in the cloud WITHOUT a compiler; nothing was built or seen on the phone when this note was written.

## Where the code is

- Repo `anshuly315/Lede`, branch **`claude/project-thread-l1eib9`** (pushed; every commit has `[skip ci]`, because pushing a non-main branch otherwise starts a Nightly build).
- The branch = main 2edc446 + the commits below + a merge of `lede-round16` (d3e805c) + the top card commits.
- A laptop session was started at 11:18 PM IST to build it in a new worktree `D:\Repos\Lede-icon`, branch `lede-icon-build`, based on **exactly the build that is on the phone** (the owner's Duet build, "r36"), adding only this thread's commits. Check whether that worktree/branch exists and how far it got before starting again. Do not run two laptop sessions on it.

| Commit | What |
|---|---|
| 9b59ba0 | App icon v3: adaptive vectors (day + night), themed icon, widget tile, Play Store 512, source art in `tools/icon/v3` |
| b960e11 | Themed (monochrome) icon shows the two back pages solid, with gaps |
| e688aab | New notification icon; new `lede_hero_art.webp` |
| 531ff92 | Share mark (`BriefYouMark` in `brief/ui/SharePicture.kt`) uses `ic_notification` at 17 dp |
| 9bce151 | The four launcher shortcuts removed (`BriefShortcuts.publish()` clears them) |
| 04e2e35 | New "Icon" opening animation, the default |
| 520deed | Merge of `lede-round16` |
| f08853a | Brief You's animated top card ported (`brief/feeds/HomeHero.kt`), cherry-pick of 30a2b5f from `claude/project-thread-ib9scc` |
| 18f2413 | That card restyled per design style |

To apply on another base: cherry-pick 9b59ba0, b960e11, e688aab, 531ff92, 9bce151, 04e2e35 in order. The two top card commits need 2722855 (part of round 16: `TopCardLook.kt`, FeedsBanner looks, the Settings row).

## The icon (final design)

A cream page tilted 7 degrees, with two blue pages fanned behind it (three small lines on the middle page only), a bold orange first line across the page, three sparkles inside the right end of that line (one big pale gold `#FFF2C2`, two small white), and two feed waves going out to the right (inner orange `#FF9A3A`, outer white). Drawing is nudged to sit centred in the tile.

- Day tile: blue `#2B62EE` to `#0B2577`, soft glow, faint glass sheen.
- Night tile (dark mode AND the Nightly flavour): **violet** `#4A2A9A` to `#170B40`, back pages `#7A5BE0` / `#B9A6F5`.
- Files: `drawable/ic_launcher_foreground.xml`, `ic_launcher_foreground_dark.xml`, `ic_launcher_background.xml`, `ic_launcher_background_dark.xml`; `mipmap-night-anydpi-v26/*` and `app/src/nightly/res/mipmap-anydpi-v26/*` point at the dark pair; `drawable-*/ic_launcher_monochrome.png`, `ic_launcher_pure.png`; `ic_launcher-playstore.png` (main and googlePlay).
- Source art and tools: `tools/icon/v3/` (`fg_day.svg`, `fg_night.svg`, `bg_*.svg`, `mono.svg`, `hero.svg`, `svg2vd.py`, `render_png.js`, README). **Do not run the old `tools/icon/make_launcher_icons.py`**: it would overwrite the v3 PNGs.
- Exact numbers (108-unit canvas) are in `fg_day.svg`; `brief/splash/IconOpening.kt` draws from the same numbers.

## Decisions, in the owner's words where it matters

1. Icon style: "page with orange first line sending feed waves", tilted 7 degrees, three-page fan with "lines on middle page only", orange plus white waves, "slightly centred".
2. Night: "violet is good".
3. On the bar: not the word Lede; AI sparkles instead, "one large gold and two smaller white", pale gold, moved inside the bar's right end.
4. Themed icon: shows the three pages, option "Solid pages with gaps".
5. Notification icon: "tilted page without sparkles and back pages" (page + first line + two waves). `drawable-anydpi/ic_notification.xml`.
6. Share picture mark: same glyph as the notification icon.
7. Hero picture (Tips & Support header, Licenses, Night look): new icon on a starry blue tile. He said yes.
8. App shortcuts: "drop those 4 app shortcuts from home screen" (Triage, Gist, Unread, Sync). The actions themselves still work from inside the app; the `ic_shortcut_*` drawables and strings were left in place.
9. Opening animation: "Add as a choice, make it default". New `IconOpening` (icon builds itself, glides to the Feeds top bar, the Lede mark is drawn out of it). Advanced > Motion > Opening animation has an "Opening" row: Icon (default) / By style. By style = the old behaviour (Expressive Signal + lens with its choices, Classic Signal). E-ink keeps its still masthead. The after-update Night edition opening is unchanged. Pref: `lede_opening` key `kind`. Playable mock-up: https://claude.ai/artifact/9yt7w5ST1CgZrJLpuL5wkK
10. Top card (moved into this thread by the owner): three looks, **Lede art is the default**, "Brief You" and "Plain" are options in Settings > Feeds page > Top card (pref `lede_top_card`). The Brief You look is Brief You's real animated card (ported from Humorist2601/BriefYou `HomeHero.kt` at 968e1e0, GPL-3.0; keep the credit).
11. Brief You card per style: he picked "Restyle it for each". Expressive = unchanged. Classic = flat colour, card corners, plain circle, still shapes, no squeeze/turn/pulse. E-ink = paper card with ink outline, square block, straight underline, no shapes, no motion.
12. Build scope (11:19 PM IST): "just build the top card and what we made here .. nothing else", on top of what is on the phone.

## Not done / to check

- Nothing compiled. Most likely compile trouble: `IconOpening.kt`, `LedeOpening.kt` (OpeningKind, OpeningPage), `HomeHero.kt`, an unused import in `SharePicture.kt`.
- Phone checks still owed: launcher icon in light/dark/themed, the 18 dp widget tile, the icon's landing on the Feeds bar logo at the end of the opening (most likely to need a tweak), Opening animation page, Top card row and the three looks in Expressive/Classic/E-ink, notification icon, shortcuts gone, share mark, Listen artwork.
- Lede can't feed the Brief You card sync progress, offline/sign-in chips or "came out today", so those parts stay quiet.
- Android's own system splash is still blank (unchanged on purpose).

## Mock-ups

`/mnt/project-files/icon-update/v3-modern/` (all option sheets; `fan-final.png`, `icon-v3-check.png`, `where-icon-shows.png`, `rest-of-marks.png`, `notification-options.png`, `splash.html`) and `/mnt/project-files/icon-update/top-card/top-card-by-style.png`.

## Owner's rules that apply

Build and install only on his word; test on the vivo phone only, never emulators; check Lede is in front before touching the phone; keep app data (install -r, never uninstall or clear); restore his look after tests; no merge to main without his word; one mock-up per topic; short replies.
