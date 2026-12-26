# Lede technical audit, second round (26 Dec 2026)

Audited at commit `eccc568f` (branch `reddit-feeds`), test build r229 and the signed build 1.1.0.2113.
No source file was changed during the audit. Eight faults found on the way in the part being built were fixed with it; they are listed at the end of section 5.
The first round is `AUDIT-24DEC.md`; this one starts where that ended.

## How to read this

- **Confirmed**: seen in a run, on a device or through a test that uses the app's own classes.
- **Confirmed (code)**: the code at the line given can do nothing else, but I did not run it.
- **Seen**: noticed on a device, small.
- **Potential**: the code allows it; not reproduced.
- Paths are under `app/src/main/java/me/ash/reader/` unless they start otherwise. Line numbers are for the commit above.
- Severity is about readers: HIGH closes the app or stops a main function; MEDIUM loses work, says something untrue or costs battery; LOW is a small wrong; INFO is worth knowing.

## 0. What was done, and what was not

Done: a survey by script of all 826 Kotlin files (165,096 lines); hand reading of the feed reader, refresh, database, server accounts, backup, reader pages, web clients, read aloud, player, filters, alerts, widgets, Discover, Front page, Add feeds and AI parts; throw-away tests (23) through the app's own refresh, import and server classes; an odd feed of 25 broken stories; odd calls to the exported screens; a heavy test with 200 feeds and 11,500 stories; Android 17 and Android 11 emulators; the owner's phone (Lede Dev only) for Reddit, offline, openings, processor time; Lint; a scan of 351 libraries; a look at a real backup file.

Not done:

- A real folding phone (sizes were tried on emulators).
- A real FreshRSS, Miniflux or Fever server: a stand-in on the laptop was used.
- Reading every line. Scans find known patterns; they don't prove that no other fault is left.
- Online AI on the phone today: its key was lost during a test on 25 Dec and waits for the owner.
- Three of the 25 odd stories (1, 7, 9) were listed but not opened by themselves.

## 1. Summary

Lede does what it shows: no placeholder, no invented data, no dead button was found, and all 216 settings the search offers lead to their setting. It carries 200 feeds and 11,500 stories without trouble. Certificates that lead nowhere are refused, a story's scripts don't run, no key is in the code or in a backup.

What was found falls into five groups:

1. **Lede can close where it should say a sentence** (F33, F82, F104 for everybody; F07, F08 for server accounts; F12 at every start, rare). Each has a short fix.
2. **Work lost without a word**: Undo of a big "Mark all as read" (F111), Save for later and Follow in Discover when the page is left at once (F93), Read later when the sheet is closed early (F58), new episodes of many podcasts (F01), long feeds on Android 10 and 11 (F02).
3. **Server accounts are the weakest part** (F07 to F13, F15). Local accounts, which the owner uses, are not touched by these.
4. **One security point worth fixing soon**: a story can open the browser by itself (F34). The rest are small: three keys kept as plain text (F62/F106), a missing warning (F61), open backups (F107, a password is being added).
5. **Battery and speed**: a refresh with nothing new costs almost as much as a full one (F86), a hidden animation (F89), decorations drawn too often (F90), slow questions in very large libraries (F99).

Counts: 0 critical, 7 high, 29 medium, 44 low, 19 notes; 8 more were found and already fixed.

**Health:** good for daily use with a local account; not yet ready to be handed to strangers, mainly because of group 1 and 3.

## 2. Architecture

| Item | Finding |
|---|---|
| Size | 826 Kotlin files, 165,096 lines: Lede's own `brief/` 457 files, 115,448 lines; inherited 369 files, 49,648 lines. 49 files over 600 lines, three over 1,000 (`FlowPage.kt` 1187, `ArticleDao.kt` 1125, `ArticleItem.kt` 1043) |
| Shape | One module. Compose screens, 19 view models, settings in singletons with their own files (all opened through one door, `ledePrefs`, a test guards it) |
| Rules kept by tests | `ArchitectureGuardTest`: no page fetches from the web or reads the database itself, no new file over 1,000 lines. `SettingsFilesTest`: every settings file is listed as backed up, kept here, or secret |
| Data | Room v9 (nothing changed in this round), a second small database for media |
| Background | WorkManager only. No scope in the app has a handler for what goes wrong: the root of F07 and F08 |
| Weak spots | New stories are told from old ones by address only (root of F01, F23); two code paths for read marks, only one of them tells a server (F15); errors become "empty" on the way up (F50, F72, F73) |
| Unfinished or unused | `brief/brand/RssSignal.kt`, 13 texts, one `TODO()` in the list widget (F105) |

## 3. Features

No feature is a placeholder and none is missing behind a button.

| Feature | State | Evidence |
|---|---|---|
| Feeds page, folders, counts, hold menus, feed sheet | Works | Emulator r229, phone r229: opened, folder made, feed held, sheet changed |
| Follow a feed by address, import (OPML) | Partly | A pasted address and 200 feeds in 20 folders came in; folders inside folders are left out (F05), the default folder's feeds move (F21) |
| Refresh of a local account | Partly | Phone: 36 feeds, by hand and by itself every half hour; no doubles in the followed subreddits. Not for podcasts without episode addresses (F01) nor very long feeds on Android 10, 11 (F02) |
| Add feeds: Web page | Works | WHO outbreak news: 40 notices; 365 saved pages of 184 sites in tests; AIIMS live |
| Add feeds: YouTube | Works | Emulator r228: searched, a find opened and back |
| Add feeds: Letters, Telegram, Places | Not checked on a device this round | Letters worked on the phone on 24 Dec; Telegram and Letters have tests; Places was read in the code (F52, F93) |
| Add feeds: Podcasts | Partly | Works; a refusal by Apple reads "Nothing found" (F50) |
| Add feeds: Describe | Partly | Works, but "On YouTube" never finds anything (F53) |
| Communities: Reddit, Lemmy, Mastodon and others | Works | Phone r229: three subreddits followed, two refreshes, Undo, offline, wrong key; Lemmy and Mastodon followed on 24 Dec, previewed now. A later refresh with a new post is being watched. A saved Reddit search still needs an app key |
| Discover | Partly | Opens, reads, follows; leaving at once loses the work (F93); starts with the owner's topics (F69) |
| Front page | Works | Emulator: 11,500 stories; phone |
| Story lists, search, sorting, mark all read | Partly | 10,013 stories marked at once; Undo is slow and can stop half way (F111) |
| Reader, page inside Lede, full article | Works | 22 of 25 broken stories opened without a crash; phone; offline page shows Android's own error (F85) |
| Links and pictures in a story | Broken for two cases | A link without an app (F33) and saving a picture offline (F104) close Lede; everything else tried worked |
| Notices and PDFs | Works | Phone and emulator, 25 and 26 Dec |
| Summaries and Ask, on the phone's own AI | Works | Phone, 25 and 26 Dec (a notice summarised, a feed sorted into its folder) |
| Summaries and Ask, online AI | Not checked this round | Worked on 24 and 25 Dec; the test copy's key is gone |
| Read aloud, three kinds of voice | Partly | Plays; doesn't pause other sound (F26) |
| Podcast and video player | Works | Played on 24 Dec; code read again now, no fault but F27 |
| Triage | Partly | Works; Undo after Save can take a star (F66) |
| Read later | Partly | Saves; lost when the sheet is closed while saving (F58) |
| Blocked and watched words, duplicates | Partly | Emulator: blocked at once, logged; still announced (F88); hit inside Hindi words (F20) |
| Alerts: digest, set times, one feed, watched words | Works | Phone 25 and 26 Dec; emulator now |
| Seven widgets | Works | Emulator, 24 and 25 Dec; code read again now |
| Backup, restore, automatic, Google, Nextcloud | Works | Emulator: made, opened, restored, automatic, Google's copy made today. Nextcloud not tried with a server |
| Openings in three looks, first run, tours, What's new | Works | Phone, compiled copy, filmed; emulator Android 17 and 11 |
| Settings, search, reset to the look's defaults | Works | 216 of 216 finds lead to their setting; `LookResetTest` |
| Update inside Lede | Works | Emulator, published build, 25 Dec |
| Server accounts (FreshRSS, Miniflux, Fever) | Partly | Sign-in and refresh with a stand-in server; offline changes close Lede or are lost (F07 to F13, F15) |
| Offline | Works | Phone: opens, reads, says so in words (but F85) |
| Tablet and folded sizes | Works, not on a real fold | Emulators, 25 Dec |
| TalkBack | Works | Phone and emulator, 25 and 26 Dec, page by page |

## 4. Issues: high and medium

No critical issue was found.

### High

#### F33 · A link no app can open closes Lede

| | |
|---|---|
| Category, state | Stability; confirmed. Size of the fix: small. Depends on: none |
| Where | `ui/ext/ContextExt.kt:155`, `infrastructure/compose/UriHandler.kt:109` |
| Steps | Follow a feed whose story holds `magnet:?…` or `tg://…`; tap that link (emulator, r229, 12:00:06 and 12:01:17; web renderer). |
| Expected | "No app can open this link." |
| Actual | Lede closes (`ActivityNotFoundException`). |
| Cause | The `catch` block shows its message and then calls the same `startActivity(intent)` again, unguarded. Inherited. |
| Fix | Guard the second try and say it in words; the three https openers without a guard (F37) go the same way. |

#### F82 · Opening a story that is no longer on the phone closes Lede

| | |
|---|---|
| Category, state | Stability; confirmed. Size of the fix: small. Depends on: none |
| Where | `ui/page/adaptive/ArticleListReaderViewModel.kt:460` |
| Steps | Send an unknown story id to MainActivity, as an older notification does (emulator, 12:15:03). Other ways there: a widget row, the watched-words log, the player's notification, after the story was cleaned up or its feed unfollowed. |
| Expected | "This story is no longer on the phone", and the list stays. |
| Actual | `NullPointerException`, Lede closes. |
| Cause | `findArticleById(id) ?: listItem!!` with neither there. Inherited. |
| Fix | Treat "not there" as an answer of its own. |

#### F104 · Saving a picture that can't be fetched closes Lede

| | |
|---|---|
| Category, state | Stability; confirmed. Size of the fix: small. Depends on: none |
| Where | `ui/page/home/reading/ReadingPage.kt:591`, `infrastructure/android/AndroidImageDownloader.kt:36` |
| Steps | Open a story's picture in full screen, lose the connection, ⋮ › Save (emulator, 13:20:40). |
| Expected | The picture is saved from the phone's own store, or "Couldn't save the picture". |
| Actual | Lede closes. (Also: whatever a server answers, a 404 page too, is stored as a picture and called saved.) |
| Cause | `onFailure = { th -> throw th }`, left there on purpose with the note "FIXME: crash the app for error report". Inherited. |
| Fix | Say it in words; take the picture from the picture store first; accept only pictures; read `data:` pictures. |

#### F12 · A half-written file makes Lede close at every start

| | |
|---|---|
| Category, state | Stability; confirmed. Size of the fix: small. Depends on: F11 |
| Where | `domain/data/DiffMapHolder.kt:294`, `domain/data/DiffMapHolder.kt:247` |
| Steps | Cut `cacheDir/diff/<account>/diff_map.json` in half, start twice (test through the app's own classes). |
| Expected | The broken file is put aside, Lede starts. |
| Actual | `JsonSyntaxException` at each start until the cache is cleared by hand. |
| Cause | The file is written in place by several writers, and read without a guard. Rare (the phone must stop in that moment), but there is no way out for a reader. Inherited. |
| Fix | Write to a second file and rename; one writer at a time; an unreadable file is dropped. |

#### F07 · Server accounts: changes made without a connection close Lede

| | |
|---|---|
| Category, state | Stability (server accounts); confirmed. Size of the fix: middle. Depends on: none |
| Where | `ui/page/home/feeds/drawer/feed/FeedOptionViewModel.kt:76`, `ui/page/home/feeds/drawer/group/GroupOptionViewModel.kt:117`, `ui/page/adaptive/ArticleListReaderViewModel.kt:240`, `ui/page/home/feeds/FeedsViewModel.kt:85` |
| Steps | FreshRSS without a connection: rename, move or unfollow a feed. Fever: star a story, mark a feed read (tests against a local server that is switched off). |
| Expected | "No connection. Nothing was changed." |
| Actual | Uncaught `ConnectException`: Lede closes. |
| Cause | No coroutine scope in the app has a handler for what goes wrong; these calls throw. Local accounts are not affected. |
| Fix | A handler on the app's scope that logs instead of closing, and words at each of these places. |

#### F08 · FreshRSS: changing a feed's address closes Lede every time

| | |
|---|---|
| Category, state | Stability (server accounts); confirmed. Size of the fix: middle. Depends on: F07 |
| Where | `domain/service/GoogleReaderRssService.kt:203` |
| Steps | FreshRSS account, hold a feed, change its address (test). |
| Expected | The row isn't offered, or the change is made. |
| Actual | Uncaught `Exception("Unsupported")`. |
| Cause | The service says it can change subscriptions, but this one change is not built. |
| Fix | Do it as unfollow + follow on the server, or hide the row there. |

#### F01 · Many podcasts never get new episodes after they were followed

| | |
|---|---|
| Category, state | Correctness; confirmed. Size of the fix: middle. Depends on: F23 |
| Where | `domain/repository/ArticleDao.kt:1114`, `infrastructure/rss/RssHelper.kt:318` |
| Steps | Follow a show whose episodes have no address of their own, or all the show's address; the feed gets two more; refresh (test through the app's own refresh; 68 of 136 leading shows are made like that). |
| Expected | 5 episodes. |
| Actual | Still 3. The same after an OPML import. |
| Cause | New stories are told from old ones by their address alone; an empty or shared address counts as "already there". |
| Fix | Such an episode gets an address of its own made of the show's address, a mark and a short sum of its id; on the first refresh the existing ones are matched by title and day so nothing appears twice. No database change. |

### Medium

#### F34 · A story can open the browser by itself

| | |
|---|---|
| Category, state | Security; confirmed. Size of the fix: small. Depends on: none |
| Where | `brief/webview/WebViewClient.kt:222` |
| Steps | A feed's story holds `<meta http-equiv="refresh" …>`; open its neighbour in the list (emulator, 11:57:46): Chrome came up from a page that was only being got ready in the background. |
| Expected | Nothing opens without a tap. |
| Actual | Any address, or any app through its link type, can be opened by any followed feed. |
| Cause | Every navigation is passed on without asking whether a finger caused it. Lede's own code. |
| Fix | Only navigations with `hasGesture()`; take `meta refresh` and `base` out of the text. |

#### F111 · Undo after "Mark all as read" writes story by story, and stops half way when Lede is closed

| | |
|---|---|
| Category, state | Data integrity; confirmed. Size of the fix: small. Depends on: F15 |
| Where | `ui/page/adaptive/ArticleListReaderViewModel.kt:230` |
| Steps | 1,500 unread stories, Mark all as read, Undo (emulator, 13:36): 33 back after 3 s, about 5 a second. Lede closed after 2 minutes: 737 back, 763 stay read. |
| Expected | All back at once. |
| Actual | Minutes of work, each write also rebuilds the open list; the rest is lost when Lede is closed. |
| Cause | One database write per story. |
| Fix | One write in blocks; for server accounts the server told in the same blocks (F15). |

#### F88 · Blocked stories are still announced

| | |
|---|---|
| Category, state | Correctness; confirmed. Size of the fix: small. Depends on: none |
| Where | `brief/app/BriefSync.kt:49`, `brief/notifications/NotificationHelper.kt:150`, `brief/filters/BriefFilters.kt:119` |
| Steps | Block the word "zebra", feed with alerts on, two new stories, refresh (emulator, 13:18). |
| Expected | "1 new". |
| Actual | "2 new", and opened out the alert shows the blocked headline. |
| Cause | The alert's lines are collected while the feeds are read; the filters run afterwards and nobody tells the alert. |
| Fix | The filters hand over what they hid; the alert leaves those out before it is posted. |

#### F93 · What Discover and Places start is lost when the page is left

| | |
|---|---|
| Category, state | Correctness; confirmed. Size of the fix: small. Depends on: none |
| Where | `brief/foryou/ForYouPage.kt:299`, `brief/foryou/ForYouPage.kt:307`, `brief/feeds/add/PlacesLanguages.kt:305` |
| Steps | Discover, ⋮ › Save for later, Back within a second (emulator, 13:08). |
| Expected | Saved. |
| Actual | Not saved, only an empty feed was made, nothing is said. |
| Cause | The work runs in the page's own scope. |
| Fix | Run it in the app's scope and say the result wherever the reader is. |

#### F58 · Read later: closing the little sheet early loses the link

| | |
|---|---|
| Category, state | Correctness; confirmed. Size of the fix: small. Depends on: none |
| Where | `brief/readlater/ReadLaterActivity.kt:112` |
| Steps | Share a page that answers after 9 s, Back after 3 s (emulator, 11:26). |
| Expected | Saved. |
| Actual | Nothing saved, nothing said. |
| Cause | The save runs in the sheet's scope. |
| Fix | Save in the app's scope; the sheet only watches; say so when it failed afterwards. |

#### F02 · Feeds with about 1,000 entries stay frozen on Android 10 and 11

| | |
|---|---|
| Category, state | Compatibility (Android 10, 11); confirmed. Size of the fix: small. Depends on: none |
| Where | `domain/repository/ArticleDao.kt:838` |
| Steps | Android 11 emulator, feed with 1,500 entries, three new ones, refresh (13:50:52). |
| Expected | 1,503 stories. |
| Actual | 1,500, and the refresh says it succeeded. In the log: "too many SQL variables". |
| Cause | Old Android's SQLite takes at most 999 values in one question; all addresses are asked at once. The server accounts have the same with blocks of 1,000 + 2. Inherited. |
| Fix | Blocks of 900. |

#### F03 · No upper limit when a feed or a page is read

| | |
|---|---|
| Category, state | Stability; confirmed. Size of the fix: small. Depends on: none |
| Where | `infrastructure/rss/RssHelper.kt:187`, `infrastructure/rss/RssHelper.kt:79` |
| Steps | An address that plays a radio station, added as a feed (test): 220 MB read, then out of memory. The full text of a story that links to a large sound file: 400 MB and still going. |
| Expected | "This isn't a feed" after a sensible amount. |
| Actual | Memory runs out. |
| Cause | The answer is read to its end, whatever it is. |
| Fix | At most 30 MB for a feed and 10 MB for a page; sound, video and archives are refused by their type. |

#### F15 · Some read marks never reach the server

| | |
|---|---|
| Category, state | Correctness (server accounts); confirmed. Size of the fix: middle. Depends on: none |
| Where | `domain/service/AbstractRssRepository.kt:146` |
| Steps | FreshRSS: a muted word, the alert's "Mark all read", the gist's "mark as read", an episode played to 90 % (test for the first). |
| Expected | The server knows. |
| Actual | The next refresh makes them unread again. |
| Cause | `batchMarkAsRead` changes the phone's database only. |
| Fix | Server accounts override it and tell the server too. |

#### F09 · FreshRSS: a star made without a connection is taken back

| | |
|---|---|
| Category, state | Data integrity (server accounts); confirmed. Size of the fix: middle. Depends on: F11 |
| Where | `domain/service/GoogleReaderRssService.kt:348` |
| Steps | Star offline, refresh online (test). |
| Expected | The star is sent. |
| Actual | It is gone. |
| Cause | The part that would send it is commented out; the server's answer is thrown away. |
| Fix | Keep unsent stars and send them first. |

#### F10 · FreshRSS: when only the star list fails, every star vanishes

| | |
|---|---|
| Category, state | Data integrity (server accounts); confirmed. Size of the fix: small. Depends on: none |
| Where | `domain/service/GoogleReaderRssService.kt:303` |
| Steps | The server answers all but the star list (test). |
| Expected | Stars stay as they are. |
| Actual | All taken away here (they return with the next good refresh; offline copies go meanwhile), and the refresh reports success. |
| Cause | A failed answer is read as an empty list. |
| Fix | No answer: leave the stars alone. |

#### F11 · Read marks made offline are forgotten when Lede is closed

| | |
|---|---|
| Category, state | Data integrity (server accounts); confirmed. Size of the fix: middle. Depends on: F12 |
| Where | `domain/data/DiffMapHolder.kt:208` |
| Steps | Read offline, close Lede, refresh online (test). |
| Expected | Still read. |
| Actual | Unread again; the server was never told. |
| Cause | Unsent marks are kept in memory only. |
| Fix | Keep them in the file that is already written. |

#### F13 · Refreshing one feed doesn't bring stars of unread stories

| | |
|---|---|
| Category, state | Correctness (server accounts); confirmed. Size of the fix: small. Depends on: none |
| Where | `domain/service/GoogleReaderRssService.kt:324` |
| Steps | Two stories starred on the server, refresh that one feed (test). |
| Expected | Both starred. |
| Actual | None, until a whole refresh. |
| Cause | The phone's stars are asked for with the wrong read state. Inherited. |
| Fix | Ask for the right ones. |

#### F05 · Import leaves out the feeds of a folder inside a folder

| | |
|---|---|
| Category, state | Import; confirmed. Size of the fix: small. Depends on: F21 |
| Where | `infrastructure/rss/OPMLDataSource.kt:29` |
| Steps | OPML with a folder in a folder (test). |
| Expected | All feeds come in. |
| Actual | The inner folder's feeds are missing and nothing is said. |
| Cause | Only two levels are read. Inherited. |
| Fix | Read all levels; the inner folder's feeds go to a folder with its name. |

#### F21 · The default folder's feeds land in the folder before it

| | |
|---|---|
| Category, state | Import, restore; confirmed. Size of the fix: small. Depends on: none |
| Where | `infrastructure/rss/OPMLDataSource.kt:107` |
| Steps | Restore Lede's own backup when the default folder isn't the first (test). |
| Expected | They stay in the default folder. |
| Actual | They land in the folder written just before. |
| Cause | Feeds are added to the last folder read; the default one isn't added to the list. Inherited. |
| Fix | Remember the folder being read. |

#### F20 · Blocked and watched words hit inside Hindi words

| | |
|---|---|
| Category, state | Correctness (Hindi); confirmed. Size of the fix: small. Depends on: none |
| Where | `brief/filters/BriefFilters.kt:278`, `brief/filters/WatchedWords.kt:142` |
| Steps | Block "राम" (test). |
| Expected | Only राम. |
| Actual | रामायण is hidden too. |
| Cause | Vowel signs are not counted as parts of a word. |
| Fix | Count them (`\p{M}`), here and in the 14 places of F41. |

#### F26 · Read aloud doesn't pause other sound

| | |
|---|---|
| Category, state | Media; confirmed. Size of the fix: middle. Depends on: none |
| Where | `brief/readaloud/ReadAloud.kt:47`, `brief/readaloud/ReadAloudService.kt:59` |
| Steps | Read a story aloud, ask Android who holds the sound (emulator, 12:57:46): nobody. |
| Expected | Music pauses; the voice stops for a call and when headphones are pulled out. |
| Actual | Both play at once. |
| Cause | Audio focus is never asked for (the podcast player does). |
| Fix | Ask for it, give it back at the end, pause on loss and on unplugging. |

#### F18 · One unreadable page keeps the full-text job retrying

| | |
|---|---|
| Category, state | Background work; potential. Size of the fix: small. Depends on: none |
| Where | `domain/service/ReaderWorker.kt:39` |
| Steps | From the code. |
| Expected | The page is skipped after a few tries. |
| Actual | It is tried again and again (30 s up to 5 h), and later refreshes' full texts wait behind it. |
| Cause | `Result.retry()` without an upper count, in a chain that keeps the first job. Inherited. |
| Fix | At most three tries, then go on. |

#### F50 · A failed search says "Nothing found"

| | |
|---|---|
| Category, state | Network, wording; confirmed. Size of the fix: middle. Depends on: none |
| Where | `brief/net/LedeHttp.kt:71`, `brief/feeds/add/PodcastDirectory.kt:26` |
| Steps | Add feeds › Podcasts while Apple refuses (emulator, 11:05). |
| Expected | "Apple's directory isn't answering. Try again." |
| Actual | "Nothing found on Podcasts for that." |
| Cause | Every failure becomes an empty answer on its way up. |
| Fix | Carry the reason to the page. |

#### F53 · Describe › On YouTube never finds anything

| | |
|---|---|
| Category, state | External service; confirmed. Size of the fix: small. Depends on: none |
| Where | `brief/feeds/add/SourceDirectory.kt:198` |
| Steps | Add feeds › Describe, any subject (emulator and the page itself). |
| Expected | Channels. |
| Actual | Always "Nothing found". |
| Cause | It reads YouTube's page in a form YouTube no longer sends to phones. |
| Fix | Use the search the YouTube tab uses, which works. |

#### F55 · A site whose preview failed once isn't asked again

| | |
|---|---|
| Category, state | Network; potential. Size of the fix: small. Depends on: none |
| Where | `brief/feeds/add/AddFeedsDiscover.kt:349` |
| Steps | From the code. |
| Expected | Asked again next time. |
| Actual | Not until Lede is started anew. |
| Cause | The mark "failed" is never taken back. |
| Fix | Forget it after a minute, and on Try again. |

#### F60 · On an Arabic, Hebrew or Persian phone every page is mirrored, and counts read backwards

| | |
|---|---|
| Category, state | Languages; confirmed. Size of the fix: small. Depends on: F46 |
| Where | `brief/ui/style/BriefLook.kt:35` |
| Steps | App language Arabic (emulator, 11:35): 360 unread shows "063". |
| Expected | English pages from left to right. |
| Actual | Mirrored pages with English words; digits in the wrong order. |
| Cause | `supportsRtl="true"` in an app that packs only English, and counts drawn digit by digit in a row. |
| Fix | Digits always left to right; no mirroring until there are translations. |

#### F66 · Triage: Undo after Save takes a star the story had before

| | |
|---|---|
| Category, state | Data integrity; potential. Size of the fix: small. Depends on: none |
| Where | `brief/triage/TriageContent.kt:334` |
| Steps | Triage on the Starred list, save a card, Undo (from the code). |
| Expected | Still starred. |
| Actual | The star is gone. |
| Cause | Undo always unstars. |
| Fix | Only when the story had no star when it was loaded. |

#### F69 · Every new reader starts with the owner's own topics

| | |
|---|---|
| Category, state | First use; confirmed. Size of the fix: small. Depends on: none |
| Where | `brief/foryou/ForYou.kt:167`, `brief/tour/Interests.kt:225` |
| Steps | Fresh install, open Discover (emulator, 13:06). |
| Expected | What was picked, or general topics. |
| Actual | Psychiatry, Health policy India, Medical education; picks are added to them. |
| Cause | They are the built-in defaults. |
| Fix | General defaults; picks replace them; an existing install keeps what it has. |

#### F78 · Stories without a title show the feed's name

| | |
|---|---|
| Category, state | Correctness; confirmed. Size of the fix: small. Depends on: none |
| Where | `infrastructure/rss/RssHelper.kt:349` |
| Steps | A feed whose entries have no titles (emulator); common with Mastodon, micro.blog, Tumblr. |
| Expected | The first words of the text. |
| Actual | Every row says the feed's name; a title of blanks gives an empty row. |
| Cause | The title falls back to the feed's name. Inherited. |
| Fix | First words of the text, else the feed's name. |

#### F85 · "Page inside Lede" shows Android's raw error page offline

| | |
|---|---|
| Category, state | Offline; confirmed. Size of the fix: small. Depends on: none |
| Where | `brief/reading/OpenMode.kt:130` |
| Steps | Lede's network blocked, open a story as a page (phone, 12:26). |
| Expected | Lede's words, Try again, Reader. |
| Actual | "Webpage not available, net::ERR_NAME_NOT_RESOLVED". |
| Cause | No handling of a page that can't be loaded. |
| Fix | Add it. |

#### F86 · A refresh with nothing new costs almost as much as a full one

| | |
|---|---|
| Category, state | Performance; confirmed. Size of the fix: middle. Depends on: F01 |
| Where | `infrastructure/rss/RssHelper.kt:245` |
| Steps | Phone, compiled copy, 36 feeds: 8.5 to 10 s of processor time; again at once, nothing new: 6.2 to 7.2 s. Every 30 minutes. |
| Expected | Little work when nothing changed. |
| Actual | Every story of every feed is cleaned and shortened again, then thrown away. |
| Cause | Known stories are only dropped after all the work. Inherited. |
| Fix | Skip a feed whose answer is the same as last time; drop known stories before the work. |

#### F89 · A hidden animation keeps the main thread busy

| | |
|---|---|
| Category, state | Performance; confirmed. Size of the fix: small. Depends on: none |
| Where | `brief/brand/LedeWordmark.kt:178` |
| Steps | Phone, Feeds page open, nothing touched: 0 frames drawn, 62 to 82 ms of work every second (list and reader: 1 to 2). Found with simpleperf and a heap dump. |
| Expected | Nothing to do at rest. |
| Actual | 4 to 8 % of a core for as long as a page with the name on top is open. |
| Cause | The refresh waves' endless loop runs also when nothing is refreshing. |
| Fix | Make the loop only while refreshing. |

#### F90 · Slow decorations are drawn at full speed

| | |
|---|---|
| Category, state | Performance; confirmed. Size of the fix: small. Depends on: F89 |
| Where | `brief/ui/BriefingHeader.kt:8`, `brief/motion/Parallax.kt:128` |
| Steps | Phone: Front page and Discover draw about 65 frames a second at rest, 450 to 520 ms of work a second in the test copy. |
| Expected | A slow breath needs about 15 steps a second. |
| Actual | Full speed. |
| Cause | The usual endless animation. |
| Fix | A shared slow clock that also stops in the background. |

#### F99 · Every question about one feed reads the whole account

| | |
|---|---|
| Category, state | Performance (large libraries); confirmed. Size of the fix: small. Depends on: none |
| Where | `domain/repository/ArticleDao.kt:838` |
| Steps | 50,000 made-up stories in 120 feeds, real tables and questions: 192 ms per feed at each refresh. Your phone (2,118 stories): 3 ms. |
| Expected | A few milliseconds. |
| Actual | The time grows with feeds times stories. |
| Cause | SQLite takes the account's index although the feed's is far narrower. Inherited. |
| Fix | Write the account condition so that its index isn't used: 3.8 ms. No database change. |

## 5. Issues: low, notes, already fixed

### Low

| ID | Kind | State | Where | What | Fix |
|---|---|---|---|---|---|
| F35 | UI | Potential | `brief/backup/cloud/CloudBackupSettings.kt:51` | Typed text is lost when dark mode, font size or language flips while a box is open (8 boxes). | `rememberSaveable`, passwords left out |
| F37 | Stability | Potential | `brief/ai/AiSettingsPage.kt:541` | Three https links are opened without a guard; matters only on a phone without any browser. | `openOrSay` |
| F98 | Stability | Potential | `ui/widget/WidgetRepository.kt:77` | The widget's picker throws when no account is known yet. | skip that moment |
| F30 | Stability | Potential | `brief/readaloud/PiperVoices.kt:6` | A phone that refuses a sound track would close Lede while reading aloud. | catch and say it |
| F17 | Stability | Potential | `brief/ai/LedeGist.kt:159` | An absurdly long number written by an AI after "ARTICLES:" closes Lede while drawing. | `toIntOrNull()` |
| F06 | Data | Potential | `domain/service/AbstractRssRepository.kt:166` | Clean-up deletes first and notes the addresses afterwards, not in one step; removing an account is four separate deletes. | one transaction each |
| F23 | Data | Potential | `brief/backup/BackupService.kt:373` | Restoring starred stories that have no address brings back only one of them. | match by title and day too |
| F28 | Data | Potential | `brief/media/ArticleMedia.kt:178` | An episode's sound address is saved 5 s after a refresh; if Android ends Lede before, that episode can't be played. | save before the refresh ends |
| F25 | Data | Potential | `brief/backup/AutoBackup.kt:144` | A backup that breaks off half way counts as one of the kept ones. | write under another name, rename at the end |
| F16 | Wording | Potential | `brief/backup/BackupSettings.kt:206` | A backup that can't be read or is over 64 MB: nothing is said. | say it |
| F61 | Security | Confirmed (code) | `brief/backup/cloud/CloudBackupSettings.kt:136` | Nextcloud box takes an `http://` address without the warning every server account shows. | the same warning |
| F62/F106 | Security | Potential | `brief/backup/cloud/WebDavTarget.kt:49` | Nextcloud's app password, the Redlisten key and the Podcast Index key and secret are kept as plain text in Lede's own settings files. Another app can't read them; a rooted phone can. | seal them like the AI key and server logins, old values re-sealed once |
| F63 | Correctness | Confirmed (code) | `brief/backup/cloud/WebDavTarget.kt:18` | A server whose name begins with "dav" is refused. | look at the path only |
| F64 | Data | Confirmed (code) | `brief/backup/cloud/CloudBackup.kt:78` | Two phones with the same Nextcloud folder delete each other's older copies. | the phone's name in the file name, prune own files |
| F65 | Wording | Confirmed (code) | `brief/backup/cloud/CloudBackup.kt:127` | A refusal shows raw server text; a daily online copy over 20 MB stops without a word. | plain words |
| F67 | Correctness | Potential | `brief/intel/BriefingViewModel.kt:72` | Changing the Front page's range twice quickly can end with the first range's stories. | cancel the earlier load |
| F70 | Wording | Confirmed (code) | `brief/intel/BriefingViewModel.kt:118` | Eight places show the system's own error words ("Unable to resolve host …"). | `plainMessage` |
| F72 | Wording | Confirmed (code) | `brief/feeds/AiFolderSort.kt:126` | AI folder sort says "Nothing to move" when the AI didn't answer. | count failed questions and say so |
| F51 | Wording | Seen | `brief/feeds/add/DescribePane.kt:285` | A YouTube find's preview names the video as its source. | the channel's name |
| F52 | Wording | Seen | `brief/feeds/add/PlacesLanguages.kt:255` | A refused question is told with a bare web address. | plain words |
| F54 | Wording | Seen | `brief/feeds/add/SourceDirectory.kt:166` | Subreddit lines show "&amp;". | decode twice |
| F49 | UI | Seen | `brief/looks/ExpressiveTour.kt:226` | First run, topics page in Expressive: "Skip" stands at 40 % strength, about 2 : 1. | full strength on that page |
| F56 | UI | Seen | `brief/feeds/add/DescribePane.kt:270` | A site name on two lines isn't centred. | centre it |
| F74 | UI | Seen | `brief/ui/style/BottomBarPage.kt:139` | "List bar | Article page" changes only the picture; the options for it are four screens further down. | a tap also goes there |
| F75 | UI | Seen | `brief/search/SettingsIndex.kt:161` | Search "opening" ends one tap before the page. | lead straight there |
| F77/F94 | Wording | Seen | `brief/feeds/NumbersCard.kt:102` | Counts on the top card and above the list include stories that no row shows (saved pages), or read ones ("5 waiting"). | one way of counting |
| F80 | UI | Seen | `brief/reading/ArticleHeader.kt:117` | A lead picture that can't be loaded leaves a big grey box. | close the space |
| F83 | Wording | Seen | `brief/feeds/add/AddFeedPage.kt:306` | Sharing an empty text to Add feed shows "Invalid URL host". | "There's no web address in what was shared" |
| F84 | Wording | Seen | `brief/feeds/add/AddFeedPage.kt:741` | "Create new group", "Add to group", "Subscribe" stand beside "folder" and "Follow". | one set of words |
| F87 | Correctness | Confirmed (code) | `brief/filters/BriefFilters.kt:65` | A blocked story marked unread by hand is marked read again at the next refresh. | a hand-made "unread" counts |
| F95 | Correctness | Seen | `brief/foryou/ForYou.kt:517` | "Follow Nature" in Discover says the site has no feed, although Lede's own catalogue has it. | look there first |
| F97 | Correctness | Confirmed (code) | `ui/widget/LedeWidgets.kt:113` | Widgets count tags and addresses as words for "N min read". | the list's own way of counting |
| F101 | UI | Seen | `brief/feeds/add/TopicCard.kt:576` | After following a pasted address the row still offers to add it. | tick |
| F102 | UI | Seen | `brief/feeds/FolderHoldCard.kt:104` | Expressive, holding a feed: a straight strip shows under the lifted row's round corners. | same shape |
| F103 | UI | Seen | `brief/feeds/FeedSheet.kt:44` | The letter in the feed sheet's big round icon is tiny. | sized with the circle |
| F110 | Wording | Seen | `brief/backup/AutoBackup.kt:330` | "No backup yet" stands there although the phone's Google backup just made a copy. | count that copy |
| F41 | Correctness (Hindi) | Confirmed (code) | `brief/intel/StoryClusters.kt:25` | 14 more places cut Hindi words apart at vowel signs: story groups, Ask, pronunciation, excerpts. | one shared rule |
| F38 | Network | Potential | `brief/ai/OnlineAi.kt:141` | A question to the online AI that was cancelled goes on for up to 150 s. | close the connection |
| F24 | Network | Potential | `infrastructure/rss/RssHelper.kt:79` | Refused answers aren't closed. | `use {}` |
| F31 | Network | Potential | `brief/update/UpdateDownload.kt:62` | A half download of one version is carried on with another's: one failed update, right the second time. | version in the name |
| F27 | Media | Potential | `brief/player/BriefPlayer.kt:361` | Play on an episode that has just ended does nothing. | go back to the start |
| F14 | Correctness | Potential | `infrastructure/android/MainActivity.kt:302` | After a theme change Add feed can open once more from an old share. | use the call once |
| F46 | Languages | Seen | `ui/page/settings/languages/LanguagesPage.kt:93` | "App language" offers 38 languages, but only English is in the app. | leave the row out until there are translations |
| F109 | Build | Confirmed | `brief/feeds/add/AddFeedPage.kt:306` | Android Lint fails: 6 texts read past the language setting, 6 missing plural forms in Czech and Slovak (not packed). 13 texts are unused. | fix the 12, run Lint in the gate on demand |

### Notes

- **F100** The All and Starred lists have no fitting index: 214 ms a page at 50,000 stories, 0.1 ms with one on (account, date). A database change, so it waits for the owner.
- **F107** Backups are not encrypted (no password, login or key is inside). A backup password is being added.
- **F92** The starter feed's icon and pictures are from the old look, and its text and picture disagree (150 / 210 feeds).
- **F48** The public page says Android 8 or newer (it is 10) and "coming soon"; the website link of the repository leads nowhere.
- **F39** Feeds are asked "anything new?" only through a shared 10 MB store; with many feeds it is overwritten before the next refresh.
- **F32** The offline job looks through every starred story at each start.
- **F19** Every opened folder's list stays in memory until Lede ends (about 1 KB a row).
- **F96** Reading statistics are written on the main thread; small today.
- **F73** Four catalogues keep an empty list after one failed read until Lede is started again.
- **F71** Past 500 "Not interested" marks an arbitrary one is dropped, not the oldest.
- **F105** The list widget's own file is never deleted when the widget is removed (caught and logged).
- **F91** `brief/brand/RssSignal.kt` is used by nothing.
- **F81** A title of 1,900 letters is drawn in full.
- **F79** A title can turn its line round with a hidden direction mark.
- **F76** One absurd feed (3.7 MB, 3,000 nested parts) keeps the slow emulator busy for 95 s; 4 s on the laptop.
- **F36** Names are sorted letter by letter (É after Z).
- **F29** Voices are downloaded over https without a check sum; the AI model has one.
- **F112** Big numbers are written without a thousands sign in places.
- **F113** The Starred tab's empty top card says "0 starred, You're all caught up".

### Found on the way and fixed before `eccc568f`

- **F40** The openings stood still while Lede was loading: only in the uncompiled test copy; the compiled one is smooth (filmed on the phone).
- **F42** Back from a preview in Add feeds forgot the search. Fixed.
- **F43** "Try it" for subreddits opened the wrong page. Fixed.
- **F44** An empty full article took the place of the story and stayed blank. Fixed.
- **F45** The key test's answer stood behind the keyboard. Fixed.
- **F47** 8 settings the search offers led nowhere (78 before). Fixed: 216 of 216 lead there.
- **F57** The Reddit row in Settings came late. Fixed.
- **F59** A subreddit Open RSS was still fetching couldn't be followed. Fixed.

## 6. Security and privacy

| Checked | Result |
|---|---|
| Keys, addresses, serials in the repository | None (tracked files and the 38 new commits scanned) |
| A real backup file | Opened: no password, login or key inside; the rest is readable by whoever has the file (F107) |
| Keys on the phone | AI key and server logins sealed with the phone's key store; Nextcloud, Redlisten and Podcast Index not yet (F62/F106) |
| Certificates | An authority the phone doesn't know stays refused, also with the new completion of short chains (`WholeChainTest`) |
| A story's own code | `<script>`, `onerror`, `javascript:` don't run; `meta refresh` can open an address (F34) |
| Exported screens | A dozen odd calls (unknown ids, empty, broken and 90,000-letter shares): only an unknown story id closes Lede (F82) |
| Libraries | 351 asked at OSV: one entry (Guava, a part Lede doesn't use) |
| The built app | No file in it holds a secret; signed with the private key |
| What leaves the phone | Feeds and pages are fetched from their own servers. Text goes out only for the online AI, if set up. Subreddits are fetched through Open RSS or Redlisten, which therefore see their names. No usage data is sent |

## 7. Performance (measured)

| What | Where | Value |
|---|---|---|
| Cold start to the first picture | phone, compiled copy | 217 to 239 ms |
| Refresh of 36 feeds | phone, compiled copy | 8.5 to 10 s of processor time; 6.2 to 7.2 s with nothing new (F86) |
| Feeds page at rest | phone, compiled copy | 65 ms of work a second, 0 pictures drawn (F89) |
| Front page, Discover at rest | phone, test copy | 450 to 520 ms a second, about 65 pictures a second (F90) |
| List, reader, page at rest | phone, test copy | 1 to 2 ms a second |
| 200 feeds, 10,000 stories imported | emulator, test copy | about 50 s; 348 MB |
| 10,013 stories marked read | emulator, test copy | about 1 s; Undo of 1,500 about 5 min (F111) |
| One feed's "is it new?", 50,000 stories | laptop | 192 ms, 3.8 ms with the fix (F99) |
| All list, one page, 50,000 stories | laptop | 214 ms, 0.1 ms with one more index (F100) |

Not measured: battery use over a day, frame times on a phone other than the owner's.

## 8. Looks and accessibility

Classic, Expressive and E-ink were seen on the phone and the emulator, by day and by night. Contrast of text is 4.5 : 1 or better where measured, except "Skip" on one first-run page (F49). TalkBack reads names, states and folds; keyboard focus reaches every button of the story page. Right-to-left phones get mirrored pages and reversed counts (F60). The small finds are in section 5 (F56, F74, F75, F80, F101 to F103).

## 9. Tests

628 tests in 92 files, all passing in the gate of the signed build. Line coverage, measured with JaCoCo over all tests (Robolectric's included): **19.4 % of the app's 98,388 lines, 20.9 % of Lede's own, 16.3 % of the inherited ones**. By area: search 69 %, look and theme 58 %, openings 57 %, Reddit and communities 52 %, feed reading 40 %, reader 33 %, alerts 31 %, settings and sheets 26 %, Add feeds 24 %, server accounts 17 %, backup 11 %, Discover 7 %, AI 6 %, filters 4 %, Triage 1 %, player and updater 0 %. Drawing code is a large part of the rest and is checked by eye, but filters, backup, AI answers and the player are logic and deserve tests.

Well covered by meaning: feed reading, page reader, Reddit, backups, migrations of both databases, settings rules, openings' clocks. Thin: filters, backup, server accounts, view models, AI answers, Triage, player. There are no tests that press through the whole app on a device; that is done by hand. Every fix below brings its own test.

## 10. Build and release

| Checked | Result |
|---|---|
| Signed build of the audited commit | 628 tests, all checks passed, 37 MB, installed over the owner's app with its data kept |
| Shrinking (R8) | On; rules guarded by `ShrinkRulesTest`; the shrunk copy run on the phone |
| Lint | Fails with 12 errors, none dangerous (F109); it is not part of the gate, so nobody noticed |
| Update without loss | Old data kept from build 2073 to 2113; both databases have migration tests |
| Android versions | 10 to 17 allowed; 11 and 17 run on emulators, 17 on the phone; F02 on 10 and 11 |
| Version numbers | Count of commits: a build from an older branch counts as older and is refused by the phone |

## 11. Debt worth paying

Server accounts (one design for unsent changes instead of six repairs); one way of saying what went wrong; identity of a story beyond its address; view models that throw; the three files over 1,000 lines when they are touched anyway. A rewrite is not needed anywhere.

## 12. Scores

| Area | Score | 24 Dec | Reason |
|---|---|---|---|
| Functionality | 8 | 9 | 32 features listed: 18 work, 12 with a named gap, 2 not checked on a device this round. The deeper look found the gaps (podcasts, Undo, lost saves) |
| Architecture | 7 | 7 | Rules kept by tests; roots of several faults named in section 2 |
| Code quality | 7.5 | 8 | Few forced not-nulls, no global scopes; errors swallowed as "empty" in many places |
| Stability | 7 | 9 | Heavy use without a crash, but three everyday ways to close Lede, two more on server accounts |
| Security | 8.5 | 9 | F34 and three unsealed keys; everything else checked held |
| Performance | 8 | 8.5 | Fast start, quiet lists; refresh and two decorations cost more than they need |
| UI/UX | 8.5 | 8 | Three looks consistent, no dead ends in search, descriptions whole; small finds |
| Accessibility | 8 | 8 | TalkBack through all pages; F49, F60 |
| Testing | 6.5 | 8.5 | 628 tests and good guards for the rules, but measured for the first time they run only 19 % of the lines; filters, backup, AI and player are nearly untested; no automatic run on a device |
| Production readiness | 7.5 | 8 | Signing, publishing, updating work; group 1 and Lint stand in the way |

These are lower than on 24 Dec because more was tried, not because Lede got worse.

## 13. Order of repair

1. **Safety and closing**: F34, F33 with F37, F82, F104, F98, F62/F106, F61, F12, F03, F79; then the handler for F07 and F08.
2. **Nothing gets lost**: F111 with F15, F02, F93, F58, F88, F01 with F23, F66, F05, F21, F28, F25, F06.
3. **Server accounts**: F09, F10, F11, F13, F08.
4. **Speed and battery**: F89, F90, F99, F86, F39.
5. **Words and small things**: F50, F53, F55, F85, F78, F69, F20 with F41, F26, F60 with F46, then the rest of section 5; Lint into the gate.
6. **New, asked for by the owner**: app lock and backup password.

Waits for the owner's word: one more database index (F100); taking "App language" out or translating (F46).
No step deletes or changes what a reader has stored. Each group is one or more small commits with tests.

## 14. Fixes made after the audit (26 Dec, afternoon and evening)

Each commit has its own test unless the row says otherwise. Whole test run after the last of them: **744 tests, 0 failed** (628 at the audit). The share of lines the tests run (19 %) was not measured again.

| Commit | What | Items |
|---|---|---|
| `c3f6ffd9` | A link no app opens no longer closes Lede; a story can't open the browser by itself | F33, F37, F34 |
| `14e12587` | A story that is no longer on the phone is said, not a crash | F82, F98 |
| `fb283c8e` | Saving a story's picture works offline, and only saves pictures | F104 |
| `76737b8e` | An endless address is not read to its end; a story without a headline gets its first words | F03, F24, F78, F79 |
| `51f742b5` | Half a file of read marks no longer closes Lede at each start | F12 |
| `b1cb8f10` | Every key and password sealed by the phone's key store; a login over plain http is warned of | F61, F62, F106 |
| `8a00b833` | Server account: a change made offline says why, instead of closing Lede | F07, F08 |
| `7ae4f8ab` | What Lede was started with (a link, a shortcut) is done once | F14 |
| `a6cd3cdb` | Podcast episodes without an address of their own arrive; long feeds refresh on Android 10 and 11 | F01, F23, F02, F06 |
| `d18cee4c` | Kept full articles are found under their own name | F22 |
| `752fffe8` | Server account: stars and read marks made offline are kept and sent later | F09, F10, F11, F13 |
| `42926363` | What Lede marks itself reaches the server; Undo of "Mark all as read" is one write | F15, F111 |
| `f90dfb62` | An alert leaves out what the filters put away; an episode's sound is saved at once | F88, F28 |
| `1997d7bc` | Triage's undo leaves a star from before | F66 |
| `d497f01d` | An automatic backup that broke off is removed (no test: the system's folder picker) | F25 |
| `7344b061`, `63d75a5b` | Save for later, Follow, topic folders, Places, saved searches go on when the page is left | F93 |
| `42469843` | A page shared to Read later is saved when its sheet is closed early | F58 |
| `e068f352` | Questions about one feed use that feed's index (16 questions; SQLite's plan is read in the test) | F99 |
| `f62d877c` | The name's refresh waves rest when nothing refreshes (guard test only; to be measured on a phone again) | F89 |
| `36d5e0ee` | Import: folders inside folders bring their feeds; the default folder keeps its own | F05, F21 |
| `515ea695` | E-ink's settings search no longer offers two switches E-ink doesn't have (found by the search walk in E-ink) | new |

New, asked for by the owner: **backup password** (`5b153c75`, `3e23e33b`), **app lock** (`1bf1cbb2`, `150fed88`), **Pause** for a feed or a folder (`fc74904e`).

### Tried on a device after the fixes

- Emulator (Android 17 image, debug build): the app lock in the three looks, switching it on and off through the phone's PIN box, locking again after leaving, the kept picture in the recent apps view (blank); a backup made with a password, opened on the laptop by `tools/open_lede_backup.py` (right and wrong password), restored on the same phone (opens by itself) and with the password off (asks; a wrong one is refused in plain words); Pause for a folder and for a feed; the settings search walk in E-ink: 198 settings, 0 leading nowhere after `515ea695`.
- The owner's phone (Lede Dev, debug build with the first two groups): a story id that no longer exists opens the list, no crash; a later refresh brought new Reddit posts without doubles.
- **Not tried on a device:** a real fingerprint or face (the emulator has a PIN only); the quiet alert while locked (unit test only); Fever accounts (compiled, no stand-in server); F58 with a slow page; F89's resting work; saving a picture offline again; Android 10/11 with the last build.

### Still open

- Speed: F90 (two slow decorations drawn at full speed), F86 (a refresh with nothing new costs almost a full one), F39; F100 needs one more database index, so the owner's word.
- Words and small things: F50, F53, F55, F85, F69, F20 with F41, F26, F60, F18, F63 to F65 and the rest of section 5; Lint (F109) is not in the gate yet; F114.
- F46: "App language" changes nothing but dates. The owner chose a Hindi translation; not started.
- The app lock does not cover the widgets (they show headlines) or the widget's set-up page, and does not encrypt what is on the phone. While Lede is open and unlocked, the phone's recent apps view shows the live page.

### Scores after the fixes

| Area | At the audit | Now | Why |
|---|---|---|---|
| Functionality | 8 | 8.5 | The named gaps in podcasts, Undo, lost saves, import and server accounts are closed; the small ones of section 5 are not |
| Architecture | 7 | 7 | Unchanged |
| Code quality | 7.5 | 7.5 | Unchanged; errors still end as "empty" in places |
| Stability | 7 | 8.5 | The five known ways to close Lede are fixed, each with a test; one seen again on the phone |
| Security | 8.5 | 9 | Keys sealed, a story can't open the browser, optional app lock and backup password |
| Performance | 8 | 8.5 | F02, F89, F99 fixed; F86, F90, F100 open |
| UI/UX | 8.5 | 8.5 | Unchanged |
| Accessibility | 8 | 8 | Unchanged |
| Testing | 6.5 | 7 | 628 to 744 tests, most of them on what had none; coverage not measured again, still no automatic run on a device |
| Production readiness | 7.5 | 8 | Group 1 is done; Lint is still outside the gate |

Average 8.1 (7.7 at the audit).
