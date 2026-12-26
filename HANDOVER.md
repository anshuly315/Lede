# Lede — handover guide

Everything needed to change, fix or release **Lede** without any earlier chat history. It is written
for two readers: **the owner** and **an AI assistant** handed this repository. In a new chat, give it
this repository and say: *"Read HANDOVER.md first, then …"*.

Last updated: 5 December 2026.

---

## 1. What Lede is

- An Android RSS reader: **github.com/anshuly315/Lede** (owner: anshuly315, public). It grew out of
  [Brief You](https://github.com/Humorist2601/BriefYou), a fork of
  [Read You](https://github.com/ReadYouApp/ReadYou) (Kotlin, Jetpack Compose, Material 3), and is now
  its own app. The README is the feature reference and is kept up to date.
- What makes it Lede: **Briefing** (stories grouped across feeds, *where sources differ*, timeline),
  **Ask AI with cited sources**, **online AI providers** (optional), **AI actions**, two designs
  (Classic / Expressive) with a swipeable preview, **pinch to resize the list**, **similar stories
  strip**, **glass** with presets, its own **Read aloud** and **Gestures** settings, a flat settings
  home, and an **account chooser** (Local first; own servers and services through Fever / Google Reader,
  back since 8 Dec).
- App IDs: **`com.ay.lede`** (release) and **`com.ay.lede.nightly`** (test builds, named *Lede
  Nightly*, installs next to Lede). The Kotlin package is still `me.ash.reader` and Brief You's code
  sits in `brief/` (on purpose, see §3): renaming them would break backups and every merge.
- Icon (v3, 19 Dec 2026, branch `lede-icon-build`; see `docs/HANDOVER-ICON.md`): a cream page tilted 7 degrees
  with two blue pages fanned behind it, a bold orange first line with three sparkles, and two feed waves. Blue
  tile by day, violet in dark mode and for Nightly (`res/drawable/ic_launcher_*`, source art in `tools/icon/v3`;
  do not run the old `tools/icon/make_launcher_icons.py`). Until that branch is merged, main still has the
  earlier icon: a bold **L** beside the opening lines of a story.
- Phones: Android 10+ (minSdk 29 since 25 Dec, the owner's choice; it was 26), 64-bit ARM only.
- The owner: a psychiatrist in India who reads mostly English; Local account; tests on a vivo phone
  (Android 17). Builds are checked only through GitHub Actions.
- Lede is its own app (owner, 9 Dec 2026). Brief You is only watched by hand for ideas; there is no automatic sync.

### Kept on purpose
The `// Brief You` comments (the fork's marker, see §3) and new `// Lede` comments, the `brief/`
folder, internal names such as `BriefYouMark`, and the Saved Articles address
`briefyou://saved-for-later` (changing it would break restored backups). The terms text credits
Read You and Brief You, as the GPL requires.

---

## 2. How to work on it (rules the owner set)

These are the owner's standing preferences. A new assistant should follow them.

0. **Wait for "build" (or "go ahead") before pushing anything.** The owner reviews the plan first;
   explain what will change, then stop. Never push or start a build without that word.
1. **Ask before committing.** Every commit, test branches included, needs the owner's OK
   ("commit" from the owner = approval for that change).
2. **Ask questions before building a feature**, and show a **preview/mock-up for anything
   visual** before building it. Keep it if they like it; remove it cleanly if they don't.
3. **Keep the README updated** with every user-visible change, in the same commit.
   The README is plain Markdown. The banner, wordmark and brand sheet are in `.github/assets/brand/`;
   real screenshots from the app are in `.github/assets/lede/` (`*.jpg`, 420 px wide, the top 120 px
   of the phone's 1216 px-wide screenshot cropped off with the status bar). To add one, crop and
   resize it the same way and add it to the row near the top of the README. Screenshots can be taken
   from Android Studio's Running Devices toolbar (camera button). Brief You's drawn pictures, their
   scripts and the old SVG banner were removed (November 2026).
4. **Watch every build to the end.** After a push, follow the GitHub Actions run until it
   finishes; read failures, fix them, push again, and report the result (and the release name).
5. **Plain language** in replies: what changed and what the owner will notice, not jargon.
6. **Hidden options in Lede open only on a long hold, never a tap** (owner, 9 Dec). The word that
   holds them wears a dotted pill (`RevealTitle` / `RevealSubtitle` in `brief/ui/RevealTitle.kt`).
6. **Commit messages:** a short title, then bullet points of what changed for the user. Commits
   have been authored as `Claude <noreply@anthropic.com>` (owner's choice); keep or change that
   as the owner prefers.
7. **Never commit straight to `main` for experiments.** Use a test branch (it builds a Nightly),
   let the owner try it, then merge to `main` with a full changelog (that makes a release).
8. When the owner says something "causes more issues", remove it entirely rather than patching
   around it.
8a. **When there is GitHub code for something, work from that code** (clone it, read the real
   files) instead of recreating it from scratch. Sources so far: GlassCast, Zenith, SolCube, Brief
   You, SimpMusic (the owner's `erhu` repo), Rivulet (ideas only). See `claude/lede-roadmap.md` in
   the claude.ai project. Credit used code in the README and the licences screen.
8b. **Work in batches** (owner, 5 Dec 2026): ask all questions for a batch in one message, build the
   whole batch, one test build, one round of feedback. The batches are in
   `claude/lede-roadmap-dec.md`. "Don't build, just tell what's possible" means assess only.
8c. **The roadmap lives in the claude.ai project "RSS Reader"**: `claude/lede-roadmap.md`
   (history, 1 Dec list, sources) and `claude/lede-roadmap-dec.md` (current batches). Update them
   when something is decided or built.
9. **New screens and sheets look like the existing ones** (the owner wants Brief You to feel
   cohesive, down to the last corner). Pages: `RYScaffold` with the collapsing `DisplayText`
   title, the tonal back circle, hero cards (32 dp), cards and tiles (28 dp). Connected lists come
   from `brief/ui/Groups.kt`: `groupShape` (24 dp outer, 6 dp inner) on pages and sheets,
   `nestedGroupShape` (16 / 4) inside dialogs and cards, rows `Group.Gap` (3 dp) apart. Bottom
   sheets: a Title Large title (normal weight), an optional Body Medium muted subtitle, a divider,
   24 dp sides, opened fully (`skipPartiallyExpanded`; the AI sheet's 70 % is the one exception).
   Dialogs: `InWindowAlertDialog` (Read You's `RYDialog` draws through it), the standard title, no
   icon. Labels: pills (`RoundedCornerShape(50)`), Label Medium, 10 × 4 dp padding; tertiary for
   what's yours or watched, neutral for plain info. Tiles, cards, banners (Read You's `Banner`: the Starred / Unread / All
   openers and the Settings banners; their icon sits on a turning cookie, `BannerCookie`, and the openers' arrow
   nudges right, `pressNudge`) and the tour's buttons press with `PressFeel`.
   Corners come from one scale, `Corner` in `Groups.kt` (6 / 16 / 24 / 28 / 32, pills full).
   Settings sections are `SettingGroup` cards (`brief/ui/SettingGroup.kt`): Read You's `SettingItem`
   and `SelectableSettingGroupItem` draw no background and pad themselves for the card when inside
   one; every row's title is 16 sp. Banners are `bannerContainer()`: Read You's lavender in light
   mode, the tinted primary container in dark mode.
   Feeds page: groups joined via `GroupWithFeedsContainer(shape, top)`, with
   `GroupIconTile` and `CountPill` (`brief/feeds/GroupTile.kt`); group icons are chosen in the group's
   options and kept in `GroupIcons` (prefs `group_icons`, images in `files/group_icons`; in backups as
   `group_icons.json`, by group name; Triage's places sheet shows them too). Feed and group icons can be Material icons (outlined, 54; `brief/feeds/SymbolIcons.kt`, stored as `icon:<name>`;
   or any emoji typed in the same dialog). Day labels show a count (`brief/list/DayCount.kt`, passed to Read You's
   `StickyHeader`, which draws a faint line only while articles pass under it: `rememberScrolledUnder`). Option
   sheets (hold a feed or group) are Material 3 sheets: `OptionSheet`/`SheetSwitch`/`SheetHeader`/
   `SheetTile`/`SheetActions` in `brief/ui/OptionSheet.kt`, with `FeedOptions`/`SettingTiles`/`GroupChips`
   (`brief/feeds/FeedOptions.kt`); they ignore the keyboard. **Every other sheet is built from the same pieces**
   (`brief/ui/SheetParts.kt`): `SheetTitle` (title, a muted line, divider), `ChoiceRow` (a joined list; the chosen
   one filled in `primaryContainer` with a tick), `JoinedChoices`/`JoinedLabel` (a joined row of buttons, like the
   sleep timer's) and `ValueStepper` (a value large in a pill with − and +). Sheets use 24 dp sides, 16 dp at the
   bottom, and open fully. Read You's `RadioDialog` (36 settings) now draws `ChoiceSheet` (`brief/ui/ChoiceSheet.kt`);
   the Text sheet has a live preview, a joined slider group and joined font/alignment buttons; the Translate sheet
   shows each language in its own name (`TranslationPrefs.ownName`); the Number and Speed sheets use the stepper
   (Speed adds quick picks); the Sponsor sheet is in the same design. Add a feed is a floating dialog
   (`AddFeedDialog`) using the same `FeedOptions`, in its own window like the sheets' dialogs (in the app's window
   the keyboard's slide re-laid out the feeds page every frame). `SubscribeState.Configure` compares its `SyndFeed` by
   identity: Rome's reflective `equals` over every entry made each tap in the found-feed dialog lag. Every `InWindowAlertDialog` (so RYDialog and
   TextFieldDialog too) is drawn in a full-screen window of its own that doesn't move for the keyboard: the
   dialog moves above it inside, the cursor's handle stays put, and nothing behind is re-laid out per keyboard
   frame. `DialogHost` now only carries `ScreenOverlay`; `OptionSheetDialogs` is kept but no longer needed. Read You's `FeedOptionView` and `BottomDrawer` are no longer used
   by the feeds page. Empty lists: `EmptyListState`
   (`brief/list/EmptyState.kt`, shown from `BriefFlowOverlays`). Card colour: surfaceContainerHigh. Number tiles (Filters, Reading stats) are one `StatTile` (`brief/ui/StatTile.kt`):
   icon on a cookie, wide number, left-aligned.

---

## 3. Lede is its own app (owner, 9 Dec 2026)

Lede started from Read You and Brief You but is no longer kept merge-clean with either:

- **No automatic sync.** Brief You is only watched by hand for ideas; the old daily sync, the
  fork check and `.github/fork/` are gone.
- **Read You and Brief You files may be edited directly** where that is the cleaner way.
- The existing `// Brief You` and `// Lede` comments, the `brief/` folder and internal names
  (`BriefYouMark`, `briefyou://saved-for-later`, prefs names) **stay**: renaming them breaks
  backups. New code needs no markers.
- The **GPL-3.0 licence, copyright notices and credits stay** as they are.

---

## 4. Code map — `app/src/main/java/me/ash/reader/brief/`

| Folder | What's there |
| --- | --- |
| `ai/` | On-device AI. `GemmaSummarizer.kt`: loads Gemma through **LiteRT-LM** (`com.google.ai.edge.litertlm`, version in `libs.versions.toml`), GPU first, falls back to CPU and remembers a failed GPU for 30 days (`KEY_GPU_FAILED_AT`); loads in the background 2.5 s after the app comes to the foreground (`onAppForeground`, called from `BriefActivity`) if battery/memory allow, stays loaded while the app is open, unloads 3 minutes after the app leaves the screen; streams text. A request never waits forever: no first word within 3 minutes, or 60 s of silence after that, ends it with "The model stopped answering. Try again."; an answer the model didn't stop in time (`stuck`) is closed when it finally stops, and the next request waits up to 15 s for it, then says the model is still busy. `SummarySheet.kt` (the 70 % sheet with key-point cards, Ask, Regenerate, Read), `SummaryViewModel.kt` (article summary or list gist; gist = newest 40 unread), `AiSettingsPage.kt` (import the model file, edit the instructions). The model is **not bundled**: the user downloads `gemma-4-E2B-it.litertlm` (~2.6 GB) and imports it. `ModelDownload.kt`: the in-app download (a WorkManager job in the foreground, `dataSync`, resumable with Range, straight into `files/models`, then renamed into place) and `PhoneCheck` (memory size as sold, free space, mobile data). `ArticleText.kt`: the text the AI gets; a teaser (under ~1,500 characters) is swapped for the full article through Read You's `ReaderCacheHelper`. |
| `app/` | `BriefActivity.kt` (called from MainActivity: splash, in-window dialogs, shortcuts publishing, spare web view, Saved Articles refresh), `BriefNavigation.kt` (around Navigation 3: back preview, the shared filter bar, screen transitions), `BriefShortcuts.kt` (app shortcuts Triage / AI gist / Unread / Sync now, also used by the digest's Triage button), `BriefSync.kt` (after-sync work: filters, duplicates, icons). |
| `backup/` | Full backup/restore to one file (subscriptions, starred articles, filters, settings, AI instructions, custom icons, feed order, …). `AutoBackup.kt`: automatic backups (prefs `auto_backup`: frequency Off/Daily/Weekly, folder tree URI from the document picker with a persisted permission, keep 1–30, last time and size). `AutoBackupWorker` (periodic, needs charging and battery not low) calls `AutoBackup.run`, which writes `BriefYou-backup-<date>.zip` through `DocumentsContract` (no storage permission) and deletes older ones beyond *keep* (by name, the date sorts). The rows (`AutoBackupSettingItems`) sit under Back up / Restore on the account page; *Back up now* uses the same `run`. `AndroidApp` calls `AutoBackup.schedule`. |
| `data/` | `BriefArticleDao.kt`: Brief You's own Room queries (Read You's DB lists it with one line). |
| `feeds/` | Swipeable Starred/Unread/All pages on Feeds (`BriefFeeds.kt`, `FilterFeedLists.kt` — lists stay live with `SharingStarted.Eagerly` so returning never shows stale groups), feed/group sort (`FeedOrdering`, `FeedSort`), feed accent colours from icons (`FeedAccent`; a white or grey icon keeps its faint tint, muted, and a colourless article picture gives a muted reading page; an unreadable icon or picture keeps Brief You's own colours), custom feed icons (`FeedIconOverrides`, `FeedIconDialog`), the feed's own picture vs the website's icon (`FeedPictures`: noted by feed address in prefs `brief_feed_pictures` when a feed is found and on each local sync, from its RSS image / Atom logo, iTunes cover or Atom icon; `IconSourceButtons`, the joined "Feed's picture" | "Website icon" in Add a feed and Change icon; a chosen picture is kept as a `FeedIconOverrides` value (its address), so it survives syncs that rewrite icons; Add a feed's choice is noted by address and becomes an override at the next `reapply`; feeds added earlier get the choice once a local sync notes their picture), weekly retry for missing site icons (`IconLookups`); `queryRssIconLink` looks up the icon on the feed's **website** (its `<link>`, read from the feed when the caller doesn't pass `siteLink`), not the host serving the feed (feeds.feedburner.com, rss.*); lists of sites not yet followed (Add feeds / Discover, the tour's picks, the startup account services) use `DirectSiteIcons` / `rememberDirectSiteIcon` (the same `SiteIconFinder`, found address kept in prefs `direct_site_icons`, a miss retried after a week) instead of DuckDuckGo's icon service (owner, 9 Dec 2026); the website icon is found by `SiteIconFinder` (replaces Read You's `BestIconFinder` in `RssHelper.queryRssIconLink`): home-screen icons, the web app manifest's icons, favicons, `/apple-touch-icon.png` and `/favicon.ico`, measured (the biggest roughly square one up to 256 px wins; never og:image or Safari's mask-icon). Sheets use `rememberFullSheetState()` and sliders `BriefSlider` (`brief/ui/SheetParts.kt`), Material 3 1.5's replacements for the deprecated calls. |
| `filters/` | Muted keywords and duplicate stories (`BriefFilters.kt`), the Filters screen with the "recently filtered" log and Undo. |
| `list/` | Article list additions: `BriefFlow.kt` (Triage/gist state), `FlowFab.kt` (AI gist / Triage pill), `InboxZero.kt`. |
| `offline/` | **Offline copies of starred articles** (Read later and Triage saves are starred too). `OfflineCopies.kt`: stores the full text (feeds set to Full content) in `files/offline/text` and each picture once, by address hash, in `files/offline/images` (+ `.type` file), with a per-article list in `lists/`; `prune` removes copies of unstarred articles and unused pictures. `OfflineWorker.kt`: WorkManager job (setting `OfflineCopies.Mode`: Off, Mobile, Wifi (default) or Both, chosen in Account → Syncing: `OfflineSettingsItem.kt`; Off cancels the job). `AndroidApp` watches the starred ids (debounced 2 s) and schedules it, so starring, old stars after the update, and app start all use one path. Offline use: `webview/WebViewClient.kt` serves a stored picture before the network; `ReaderCacheHelper.readFullContent` falls back to the stored text. Stored outside the cache on purpose (Android may clear caches). |
| `media/` | `ArticleMedia.kt`: an article's podcast episode or video, episode picture and length, and comments link (`ArticleExtras`), plus playback positions, in a small Room database of Brief You's own (`brief_media`, version 1, so Read You's tables and schema stay as they are). Filled by `FeedMedia.fromSyndEntry` (hooked into `RssHelper.buildArticleFromSyndEntry`: RSS enclosures, Media RSS, iTunes tags, `<comments>`) and `fromEnclosures` (the Google Reader sync's `enclosure` list). Articles from before: the audio or video file sits in `Article.img` (Read You took the first attachment as the picture), so `ArticleMedia.of` falls back to it, and `MediaFiles` keeps such files out of pictures (`FeedContent.listImage`, Triage, offline copies, `RssHelper.findThumbnail`). |
| `player/` | **The podcast and video player** (Media3 1.11). `PlayerService` (a `MediaSessionService`: ExoPlayer, its own media notification with back/forward 30 s, speed and stop as custom session commands; its session activity follows the playing article via `PlayerIntents`, which read aloud's notification uses too; `MainActivity` leaves an already open article as it is and keeps the list's filter for these; it keeps Read You's half-second wait before opening a different article: adding the new reading entry in the same frame as removing the old one put the list/reader scaffold's shared navigator in two transitions at once and crashed ("SeekableTransitionState has been used in different Transitions"); read aloud keeps `ReadAloudService`). `http://` media are played as `https://`; a playback error sets `State.error` (the card and sheet show Try again / Open in browser). Notification: ±30 in the back/forward slots, speed and stop as overflow custom commands; speed icons are our own number drawables for every speed (`SpeedIcons`, `ic_brief_speed_*`, made from Poppins Bold at one size), used by read aloud too. The service keeps the place itself on pause and stop. Each notification has its own tap link (`PlayerIntents.open(readAloud =)`). `play()` uses a token so a slower earlier load can't win. Media RSS `medium` isn't trusted for web pages or Flash (`MediaFiles.isPage`). A chosen feed picture follows the feed's new cover in `reapply`. Android's playback resumption: `onPlaybackResumption` returns the last item at its kept speed and attaches the app (`BriefPlayer.attach`) (`BriefPlayer.lastItem`, prefs `last_*`), with Media3's `MediaButtonReceiver` in the manifest; `BriefPlayer.adopt` takes over an item the app didn't start. Motion: the card's play button and wave only move while the card is on screen (`onGloballyPositioned`), the pill's button turns for 4 s after play (`spinFor`) and settles on one of the cookie's nine turns. The sleep timer's end moves on while paused. Sheets and full screen close when picture-in-picture starts. Video shapes are kept per article (prefs `brief_video_shapes`); `BriefSync.afterSync` forgets shapes, attachments and places of removed articles. The player's database exports its schema (CI uploads it as the `brief-schemas-<sha>` artifact; commit it to `app/schemas` when it changes, and write a migration instead of relying on the destructive fallback). The speed number icons come from `tools/make_speed_icons.py`. Only Brief You, its notification and Android's trusted controllers can connect to the player session. Feed-given addresses are web-only (`WebUrl`). One shared speed sheet and label (`brief/ui/SpeedSheet.kt`) for read aloud and the player. The bottom bar and video host watch only the parts of the player and read aloud state they need. Item details found while reading feeds are held in memory (`ArticleMedia.found` → `flush`, three tries 5 s apart) and only saved for items that became articles. Add a feed only keeps a feed's picture on subscribe (`FeedPictures.foundForAdding` / `keep`); deleting a feed removes its custom icon, image file and picture (`FeedIconOverrides.feedDeleted`). `BriefCleanup.sweepIfDue` (after a sync, as often as the account's Keep archived articles, monthly for Always) sweeps what else is gone: attachments/places/shapes of missing articles, the resume item, custom icons and image files of missing feeds, noted pictures of missing feeds, group icons and pictures of missing groups (deleting a group or choosing its website icon removes them at once), website-icon failures older than a week, Read You's saved full-text pages (`cache/readability/<account>/<sha256(id)>.html`) of missing articles, and what deleted accounts left (their pages, `cache/diff/<account>`, their `feed_order` key). Once after an update (not waiting for the sweep): the old feed-colour caches, and the `archived_article` notes of accounts that aren't local. **Cleared-article notes:** Read You keeps the link of every cleared article (`archived_article`) so a local feed doesn't add it again, and never forgot them. Now only local accounts keep them (`clearKeepArchivedArticles`), and `ArchivedLinks.tidy` (after each local feed's sync) forgets a link once the feed hasn't listed it for 5 syncs in a row and at least 3 days; a feed that lists nothing (couldn't be read) isn't counted. The counts are in the player database (`archived_miss`, version 2, an AutoMigration from 1). Read You's database is at version 9: `MIGRATION_8_9` adds the `archived_article.feedId` index. Version 8's schema file was never kept, and the 7 → 8 AutoMigration needs it once there is a 9: `app/schemas/…AndroidDatabase/8.json` is rebuilt from 7.json plus 8's two article indexes (its identity hash is a stand-in; only the tables matter for migrations). If Read You adds database versions of its own, renumber ours when merging. CI now uploads every schema (`brief-schemas-<sha>`); commit the new ones to `app/schemas`. **Opening an article with an episode or video doesn't mark it read** (`ArticleListReaderViewModel.markOpened`, `ArticleMedia.keepsUnread`); the player marks episodes and videos read past the chosen share. `BriefPlayer` (the app's side, a `MediaController`: state, play/resume from the saved position, speed in prefs `brief_player` (`speed` for podcasts, `speed_video` for videos), sleep timer with a fade, mark episodes and videos as read past the chosen share; pauses read aloud, and read aloud's `read`/`resume` pause it). `PlayerUi.kt`: the article's card (`ArticleMediaCard`, in `Content`'s `afterHeadline` slot), the speed sheet and the sleep timer sheet (separate, opening fully expanded; the speed pill and the moon are the same size), the Expressive `PlayButton` (Twine's: circle → turning `Cookie9Sided` morph, bouncy size, `primary` → `primaryContainer`), `MediaControls` (the other buttons spring in, each in its own weighted slot so play stays centred), `NowPlayingPill` + `NowPlayingSheet` (drawn above the shared bottom bar; `FilterBarSpace` keeps room for it so lists and the AI gist / Triage button move up; the pill's bottom padding is `FloatingBarGap - FILTER_BAR_TOP_PADDING` so the gaps above and below it are both 12 dp; it keeps its last content while sliding away). The reading bar's read aloud button stays read aloud. `VideoUi.kt`: `VideoFrame` (the video in its own shape, capped at 3:4, with PiP and full screen on its corner; in the card and in `NowPlayingSheet`, which takes the picture while open via `VideoWindow.inSheet`), full screen (a dialog, sideways) and picture-in-picture (`VideoHost` in `BriefRoot`; `MainActivity` handles size changes itself and supports PiP). `PlayerSettings.kt`: *Usage → Audio and video*. |
| `webview/YouTubeCards.kt` | **YouTube cards**: the reading web view replaces embedded YouTube players (`embed/`, `v/`, `shorts/`, also youtube-nocookie) with a card (thumbnail `i.ytimg.com/vi/<id>/hqdefault.jpg`; in the middle a wide play tile in `--link-text-color` with a "YouTube" chip under it; Videos corners/padding; no YouTube logo or red, which is their trademark) by script before the picture placeholders; a tap (and any YouTube watch link) opens a plain `ACTION_VIEW` so the YouTube app takes it. Why: YouTube refuses embeds without a Referer ("Error 153"), and the page is loaded with no base URL; giving it one would block `http` pictures (mixed content) and the phone font. The picture-tap script and placeholders skip `.brief-yt`. The text-only reader already did this (Read You's `VideoTagHunter`). |
| list position | **Back from an article** (single pane) the list pane is composed again, so `FlowPage`'s return effect runs every time: it leaves the list alone if the article's row is fully on screen, else jumps to it. It used to compare and jump by the paging item number, but with pinned (sticky) date headings a day's gap above its heading is a row of its own in the `LazyColumn`, so the list's row numbers run ahead: the row was never "on screen" and the jump landed a screen or so higher each time. It now finds the row by its key (the article id) and scrolls to the list's own row (`brief/list/ListIndex.kt` `lazyIndexOf`; two-pane uses it too). Nightly stutter log notes: "list: article opened from row", "list: shown at row", "list: moved by itself from … to …". |
| `notifications/` | **The digest** (`NotificationHelper.kt`): one notification per sync, stored in SharedPreferences, posted once after the sync. InboxStyle list, one line per feed ("Variety (5) · newest title"); **Android 16 shows at most 6 lines and ignores bold**, so >6 feeds = 5 lines + "+N more: …". Buttons: Mark all read (`DigestActionReceiver`) and Triage. |
| `readaloud/` | Text-to-speech by sentences with a media notification/lock-screen controls (`ReadAloudService`), progress ring buttons. |
| `reading/` | The reading page: colours from the article picture (`BriefReading.kt`), header, top bar, floating reading bar, next-article card, image viewer, reading time (`ReadingTime.kt`, one-pass counter), **`FeedContent.kt`** (tidies every article's HTML: complete URLs, removes share junk, lead-picture split; cached with `prepared()`, done off the main thread with `forReaderInBackground()`), **`EmailContent.kt`** (newsletters read as feeds: detects emails, turns layout tables into plain blocks, removes hidden preheaders/Outlook XML/pixels/social/footers, makes big text headings, no lead picture; `adjust()` is hooked into `RssHelper.buildArticleFromSyndEntry` for the list text, picture, author and the "view in browser" link), screen transitions (`PaneTransitions.kt`). |
| `readlater/` | **Read Later**: `ReadLaterActivity` (Share menu entry "Read Later": fetches the page, saves it starred+unread with full text into a never-synced **Saved Articles** feed, shows a sheet that closes after 3 s). `ReadLater.kt` does the saving. Local accounts only. The saved feed has URL `briefyou://saved-for-later`; `LocalRssService` and OPML export skip it. Its icon is `icon:bookmark`, drawn by `FeedIcon.kt`. |
| `search/` | **Settings search** (`SettingsSearch.kt`): the bar and result list on the Settings page; picking a result sets `SettingsSearch.target` (the setting's name) and opens its page. Pages scroll with `SettingsLazyColumn` (a hooked `LazyColumn`), which scrolls down until a row with that name appears; Read You's `SettingItem` carries `searchHighlight(title)`, which brings the row into view and blinks it. `SettingsIndex.kt` is **generated** by `tools/settings_index.py` from the settings pages' `title = stringResource(R.string…)` lines; rerun it after adding a setting (a new page also needs a line in the script's page table). Settings inside dialogs or built without `SettingItem` open their page but can't blink. |
| `splash/` | Animated splash (card stack). |
| `tour/` | `BriefTour.kt`: the first-run tour (replaces Read You's welcome page through one hook in `AppEntry`'s `Route.Startup`, which takes the tour off the back stack when you start, so back on Feeds closes the app; the tour (first run and from Tips & support) opens with a Restore page and then the AI page (the two with *Later*, together): Restore takes the zip from *Back up everything* (`BackupService.restore` through `TourEntryPoint`, the same as an account's *Restore from backup*) or, still, a settings JSON from Troubleshooting's *Export as JSON*; the agreement is on its last page) and a tour button in *Settings → Tips & support* (a full-screen dialog). `BriefHints.kt`: one-time hint bubbles (`BriefHint`, a `Popup` placed against its parent Box; one at a time; remembered in `brief_hints` prefs, with one shared change counter so every bubble sees *Got it*); `ShowHintsAgain` (under the round buttons in Tips & support) resets them. |
| `share/` | `Newspaper.kt`: an article as a newspaper front page (hold Share on the reading page, or the list's long-press menu). One `NewspaperMaker` lives in `BriefNavigationHost` (`LocalNewspaperMaker`); it runs the steps (full text via `ArticleText`, *In brief* via `summarizeForCard`, the page), shows `PressSheet` after 0.5 s, and takes the picture off screen. The picture is a toned black-and-white photo with a faint dot screen, drawn on the CPU; the page is straight, cut with a transparent zig-zag top and bottom, and captured with `OffscreenPictureAt` at a fixed 1600 px (a 400 dp page at 4×, font scale 1). `BriefYouMark` on shared pictures is the themed-icon glyph in the accent colour on a cookie; the newspaper's is black and white on a squircle. Masthead: Literata at weight 900. |
| `stats/` | Reading stats page and data; `MonthRecap.kt` is the monthly recap (Stats card, Past months, home row). `YearRecap.kt` is the year in review (first week of January in place of December's card, then first under Past months); it reuses the month card's heading, tiles and rows. Days also count opens per feed and filtered articles (for the recap). |
| `ai/Translation.kt` | **Translate an article** with Gemma. `TranslationState` (per article, reset when the article changes): parses the shown HTML with Jsoup, translates the title and the leaf text blocks (`p, h1–h6, li, figcaption, blockquote, td, th`) in batches as numbered paragraphs (`[3] text`, `GemmaSummarizer.translate`): a small first batch (450 characters) so words show quickly, then about 1,800. While the model writes, each paragraph that is complete (the next `[n]` has begun) replaces its original with `Element.text` (links and bold/italic words are sent as numbered tags `<1>…</1>`, and `rebuild` turns them back into the original elements; broken tags give plain text) and the HTML is published. The web view is given the page as it was when the run began (`shownHtml`, blocks marked `data-bt`) and each finished paragraph is swapped in with JavaScript from `patches` (`RYWebView`, via `LocalTranslation`), so the page never reloads; `htmlFor(webView)` picks it (the native reader gets the latest HTML). Blocks still waiting carry `opacity:.45` until translated or until the run ends (`generation` stops a replaced run publishing). `ReadingPage` shows `translation.html` / `title` instead of the article's while `showing`; `TranslationBanner` goes under the headline via `Content`'s `afterHeadline` slot; `TranslateController` is the top bar button (tap: translate, stop, or flip original/translation; hold: `TranslateLanguageSheet`). Language in prefs `translate` (default: the phone's). |
| `triage/` | **Triage** (`TriageScreen.kt`, the biggest file): card stack, swipe right read / left save / up open / down skip, undo, auto-advance with a wavy ring, next-group end screen, haptics. A run moves through groups (or feeds, when opened from a feed) in the Feeds order. In a group run the groups sheet is drawn like the Feeds page (tile, count pill, arrow); a group opens to its feeds and picking one calls `TriageSession.startFeedRun`, which turns the run into a run of feeds (state reset, the group kept in `previous` for Undo; the same call turns a feed run back into a group run when a group is picked in the feed run's sheet, which lists the groups with the current feed open; `Saved` also keeps `knownPlaces` and the start totals for that). `TriageSession` keeps the run: visited places, cards left behind per place (`leftIn`), sizes for the run bar, totals, and saved states so Undo can step back into the previous group. Header: "Triage" + a "2 of 5" chip (opens `TriagePlacesSheet`: jump, skip, reopen groups left with cards) + group · cards left. After a group, the bar becomes `RunBar` (one piece per group). `TriageSummary.kt`: long-press AI summary on a card. |
| `ui/` | `BackPreview.kt` (predictive back like stock Android, scrim 35 % dark / 12 % light), `SharedFilterBar.kt` + `BriefFilterBar.kt` (the bottom Starred/Unread/All bar drawn once above all screens), `InWindowDialog.kt`, `MaterialYouScheme.kt`, `TopBarButtons.kt`, `SharePicture.kt` (share a composable as a PNG: Triage card, monthly recap), `PressFeel.kt` (Triage's press for tiles and cards: squeeze, tighter corners, the cookie turns, spring back, matching Triage's Next card and buttons; used by the Filters and Reading stats tiles, the sort tiles and the recap cards), `Type.kt` (Google Sans Flex). |
| `update/` | **App update download** (GitHub build only). `UpdateDownload.kt`: like the AI model download, a WorkManager job with a progress notification that resumes after drops; saves to `cache/latest.apk` (the FileProvider path Read You already had), checks it's this app and newer, then a notification / the update dialog's Install button opens Android's installer. `UpdateDialog.kt` shows Download → percent → Install. `app/src/github/AndroidManifest.xml` adds `REQUEST_INSTALL_PACKAGES` (not in the Play build). `AppService.checkUpdate` picks the `.apk` asset of the release. `UpdateCheck.kt`: the "Check for updates when the app starts" switch in Tips & support (SharedPreferences, default on; `AndroidApp` respects it). `AndroidApp` no longer deletes `latest.apk` at start (that would remove a downloaded update): `readyApk` removes it only when stale. |
| `webview/` | The article web view (Brief You's copy): `RYWebView.kt` (styles cached with `remember`, one web view per article), `WebViewPool.kt` (a spare web view made at a quiet moment so opening an article doesn't stutter; closed web views freed after the animation), `ImagePlaceholders.kt` (boxes + Expressive shape-morphing loader while pictures load; small pictures centred). |

Other places worth knowing:
- `ui/component/FeedIcon.kt` (Read You file, hooks): emoji icons (`emoji:` prefix) and the
  Saved Articles bookmark (`icon:bookmark`).
- `ui/page/home/flow/FlowPage.kt` (hooks): the article list; contains the "don't scroll if the
  article is still on screen" fix.
- `domain/service/SyncWorker.kt` (hook): calls `BriefSync` after each sync. It and `WidgetUpdateWorker` reschedule from now when the next run is far beyond the interval (`brief/app/StaleSchedule.kt`; the clock was set ahead and back).
- `app/src/nightly/`: Nightly's own name/icon resources and its manifest (the sample-digest receiver).
- `app/src/main/baseline-prof.txt`: compiles all app code ahead of time on install.

---

## 4b. Lede's own code (added November 2026)

| Where | What |
|---|---|
| `brief/intel/StoryClusters.kt` | Groups articles by title similarity (`group`), finds articles for a question (`retrieve`). |
| `brief/intel/BriefingPage.kt`, `BriefingViewModel.kt` | Briefing page (Feeds top bar → Briefing): ranges, story cards, timeline, *Where sources differ*, Ask AI with numbered sources. |
| `brief/ai/OnlineAi.kt`, `OnlineAiSettings.kt` | Online providers (Gemini, ChatGPT, Claude, OpenAI-compatible); key encrypted with the Android Keystore. `GemmaSummarizer.generate` sends every AI feature through it when it is on. |
| `brief/ai/AiActions.kt`, `AiActionsSettings.kt` | Your AI actions (prefs `lede_ai_actions`), drag to reorder; buttons under a summary (`SummarySheet`, `SummaryViewModel.runAction`). |
| `brief/ui/style/PinchResize.kt`, `BriefLook.level/setLevel` | Two-finger pinch: Text → Magazine → Cards, one scale 0–3. |
| `brief/list/SimilarStories.kt` | Similar stories strip in All and Unread (`ArticleList`). |
| `brief/ui/style/StylePreview.kt` (`DesignPreviewPager`) | The Color & style preview is also the design picker. |
| `brief/ui/style/ColorStyleParts.kt`, `StyleOptions.kt` | Theme mode card, named colours, colour scheme popup with previews, contrast slider, `designChangeFade`, `lookCardColor` (no cards in Classic). |
| `brief/ui/style/LookOptions.kt` | Lists (display mode tiles), bottom bar sliders, glass presets and sliders, `LookSlider`/`LookChoiceSlider`. |
| `brief/ui/glass/Glass.kt` (`GlassStill`) | Article glass: PixelCopy of a strip just above the bar (never redraws the web view, which flickered). No lens on square shapes (it crashed and streaked). |
| `brief/reading/ReadingBar.kt`, `ReadingTopBar.kt` | Classic flat bar / Expressive pill, gold star (`StarGold`), long-press hints, Open in browser, ⋮ menu. |
| `brief/readaloud/ReadAloud.kt`, `ReadAloudSettings.kt` | Engine, language, voice, pitch, sleep timer; Settings → Read aloud. `openReadAloudSettings` sends speech-settings buttons there. |
| `brief/ui/LedeGestures.kt` | Haptics on/off, reopen last article, swipe between articles (flick handled in `RYWebView`). |
| `brief/ui/SettingsHome.kt` | Flat settings home (filled coloured icons); *Feeds & sync* opens the account directly while there is only one (it then has an "Add an account" row); with several it opens the list. |
| `brief/splash/LedeSplash.kt` | `StyleOpening(style, kind, onFinished, play, moment)`: the one door to every opening. `play` (`OpeningRun.kt`): `Start` a real start, `Asked` full screen from Settings, `Loop` the Opening page's big picture, `Still` one moment (`moment`, in ms) for the small pictures and the tests. |
| `brief/splash/IconParts.kt`, `OpeningParts.kt`, `OpeningMath.kt` | **The launch icon in parts** (26 Dec, owner: "the icon becomes a part of the opening"): tile, sheets, bars and curves drawn from the icon's own outlines. Icon, Classic's and Expressive's "By style" openings all begin with these, so their first frame is the launch page. Change the icon and `OpeningPicturesTest` says where they no longer meet. |
| `brief/splash/OpeningPage.kt` | Colour & style › hold Design style › Start-up animation: the chosen kind in a loop, a picture per style (tap: watch that one), Play full screen. |
| `brief/ui/style/LookReset.kt` | "Back to this style's own look" with Undo. Its three lists (`emptied`, `sorted`, `left`) must hold every file of `SettingsFiles.looks` exactly once (`LookResetTest`); a new look file goes into one of them, and its object gets a `readAgain(context)`. |
| `brief/ui/FoldingPreview.kt`, `brief/ui/style/PictureChoices.kt` | Big previews that fold to a strip (`LedePageScope.preview("page") { }`), and choices made by picture. |
| `brief/ui/LedeFill.kt` | **Pages that fill the screen** (owner, 6 Dec evening: no scrolling, no empty space): `LedeFillColumn` (spare height to one part, or shared between the gaps), `LedeSettingsPage` (drop-in for `SettingsLazyColumn`: same `item`/`stickyHeader`/`items` calls; the sticky preview stays on top), `LedeFold` (a group folded into one row with icon and summary; opens itself for the settings search), `LedeTileGrid` (icon tiles in even columns), `ListBehaviourTiles`. Settings home, Help & about, Advanced, AI, Languages, Read aloud and the style pages use them (owner, 7 Dec: Gestures, Feeds & sync, Color & style and List defaults went back to their earlier rows; pages may scroll a little). |
| `brief/ui/style/ColourCard.kt` | The colour card (Lede, Blend 1–3 (three-colour mixes from the wallpaper), More → Custom, ten fixed colours with Indigo, 3 × 5 when open) and the Custom colour sheet (wheel, brightness, hex, last three, Pick from a photo; prefs `lede_colours`). |
| `brief/ui/SettingsHome.kt` | Settings home as tiles on one page; `LedeAdvanced` (prefs `lede_advanced`): Advanced settings appear after seven taps on the version in Help & about, and hide again from their own page. |
| `brief/splash/LedeOpening.kt` | **Opening "Signal + lens"** (6 Dec): L rises, orange ring sweeps round it and unwinds into the waves, "ede" and the swish, four ripples from the waves' point, final ring grows from there, then the shapes reveal while "Lede" flies onto `LogoAnchor.bounds`. One timeline (3.6 s) that stands still 1.2 s while the whole picture is there (`LedeOpeningClock.kt`, 4.8 s in all; 1.6 s and 5.2 s until 25 Dec). 25 Dec (r179): the final ring is never still once whole: it creeps on by 12 % during the stay, then opens past the farthest corner (`ledeRingGrowth`), Feeds showing through it; every opening that starts from the launch page waits for it to lift (`LaunchIcon.lifted`), starts on the colour that page really had (`LaunchIcon.seenArgb`, read in `BriefActivity`; `darkStart`) and plays on a real-time clock that forgives late frames only in its first 700 ms (`playHeld` in `looks/StartupStyle.kt`); `OpeningPrefs` (prefs `lede_opening`: `kind`, `replay`), `OpeningApp.scale` (BriefRoot scales the app 0.84→1 under the reveal). 24 Dec: one opening without choices (orange ring, shapes, no background); the blue ring, the lens, the ticker and the old-newspaper collage were removed with their fonts and licence texts. Classic's own opening is `ClassicSignal` in `LedeSplash.kt` (fine rings, clock in `SignalClock.kt`); E-ink's is `EinkMasthead` in `looks/StyleBridge.kt`. 24 Dec (r168): the openings "By style" show the date and two counts as E-ink's masthead does (`OpeningDetails.kt`, the masthead's own sources): three stickers round Expressive's ring (`stickerSpots`, left out with no room), the date and two figures under Classic's rings in `LedeSplash.kt` (`SignalFigures`, `signalLift` moves the picture up on a short screen). r169: Expressive's opening is drawn on `drawExpressiveSky` (faded in over the splash colour); Classic's gets the Welcome page's two lights (`lights = true`, light page only). |
| `brief/ui/LedeHaptics.kt`, `LedeHapticsSettings.kt` | Lede's vibration engine (Off / Light / Strong, four switches, prefs `lede_haptics`): Vibrator primitives on Android 12+, predefined effects before. BriefRoot provides it as `LocalHapticFeedback`, so every Compose haptic goes through it; view calls use `LedeHaptics.tap/tick/hold`. Settings → Gestures. |
| `brief/feeds/MediaFolders.kt`, `WatchListen.kt` | YouTube and Podcasts folders: new channels and shows go into them (`SubscribeViewModel`), existing ones moved once after a sync (`BriefSync`). The Feeds page draws them as the collapsible **Watch & listen** section (tinted rows, VIDEO/AUDIO pills, picture strip), Top or Bottom (hold the heading, or Advanced settings). |
| `brief/readaloud/VoiceNames.kt` | Region names for phone voices; `VoiceGender.detect` works out woman/man from the voice's pitch (synthesised sample, autocorrelation) once per voice. |
| `brief/notifications/NotificationsPage.kt` | Settings → Notifications (from Brief You): per-feed switches, Android's own settings. |
| `brief/ui/LedeSwitches.kt` | Collect reading stats and Prepare the AI at start (prefs `lede_switches`). |
| `brief/update/UpdateCard.kt` | GlassCast-style update card on the Feeds page and the update tray (GitHub build only). |
| `brief/app/LocalNetwork.kt` | Android 17 local-network permission, asked once only if an account or feed is on a home address (from Brief You). |
| `brief/ai/LedeLanguages.kt` | The short language list (English, Hindi, Spanish, Portuguese, French, German) used by Translate, Summary language, Read aloud, Learn and Add Feed; "All languages" opens the rest. |
| `brief/ai/Learn.kt` | Learn a language (article ⋮): `LearnSession` (numbered paragraphs rewritten at a level, like Translate), `LearnSpeaker` (its own TextToSpeech), word sheet, saved words (prefs `lede_learn`, in the settings backup), `SavedWordsPage` (Settings → Languages). |
| `brief/feeds/add/FeedSourceResolver.kt` | Reddit, YouTube, plus Substack, Medium, Mastodon, Bluesky links and Apple Podcasts (iTunes lookup) → feed addresses. |
| `brief/webview/YouTubePlayer.kt` | `LedeYouTube` (video id, thumbnail, switches in prefs `lede_gestures`), `YouTubePlayerCard` (player page loaded with base `https://com.ay.lede` so YouTube accepts the embed), list cards (`ArticleItem(videoCard)`). |
| `brief/readaloud/PiperVoices.kt` | All on-phone voices: packs (`KITTEN`, `KOKORO`), `Voice` (name, accent, gender, desc, engine, lang, variant), downloads with one progress per pack (`progress[packId]`), `PiperEngine` loading Piper / Kitten / Kokoro, pronunciation per sentence, equalizer session on its AudioTrack. |
| `brief/readaloud/PiperVoicesSection.kt` | `LedeVoicesSheet` (tabs Studio / Quick / Lede, pack cards, voice rows with ▶ sample), `VoiceSample` (MediaPlayer on `assets/voices/samples/<voice id>.ogg`). |
| `brief/readaloud/Pronunciation.kt`, `VoiceEq.kt`, `ReadAloudExtras.kt` | Pronunciation rules (prefs `lede_pronunciation`, whole words), voice equalizer (prefs `lede_voice_eq`, one audio session for Lede voices and the phone engine via `KEY_PARAM_SESSION_ID`), their sheets. |
| `brief/ui/SettingsHeader.kt` | Settings banner; `SettingsHeaderPrefs` (Banner / Plain title / Compact, prefs `lede_settings_header`); banner and line take a non-Lede app colour (`isLedeColour`, `hueOf`, `hsv`). |
| `brief/ui/MaterialYouScheme.kt` | `readable()`: contrast guard applied to every scheme (`contrastRatio`, `readableOn`). |
| `brief/app/LedeOverlay.kt` | Discover / Front page overlay; `articleFromPage` (Back returns to the page), `startShown` (start page once per launch). |
| `brief/ui/LedeGestures.kt` | Also `StartPage` (Feeds / Discover / Front page, Gestures → Start page). |
| `tools/validate_catalogue.py`, `.github/workflows/catalogue.yaml` | Feed catalogue check: monthly (default branch) and on every change; removes only feeds that are gone (404/410/no DNS/not a feed), keeps 403/429/timeouts. |
| `brief/list/ListLook.kt` | **View menu state** (5 Dec 2026). `ListStyle` per list (`feed:<id>`, `group:<id>`, prefs `lede_list_look`, JSON; `all` holds the app-wide values of the new settings). Old settings stay where they were (`BriefLook`, Read You's Flow prefs) so Settings and the menu agree. `ListLook.current()` = the `Look` a row draws with (`LocalListKey` says which list). `ShowFilter` (resets per list), `LedeTheme`, `ListFont`, auto Cards for podcast/video feeds (`markAutoCards`), per-list order (`ascending`, with `…Ascending` DAO twins for All and Starred; `reloadList` remakes the pager). |
| `brief/list/ViewMenu.kt` | `ViewSheet` (⋮ in `FlowPage`'s top bar): Style / Layout tabs, scope chip ("<feed> only" / All lists), long press a row → `openSettingsPage` (set in `AppEntry`). `ShowFilterPill`, `AutoCardsCheck`. |
| `brief/list/ListLayouts.kt` | The new layouts: `HeadlineRow`, `SocialRow` (6 lines + more), `AudioRow` (▶ plays through `BriefPlayer`), `PictureTile`/`PictureRow` (pairs made in `ArticleList.ledeListRow`), `PictureLarge`; Video = the wide card in `ArticleItem` with `rememberVideoLength`. `ListMode` has 8 entries in pinch order; `BriefLook.pinchSteps()` leaves out Audio (and Cards in Classic). |
| `brief/list/LedePaper.kt` | Warm / Gray: `tinted()` swaps backgrounds and text, then `readable()`. `forApp` (in `materialYouColorScheme`, light only, not E-ink; keeps `untinted`), `forReading` (picture scheme), `ListThemed` (a feed's own theme; scheme made once per theme). |
| `brief/ai/LedeAiExtras.kt` | AI batch (5 Dec): `SummaryStyle` (chips in `SummarySheet`, `SummaryViewModel.setStyle`, words editable in AI actions, prefs `lede_summary_styles`), `AiTitles` (clickbait rewrite, prefs `lede_ai_titles`, `AiTitleMark`), `FewerTopics` (see fewer: title words, `sink()` on Front page and Discover, undo card in Filters), `LedeAiMenuItems` (list long-press menu). |
| `brief/list/OwnLook.kt` | `OwnLookDot(key)` (Feeds rows, folder tiles/chips) and `OwnLookRow(key)` ("Own look · Reset" in the feed and folder option sheets) for lists with a `ListStyle` of their own (`ListLook.hasOwn`). |
| `brief/feeds/FeedsLayouts.kt` | Feeds page layouts (`FeedsLayout`: Standard default, Compact list, Folder tiles, Folder chips; prefs `lede_feeds_layout`, Advanced settings → Lists). `LazyListScope` builders called from `FeedsPage`; long press goes through `FeedsActions` (fetchGroup / fetchFeed, then the option sheets). |
| `brief/motion/HoldMenu.kt` | Batch E hold menu (from Zenith `HeldContextMenu`/`PopupJelly`, GPL-3.0): `rememberHoldCapture` + `Modifier.holdCapture` on a row, `openHoldMenu(capture, onTap) { close -> items }`; `HoldMenuHost` wraps `AppEntry` (blurs the app's layer with `HoldMenu.depth`, draws plate + menu). Off (old menus) when `LedeMotion.factor == 0`. `HoldCapture.noteOrigin()` sets `ArticleOrigin.y` for the grow-from-row transition (`PaneTransitions.briefEnterTransition`). Used by `SwipeableArticleItem`, Discover `StoryCard`, Feeds group/feed rows (`FeedsHoldItems`). |
| `brief/feeds/add/AddFeedsDiscover.kt` | Batch D Add feeds pages, shown inside `AddFeedPage`'s dialog by a page stack (`AddPage`: Start, Search = the old box and results, AllTopics, Trending, Topic, Site). `AddFeedsActions` (follow / followInto / options / open), `FeedPreview` (a feed's newest items via `RssHelper.searchFeed`, cached, 4 at a time), trending = `StoryClusters.tokens/similar` over ~28 catalogue feeds, `DescribePane` (AI via `summarizerOf(...).runAction`, results checked with `FeedPreview`), `AddFeedsPrefs` (prefs `lede_add_feeds`: topic order, cards). |
| `brief/feeds/SavedCard.kt` | The Saved folder as a card above the folders (`isSavedGroup`, `ArticleDao.flowLatestInGroup`). |
| `brief/feeds/add/AddFeedsTopics.kt`, `TopicPhotos.kt` | Add feeds start page parts: `SourceButtons` (eight one-colour buttons in two rows of four), `TopicGrid` (More topics boxes, Fluent 3D emoji, no counts), `ExploreTile` (a drawn cover from `TopicPhotos`; which ten show is `ExploreTrending.kt`), `AllTopicsPage` (with counts), `TopicEmoji`. |
| `brief/feeds/add/SourceDirectory.kt` | Live search in the source tabs (6 Dec 2026): Reddit (since 26 Dec from the packed NewsBlur list, `subredditsNamed`, no request; all of Reddit through the reader's Redlisten key on a tap, `allOfReddit`; Reddit's own search with an app key), Bluesky (`public.api.bsky.app`), Substack (`/api/v1/publication/search`, unofficial), YouTube (channel results read from `youtube.com/results`, unofficial), podcasts via `PodcastDirectory`. `artwork()` finds pictures for Lede's own picks (prefs `lede_artwork`, looked up once). |
| `brief/discover/RedditRoutes.kt`, `OpenRss.kt`, `Redlisten.kt`, `RedditPosts.kt`, `RedditIcons.kt`, `RedditUi.kt` | **How subreddits are read (26 Dec 2026)**, see "Reddit" under Pitfalls. `RedditRoutes`: who is asked, when, and what is remembered (prefs `lede_reddit_routes`, last answers in `cache/reddit`); `OpenRss`/`Redlisten`: the asking; `RedlistenBudget`: spreads the free key's 1,000 requests over the month; `RedditPosts`: both services' answers in one form; `RedditUi`: the note and "Read through" in the feed's sheet, the key box, Settings → Reddit (`Route.Reddit`). `RedditFeed.build` is the only way in. |
| `brief/lock/AppLock.kt`, `AppLockGate.kt`, `AppLockSettings.kt` | **App lock (26 Dec 2026, owner: "app password / biometric authentication for the app").** Off unless switched on in Settings › Startup & alerts. `AppLockGate` wraps the whole content in `MainActivity`: while `AppLock.locked`, the pages stay composed but are covered, their semantics cleared, and the lock page is a full-screen `Dialog` (so it lies over any menu); Back sends Lede to the background. The phone's own box is the framework `BiometricPrompt` (fingerprint, face or the screen lock; no library). `AppLock.left/cameBack` lock again after the chosen time (prefs `lede_app_lock`, this phone only). The lock page is the style's opening as a still picture with `LocalOpeningQuiet` on, so it shows no counts. Alerts can keep headlines to themselves (`NotificationHelper.post`). The recent-apps picture is switched off while the lock is on (FLAG_SECURE before Android 13). Not behind the lock: widgets, the widget's set-up page, sharing a link to Read later. With "Lock again: at once", every system picker Lede opens locks it on return. |
| `brief/backup/BackupLock.kt`, `BackupPassword.kt` | **Backup password (26 Dec 2026).** Optional; card on Backup & move. `BackupService.create` seals the ZIP when it is on (`sealIfOn`), `restore(bytes, replaceLooks, password)` opens it (`BackupLock.plain`). File: `LEDEBK1\0`, rounds, salt, nonce, then AES-256-GCM over the ZIP, key by PBKDF2-HMAC-SHA256 (600,000 rounds); such files end in `.ledebackup`, and `tools/open_lede_backup.py` opens one on a computer. The password is kept sealed on the phone (`lede_backup_lock`, secret, in no backup) so automatic backups can use it; when it can't be read any more a backup fails, it is never written open. Restoring on another phone asks for it (`BackupPasswordAsk`); the first-run pages don't ask, they say where to restore afterwards. |
| `brief/accounts/ServerMarks.kt` | Stars and read marks made on a server account (Google Reader API, Fever) while it can't be reached: kept in `lede_server_marks` and sent at the next sync (`sendWaiting`), and a refresh leaves those stories alone meanwhile (audit F09 to F13). |
| `brief/feeds/ListedStories.kt` | **How new stories are told from old at a refresh** (audit F01): by their own address; where a feed's entries share one address or have none (many podcasts), by day and headline. What the clean-up removed stays away through notes of the same keys. |
| `brief/app/GoesOn.kt`, `brief/readlater/SavesGoOn.kt` | Work the reader asked for that must outlive the page (save, follow): `context.goesOn { … }` runs it in the app's scope and says what it returns; `SavesGoOn` does the same for the Read later sheet, one save per address (audit F93, F58). |
| `brief/feeds/add/PodcastDirectory.kt` | Apple iTunes Search / lookup / top charts in the phone's country store (after GlassCast, GPL-3.0); `entryOf` carries the artwork. |
| `brief/feeds/WebFeed.kt`, `brief/feeds/add/AddFeedsWeb.kt` | **Web page feeds** (after NewsBlur's Web Feed, done on the phone): stored as the page address + `#lede-web` (`=words` or a CSS selector for which stories). `WebFeed.build` finds the largest group of similar headline links with Jsoup and makes a `SyndFeed`; `RssHelper.searchFeed` and `queryRssXml` call it for such addresses. `WebFeedPane` is the tab (Find stories → preview → Follow this page). |
| `brief/feeds/add/AddFeedsOptions.kt` | `FollowOptionsSheet`: Options… on a site page (folder, full article, notify, Follow) over the same page; `SubscribeViewModel.quickFollow` takes `fullContent` and `notify`. |
| `brief/feeds/add/AddFeedsRefresh.kt` | Daily background refresh of remembered previews (Wi-Fi, charging, battery not low); with the packed snapshot (`assets/feed_snapshot.json.gz`, made by `feed-snapshot.yaml` once on `main`) it makes Add feeds open fast. |
| `brief/settings/SyncStatus.kt` | Feeds & sync parts (round 7–8): `SyncStatusCard` (last / next refresh from WorkManager, errors from the sync log, Refresh), `SettingsBackupItems` (Settings only: Save / Load), `PillRow` (a row with pill buttons, also used by the Everything backup card and OPML). |
| `ui/page/settings/tips/TipsAndSupportPage.kt` | **Help & about** (was Tips & support; after Smart RSS's page): app card with Check for updates, About (What's new, Take the tour, Show hints again, Report a bug, Source code, Licences), Updates, Storage (cache, saved AI summaries). Troubleshooting is no longer on the settings home. |
| `ui/widget/ArticleListWidget.kt`, `WidgetRepository.kt` | List widget after Smart RSS: `ListHeader` (icon, list name and unread count, Refresh via `RefreshFeedsAction`), rows with feed icon, age and a small picture (`ArticleDao.countUnreadIn…`). |
| `brief/motion/MenuJelly.kt` | `Modifier.menuJelly`: spring grow and squash for every dropdown menu (BriefDropdownMenu, AnimatedDropdownMenu); menus are solid `surfaceContainerHigh`. |
| `brief/motion/ListMotion.kt` | 9 Dec motion batch (fantastic-ios-animation, MIT ports): `LazyItemScope.ledeRowMotion(source, index)` on article rows (AMWave wave-in on open, animateItem + animateContentSize while `ListMotion.morphing` after a layout change, DisplaySwitcher); `RollingNumber` (JTNumberScroll) in Feeds count pills. |
| `brief/motion/MotionExtras.kt` | Prefs `lede_motion_extras`: Hold menu (Jelly/Flip), Pull to sync (Look/Elastic), Triage cards (Single/Deck), Opening a story, Pinboard, Tilt, Confetti (off). Similar stories is always the strip and the fan-out is gone (owner, 9 Dec). `MotionExtrasRows()` sits in Advanced settings → Motion. |
| `brief/motion/` others (9 Dec) | `StarBurst` (DOFavoriteButton, reading-bar star), `ShineText` (RQShineLabel, AI box), `PictureFlight` (preview-transition ghost picture, phones only), `SheetMotion` (`bubbleReveal` BubbleTransition; `SheetDepth.Track()` before every ModalBottomSheet + `sheetDepth()` on the app box, ZFDragableModal), `LedeToast` (SwiftMessages; `showToast` goes here while the app is in front), `TabIconMotion` (animated-tab-bar), `ElasticPull` (DGElastic), `RubberDots` (TKRubberIndicator, tour), `FollowButton` (TKSubmit, Discover), `Confetti` (SAConfetti, InboxZero), `MorphingText` (TOMS/LTMorphingLabel, list title), `FlipInColumn` (Context-Menu.iOS, Apache-2.0), `Modifier.popIn` (PopMenu, Add feeds source buttons). Every `delay()` is multiplied by `LedeMotion.factor`; springs use `LedeMotion.bounce`. Licences: `assets/licenses/MotionLibraries-MIT.txt`. |
| `brief/motion/` second batch (9 Dec) | `ThemeReveal` (wraps `AppTheme` in MainActivity: snapshot of the old look, circle cut from the last tap), `StepIn` (reading headline then text), `ListMotion.partAround` (Explode-style "stories part", `MotionExtras.open`), arc path in `PictureFlight`, `Shimmer` (`SkeletonRows/Article/Lines` replace spinners in Discover, Briefing, transcripts, reading page), `PinboardRow` in ListLayouts (`MotionExtras.pinboard`, shortest-column-first), `Parallax` (`listParallax` on list pictures, `tiltWithPhone` with a rotation sensor only while shown, `slowDrift` Ken Burns), `BriefArticleHero(scrolled=)` drift and blur, `PlayingMotion` (`PlayingBars`, `FillText` in NowPlayingPill). YouXianMing/Animations has no licence: ideas only. |
| `brief/motion/` gestures + haptics (9 Dec) | `briefExitTransition` in PaneTransitions folds the article towards its row (predictive back seeks it). `GestureHaptics` (Composition primitives, Android 12+, falls back to `LedeHaptics`): `resist` (PullToSync/PullToLoad), `swell` (FeedsPage folder, AI box), `land` (FollowButton, Triage undo), `hum` + `Modifier.dragWobble()` (FeedArrangeInPage). `DateScroller` replaces FlowPage's scroll indicator.  Shake to undo was removed (owner, 9 Dec). `LedeMotion.style`/`effectiveStyle`/`still` (Animation style; motion files check `LedeMotion.still`, not `BriefStyle.paper`). Inbox zero also fires from BriefFlowOverlays when the Unread list's last unread story is read. `Modifier.holdHint(enabled, interaction)` (HoldHint.kt): dotted ring plus a ring that fills over the long-press time, on hold-able round buttons (TopBarButtons segments, Triage share/auto-advance, Feeds expand/sort); `LocalHoldHint provides false` in the article's BriefTopBar, and the reading bar has none (owner). Tab ticks in CompactMorphTabs/`tabPillDrag`; fine seeking in PlayerUi `SeekBar`. |
| Uneven layouts, mixed folders, inline "more" (9 Dec) | `brief/list/ListShapes.kt` (one `UnevenLayouts` choice: Pictures pinboard, Cards and Text in uneven columns via `UnevenLayouts.kt`, Magazine rhythm; `mixedFolder`), grouping in `ArticleList.kt` `ledeListRow` (runs of one day in one layout, positions cached in `RunPositions`), per-feed look in folders through `LocalRowFeed` / `ListLook.rowFeed`, `InlineMore.kt` (feed text ends with "more", opens out with the article's own paragraphs). Settings in Advanced → Lists and Feeds page. |
| Long setting text (9 Dec) | `SettingItem.kt` descriptions wrap to 5 lines (`descMaxLines`), titles to 2; `SheetParts.kt` `ChoiceRow` subtitles to 5. Tour art and pages: `brief/tour/BriefTour.kt` (four pages in one `TourPage` frame; `MorphingArt` draws each page's shape in and, in Expressive, breathes it), replayable from Help & info → Take the tour. |
| `brief/tour/Interests.kt` | **What do you read about?** (8 Dec; replaced `TopicPicker.kt`): tour page `TOPICS`. Fifty interests as pills (`InterestPickerContent`), the first 17 shown, then "N more"; a card with the count opens **Review** (a sheet where each interest opens to its feeds with ticks). Data: `assets/interests.json`, made by `tools/make_interests.py` from NewsBlur's Android onboarding catalogue (MIT; up to 15 feeds an interest, kinds rss / newsletter / youtube / podcast / reddit). Reddit starts unticked. Next calls `Interests.apply`: follows the ticked feeds four at a time through `SubscribeViewModel.quickFollow(folderName = …)`, which finds or makes the folder only when a feed really goes there (YouTube and podcasts still go to their own folders), adds the interests' names to Discover's topics and their nearest Lede topics to the front of More topics. |

## 5. Builds, versions and releases

There is **no local build in the assistant's environment**: GitHub Actions is the compiler
(about 16 minutes for a Nightly).

**Test builds run on the owner's laptop only (owner, 6 Dec 2026).** Commit messages carry `[skip ci]` so
GitHub doesn't build every push; GitHub builds are for the Nightly or a release. A full rebuild takes
about 6½ minutes, small changes 1–2 minutes. If computer use isn't reachable, the owner builds himself:
branch widget → Update Project → OK, then ▶ Run.

**Faster test builds on the owner's laptop (Dec 2026, about 2½ minutes):** Android Studio on the
owner's Windows laptop has the repo at `D:\Repos\Lede` (project name "Reader", branch
`lede-test`), with the vivo V2537 on a cable. The assistant can drive it with computer use at
**click tier only** (no typing): branch widget (top bar) → **Update Project…** → OK (Merge) pulls;
the green ▶ at the top runs it on the phone as **Lede Dev**. GitHub sign-in may pop up in Chrome
(the owner approves it). Windows Settings / PowerToys windows can cover Android Studio and hide its
dialogs: ask the owner to close them. **scrcpy** (`Downloads\scrcpy-win64-v3.3.4\scrcpy-win64-v3.3.4\scrcpy.exe`,
full tier; resolve it by that path, it isn't in the app list) mirrors the phone so the assistant
can tap, scroll and drag (left_mouse_down / mouse_move / left_mouse_up with zooms mid-drag shows a
gesture frame by frame). scrcpy keys: alt+h home, alt+s recents, alt+b back. Don't drive the phone
while the owner is using it to chat.
**What works through computer use (6 Dec 2026):** scrcpy is granted as **"scrcpy - Shortcut"** (full
tier); `open_application("scrcpy - Shortcut")` brings it forward. In scrcpy a **right-click is Back**,
a **middle-click is Home**, the scroll wheel scrolls, a long press is left_mouse_down + wait 1.5 s +
left_mouse_up. **Sideways swipes don't register** and **typed text doesn't reach the phone** (tap the
on-screen keys). Maximise the scrcpy window and zoom on the phone area for README screenshots (the zoom
images land in the session's tool-results folder). Android Studio (click tier) in a 1456×819 frame:
branch widget about (207,14) → Update Project about (215,77); ▶ Run about (1001,15). Keep each batch
wait at 50 s or less (the bridge times out at 60 s). Update Project shows "Fetching…" at the bottom and
a "N files updated" notice when done.
(On a computer with Android Studio you can build normally: `./gradlew assembleGithubRelease`,
or `assembleGithubNightly`.)

**Laptop folders (19 Dec 2026).** `D:\Repos` keeps only what builds Lede: `D:\Repos\Lede` (main checkout,
branch `lede-test`, holds the owner's own uncommitted Gradle files: leave them) and `D:\Repos\Lede-reading`
(worktree used for integration builds; on 19 Dec it held `claude/project-thread-hb7am2`). Two more worktrees
are kept because they hold work not on GitHub: `Lede-build` (`lede-test-build`, 5 local commits ahead of
origin) and `Lede-daynight` (`lede-daynight`, one local WIP commit, the Day/Night menu row). `Lede-topicart`
was removed (its branch `topic-art-mockups` is on GitHub; its loose mock-ups were moved to
`D:\Repos\_scratch\topicart-mockups-2026-12-19`). Command-line build the way Android Studio does it: JDK is
`C:\Program Files\Android\Android Studio1\jbr` (note the **1**), then from the worktree
`gradlew.bat :app:assembleGithubNightly --no-daemon` (about 5 minutes); APK at
`app\build\outputs\apk\github\nightly\app-github-nightly.apk`. Run it detached (`Start-Process` with a
`cd /d <worktree> &&` prefix and full paths, or cmd can't find `gradlew.bat`) and log to a file.

| Workflow | When | What |
| --- | --- | --- |
| `build.yaml` "Build" | push to `main` (not when a push only changes documents: `.md` files, the README's pictures in `.github/assets` and `.github/readme`, issue templates, FUNDING or LICENSE) | Builds `githubRelease` and publishes a **GitHub release "Lede 1.0.0 (build N)"** (tag `1.0.0.N`), marked latest. N = this workflow's run number (also the versionCode). Release notes = the **last commit message on main** (so a merge commit with a full changelog becomes the release notes). |
| `test.yaml` "Test build" | push to **any other branch** (not documents-only pushes, same list as build.yaml) | Reuses build.yaml with `nightly: true`: builds **Lede Nightly** and replaces the single **"nightly" prerelease** (its notes = that commit's message). |
| `interest-icons.yaml` | push that changes `interests.json`, `tools/fetch_interest_icons.py` or the job file (lede-test only for now); by hand | Fetches an icon for every first-run interest feed and commits them to `assets/interest_icons` on the same branch. Builds nothing. |
| `clean.yaml` | by hand only | Keeps only the latest of everything: the newest release (and the Nightly), the newest run of each workflow (none of removed workflows), the kept releases' tags, and branches with work not yet in main (merged branches are deleted; never `main`). Starts as a dry run. |

Removed (Nov 2026): Read You's `build_pull_request.yaml` and `testing.yml` (they never ran: Read You update pull requests are opened by a workflow, which doesn't trigger others, and other branches are built by `test.yaml`), and `notification-preview.yml` with its script and the Nightly-only `DigestPreviewReceiver` (a one-off for the digest screenshots; in the git history if notifications change again).

**Size and build time (Nov 2026):** Nightly builds skip `lintVitalGithubNightly` (about a minute;
releases keep it). The APK is English only (`localeFilters += "en"` in `app/build.gradle.kts`; the
Languages entry in Settings is hidden), LiteRT-LM's 22 MB library is compressed in the APK
(`jniLibs.useLegacyPackaging = true`; Android unpacks it on install), stray jars and licence notes
are left out, and the fonts are slimmed by `tools/fonts/slim_fonts.py` (Google Sans Flex's unused
GRAD axis fixed at 0, renders identically; Literata kept to Latin, basic Greek and symbols). If you
update a font, run the script on the new originals. Where the time goes: R8 about 4.7 min, Kotlin
and KSP about 2.4 min, Gradle's own setup about 1 min.

**Version names:** Read You's version + build number: `0.16.2.9` = Read You 0.16.2, build 9.
Each build installs as an update (Obtainium works with the releases).

**Signing (changed 24 Dec 2026):** Lede has its own private key. It lives outside every repository, in
`C:\Users\Ansh\lede-signing\` on the owner's laptop (key, password file, rotation record, README).
**Never lose it, never print its password, never copy it into a repository**: without it no update
installs over the owner's apps.
- `signature/keystore_release.properties` (ignored by git) points a checkout's builds at the key. A
  checkout without it signs debug builds with Read You's public key, and such a build is **refused**
  by the phone (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`). Do not uninstall to get round that: ask the
  owner to copy the properties file into that checkout's `signature` folder.
- A release or nightly build without the file stops with an error (`app/build.gradle.kts`).
- `tools/sign_rotated.py <in.apk> <out.apk>` signs with both keys plus the rotation record. A phone or
  emulator whose Lede is still on the old key needs one such build; after that plain builds install.
- GitHub builds read the repository secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`
  (`lede`). Whether the owner has put the new key there is his decision; ask before relying on it.

**Before a build goes to the owner's phone or to a release:** `bash tools/check.sh` (Lede's unit
tests; stops on a failure). **To make a Nightly that may leave the laptop:** `bash tools/publish.sh`
(committed sources, tests, build, signer check, a copy with the rotation record; both land in
`dist/`). It never installs or uploads: those need the owner's word each time.

**Publishing so the phone updates itself (owner, 25 Dec 2026):**
1. Add a `Release` at the top of `WhatsNew.kt`, commit, `bash tools/publish.sh` (the build's number is the count of
   commits: `1.1.0.2071`, version code 2071).
2. `git push origin main`.
3. `bash tools/upload.sh notes.md`: replaces the one commit on the `builds` branch of `anshuly315/Lede-releases` with
   the APK, `release.json` and a README holding the download link. It refuses a commit that is not built or not on
   GitHub. `main` there (the starter feed) is not touched.
Lede Nightly reads `builds/release.json` at start and from Help & info > Check. Lede Dev is offered nothing (its
address does not exist on purpose). Builds up to r181 ask at an old address and need the download link once. GitHub may
serve the old `release.json` for about five minutes. Play Protect may ask to scan a new build (under a minute on the
emulator); opening Lede meanwhile cancels the install.

**Reading build results from the command line** (what the assistant did):

```sh
gh api "repos/anshuly315/Lede/actions/runs?head_sha=$(git rev-parse HEAD)" \
  --jq '.workflow_runs[] | "\(.id) \(.name) \(.status) \(.conclusion)"'
# Compile errors appear as annotations on the failed job:
gh api repos/anshuly315/Lede/actions/runs/<run id>/jobs --jq '.jobs[] | "\(.id) \(.conclusion)"'
gh api repos/anshuly315/Lede/check-runs/<job id>/annotations --jq '.[] | "\(.path):\(.start_line) \(.message)"'
gh api repos/anshuly315/Lede/releases --jq '.[0:2][] | "\(.tag_name) \(.name) \(.published_at)"'
```

The build also lists Kotlin warnings: **Brief You's own code should have 0 warnings** (Read
You's warnings are left alone on purpose).

**Usual flow for a change:**
1. `git checkout -b <topic>` from `main`; make the change; update README.
2. Ask the owner → commit → push → watch the Test build → the owner tries **Brief You Nightly**.
3. When approved: `git checkout main && git merge --no-ff <topic>` with a message like
   *"Brief You 0.16.2.N: …"* followed by a full changelog since the last release → push → watch
   the Build → report the release. Delete the merged branch.

**Planned next (agreed with the owner, November 2026), in this order:**
0. **Done (tested by the owner 16 Nov 2026): player round two, on `player`; merged to main with the approved changelog.**
   - Audio and video share one layout: seek row with the times beside it, then speed · back 30 ·
     play · forward 30 · sleep timer (both get speed and sleep). Audio card shorter (~176 dp:
     44 dp picture, 64 dp play). Video card: picture-in-picture and full screen as a small joined
     pair on the video's top corner, length in the other corner until it starts.
   - The pill keeps its picture; the full-controls sheet for a video shows the video large.
   - Videos keep their own shape: card, picture-in-picture (within Android's limits), full
     screen sideways only for wide videos.
   - Fixes: speed no longer carried from podcasts unless chosen for the video; a failed file
     shows "couldn't play" with Try again and Open in browser (also on the pill); `http://`
     addresses are tried as `https://` first (the app stays https only); opening
     picture-in-picture back into the app no longer pauses (pause only when the small window
     is closed, i.e. the activity is stopped); a finished episode's card no longer says
     "Picks up at" the end; no loading shape while paused.
   - Notifications: tapping the podcast or read aloud notification opens the playing article
     (and check the white overlay seen on the way); the podcast notification gets speed and
     stop like read aloud's.
   - Feed's picture or website icon: a small two-part joined button ("Feed's picture" |
     "Website icon", the one in use lit in `primaryContainer`, like the video player's joined
     buttons) under the address in Add a feed (only when the feed has its own picture; the
     icon at the top follows), and the same two-part button in place of Change icon's last
     button ("Use the website's icon"). Today the website's icon always replaces the feed's
     own picture.
   - Then: changelog approval, README picture for podcasts, merge to main.
1. **Done: one player for podcasts, read aloud and video** (mockups first), built on top of
   `background-loading`: Media3 in the background; podcasts and video get their own media
   notification, read aloud keeps its own (separate notifications, one thing playing at a
   time); the in-app controls and the "now playing" pill are shared; podcast
   episodes (the feed item's audio attachment, and `<audio>` in articles) and video files
   (video attachments, `<video>` in articles; YouTube stays in its own embedded player);
   speed, ±30 s skip, sleep timer, resume where you stopped, mark as read after a set share;
   a floating "now playing" pill above the bottom bar; video full screen and
   picture-in-picture, with Material 3 Expressive controls (wavy progress, shaped play button,
   joined button groups); its settings in *Settings → Usage → Audio and video*. Mockups:
   the "Brief You player mockups" canvas (claude.ai artifact). Fixes on the way: Read You takes a feed item's first attachment as its
   picture whatever its type (a podcast's MP3 became the list picture). Alongside it (from
   Twine, the owner's pick): a Comments button in the reader when a feed item links to its
   comments (RSS `<comments>`), sharing the player's database change. Then merge into `main`
   and release everything together, after the owner approves the changelog.
2. Update the dependencies on a new branch, one step at a time, each step a Nightly the owner
   tries before the next:
   - **A.** Build tools and Compose: Gradle 9.x, Android Gradle Plugin 9.5.x (its built-in
     Kotlin changes the build setup), Kotlin 2.4.x with KSP to match, compileSdk 37, Compose
     1.12 (BOM 2026.09.00 or newer), Material 3 1.5.0-rc01 (Expressive names and behaviour
     changed since alpha18: check every screen).
   - **B.** AndroidX libraries (Room, Paging, Lifecycle, Navigation, WorkManager, DataStore,
     Core, Activity, Browser, Media, Glance, Navigation 3, adaptive), OkHttp 5.x stable (it was
     on 5.0.0-alpha.12), Hilt, Telephoto, LiteRT-LM, Coil 2.7.
   - **C.** The big jumps, one at a time: Coil 3, Retrofit 3, AboutLibraries 15, MaterialKolor 5.
     Raising targetSdk (34) is a separate, tested step (edge-to-edge and back-gesture rules).
3. Optional: automatic update pull requests (Dependabot or Renovate) if the owner agrees. (A
   startup profile already exists: `app/src/main/baseline-prof.txt` covers all of the app's code;
   on a freshly installed Nightly it only takes effect after Android's background compiling.)

---

## 6. Pitfalls already hit (save yourself the time)

- **"Plugin … was not found" on `main` (0.16.2.38):** a download hiccup during a release build got
  "not found" saved in `main`'s Gradle cache, and re-running believed it. The build step now
  retries once with `--refresh-dependencies` when a dependency couldn't be resolved. A new commit
  on `main` becomes the release notes, so give a fix-up commit the full changelog.

- **Kotlin trailing lambdas:** adding a parameter *after* a function's last lambda parameter
  breaks every call that uses trailing-lambda syntax (happened twice: `GroupItem`, and
  `backPreviewTransition { … }` → use named arguments).
- **`@Composable` calls inside `remember { }` don't compile** (e.g.
  `colorScheme.surfaceColorAtElevation(...)` is composable in this code base): compute outside.
- **There is no `R.string.app_name`** (the app name comes from the manifest/build). Use
  `context.applicationInfo.loadLabel(context.packageManager)`.
- **Maven Central rate limits** (HTTP 429) can hit dependency downloads from some environments;
  Google's mirror `https://maven-central.storage-download.googleapis.com/maven2/` works.
- **New libraries must match the Compose/Kotlin versions** (Compose 1.11.1 from the stable BOM 2026.05.00, Material 3 pinned to 1.5.0-alpha18, Kotlin 2.2). Compose 1.12+ needs AGP 9.1 and compileSdk 37.
  E.g. the Haze blur library 2.x/1.7.3 needed newer Compose; 1.6.10 was the compatible one.
  (Blur was tried and dropped at the owner's request.)
- **Notifications on Android 16:** InboxStyle shows **6 lines max** and **drops bold spans**;
  MessagingStyle shows only ~3 messages without bold. (A stock-emulator screenshot workflow, `notification-preview.yml`, was used for this; it's in the git history.)
- **Things the owner rejected (don't re-propose without reason):** predictive "card" back
  animation for closing an article (caused issues — closing an article uses the 0.16.2.6
  behaviour), a blurred top/bottom bar, AI preloading, a ranked "daily briefing", stories mode,
  catch-up mode, listen mode, recap/quiz, notebook, a Delete button for saved articles (unstar +
  "Keep archived articles" removes them).
- **Saved articles (Read Later)** are starred, so "Keep archived articles" never removes them
  until they're unstarred and read.
- **A draw modifier that wraps a whole list redraws every row when it changes.** The scrollbar
  thumb (shows on open, moves as rows arrive, fades after 0.8 s) re-recorded the whole article
  list each time: 10–33 ms draw frames when opening a list. The scrolled content now sits in its
  own `graphicsLayer()` under the thumb (`VerticalScrollIndicator.kt`). Anything drawn over a big
  list or page that animates needs the same.
- **The article's web view must never scroll itself.** It sits inside the reading page's scroll at
  the article's full height; while the article grows it can be briefly shorter than its text, and a
  quick fling then scrolled the text inside it, under the heading. `WebViewLayout` puts it back at
  the top and asks for its height again.
- **Never create a value inside `CompositionLocalProvider(X provides …)`.** Read You's list pane
  handed down `Executors.newSingleThreadExecutor()` written in the provider: each recomposition of
  the pane (every tap, slide and back step) made a new executor, a new value for the whole list,
  so every visible row was rebuilt (and a thread was left behind). It's `remember`ed once in
  `ArticleListReaderPage` now. A changed handed-down value disables skipping for everything below
  (rows rebuilt with none of their own inputs changed are the sign of it).
- **Moving pictures inside the article web view are repainted every frame.** The pictures'
  loading shapes (an animated SVG) slowed scrolling and left blank frames on picture-heavy pages;
  they hold still while the page scrolls (`brief-scrolling` class, toggled from `Content`'s scroll
  state in `RYWebView`).
- **Restyling a long article repaints all of it** (100–240 ms frames). A picture colour that
  arrives after the article was handed to its web view only fades the screen around it; the
  article keeps the colours it opened with (`BriefReadingTheme`).
- **The first article after a start is cold.** A list's first three articles are tidied ahead
  (`FeedContent.prepareAhead`, cached by `forReaderInBackground`); tidying a tiny made-up article at
  start didn't warm it enough (removed). Don't warm the spare web view
  by loading a page into it: tried in 0.16.2.119, it flashed white on the first article and made
  its frames slower (99–162 ms), without making the page load sooner.
- **`ModalBottomSheet` opens its own window**; making and tearing it down costs 30–60 ms frames on
  the main thread. Triage's places sheet uses `brief/ui/InWindowSheet.kt` (`InWindowModalSheet`:
  Material's in-window `BottomSheet` + `Scrim`, same look and gestures) — it must sit in a
  full-window parent.
- **Lists are prepared on the press.** `FeedsPage` → `FeedsViewModel.warmList` →
  `ArticlePagingListUseCase.prepare(filterState)`: the pager is made (own scope) and its first page
  read while the finger is down; the filter change on tap adopts it when equal, so `LazyPagingItems`
  shows the cached rows on its first composition (Paging 3.3 `cachedPagingData`). A press that isn't
  opened has its scope cancelled. Rows reuse their article when a reload brings an equal one
  (`remember(item.articleWithFeed)` in `ArticleList`), each row is one accessibility node, and the
  long-press menu is built only once opened.
- **Articles are prepared on the press** (`brief/reading/ArticlePress.kt`, called from the row's
  pointer handler in `SwipeableArticleItem`): the view model's `prepareArticle` reads the article
  and tidies its text (taken by `initData` when the same one opens), the top picture is fetched
  into Coil's cache at the page's size, and the picture's colour is worked out (the reading theme
  uses a known colour from its first frame, no fade).
- **Article pictures are answered at once** (`brief/webview/WebViewClient.streamImage`): fetched on
  a small pool and streamed in. Waiting in `shouldInterceptRequest` held up the page's other
  requests (the reading font too: text invisible for seconds on picture-heavy pages).
- **Callbacks made inside a `LazyListScope` builder are new every time** (it isn't a composable,
  so nothing is remembered): every row recomposes. Make them in the composable (`onArticleClick`
  in `FlowPage`).
- **Don't build `Regex(...)` or Coil `ImageRequest`s per row per recomposition** — build once
  (`extractDomain`) / `remember` them (`RYAsyncImage`).
- **Nightly stutter log:** Help & about (was Tips & support) → *Copy stutter log* (`brief/perf/PerfLog.kt`): slow
  frames split by part, plus main-thread samples while stuck, plus "what happened" markers
  (`PerfLog.note`: new pager, list rows, row built, slide done, feed colour ready). On Android
  "draw" includes Compose measure/layout and building lazy rows; "wait before" = main thread busy
  before the frame.

---

### Lede pitfalls (November 2026)
- **Glass lens needs a corner shape.** Kyant's `lens()` throws on `RectangleShape`; use
  `RoundedCornerShape(0.dp)`, and skip the lens on square shapes (it streaks the bar's ends).
- **Never draw the web view a second time** (software `draw()` for a snapshot): the article blinks.
  Use `PixelCopy` of what is already on screen (see `GlassStill`).
- **Icons**: `Icons.Outlined.X` needs its own import line (`androidx.compose.material.icons.outlined.X`).
- **`hiltViewModel`** comes from `androidx.hilt.lifecycle.viewmodel.compose`, not `navigation.compose`.
- **`Modifier.composed` is not available here**; write a `@Composable fun Modifier.x(): Modifier`.
- **Gemini's error 400 can mean a bad key** (`API_KEY_INVALID`), not a bad request; `OnlineAi.errorMessage` checks the body. A retired model name answers 404: `complete` then picks a current model from the company's list once.
- **YouTube embeds need an https base URL** (`loadDataWithBaseURL`), or YouTube shows "Error 153".
- Older parts of this guide say "Brief You" for the app; read it as Lede.

### Reddit (26 Dec 2026, facts seen with real requests)
Reddit answers no app any more: RSS off since 17 Nov 2026, logged-out JSON refused, no new app keys since 31 Oct. Two services
bring its posts (owner: "go ahead with build for both"):
- **Open RSS** `https://openrss.org/feed/www.reddit.com/r/<name>/new/` (also `/top/?t=week`, `/user/<name>/`; searches answer
  503). No account, run on donations. **At each of its own looks it sees only the three newest posts** and puts them before the
  ones it had, ten at most: r/worldnews came as 23:01 22:56 22:40, 17:57 17:56 17:56, 11:56 11:12 11:10 ..., ten of fifty. So the
  posts of the answer before are always in the next one, and comparing the two shows no gap. Its looks are half an hour to 12
  hours apart (`<updated>` says when it looked, not when the last post was; `max-age` how long that is good for). Past that time
  it hands out the old copy once more and the new one a few seconds later, so Lede asks twice. One nobody asked for lately answers
  200 with an **empty** feed (`<generating>true`) and `max-age=3`, and has posts some seconds later. When fetching it takes longer
  than about 13 seconds the answer is **408**, "It's taking a while for this page to load", and its cache hands that same answer to
  everyone for the 20 minutes of its `max-age` (`OpenRss.Slow`: not asked again before they are over; r/astronomy, 26 Dec). Such a
  subreddit is followed all the same when Lede's own list of 6,600 has the name (`RedditRoutes.withoutPosts`): the bar and the Reddit
  page say when its first posts can come. A name the list doesn't have may be misspelt, and is not followed.
  **It can't read every subreddit at all times:** on 26 Dec
  r/technology, r/news, r/Android, r/space and r/worldnews were fresh; r/india was a copy of 8 November however often it was
  asked for (`Trouble.Stuck`), and r/cricket and r/medicine answered 503 in the night, "This feed is temporarily unavailable while it
  recovers", without a `Retry-After` (`Trouble.Down`: only that subreddit is left alone, 2 minutes, 8, 32, 2 hours, 6; a 429, or
  a 5xx **with** `Retry-After`, is a rest for all), and could be read again in the morning. Lede says its own name, asks one thing at a
  time, never before `max-age` is over, and asks less and less for a page that stays empty.
- **Redlisten** `https://api.redlisten.com/r/<name>/new.rss?limit=50[&after=t3_…]` with the reader's own key in the
  Authorization header. Free: 1,000 requests and 50,000 posts a month, two at once. `x-quota-used` tells the count **before** the
  answer. **An unknown subreddit answers 200 with an empty feed**, not 404. `subreddits/search.json` and `r/<name>/about.json`
  (icon) cost one request, no posts. **Never call `/v1/posts` without a subreddit** (random posts, also adult ones).
- Rules: addresses stay `https://www.reddit.com/r/x/.rss`; Automatic = Open RSS, and Redlisten first once the subreddit is busy
  and a key is there. Busy (`RedditRoutes.missed`): two looks of Open RSS that brought three new posts with a longer break behind
  them than the three took to come, or three posts in the hour before its first look (`rushes`); quiet again after two looks
  without that, or at 8 posts or fewer in two days on Redlisten. An old copy, and a subreddit Open RSS can't read, is passed over
  for Redlisten when there is a key, once a day at most, or always once it turns out to post more than Open RSS brings in a day
  (`A_DAY`). Without a key the feed's sheet and the preview say what is wrong and offer one. Time between two looks through Redlisten = the longer of 3 hours and (time left in the
  month × pages of all subreddits on the key ÷ requests left). At the limit nothing is asked until the month turns. A subreddit
  whose newest 50 posts span less than a third of that gets one page a look (`flood`). A Reddit app key, if someone has one,
  still comes first; a followed Reddit **search** works only with it.
- The key is in `lede_redlisten_key` (`SettingsFiles.secret`, excluded in both backup XML files), never in an address, a message or
  a log. Tests play both services (`RedditRoutesTest`); don't put a real key in them.

### Lede pitfalls (December 2026)
- **`LedeSettingsPage` replaces the lazy list**: an `item {}` lambda that uses `LazyItemScope`
  (e.g. `fun LazyItemScope.X()`) no longer compiles there; drop the receiver (done for
  `AccountConnection`). Pages with long lists (Filters, Notifications, Reading stats) still scroll.
- **Icons must be imported**: `Icons.Outlined.X` written fully qualified doesn't resolve (they are
  extension properties); import `androidx.compose.material.icons.outlined.X`.
- **Dependencies moved to Brief You's step B/C versions (6 Dec)**: Coil 3 (`coil3.*`, painter
  state is a StateFlow → `collectAsState()`, `.image?.toBitmap()`, `addHeader` from
  `brief/ui/CoilExtras.kt`, `SingletonImageLoader.get(context)`), OkHttp 5 (`okhttp3.coroutines.executeAsync`,
  `isSuccessful`, no `Platform`), AboutLibraries 15 (`.android` plugin); `nativePaint` in place of the deprecated
  `asFrameworkPaint()`. **Compose BOM stays 2026.09.00 (Compose 1.12)**: 2026.11.01 brings
  Compose 1.13, whose libraries need compileSdk 37.1 (checkAarMetadata fails on 37.0). Read You's unused originals
  (NotificationHelper, ReaderImagePage) had to change too.
- **The cloud session can compile but not assemble**: `assembleGithubDebug` kills the Gradle
  daemon there (memory). Full builds happen on the laptop.
- **`var x by mutableStateOf(...)` needs `import androidx.compose.runtime.getValue` and
  `setValue`** in that file. Missing them broke two CI builds (FeedSort, SettingsHeader).
- **Extension functions can't be called fully qualified** (`androidx...calculateZoom(event)` fails);
  import them (`awaitEachGesture`, `awaitFirstDown`, `calculateZoom`, `WindowInsets.statusBars`).
- **The reading page's top bar floats over the content**: `paddings.calculateTopPadding()` is 0
  there, so anything placed at the top of the article must add the status bar + about 56 dp itself.
- **Pull thresholds**: `PullToLoadDefaults.LoadThresholdFraction` is a fraction of the window
  height. 0.03 armed far too early (the owner disliked it); Smart RSS needs a clearly longer pull.
- **AI summary from a pull** must call `SummaryBox.open` (not `toggle`): a second pull closed it.
  `PullToLoadState.onRelease` must always animate back to 0 after an action that keeps the article.
- **sherpa-onnx 1.12.21** (the arm64 TTS AAR in `app/libs`) supports Piper (vits), Kitten and Kokoro
  (`OfflineTtsKittenModelConfig`, `OfflineTtsKokoroModelConfig` with `lexicon` and `lang`). Kokoro
  English uses its lexicon (`lexicon-us-en.txt` / `lexicon-gb-en.txt`, lang ""); other languages
  use espeak with `lang` = es, fr, hi, it, pt-br. Voice samples were made on a PC with the pip
  `sherpa-onnx` package and encoded with ffmpeg (Opus 20 kbps, ≤ 9 s).
- **An apostrophe in `strings.xml` must be escaped** (`what\'s new`): an unescaped one fails the
  resource merge ("Invalid unicode escape sequence") even though Kotlin compiled.
- **A function with an expression body (`fun f() = try { … }`) can't `return`**: make the branch an
  `if … else` expression instead (hit in `RssHelper.queryRssXml`).
- **`Icons.Outlined.Language` isn't in the core icon set** Lede uses; check an icon is already used
  somewhere in the app before using it.
- **A regex edit that puts a comment before `{` swallows the brace** (`BriefDropdownMenu(...) // x {`).
  Put comments after the brace.
- **`RadioDialog` runs an option's click before its dismiss**: a "More languages…" option can set a
  flag that the dismiss reads to reopen the dialog with the full list.
- **Glance widgets**: use a PNG drawable (`ic_launcher_pure`) for `ImageProvider`, not the adaptive
  `mipmap/ic_launcher`; keep widget bitmaps small (thumbnails 160 px, icons 48 px, only the first rows).
- **`workflow_dispatch` and cron only work once a workflow is on `main`** (feed-snapshot.yaml returns
  404 from `lede-test`).
- **Don't run `tools/settings_index.py`**: it damaged `SettingsIndex.kt` once. Edit entries by hand.
- **Artifact's AI summary styles were server-side** (`TLDRConfig` from its API); the prompts are not
  in the APK. Rebuild such features with Lede's own AI instead of looking for them.
- **Hindi in regular expressions** (25 Dec): Java's `\W` counts Hindi letters and vowel signs as gaps
  (write `[^\p{L}\p{M}\p{N}]`), and `\b` knows only English letters on the laptop's Java but not on Android.
- **jsoup's `selectFirst("li")` and `select("li")` count the element itself** when it is an `li`.
- **A full-screen `Dialog` is a window of its own**: call `PageWindowBars()` inside it (`brief/ui/InWindowDialog.kt`),
  or the clock stays white on a light page.
- **TalkBack in Compose**: choices use `Modifier.pickOne` / `pickAny`, rows that unfold `foldsOpen`, a dim cover
  `tapCloses` (`brief/ui/Selected.kt`); names cut to fit go through `WordCutText`, which tells them whole. A container with a
  `paneTitle` hides what lies under it, so it must not cover a shared header (the tour's Skip was lost that way).
- **WorkManager refuses a periodic job forced with `cmd jobscheduler run -f`** before its half hour is up: wait for it, or
  pull the Feeds page down.
- **PDFs are drawn in an isolated process** (`PdfService`, `:pages`): `AndroidApp.onCreate` returns first there
  (`Process.isIsolated()`); nothing in it may read settings or the database.

## 7. How to investigate problems (techniques that worked)

- **Picker icons** (`feeds/SymbolIcons.kt`) are Material Symbols (outlined, fill 0), stored as path data in `SymbolPaths.kt` and drawn with `ImageVector.Builder`; the stored `icon:<name>` keys did not change. (The "outlined" Material Icons have solid shapes, such as the paw, globe and note.) New icons: take the path from the `symbols/android/<name>/materialsymbolsoutlined/<name>_24px.xml` file of google/material-design-icons.
- **Number settings** use `brief/ui/NumberSheet.kt` (− / + stepper, slider, Custom value, Reset; `onReset` for settings that follow another, like the video ones). **Triage auto-advance** settings (action and delay, `TriageAuto` in `triage/TriageAuto.kt`, shown on the Usage page) share the `triage` SharedPreferences with the long-press delay menu; the screen reads the action once when it opens.
- **Reading page picture/video settings in the web view:** `brief/webview/MediaStyle.kt` adds the CSS Read You's `WebViewStyle` doesn't have (Maximize for pictures, the Videos page's corners/padding/maximize; `SAME_AS_IMAGES` = -1 means follow the Images values); subhead alignment is `--subhead-align` in `WebViewStyle`. The video preferences are in `ReadingVideoPreferences.kt` and registered in `DataStoreExt.kt`. CSS class names: `brief-box` is the picture placeholder (`ImagePlaceholders`), `brief-note` is a newsletter's boxed note — keep them apart.
- **Newsletter tidying** (`EmailContent.kt`) can be tried on a real email's HTML without a phone: copy the file into a small JVM Gradle project with `org.jsoup:jsoup:1.11.3`, stub `Article`, and print `tidy(doc, title)`. HTML of an email: politicalemails.org/messages/<id>/html_body (links are replaced by `#` there). The extras (buttons, boxes, dividers, logo and repeated-headline removal, kept "Read more") only run when the **Tidy newsletters** setting is on (`EmailContent.tidyMore`, loaded in `AndroidApp.onCreate`, switch in `NewsletterSettingItem.kt` on the Reading page). Buttons, bordered boxes and divider lines are noted from the email's styles before they are stripped, then styled by classes in `WebViewStyle.kt`; `forReader(html, link, title)` takes the title to drop a repeated headline.
- **Stutters / animation bugs:** ask the owner for a **screen recording**. Extract frames and
  timestamps with ffmpeg (`ffprobe -show_entries frame=pts_time`), compute frame-to-frame
  differences; a gap of > 12 ms between frames during an animation at 120 Hz is a dropped frame.
  Contact sheets (`ffmpeg -vf "fps=6,scale=160:-1,tile=10x4"`) show what happened when.
  Past causes: building a web view or heavy strings in the first frame of a transition, work on
  the main thread during an animation, three lists built at once, database writes mid-animation,
  stale data swapping in after returning to a screen, a list scroll jump after closing an article.
- **How the lists load (Brief You):** list and Triage queries leave the article text out
  (`'' AS rawDescription, NULL AS fullContent` in `ArticleDao`'s paging queries); the text is
  read by id where it is needed (opening an article in `ArticleListReaderViewModel.initData`,
  `ArticleText.withText`/`withTextOf` for the AI and the newspaper). Never write a list item back
  to the database whole. Reading times are worked out once per article in the background and
  kept in `files/reading_minutes.txt` (`ListReadingTime`). Triage loads 200 cards at a time and
  carries on after the rows used (`TriageSession.rowsUsed`); pressing a place in its sheet or a
  feed/group on the Feeds page starts loading on the finger-down (`brief/ui/FingerDown.kt`).
  The list screen's state is ready from its first frame and never the previous feed's list
  (`ArticleListReaderViewModel.flowUiState`).
- **Database versions:** version 8 adds the `(accountId, isUnread, date)` and
  `(feedId, isUnread, date)` article indexes (`AutoMigration(7, 8)`, built on the first start
  after the update). The list queries use a fixed `ORDER BY date DESC`, with `…Ascending` twins
  for the Unread sort setting, so the indexes can be used. Commit `app/schemas/…/8.json` from a
  local build when one is available.
- **Speed of pure code** (no phone needed): copy the Kotlin file into a small JVM Gradle project
  and time old vs new (done for reading time, FeedContent, the picture-loader CSS).
- **Notifications:** the removed `notification-preview.yml` (git history) ran a stock emulator and took screenshots.
- **Text that is cut off** (25 Dec, debug builds): `adb shell am broadcast -n com.ay.lede.dev/me.ash.reader.brief.dev.CutTexts`, then
  `adb shell run-as com.ay.lede.dev cat files/cut.txt` lists every text on the screen that isn't shown whole.
- **The settings search** (26 Dec, debug builds): with Settings open, `adb shell am broadcast -n
  com.ay.lede.dev/me.ash.reader.brief.dev.SearchWalk` opens every result in turn (about ten minutes, nothing is changed) and
  writes to `files/search.txt` whether its setting was found. Renamed a setting? Change `brief/search/SettingsIndex.kt` too;
  `SettingsSearchListTest` fails otherwise.
- **Never let a program tap by itself on the owner's phone** (25 Dec): one made for a check typed over the AI key in Lede Dev
  and changed settings. Use the two tools above, or single taps you have looked at first. Buttons of the same name exist twice
  ("Mark all as read" in the bar and in the strip below it).
- **Pages as pictures without a phone or emulator** (26 Dec): with `LEDE_FRAMES` set to a folder, `PagePicturesTest` draws settings
  pages and menus in the three looks, day and night, and `OpeningPicturesTest` writes film strips of the openings. Both also run
  without it, as checks: no text cut off, the first frame is the launch page, nothing jumps.
- **Tests that share the app's objects** (`BriefStyle`, `ArticleButtons`…) find what the test before left in them: call their
  `init`/`readAgain` first. `org.json` is empty in plain unit tests: use the Robolectric runner.
- **The page reader without a phone** (`brief/feeds/PageStories.kt`): it is plain Kotlin and jsoup, so it can be compiled alone and
  run on saved pages; compare the stories before and after a change over all of them, not on the one page being fixed.
- **Visual previews for the owner:** small HTML mock-ups rendered to PNG with Playwright/Chromium,
  or Claude's design canvas.

---

## 8. Starting a new chat (copy and paste)

> I maintain **Lede**, my own Android RSS reader: https://github.com/anshuly315/Lede (branch
> `lede-test`). Read `HANDOVER.md` first and follow its §2 rules (wait for my "build" before
> pushing, mock-ups before visual changes, keep the README updated, watch every build, plain
> language, work from real GitHub code when there is some, work in batches). Then read
> `claude/lede-roadmap-dec.md` in this project. Do **[Batch A / the batch I name]**: ask me all
> your questions for it in one message first. My phone: vivo V2537, Android 17, Local account.
> Android Studio and scrcpy are on my laptop (see HANDOVER §5).

## 9. Pending work

The live list is **`claude/lede-roadmap-dec.md`** in the claude.ai project (state, what waits on the
owner, the release polish pass). The older `claude/lede-roadmap.md` keeps the history and the
1 Dec list. The list below is older and kept for reference only.

**Older items still open (Nov 2026)**
1. Reading settings: font family chips, custom font, "apply font everywhere", Fast Reading.
2. (Done 8 Dec: sync accounts are back, see the 8 Dec batch.)
3. README screenshots: retake on the newest build.
4. Run `clean.yaml` (dry run first).
5. Dependency steps B and C (AndroidX, OkHttp 5.5, Coil 3, Retrofit 3, targetSdk).

## Security notes

- **Certificates are checked.** `cachingHttpClient` used to trust every certificate by default (Read You's behaviour); it now checks them normally. A self-hosted sync server with a self-signed certificate needs an option added before it can work again.
- **Scripts inside articles are blocked.** The reading web view's page (`brief/webview/BriefWebViewHtml.kt`) carries a content policy (`script-src 'nonce-…'`) with a new one-time key on each load; only the app's own `<script>` has it. Scripts the app runs from outside (`evaluateJavascript`: picture taps, Translate swaps) are not affected. Inline `onerror` handlers are blocked too, so a picture's fallback address is a `data-fallback` attribute that `ImagePlaceholders.SCRIPT` reads. Anything new that needs a script inside the page must go in that script or in `evaluateJavascript`.
- **Builds never use Read You's public signing key.** `build.yaml` stops when the `KEYSTORE_BASE64` secret is missing, and since 24 Dec 2026 a local release or nightly build stops without Lede's private key (see "Signing" in section 5). The owner's two installed apps were moved to the private key that day with a signed rotation; the full audit is `docs/AUDIT-24DEC.md`.
- **App lock and backup password (26 Dec 2026).** The lock keeps other people out of the app on an unlocked phone; it does not encrypt what Lede stores (the phone's own storage encryption does that). A backup behind a password can't be opened by anyone without it, Lede included; without a password a backup is an ordinary ZIP that holds feed addresses, stars and settings, never keys or passwords (`SettingsFiles.secret`).
- **Cloud backup leaves out the database, the AI model and the offline copies** (`res/xml/backup_rules.xml`, `data_extraction_rules.xml`).
- **The AI model download is fixed to one commit and one SHA-256** (`ModelDownload`: `COMMIT`, `SHA256`); the file is checked before it is installed. To use a newer model, change both together.

### Starter feed (2026-11-23)
A fresh install subscribes to Lede's own feed (`AccountService.getInitialFeed`), not ReadYou's
releases: `.github/assets/feed/lede.xml` plus its pictures, served from **main** via
raw.githubusercontent. To add a tip, edit that file on main (asset paths make no release). The
pictures are drawn by a small script (SVG → PNG with rsvg-convert) in the Lede palette.

### Lede 1.0 (2026-11-24)
- Version is `1.0.0` in `app/build.gradle.kts` (Read You base is still 0.16.2; the release notes
  say so). Release tags are `1.0.0.<build>`, titled "Lede 1.0.0 (build N)".
- `.github/release-notes.md` is put at the top of each release's notes; update it per version.
- Icons: the owner's glass SVGs in `.github/assets/icons/` are split into adaptive background and
  foreground PNGs per density (light for Lede, dark for Nightly); monochrome is a vector.
  Wordmark and README brand images are in `.github/assets/brand/`.
- Taglines: "News, understood." and "Read · Discover · Stay informed".

### 5 Dec 2026 batch (A + layouts + AI)
Pull fix (threshold 0.08, disc under the bars), article swipe 25% / flick 1100 px/s; View menu with
per-feed looks, Warm / Gray, eight layouts and pinch through them (lists, Discover 0–4 with
`cardLevel5`, Front page `BriefingLook` 0–4); article text size in the reading ⋮; AI summary styles,
clickbait titles, see fewer, blocked words (Filters' muted keywords renamed), topic picker. Not
done yet: a mark in a feed's options for feeds with their own look (done in push 1, see below).
Feedback round (5 Dec): compact bar pill can be dragged again (`CompactMorphTabs` now has its own
horizontal drag; it never registered tab bounds for `tabPillDrag`); View menu opens half height
without a scrim; Discover / Front page pinch changes size only past a step and saves on lift;
`SummaryLength` (Short default; cache key adds `|Short`/`|Standard`); style chips and length in the
summary box (`SummaryViewModel.runBox`); "Ask about it" → `SummarySheet(askFirst = true)`; import /
export icons; export files named `Lede-<version>-feeds/settings-<date>`.

### 5 Dec 2026 push 1 (View menu V1, Advanced, Feeds layouts)
View menu = V1: fixed header (title, scope chip, Style/Layout), a preview row (`ViewPreview`, an
`ArticleItem` inside `ListThemed(key)`), options scroll below; sheet height 60% of the screen,
no scrim. Theme row greyed in dark mode. Summary box: Short and Normal unless Advanced settings →
AI → *Summary length and style in the box* (`SummaryBox.showPill`, prefs `lede_summary_box` "pill");
then one "Short · Normal ▾" menu (Length and Style sections). Moved to Advanced settings: colour
scheme style + contrast ("Colours"), *List defaults* (the old Lists page: sticky header, grey out,
pull from bottom, always expand), Feeds page layout. Smaller page titles (`DisplayText` 24/16),
slimmer `SettingItem` rows (13 dp, 11 in groups), shorter non-sticky previews.

### 5 Dec 2026 evening (Batch C + D + feedback)
Catalogue grew to ~770 entries (`FeedCatalogue.Category` now 37 topics with a `Section`; entries have
`kind` (site, youtube, reddit, podcast, newsletter, bluesky) and `full`). New entries came from
ZetFeed (whole-article list → `full: true`, topics), RSS Aggregator's topics, GLAM CSV (378 feeds
updated in 2026, topic `museums`, grouped by Museums / Galleries / Libraries / Archives / More). Many
new addresses were written from the sites' known feed paths: the catalogue workflow runs on this
push and removes the gone ones (pull before the next push). TopicPicker keeps the original twelve
(`core`). "Medicine & psychiatry" is now "Medicine". Smart folders (Batch C's other half) not done.

### 5 Dec 2026 push 2 (Batch E motion)
Hold menu (lists, Discover, Feeds folders/feeds), article grows from its row and shrinks back
(`ArticleOrigin`), AI gist/Triage pill docks onto the bar while scrolling (`FlowActionsFab(docked)`),
SolCube spring pill is the default bar motion with a glow while held, Discover picture of the day
swipes to earlier days (`ForYouFetcher.pictureForDay`) with a melt, Discover in the picture's colours
(`DiscoverPictureTheme`). Opening animation still waiting for the owner's pick. Also: View menu full
height, plain theme switch, pulls 11%, a moving finger is no picture tap.
Feedback (5 Dec 15:25): hold menu moved into `BriefNavigationHost` (over the bottom bar) and drawn at 0.86
(`compactMenu`); View menu tighter (switches two per row, 40 dp choices); picture swipe uses Zenith's AGSL
morph (`brief/motion/FluidMorph.kt`, Android 13+, old melt below); docked pill rests 4 dp above the bar;
Discover Headlines use the lists' `HeadlineRow`; bar pill glow (`pillGlow`, compact bar halo);
`FullArticleChoice` (prefs `lede_full_articles`) reopens articles in full.

### 4 Dec 2026 build (lede-test ce362d89)
E-ink preview paper fix; Back returns to Discover / Front page; tap a followed site to unfollow;
pull like Smart RSS (article still, disc, no label); AI summary pull only opens; Gestures → Start
page; pinch Discover stories (compact / standard / large, `ForYouStore.cardLevel`); contrast guard;
Settings banner/icons follow the app colour and header style choice; voices (Studio = Kokoro,
Quick = Kitten, Lede = Piper) with names and samples, phone-engine voices named, Pronunciation,
Equalizer. `MODIFY_AUDIO_SETTINGS` added for the equalizer. Samples add about 0.8 MB.

### 6 Dec 2026 (lede-test 842ac20, built by the owner)
- Morning (installed and checked through scrcpy): Help & about; Troubleshooting split into Feeds & sync
  (status card, Backup) and Help & about (Report a bug, storage); list widget after Smart RSS; welcome
  page first in the tour; Add feeds start page fits one screen; one Translate button; steady View
  sheet; short language lists; README gallery of 16 screenshots (article text and pictures blurred).
- Afternoon (built by the owner 13:56): Translate on every article (tap = Languages' choice, hold =
  English or another); Web page feeds; live search with pictures in the source tabs and pictures for
  Lede's picks; Describe in two steps (Lede's list, then Search further); all sources in one row;
  site page Options… sheet; View menu pills; glow switch (Advanced, off; Glide default); visible off
  switches in light mode; Languages in one card; Feeds & sync tidied (round 8). Mock-ups: canvas
  rounds 7–9.
- Not yet checked on the phone: the afternoon batch (the owner tests and sends notes together).

### 6 Dec 2026 evening (roadmap 0 + 0b, built on the laptop)
New opening "Signal + lens" with its Advanced settings (style, final ring, reveal, background, Play
opening); Brief You catch-up (Notifications page, Read aloud as a media session with a lock-screen
card that keeps reading after the article closes, stats/AI switches, relative links, page height cap,
crash handler, 64 icons); dependencies to Brief You's versions plus LiteRT-LM 0.20 (Compose BOM
kept at 2026.09.00), targetSdk 37 with the local-network permission; update card; simpler Read aloud page
(Lede's voices / Phone's voices, Natural / Light / Classic, Indian names for Hindi voices, region names
and detected woman/man for phone voices); Lede's own haptics; article bars (Read aloud in the top bar;
Previous · Star · Full article · AI · Next, sideways article change); Add feeds search in place with the
Options card on the same page; YouTube and Podcasts folders in a Watch & listen section.

### 7 Dec 2026 (lede-test 25cb4f1, built on the laptop at 00:36; not yet checked on the phone)
- Relaxed round (`94d6d90`, owner's notes 00:18 and 00:23): a little scrolling is fine; pages should
  feel relaxed, not squeezed. Settings home roomier, with a description only on full-row entries;
  Expressive tiles soft and tonal again. Gestures, Feeds & sync and List defaults back to their earlier
  rows. List defaults preview shows two stories. Color & style keeps the top preview, adds a glass bar
  on it when glass is on, and puts the glass look slider under the switch. Wallpaper colours named
  Blend 1–3. Reading font chips removed. Help & about: nothing cut off. AI Gist / Triage pill: a gap
  above the bottom bar while not scrolling.
- Roomier round (`25cb4f1`, owner's note 00:49): sliders have more space; the bottom bar's size and
  spacing sit behind a "Size and spacing" switch; article bar slightly roomier. One slider style per
  design: `BriefSlider` (Classic thin line, Expressive slim track, Glass see-through) is now used by the
  glass looks, the View sheet margins and the custom colour brightness too. Reading Text, Title, Images
  and Video keep the preview in a `stickyHeader`. The Video page has a "Same as images" switch
  (`SAME_AS_IMAGES`); with it off, Video gets the same corner and padding sliders as Images.
- Files touched: `brief/ui/style/StylePreview.kt`, `ColourCard.kt`, `LookOptions.kt`, `BottomBarPage.kt`,
  `PinnedArticlePreview.kt`, `ui/page/settings/color/reading/*`, `ui/page/settings/SettingsHome.kt`,
  `TipsAndSupportPage.kt`, `FlowPageStylePage.kt`, `AccountDetailsPage.kt`, `AccountConnection.kt`,
  `brief/list/FlowFab.kt`, `BriefFlow.kt`, `ViewMenu.kt`.
- Pitfalls hit this round: `LazyItemScope` receivers on helpers that are called outside a lazy list
  (remove the receiver); fully qualified `Icons.Outlined.X` does not resolve (import each icon); the
  `not` operator for preference flags needs its import.
- Still open: phone check of this build (Settings home, Color & style glass, reading pages, Help &
  about, List defaults preview); owner's notes on the 6 and 7 Dec batches.

### 7 Dec 2026, 01:37 notes (built from the same session, after `25cb4f1`)
- Settings home is the earlier list again (`HomeSection`/`HomeRow`; the tile code is gone, `LedeFill.kt` stays for other pages). Short one-line descriptions. `LedeAdvanced.descriptions` (prefs `lede_advanced` / `descriptions`, Advanced → Descriptions) hides them on the home and, through `SettingItem`, on every settings row.
- Notifications page is now "Start & notifications" (`R.string.start_and_feeds`): `StartFeedsTriageSections()` (in `ui/page/settings/interaction/StartAndFeedsPage.kt`, the file name is historic) holds On start, Feeds page and Triage, moved out of Gestures; the search index points there.
- Reading page: shorter newsletter and picture-colour lines (`descMaxLines = 4`). Help & about storage tiles are full-width rows. Feeds & sync backup rows have icons (`PillRow(icon = …)`). Brain badge redrawn as two folded hemispheres.
- Pitfall again: fully qualified `Icons.Outlined.X` needs the explicit `import …outlined.X`.

### 8 Dec 2026 batch (owner's 8 Dec notes + RSS toolbox ideas; mock-ups https://claude.ai/artifact/NEYTFMXWRWmJdYxSifg9aS, Pocket AI https://claude.ai/artifact/YGGgiDubZcYNmUxPR7NBNF)
- Hindi: `WebViewScript` (Bold characters) matched letters only, tearing vowel signs (marks) off; now
  `[\p{L}\p{M}]+` and only Latin/Greek/Cyrillic words are half-bolded. `ReadingText.joinedScript` +
  `data-joined` on `<html>` set letter-spacing 0 for joined scripts.
- Translation: `wrapLooseText` in `brief/ai/Translation.kt` puts loose text (lines split by `<br>`) into `<p>`.
- `MediaPreview`: Maximise keeps corners. `ListLayouts`: Social/Audio/Pictures follow `BriefLook.imageSize`
  and `corner`. Custom colour applies live (`onTry`) and its sheet opens fully.
- `LedeFold` header = `SettingItem` (16 sp, `SettingIconTile`); Classic draws plain rows with a divider.
  Advanced → Look: `FeedsTitleSettings` (Logo/Name + name box via `AccountViewModel`) and
  `SettingsLookSetting` (`LedeAdvanced.settingsLook`, List/Tiles; tiles restored in `SettingsHome.kt`).
  Glass row hidden in E-ink. Day/night looks moved into `ThemeModeCard` (`DayNightChoices`); View sheet at
  night shows Dark/AMOLED. Slim colour preview draws a mini bar (glass when on). Hold the summary box's
  AI label to toggle the length/style pill.
- `brief/ai/PocketAiIcon.kt`: the new icon (Canvas; `PocketAiPrefs` Glow/Lede colours; rest, thinking,
  burst on ready and tap; below 40 dp simple; E-ink/motion off = still outline). `AiBrainBadge` uses it.
- Add feeds: `NewsBlurCatalogue` reads `assets/newsblur_catalogue.json.gz` (65k entries, packed from
  NewsBlur's `apps/discover/fixtures/popular_feeds.json`, MIT, licence in assets/licenses). Source buttons:
  Describe, YouTube, Reddit, Podcasts, Letters, Telegram, Web page, Popular, Trending, Google News (Bluesky,
  Medium, Mastodon buttons removed). `FeedCatalogue.find` searches NewsBlur too. Source tabs show NewsBlur
  lists with a category drop-down; Letters adds platform chips and Kill the Newsletter. Telegram = web feed
  of `t.me/s/name` (`WebFeed.telegram`). Web page pane offers RSS-Bridge detect when nothing is found.
  `PodcastIndex` (key/secret in Advanced → Add feeds) joins Apple's search.
- Discover: `GoogleNews` (editions, sections, search feeds); For you has edition, Top/Newest, sections;
  Trending has `SitesToFollow`. `PictureFullScreen` swipes days with `FluidMorph`.
- `FeedHealth` records feeds that fail; `BrokenFeedsNote` on the Feeds page after a week.
- Second round, same day (the leftovers plus the owner's 14:07–14:24 notes):
  - **Plain headlines** (`AiTitles` in `brief/ai/LedeAiExtras.kt`; switch in Advanced): headlines that look like
    bait (`looksLikeBait`) are rewritten one at a time by the AI and remembered.
  - **Watching a page** (`WebFeed.WATCH`, `watch()`): one entry whose link carries a fingerprint of the page's
    text (digits ignored), so a change makes a new story. **Ticking stories** in Web page: `WebFeed.hintFrom(kept, dropped)`.
  - Podcast search also matches NewsBlur podcasts by topic words (`SourceDirectory.topicMatches`).
  - **The muddy Settings page with colours other than Lede's**: Material's 2025 colours make `inverseOnSurface`
    a mid grey-brown by day with Tonal spot, Neutral, Vibrant and Expressive, and ~29 Read You pages use
    `surface onLight inverseOnSurface` as the page colour. `ColorScheme.readable()` now turns it back into a
    light page colour by day, raises primary/secondary/tertiary/error to 4.5 : 1 on the page and
    `onSurfaceVariant` to 4.5 : 1 on the darkest card. Settings home icons go through `readableOn`. A scratch unit
    test over 8 seeds x 9 styles x light/dark x contrast found no other failing text pair at standard contrast
    (to repeat it: build each scheme with `dynamicColorScheme(...).readable()` and print `contrastRatio` pairs).
  - Colour & style: By day / At night sit under a "Day and night looks" row that opens them (`ThemeModeCard`).
  - Settings tiles look: half tiles wrap to two lines ("Reading stats" was cut off).
  - **Discover → Follow** (`FollowPane` in `ForYou.kt`): Popular, Rising sites, Google News (edition, follow a
    search, sections as feeds), followed with `ForYouViewModel.followFeed(url, name)`. Popular, Trending and Google
    News buttons are gone from Add feeds; `GoogleNewsPane` and `AddPage.Trending` are left unused.
  - More topics tiles are 44 dp rows, icon beside the name (`TopicGrid`).
  - **YouTube** (`brief/webview/YouTubePlayer.kt`): `LedeYouTube.isTall` asks youtube.com/shorts/<id> (200 = a
    Short, a redirect = not) and the frame is 9:16 at 72% of the screen height; `FullScreenChrome` handles the
    player's full screen button (adds YouTube's view to the window, turns sideways unless tall).
  - **Pitfall: assets ending in .gz.** Android's build unpacks them and drops the ending, so
    `assets.open("x.json.gz")` fails on the phone (the NewsBlur lists were empty in the first 8 Dec build).
    Read them with `packedAsset(context, "x.json")` (`NewsBlurCatalogue.kt`).
  - **Later the same day (owner, 14:46–14:59):** the Follow tab was removed again (`FollowPane` deleted,
    `followMode` is a constant false). Discover's controls are one thin line (tabs + section menu + Tune button,
    or Today | This week for Trending; "Hot" is gone); edition, Top/Newest, topics, refresh and info are in the
    options sheet (`optionsVisible` in `ForYouPage`), which can also follow the section or your topics as Google
    News feeds. Mock-up boards "NEW · Discover…" on the 8 Dec canvas.
  - Full-screen picture of the day: `transformable(zoom, canPan = { scale > 1f })`; the pinch was eating the swipe.
  - Add feeds topic pages: grey placeholders while a site loads; **More in this topic** from NewsBlur
    (`TopicPage`); `Avatar` falls back to `icons.duckduckgo.com/ip3/<host>.ico` when no icon is packed;
    `FeedPreview.load` uses `RssHelper.findThumbnail` (media:thumbnail was missed, so many cards had no picture).
  - **The feed snapshot had never been made**: `feed-snapshot.yaml` and `site-icons.yaml` exist only on
    `lede-test`, so the daily schedule (default branch only) never ran; only a push touching the script or the
    catalogue starts them, and `[skip ci]` in the message stops that. Merge to `main` fixes the schedule.
  - **Trending moved to the Front page** (owner, 15:32, mock-up B): `FrontTrending` (`brief/feeds/add/FrontTrending.kt`)
    is an item under the header in `BriefingPage` (stories open through `ForYouViewModel.bringIn`; switch `AddFeedsPrefs.frontTrending` in Advanced); Discover has no tabs (`trendingMode` is a constant false, the
    Trending branches in `ForYou.kt` are dead code to clear out).
  - **Fonts (owner, 15:46–15:53):** ten more packed fonts, from the lists in Inoreader (Merriweather, Lora, Roboto,
    Ubuntu; Georgia is not free), NewsBlur (Noto Sans/Serif, Roboto; Chronicle, Whitney, Gotham are not free;
    Anonymous Pro and Open Sans Condensed left out) and FeedMe 4.13.1 (its list is in its string resources; it
    downloads Google Fonts). Files come from github.com/google/fonts, trimmed with fontTools to Latin and weights
    400–700 (instancer for the other axes, then subset; save and reload between the two or subset fails).
    New `ByLook` choice in `ReadingFontsPreference` and `BasicFontsPreference` is the default ("Matches the look");
    `resolved()` works it out from `BriefStyle`. A font added later needs: the file, a family in `brief/ui/Type.kt`,
    the preference object (value, name, tagline, family, `values`, `fromPreferences`), and for reading fonts the
    path in `brief/webview/RYWebView.kt` and serif/sans in `WebViewLayout.kt`.
  - **16:32 notes:** Discover starts on Top stories when there are no topics (`LaunchedEffect(topics.isEmpty())` in
    `ForYouPage`). First-run topics lead Add feeds' More topics (`TopicPicker.apply` sets `AddFeedsPrefs.tiles`).
    More topics is ten tiles, two across (`TopicGrid`, `TILE_COUNT = 10`), with feed counts including NewsBlur's.
    Settings Tiles look in Classic is outlined with no fill (`HomeTile`, `classicPlain`).
  - **Toolbox ideas built (owner, 16:42):**
    - Countries: `assets/country_feeds.json` (25 countries, CC0, from raw.githubusercontent.com/spians/awesome-RSS-feeds
      `countries/with_category/<Country>.opml`; the OPML is not well-formed XML, so it is read with regular
      expressions; names tidied by host; made by `tools/make_country_feeds.py <out.json>`). `CountryFeeds.kt`, Add feeds button 8;
      it starts on the SIM's country, then the time zone, then the phone's language setting.
    - Article repairs: `FeedContent.repairLikeFeedsweep` (lazy pictures and frames, `<picture>`, lite-youtube,
      noscript embeds, duplicate title heading, hidden blocks, sign-up/advert/author boxes, dead links, utm tags).
    - JSON Feed: `brief/feeds/JsonFeed.kt`, used in `RssHelper.parseFeed` and `queryRssXml`.
    - Podcast chapters and transcripts: `brief/media/PodcastExtras.kt`; addresses noted in prefs
      `lede_podcast_extras` as feeds are read (so only for episodes fetched from now on), shown under the player's buttons.
    - Rarely posts first: `SortMode.Quiet`, `BriefArticleDao.postsPerFeed` (30 days), `FeedOrdering.loadPosts`.
  - **Feeds page (owner, 16:42–16:45):** the sort sheet is two lines with drop-down menus (`FeedSortSheet`, `SortLine`;
    the old tiles `SortSection`/`SortTile` are unused). Holding a folder's arrow sets `FeedArrange.groupId`, which
    opens `ArrangeSheet` for that folder (`BriefFeedSortSheet`). **Settings is an overlay page from the left**
    (`LedeOverlay.Page.Settings`; `SettingsPage(asPage = true)` has no swipe of its own); `Route.Settings` remains
    for other entries. The old "pull right, let go, Settings opens" (`onSwipePastStart`) is no longer called.
  - **Add feeds by look (owner, 17:21):** `brief/feeds/add/AddLook.kt` holds the pages' shapes and fills
    (`AddLook.r(n)`, `AddLook.pill`, `addFill()`, `addBorder()`, `Modifier.addTile(shape)`); every fixed
    `RoundedCornerShape(n.dp)` and plain `surfaceContainer…` box in the Add feeds files now goes through them. New boxes
    there should too. More topics tiles are icon and name only.
  - **17:33–17:52:** E-ink greys for the Watch & listen rows (`tintOf` in `WatchListen.kt`) and the Saved card;
    Add feeds' source row is smaller (60 dp wide, 22 dp icons), Explore photos are 124 x 152, Countries uses the
    "location" icon; the All topics list has no feed counts and no source note. Five E-ink settings banner
    mock-ups (boards "E-ink banner A–E" on the 8 Dec canvas) are waiting for the owner's choice; `HeaderLook.Eink`
    in `SettingsHeader.kt` is where the chosen one goes.
  - **Looks pass (owner, 17:59):** `LedeMotion.bouncy` / `LedeMotion.bounce(ratio)`: every bouncy spring in the app
    (14 files) goes through `bounce`, so only Expressive overshoots; `MotionLevel.System` is 0 in E-ink; the theme's
    `motionScheme` is expressive only when `bouncy`; `PaperShapes` in `ui/theme/Shapes.kt` for E-ink (dialogs, sheets);
    `BriefDropdownMenu` is square with an ink outline in E-ink and has no jelly outside Expressive. New springs
    should use `LedeMotion.bounce`. E-ink banner C is in `SettingsHeader` (`einkBlock`, `einkTitle`; `halftone()` is unused).
    `SettingsStickySearch` (same file) is laid over the list in `SettingsPage` and pins the search box once the
    banner has scrolled away. The All topics list has its per-topic counts back; only the main page's tiles have none.
  - **Accounts and sync are back (owner, 18:14–18:19; mock-up boards "Accounts v2").** NOT yet tried against a real
    server: nothing in the cloud can sign in, so the first test is the owner's own server or account.
    - The 15 files removed on 22 Nov (`96c47b4e`) are restored from Read You as they were: `FeverRssService`,
      `GoogleReaderRssService`, `rss/provider/fever` and `greader`, the two API exceptions, the three add-account
      dialogs, the three connection sections, `GoogleReaderIdTest`. Changes on top: `executeAsync` comes from
      `okhttp3.coroutines`; the connection sections are plain functions; `RssService.get` picks the service by
      account type again; `ArticleListReaderViewModel` syncs one feed on a Google Reader account again.
    - `brief/accounts/AccountChooser.kt`: the page (banner, tabs Local / Self host / Service, rows) and the lists
      `selfHosted` and `services`. A row is an `AccountChoice` (name, API, address to fill in, hint, icon).
      **Adding a server or service that speaks Fever or Google Reader is one line in those lists.** Rows with
      `AccountApi.Later` would be shown greyed; none are listed now: Inoreader, Feedbin, Feedly and NewsBlur
      (each needs its own API code; Inoreader and Feedly a developer key) were removed by the owner on 9 Dec 2026.
    - Owner (21:56, on the phone): Local looked like a different page from Self host and Service. The banner used to
      shrink on those two (smaller title, no second line) and only Local's card had a heading. Now the banner is the
      same on all three and each card starts with the same kind of heading (icon tile + serif title).
      The banner's title is one line (26 sp) and the rows are a little tighter, so Self host's eight rows need little or
      no scrolling.
    - "What do you read about?" went through two arrangements on 8 Dec. 22:02: it needed scrolling, so the tour's
      shape was shrunk on that page. 22:26 (owner, after seeing it): it then looked unlike the pages before and after
      it. **Now:** the same big shape and title as every tour page; eight pills (`Interests.FIRST`) plus any others
      already picked, and "N more" opens all fifty in a sheet (`InterestPills`); the count card with Review
      (`InterestSummary`) is pinned above the tour's buttons. Review rows have icons (`FeedIcon`): YouTube and Reddit
      marks, otherwise the site's icon fetched from `icons.duckduckgo.com` by the site's name (`siteOf` drops
      "feeds." and the like, and gives up on podcast and feed hosting companies), over a letter or microphone tile.
    - **Icons for every feed in Review** (owner, 22:45: "many look empty"). `tools/fetch_interest_icons.py` finds each
      feed's own picture (YouTube: the channel's avatar; Reddit: the community's icon; others: the picture the feed
      names, such as podcast artwork, then the linked site's icons) and saves a 56 px WebP per feed in
      `assets/interest_icons/<first 12 hex of SHA-1 of the feed's address>.webp`. It runs on GitHub
      (`.github/workflows/interest-icons.yaml`: when `interests.json`, the script or the job file change, or by hand),
      because the cloud sandbox cannot reach the sites, and commits the icons back to the branch: **pull before the
      next push.** The push that starts it must not say `[skip ci]`. `FeedIcon` (`Interests.kt`) shows the packed
      icon first. First run (22:52): 497 of 720 packed, 452 KB; every YouTube channel but one and the podcasts came
      through, but **Reddit (161) and Substack (39) refuse GitHub's computers**. For feeds with no packed icon the phone
      looks the picture up itself with `SourceDirectory.artwork` (community icon, newsletter picture; remembered in
      `lede_artwork` prefs), then the site icon by name, then the mark or letter tile. The script also tries Google's
      and DuckDuckGo's icon services last, and no longer treats blogspot / wordpress.com / squarespace addresses as
      hosting companies.
    - Ten pills now show on the tour page (`Interests.FIRST = 10`, owner 22:45), a little smaller.
    - **Add feeds' source buttons** (owner, 22:45): two rows of four instead of a sliding row; icon only, the name
      shows under the icon on the chosen one (`SourceButtons`, `AddFeedsTopics.kt`). All tiles keep one height.
    - **Arranging on the Feeds page** (owner, 23:09 and "build" at 23:12; no mock-up, by the owner's word).
      `brief/feeds/FeedArrangeInPage.kt`: while `FeedArrange.target` is set ("" = the folders, otherwise a folder's id)
      the Feeds list is replaced by `FeedArrangeSection`: rows with a ⋮⋮ handle to drag, Done (Back also leaves), and
      for feeds a row of chips to change folder. Swiping a row left asks to unfollow the feed or delete the folder;
      the folder question offers "Keep the feeds (move to the default folder)" or "Unfollow all and delete" (owner's
      choice 3). The default folder cannot be deleted; no swipe at all where the account cannot remove feeds (Fever).
      Holding a folder's arrow: open folder → its feeds, closed → the folders. Holding the expand-all button beside
      "Feeds" opened `FeedSortMenu`, a two-level drop-down (replaced the same night by `FeedSortPanel`, see below).
      Advanced settings → "Hide the sort button on Feeds" (`LedeGestures.hideSortButton`). The sort sheet stays for
      the top-bar button, but its Custom no longer opens a second sheet. `ArrangeSheet` and `DragList` in
      `FeedSort.kt` are now unused (dead code, with `SortSection` / `SortTile`). **Not tried on a phone yet.**
    - What's new no longer shows over or after the first-run pages (`LedeTourHost` hides it while `LogoAnchor.away`;
      leaving `Route.Startup` dismisses it). Seen on the phone when the app's data had been cleared.
    - **Explore topics: ten cards, the most trending topics in the world** (owner, 23:20 and 23:34).
      `brief/feeds/add/ExploreTrending.kt`: 14 topics have a cover (World, Tech, Sport, Movies & TV, Money, Health,
      Science, AI, Gaming, Music, Food, Travel, Space, Books); the ten busiest show, busiest first. Judged on the
      phone, no server: Google News' Top stories in three English editions (US, UK, India) plus its seven sections
      (ten small feeds). A top story counts for the section Google lists it in and for the topics whose words are in
      its headline (`words`, whole words only); one that fits nothing counts as World; a story leading in three
      editions counts three times. Order: top stories held, then mentions in the other sections' headlines, then
      the fixed order (`topics`). Looked up when Add feeds opens (at most every three hours) and first thing in the
      daily Wi-Fi refresh (`AddFeedsRefresh.run`); kept in the `lede_add_feeds` prefs (`explore_order`,
      `explore_at`); offline or before the first answer the fixed order shows. The row only takes a newer order
      while it rests at its start. Test: `ExploreTrendingTest` (`rank` is plain Kotlin). **Limits**: "the world" is
      three English editions; the word lists are English and hand-picked, so a headline can be misfiled; World
      nearly always leads because it is also the rest. The sandbox cannot reach Google, so the look-up itself has
      **not been run against the real feeds, nor seen on a phone**.
      The covers are drawn for Lede as SVG (`tools/covers/art.py`, `art2.py`; `export_covers.py` renders them to
      372 x 456 WebP without the name and dark foot, which `ExploreTile` draws). The six Wikimedia photos are gone
      (three were replaced, Medicine / Museums / Languages left the row); `docs/photo-credits.md` says so. The app
      icon ideas in the same scripts were set aside by the owner ("forget about the icons for now").
    - **Holding the expand-all button** (owner, 23:50: "use something else unlike the drop down menu"; mock-ups on
      the canvas at y = 14952, A and B; owner 23:57: "this is better, go ahead with the build" → **A built**).
      `FeedSortPanel` (`FeedArrangeInPage.kt`) replaces `FeedSortMenu`: two lines open in the page under "Feeds"
      (Folders, Feeds in folders), each showing its order; tapping a line opens its orders as pills in place (the
      chosen one filled); Custom order goes to arranging. While open the button is filled and "Done" shows beside
      it; Done, holding again or Back closes it (Back first closes an open line). In the other Feeds layouts the
      small sort icon beside "Feeds" opens the same panel with a tap. (9 Dec: the top-bar Sort button and
      `FeedSortSheet` are gone.) **Not tried on a phone yet.**
    - Add feeds' source buttons made a little smaller at 23:18 (40 dp tiles, 20 dp icons).
    - **Opening animation on first run** (owner, 22:26): the mark flew to the top-left corner, where the Feeds logo
      had been for a moment before the first-run page covered it. `LogoAnchor.away` is true while `Route.Startup`
      shows; both openings then treat the landing spot as missing, so the mark fades where it stands.
    - **What's new** (`LedeTour.whatsNew`, id `1.1-c`) brought up to date at 22:27: Sync, Add feeds, Front page
      (Trending), Discover, the three looks, Backup; four new pictures at the end of `LedeTour.kt`. The first-run
      tour's words say the same things (`tour_restore_text`, `tour_triage_*`, `tour_ai_text`, `tour_calm_text`).
    - `AccountPreset` (same file) carries the picked row's name, address and hint into the restored dialogs.
      `AccountChooserHost` is the page plus the three dialogs.
    - Shown in two places: `Route.Startup` in `AppEntry` (chooser first, then the tour; a server account is signed in
      and synced before the tour starts, and the starter local account stays beside it) and `AddAccountsPage`
      (Settings → Feeds & sync → Add an account; the row is in `AccountDetailsPage`, which also has "Delete account"
      again when there is more than one). Switching accounts: tap the logo on Feeds (`AccountsTab`, never removed).
    - Row icons (owner, 18:35): Read You's one-colour marks in white on the service's colour (`ic_freshrss`, `ic_fever`,
      `ic_inoreader`, `ic_feedly`; `AccountChoice.brand`); the projects' own app icons for Miniflux, Tiny Tiny RSS,
      CommaFeed, Fusion, Feedbin and NewsBlur (`res/drawable-nodpi/logo_*.webp`, taken from each project's public
      repository; list and licences in `assets/licenses/ServiceLogos.txt`). BazQux and The Old Reader publish no
      open repository to take one from, so theirs is fetched from `icons.duckduckgo.com` when the Service tab opens;
      FeedFerret's icon was added at 22:06 (`logo_feedferret.webp`, from github.com/moby3012/feedferret, AGPL-3.0); the
      two "Other server" rows keep a plain mark. FeedMe's own icon files were looked at, not copied.
    - **Checked against FeedMe 4.13.1** (its sign-in code read from the package the owner uploaded, 8 Dec):
      - BazQux: FeedMe signs in at `https://www.bazqux.com` + `/accounts/ClientLogin` (Email, Passwd). Our preset
        now uses the `www.` name too.
      - The Old Reader: same Google Reader calls at `https://theoldreader.com`, but **its item numbers are 24 hex
        characters** (its own API notes say so), which Read You's code dropped as invalid: every article would have
        been thrown away. Fixed in `GoogleReaderAPI` (`isTextId`, `wireId`; `shortId` strips the prefix) with a unit
        test (`GoogleReaderIdTest.testOldReaderIds`). Feed icons starting with `//` get `https:` (as FeedMe does).
      - FreshRSS: `/api/greader.php`, as ours. Fever and the generic Google Reader calls match Read You's.
      - Inoreader: Google Reader calls at `https://www.inoreader.com` plus an app ID and key, signed in through
        Inoreader's own page (OAuth). Feedly: its own API (`/v3/...`) with a client ID and secret from Feedly.
        **FeedMe's keys are FeedMe's; they must not be copied.** Lede needs its own: Inoreader says password sign-in
        is closed to new apps and users should not be asked for their own keys; Feedly issues its client IDs itself.
      - Feedbin: plain API at `https://api.feedbin.com/v2/...` with name and password (no key needed).
        NewsBlur is not in FeedMe; its API is open too. Both are a new sync service each (about the size of
        `FeverRssService`). FeedMe also has Tiny Tiny RSS's own API and Folo.
    - **FeedMe's backup options** (for the owner's online-backup request): settings to a file, starred articles as
      CSV / JSON / Markdown, OPML, and reading stats synced to a private Google Drive app folder (Google sign-in,
      `drive.appdata`). Lede's phone backup rules (`res/xml/data_extraction_rules.xml`) already let Android back up
      settings but leave out the database. Mock-up board "Backup · online copy and export" (8 Dec canvas, y = 12000)
      shows three choices. **Owner (19:12): the phone's Google backup now, Drive and WebDAV later; add the starred export.**
      - `brief/backup/OnlineCopy.kt`: a switch in Feeds & sync → Online copy (off by default). On: the newest
        "Everything in one file" backup is written to `files/cloud_backup/lede-backup.zip` (now, then daily by
        `OnlineCopyWorker`), which Android's own backup uploads (the rules only leave out the database, the model and
        offline copies). Lede cannot choose when Android uploads or see that it did; over 20 MB the copy is not kept
        (Android's limit is 25 MB per app). A copy that Android brought back is told from one made here by
        `files/cloud_backup/made_by` against an id in `noBackupFilesDir`; it is offered once when the app opens
        (`OnlineCopyRestorePrompt` at the end of `AppEntry`) and stays as a row in Feeds & sync until answered.
        Google Drive and WebDAV were greyed "Later" rows there; since 9 Dec they are the cloud rows below. **Not tried on a phone**: the real test is turning it
        on, waiting for a Google backup (or `adb shell bmgr backupnow com.ay.lede.nightly`), reinstalling.
        Drive, when it comes, needs the owner to make a Google Cloud project (OAuth client for `com.ay.lede` and the
        signing key; FeedMe uses the `drive.appdata` scope through Google Play services).
      - **Cloud backup** (`brief/backup/cloud/`): `CloudBackup.uploadAll` is called by `AutoBackup.run` with the same zip
        and name it writes to the folder, for every connected `CloudTarget`, then prunes to *keep* by name. A folder is not
        required when a cloud is connected; the work then also needs a network. Card: `CloudBackupRows` under Online copy.
        Only `WebDavTarget` (Nextcloud or any WebDAV, app password; OkHttp MKCOL/PUT/PROPFIND/DELETE). Login in prefs
        `lede_cloud_backup`, left out of Android's backup and of Lede's file. **Owner, 12 Dec: Dropbox, OneDrive and
        Google Drive removed** (they were built on 9 Dec, PR #2, and needed developer registrations); don't re-add
        without asking. Restore needs nothing new (pick the zip from the cloud in the file picker).
      - Seen on the phone at 22:20 (build `18ac2768`): account page fits on all three tabs with every icon; interests
        page fits with room to spare (so 20 pills now show before "N more"); Review opens and lists the feeds. Two
        defects fixed after that look, not yet on the phone: the "JSON" button broke into two lines (`PillRow` is a
        `FlowRow` now, words never break) and the Google backup row's text was cut off (shortened).
      - `brief/backup/StarredExport.kt` + `StarredExportItem` (`BackupSettings.kt`): titles, links, feed, author, date
        and short summary; CSV cells that start with = + - @ get an apostrophe. Test: `StarredExportTest`.
    - **Startup interests** (owner, 18:41, from NewsBlur's "Explore interests"): NewsBlur's Android app (MIT) packs
      `onboarding_catalog.json`: 50 interests, 720 feeds (sites, YouTube, Reddit, podcasts, newsletters), up to 15
      each, and opens each interest as a list you untick from, into a folder you can rename. Boards "Startup ·
      explore interests" and "Startup · one interest" show the same idea for Lede's tour page
      (`brief/tour/TopicPicker.kt`). Four more options drawn at 19:15 (boards "Startup B · chips", "C · tiles",
      "D · list that opens", "E · one at a time", y = 12984; A is the first pair). **Owner (19:24): B, with D's tick
      list as Review. Built** as `brief/tour/Interests.kt` (see the code map). Not tried on a phone: the things to look
      at are the pills in the three looks, Review, and whether the folders and feeds arrive after Next.
    - Known limits: Read later already refuses non-local accounts (`ReadLater.kt`); Fever cannot add or remove
      feeds from the phone (the API has no call for it), so Add feeds and the first-run topics do nothing useful
      on a Fever account; self-signed certificates are still refused (see Security notes). Lede's own pages
      (Discover follow, Add feeds, Saved) have not been tried on a server account.
- Fixed 9 Dec (see below): the Colour & style sticky preview overlapping the page while scrolling.

### 9 Dec 2026 (lede-test, not built yet: the owner builds after approving)
- **Feeds: no Sort button in the top bar.** `BriefFeedSortSheet`, `FeedSortSheet` and `SortLine` are deleted, and with
  them Advanced → "Hide the sort button on Feeds" (`LedeGestures.hideSortButton`; the old pref key is simply ignored).
  Holding the expand-all button beside "Feeds" turns it into a filled sort icon (Crossfade) and opens `FeedSortPanel`;
  tapping it while open (or Done) closes the panel instead of folding the folders. `ArrangeSheet`/`DragList`/
  `SortSection`/`SortTile` in `FeedSort.kt` were already unused and are left as they were.
- **Color & style theme card** (`ThemeModeCard` in `ColorStyleParts.kt`): system theme off shows three tiles,
  Light / Dark / AMOLED black (`ThemeTiles`; Dark and AMOLED also set `AmoledDarkThemePreference`). The "Day and
  night looks" row (`DayNightLooksRow`) is hidden; holding the "Use system theme" row shows or hides it (state kept
  with `rememberSaveable` while the page is open). `SettingItem` got `onLongClick` for this (combinedClickable,
  its own `LedeHaptics.reveal()` buzz). The View menus and Advanced → Day and night are unchanged.
- **Preview bug** (seen on the phone, nightly 1.1.0.218, screenshots in `build/bugshots/`, not committed): the big
  preview was a `stickyHeader` that folded itself into the slim strip when `firstVisibleItemIndex >= 3`. A sticky
  header's height is part of the list, so near the end of the page (only reachable with the colour grid open)
  folding shortened the list by ~560 px, the list clamped its scroll back, the index dropped below 3 and the preview
  unfolded again; it was left full-size and pinned over the opened colours (only "Less" visible), or caught
  half-way. Now the preview is an ordinary item of fixed height, and `DesignSlimStrip` (split out of
  `DesignPreviewPager`) is drawn over the list in an `AnimatedVisibility` once half the preview has scrolled away;
  nothing about the strip changes the list's length. Also: `ColourCard`'s `open` is `rememberSaveable`, so More
  stays open when the card scrolls out and back.
- **Haptics** (`LedeHaptics.kt`): reads Android's `HAPTIC_FEEDBACK_ENABLED` (cached 2 s) and stays silent when it is
  off; the same kind twice within 80 ms buzzes once (Compose's long-press haptic plus a handler's own call); new
  `reveal()` (tick, tick, click; follows the Holds switch) for hidden options (long-press reveals, the seventh tap
  that unlocks Advanced, opening the Feeds sort panel) and `edge()`. `ScrollEdgeTicks(state)` ticks once when a list
  scrolled by a finger or fling reaches its top or bottom (every `SettingsLazyColumn` page and the Feeds list; not
  the article list, which has its own pull feedback); `PagerTicks(pager)` ticks as a pager passes a page (the
  Color & style design preview). `BriefSlider` ticks at each stop of a stepped slider and at both ends of a smooth one.
  Long presses through `combinedClickable` already buzz through `LocalHapticFeedback` (`LedeHaptics.feedback`).
  AI actions' drag handle buzzes as a row lifts. **Not built or tried on a phone yet.**

### 9 Dec 2026, later (lede-test-build)
- **Color & style slim strip** (`DesignSlimStrip`, StylePreview.kt): now the bottom bar itself, drawn from the bar
  settings (compact/full, Classic flat, corners, colours) over a strip of colour and headline lines, with real glass
  (`Modifier.glass` over a `layerBackdrop`, API 33+; a frost veil below) so the blur can be judged while scrolling.
  The design's name sits small at the start.
- **Hold the Colour card** (subtitle or card, `Modifier.holdToReveal` in `brief/ui/HoldToReveal.kt`: watches the
  Initial pass, a moving finger cancels, the release after a hold is swallowed so no swatch is picked) to show
  `SchemeStyleItem` and `ContrastSlider` under it; removed from Advanced → Look. Settings search: two `Extra`
  entries ("Colour scheme style", "Contrast") point to Color & style, and `ColourCard` opens the extras when the
  search target is one of them; `ContrastSlider` got `searchHighlight`.
- **Article heading** (`Metadata.kt`): source line (icon, feed · author) above the headline, date/time · reading
  time below it, in all looks (`LedeSourceLine` now pads below, `LedeDateLine` keeps its spacing to the body).
- **Feed colour line** (`brief/list/FeedColourLine.kt`): `rememberFeedLineColour` = the icon accent
  (`rememberFeedAccent`, already cached off the main thread) or a hue hashed from the feed name, themed with
  `FeedAccent.themed`; read stories at 30 %; E-ink: ink for unread, nothing for read. Drawn in the row's side margin
  (`feedLineInGutter`, no layout change) for Text/Magazine/Headlines/Social/Audio; on cards beside the text under
  the photo (`feedLineAtStart`). Pictures layout has none. View menu → On each story → "Feed colour line"
  (`ListStyle.colourLine`, on by default, per list or for all).

### 9 Dec 2026: downloads move to Lede-releases (so this repository can go private)

The installed app read two things from this repository: the update check (releases) and the
starter "Lede" feed (`.github/assets/feed/`). Both now point at the public repository
**anshuly315/Lede-releases**, so this one can be made private without breaking installed copies:

- `update_link` (main, github, nightly and debug values, and every translation, which still pointed
  at Read You) reads `api.github.com/repos/anshuly315/Lede-releases/releases/...`; the release page
  links in the update card and dialog use the new `releases_link`. Help & about links stay here.
- The starter feed is at `raw.githubusercontent.com/anshuly315/Lede-releases/main/feed/lede.xml`
  (icon and pictures beside it). `AccountService.moveStarterFeed()` runs at start-up and moves an
  existing install's starter feed to the new address. **Edit the feed in Lede-releases from now on**;
  the copy in `.github/assets/feed/` here is no longer read.
- `build.yaml` publishes Nightly and releases to Lede-releases with the secret `RELEASES_TOKEN`
  (it no longer passes `--target`, since the commit is not in that repository).

Owner's checklist, in order:
1. Create the token: github.com/settings/personal-access-tokens → Fine-grained → Generate new token;
   Repository access: only `anshuly315/Lede-releases`; Permissions → Contents: Read and write.
2. Add it here: Lede → Settings → Secrets and variables → Actions → New repository secret, name
   `RELEASES_TOKEN`.
3. Push this change and run a release (and a Nightly), so the published APKs know the new addresses.
4. Give installed copies time to update (everyone on the new version), then make Lede private.
   Older copies keep checking the old address and will stop seeing updates once it is private.

### 9 Dec 2026, evening (lede-test-build)
- **Crash opening a story** with Opening a story → "parts around": `ListMotion.partAround` ran an
  `Animatable` in `MainScope()`, which has no frame clock. It now uses
  `CoroutineScope(AndroidUiDispatcher.Main)`. Any animation started outside composition needs that.
- **Collapsed preview strip** (`DesignSlimStrip`): two rows, so nothing is cut off on a narrow phone:
  the design's full name with four palette swatches, then the slim bottom bar over a band of colour.
- **Colour scheme style previews**: the dots and contrast screens are built with
  `previewColorScheme(source, style, contrast)` from the colour actually picked
  (`currentThemeColorSource()`), the same path as the app's theme. They used to be seeded with the
  current theme's primary, so they matched nothing. The Lede colour ignores scheme styles (its own
  Fidelity / Tonal spot mix); the dialog now says so on its first row.
- **Hold ring**: `holdHint` (from lede-gestures) is on every `SettingItem` with `onLongClick` (its icon
  tile) and on a palette circle beside the Colour title; `holdToReveal(interaction)` feeds the ring.

### 9 Dec 2026, night (lede-test-build)
- **One selected look** (`brief/ui/Selected.kt`): `SelectedLook` (soft secondaryContainer fill, 2 dp
  primary ring, bold label; E-ink grey fill and ink ring), `Modifier.selectedLook`, and `LedeFilterChip`,
  which the app imports as `FilterChip`. Tiles, chips, swatches, choice rows and the bar's pill use it.
- **Hidden options on a held word** (`brief/ui/RevealTitle.kt`): `RevealTitle(text, open, onToggle)`
  draws a dotted pill round the word; a long hold (never a tap) unfolds the options under the card with
  `LedeHaptics.reveal()`; the outline fills while held and stays solid with a soft fill while open.
  `RevealSubtitle` is the section-title version. A `SettingItem` with `onLongClick` puts its title in
  the pill (pass `revealOpen`); the row and its icon no longer react to a hold. Open states use
  `rememberHoldOpen(keys)` (`HoldToReveal.kt`): fresh on each visit to the page, and opened by Settings
  search when it lands on one of `keys`. The panels are `HoldOptions(open, title) { … }`; their rows live
  in `brief/ui/style/HoldOptionGroups.kt` (moved out of Advanced settings).
  Words that hold options: Color & style → Design style (Motion), Theme mode (day and night), Colour
  (scheme style, contrast), Surfaces (glass looks and fine-tuning); Bottom bar → Look (bar motion,
  sliding tabs, pill glow); Reading page → Advanced (up next, reopen last, media and links); Lists →
  Article display mode (uneven layouts, mixed folders, inline "more"); Startup & alerts → On start
  (Feeds page, Front page, Discover, Trending, Add feeds extras); AI model → At start (summary box,
  Pocket AI look, plain headlines, AI instructions). Advanced keeps Settings look, header,
  Descriptions and Hide Advanced.
- **Opening tour** (`BriefTour.kt`): four pages (Welcome with Restore, What do you read about, Make it
  yours, Hold for more) in one `TourPage` frame and one card surface (`TourCardShape`). Topics are
  `InterestTiles` (`Interests.kt`), two columns, "All N topics" unfolds the rest. Restore's result is a
  small line under the buttons.
- **What Lede can do** (`LedeTour.whatLedeCanDo`, `LedeTour.showFeatures()`): one card per feature,
  shown after the first-run tour and from Help & info. Updates still show What's new (`WHATS_NEW_ID`).
  Back now closes the cards.
- **Renames**: Help & about → **Help & info** (question-mark icon; About is four matching tiles);
  Start & notifications → **Startup & alerts**, so the page title fits at full size (`DisplayText`
  shrinks titles that don't fit on one line, down to 22 sp; keep page names short).
- **View menu** (`brief/list/ViewMenu.kt`): Text size (titles and previews, 80–140 %) and Line spacing
  (line height of every list text; seen on previews and wrapped titles, 0.8–1.8×) are labelled sliders
  with a tick per step, over a live two-story sample (`ViewTextSample`) drawn with the list's styles; a
  muted line says when line spacing can't show (Headlines, or previews off).

### 19-20 Dec 2026: icon v3, Icon opening, top card looks (branch `lede-icon-build`, now merged into main and deleted; worktree `D:\Repos\Lede-icon` is on `main`)

Full note: `docs/HANDOVER-ICON.md` (read its "Status on 20 Dec" first). In short:

- New launcher, themed and notification icons; the four launcher shortcuts are no longer published.
- Opening animation: "Icon" is the default (Advanced settings → Motion → Opening animation → Opening: Icon / By
  style). In Classic the Icon opening has Signal's moment in the middle (`IconOpening(signal = true)`).
- Feeds top card: three looks (Lede art, Greeting, Plain) in Settings → Feeds page → Top card. Greeting is Brief
  You's animated card (`brief/feeds/HomeHero.kt`, GPL-3.0, credit kept), restyled per design style. All three frost
  with Glass on (`CardGlassLight`).
- Feeds page settings lost the Filter bar's Style and Horizontal padding rows (duplicates of Bar & buttons).
- Based on `757e8b5c` + the "r36" fixes; pushed; not merged anywhere. From 20 Dec this is the one working branch:
  the Duet thread (Add feeds, polish) continues here too.
- Settings clean-up (20 Dec, `fb5ebfef`, `2541e5ce`): each setting in one place, one name each, Settings home
  regrouped (Feeds page under Look & feel, Backup & move under You), settings search brought up to date.
- Widget previews (20 Dec, `8f9176ed`, `75c4ba18`): the launcher's widget list shows a small sample of each of the
  seven widgets (previewLayout, Android 12+), in the phone's colours.
- Merged into main on 20 Dec (`2f59b5da`, then `2c15e05f`). Branches cleaned the same day: GitHub keeps only
  `main` and the owner's `lede-test`; `lede-icon-build` and about 60 other merged or superseded branches were
  deleted after a line-by-line check that their work is on main. Work continues on `main` in `D:\Repos\Lede-icon`.

### 26 Dec 2026, evening: second audit's repairs, app lock, backup password, Pause

- Report and what was fixed after it: `docs/AUDIT-26DEC.md` (section 14 has every commit, what was tried on a device, what is open, the scores).
- Published: **1.1.0.2146** from `658158b3` (Lede-releases `builds`), with the Reddit work (Open RSS, Redlisten) that had been local only. Tests at that commit: 747, 0 failed.
- **Pause** (owner: "is there ability to exclude folder / feeds from sync ?"): a feed's sheet has "Refresh: On | Paused" (`RefreshLine` in `brief/feeds/FeedSheet.kt`), a folder's hold box a Pause/Resume button (`FolderHoldCard`, `Paused.setAll`). Only where Lede reads the feeds itself. A paused feed is also skipped when it alone is refreshed by hand.
- Database questions about one feed carry `+accountId` (audit F99): don't take the plus away; `OneFeedQuestionsTest` reads SQLite's plan for each.
- Still open: F90, F86, F39; one more index (F100) needs the owner's word; the words-and-small-things list; Lint into the gate; then the Hindi translation (owner's choice for "App language"), the clean-up of GitHub, laptop and phone, and the repository makeover (nothing of the makeover is pushed before he says so).
- Emulator: `Lede_Fold` is stopped by its process id (`adb emu kill` over `localhost:5585` does nothing). For the lock it needs a PIN: `adb shell locksettings set-pin 1234`, afterwards `locksettings clear --old 1234`.
- **Text blinking in the web view (26 Dec, owner's phone).** The article's web view is as tall as the article; Chromium draws it in very tall tiles and allows it memory by how much of the view is on screen (`browser_view_renderer.cc`: 20 x 4 bytes x the visible width x height). Anything that repaints on every frame inside such a tile (a GIF, the loading shape of a picture) makes the whole tile be drawn again, and with only a strip of the view on screen (under a long headline, a tall photo or the summary card) the text is blank on every other frame. Shown on the phone with a test page: with a GIF 34 of 36 frames changed, without it none. `MediaStyle` and `ImagePlaceholders` give what moves a layer of its own (`will-change: transform`); `MovingPicturesTest` keeps those styles. **Filmed on the phone afterwards (Lede Dev, debug build of the fix):** the test page at four places, 0 text-sized changes in 37 to 41 frames each, only the GIF's own corner moving; the owner's article at the place he reported, 0 in 117 frames (before, in the published 1.1.0.2113: 95 of 151 and 173 of 321). It can't be tried on the emulator: there the web view draws in software (`WebViewLayout`), and a tall article's text doesn't show at all ("too large to fit into a software layer"). To try it: share a long page with a GIF near its top into Lede, scroll until only part of the text shows, film a few seconds and compare neighbouring frames. Other things that repaint a tile (a picture arriving, a translation being put in) can still blank the text for a frame at such a place; an animated WebP isn't caught by the style.
- Seen in the same article, not changed: the headline runs over the blurred strip of the top photo once the page is scrolled (the 9 Dec drift-and-blur in `BriefArticleHero`; a mock-up is owed before changing it), and a site's leftover animated button stays in a saved page.
