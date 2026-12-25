# Lede technical audit (24 Dec 2026)

Audited at commit `6d2ac9e0` (local `main`, 23 commits ahead of GitHub), dev build r143.
No source file was changed during the audit. Fixes made afterwards are listed at the end.

## How to read this

- **Confirmed** means I saw it: in the code at the line given, in a tool's output, or on the phone.
- **Potential** means the code allows it but I did not reproduce it.
- **Not checked** means exactly that. Section 0 lists everything this audit did not cover.
- Line numbers are for commit `6d2ac9e0`. Paths are under `app/src/main/java/me/ash/reader/` unless they start with `app/` or `signature/`.

## 0. Scope: what was and was not done

Done:

- Whole-repo survey by script: size, build settings, manifest, permissions, exported components, backup rules, dependencies as resolved, workers, databases, tests, CI.
- Pattern scans over all 776 Kotlin files (web views, certificates, key storage, logging, threads, coroutine scopes, forced not-nulls, catches, list keys, labels), with every hit in a risky class read by hand.
- Hand reading of: signing set-up, certificate trust code, both web view clients, reader page HTML policy, key storage, the updater, backup read/write, auto-backup pruning, sync scheduling, the second database, the player service's connection check.
- On the phone (Lede Dev r143, debug build): crash buffer, error log lines, frame timing, memory, one process-death test, the three design styles.
- Unit tests run: 54 pass (`me.ash.reader.brief.*`).

Not done (so nothing below should be read as covering these):

- Reading all 150,000 lines. The scans find known bad patterns; they do not prove the absence of logic bugs.
- A feature-by-feature run of every screen. The matrix in section 3 says which features were actually exercised and when.
- TalkBack, large font scale, landscape, tablets and foldables (the foldable and tablet layouts were checked on emulators in earlier rounds, not in this audit).
- Sync against real servers (FreshRSS, Miniflux, Fever, Google Reader API): no test accounts.
- Release-build performance: the real app was not running, so all frame and memory figures are from the debug build.
- A dependency vulnerability scanner (none is installed). Versions were read; known-bad ones were looked for by hand only.
- Android Lint: started, still running when this was written. See the addendum.
- First-run flow on an emulator: not enough free memory on the laptop today (0.9 GB) to start one beside the other sessions.

## 1. Executive summary

Lede is in better shape than a typical AI-assisted code base in the places that usually go wrong: there are no placeholder features, no fake data, no hardcoded API keys, certificate errors are refused everywhere, the article reader blocks a feed's own scripts with a per-page key, background work uses unique named jobs, the main database has real migrations and no destructive fallback, and the backup file deliberately leaves out logins and the AI key.

One serious problem stands out: **every build, including the Nightly on the owner's phone, is signed with Read You's public signing key** (SEC-01). The keystore and its passwords are in Read You's public repository. Anyone can sign an APK that Android accepts as an update to Lede. This must be fixed before Lede is given to anyone else, and the fix needs the owner's decision.

The second weakness is testing: 54 unit tests for 150,000 lines, no automatic test run, no database migration test. Most confidence comes from manual phone checks.

The rest is technical debt of a known shape: one very large module, settings spread over 67 singletons and two storage systems, some screens that mix drawing with network calls, and heavy dependence on unofficial web endpoints that can change without notice.

Counts as first written: 0 critical, 1 high, 5 medium, 12 low, 6 informational (24 in all); BUG-03, BUG-04 and DEP-01 were added later the same day by new tests and a library scan (27). After the same day's follow-up reading, PERF-03 moved from low to informational.

## 2. Architecture assessment

| Item | Finding |
|---|---|
| Languages | Kotlin only (776 files). Jetpack Compose UI, no XML layouts. |
| Modules | One (`:app`). Lede's own code in `brief/` (397 files, 101,356 lines); inherited Read You code elsewhere (379 files, 48,478 lines). |
| Build | AGP 9.5.3, Kotlin 2.4.21, compile/target SDK 37, min SDK 26, arm64 only. Flavours `github`, `fdroid`, `googlePlay`; types debug (`.dev`), release, nightly (`.nightly`, R8 on). |
| Navigation | Navigation 3 with typed keys (`ui/page/nav3/key/NavKey.kt`), adaptive panes. |
| State | 19 Hilt view models, plus 67 settings singletons (`object` + Compose state + own SharedPreferences file) in `brief/`. |
| Persistence | Room `Reader` v9 (inherited, migrated), Room `brief_media` v2 (Lede's), DataStore (inherited settings), 49 SharedPreferences files (Lede's settings), files for models, offline pages and voices. |
| Networking | OkHttp 5.5.1 + Retrofit for sync and feeds; `LedeHttp` (HttpURLConnection) for Lede's lookups; Coil 3 for pictures; NewPipe Extractor for YouTube. |
| Background | WorkManager only: 9 workers, all unique-named. Two foreground services (read aloud, player). No alarms, no boot receiver. |
| DI | Hilt for inherited code; Lede's code mostly uses singletons initialised with a context. |
| Tests | 13 files, JUnit + Robolectric + Compose test. No instrumented tests. |
| CI | `build.yaml` and `test.yaml`, both manual only. |

Is the architecture right for the app? Mostly. A single module with view models, a repository layer and WorkManager is a reasonable fit for a one-person reader app. Two things are out of proportion to its size: the number of independent settings singletons, and files that hold drawing and network code together. Neither justifies a rewrite; both can be reduced gradually.

## 3. Feature verification matrix

Status words: **Verified** (exercised on a device and seen working, with the build), **Partial**, **Unverified** (implemented, not exercised in this audit or a recent round), **Broken**, **Placeholder**, **Missing**. No feature was found to be a placeholder.

| Feature | Status | Evidence |
|---|---|---|
| Feeds page, folders, counts, top card (4 looks) | Verified | Phone, r143, today |
| Design styles Classic / Expressive / E-ink | Verified | Phone, r143, today (switched and switched back) |
| Settings pages, settings search, previews | Verified | Phone, r138 to r143 |
| Return to the same screen after Android kills the app | Verified | Phone, r170 and r171, evening: a story and Discover both come back. Found and fixed at r171: Back from the restored story led to all feeds, not the folder it was opened from (seen fixed: Technology) |
| Add Feed: search by name or link, Letters (Substack) | Verified | Phone, r138 |
| Communities: Lemmy, Mastodon, Stack Exchange | Verified (Lemmy, Mastodon) | Phone, r172: a Lemmy community and a Mastodon tag followed, 20 stories each, list opened, both removed again. Stack Exchange not followed |
| Communities: Hacker News | Verified | Phone, r172: "Hacker News: front page" followed, 30 stories, removed again. That entry reads Hacker News's own feed; "best" (hnrss) was not followed |
| Reddit | Broken (external) | Reddit closed the feed and key routes; Lede cannot fix this |
| Discover page, AI Gist button | Verified | Phone, r138 |
| Article list rows, three-line titles | Verified | Phone, r138 |
| Article reading page (native and web renderer) | Verified earlier | Phone, 23 Dec rounds; not re-run today |
| Online AI summaries (Gemini key) | Verified earlier | Phone, 23 Dec; not re-run today |
| On-device AI model answers | Verified | Phone, r170, online AI switched off for one summary and put back byte for byte: "Generated on this device with Pocket AI", a gist and three points within 20 s |
| Ask about it, web background search | Verified | Phone, r170, reach "Web": the answer listed what was read (six web reports, one feed article, Wikipedia). The separate source "Gemini's own web search" is off in the owner's settings and was not exercised |
| Opening animation, later starts | Verified | Phone, r179, 25 Dec, cold starts recorded with the phone in night mode: Expressive By style twice, Classic By style three times, the Icon opening once, E-ink's two openings once each. Each plays through to Feeds. Expressive's ring now opens right past the screen's edges (it used to stand part open and fade where it stood) |
| Dark launch page fade on vivo (pick 1) | Verified after a fix | Phone in night mode, r178: the fade had never run there. The dark launch page went to light in one step, and the By-style openings played their first second under the launch page. Fixed at r179 (`9c978f9c`, `d655e538`): the launch page's colour is read off the launch view. Recorded: 12 to 15 steps from dark to light in Expressive (both openings) and Classic; E-ink steps through grey to paper, as designed |
| First run: style picker, topics, tour, "Where do your feeds live?" | Verified | Emulator, r172, data cleared and put back after: Expressive and E-ink, every page through to the Feeds page; the notification question comes once, at the end. Classic: emulator, r177, all nine tour pages, the question once at the end, and the look picker's circle behind the name at the hand-over into Feeds (recorded) |
| Triage | Verified | Phone, r171: Skip, Read, Undo by button and by swipe, the counter follows, closing leaves the unread count as it was |
| Read later (share into Lede) | Verified | Emulator, r172: a shared link gave "Saved for later", the page is under Starred › Saved Articles. Phone, r177: a test page shared in and deleted again with the new "Delete this saved page" (hold menu, two taps); nothing else was in his Saved list |
| Read aloud (system voices, Piper, Kokoro) | Partial | Phone, r171: the voice in use played (6.6 s in, then paused). Emulator, r177: Kokoro "Heart" downloaded (116 MB), chosen, and its engine spoke through "Test" after about 40 s of preparing. Piper "Amy" downloaded (63 MB) and chosen, but its engine was not heard: the emulator closed first, and "Hear" plays a packed sample, not the engine. Found and fixed at r178 (`a23033ed`, not seen on a device): a sample's button stayed on "Stop" after the sample ended |
| Podcast and video player | Verified after a fix | A BBC episode failed on the phone at r171 ("Couldn't play this episode"); fixed at r172 and seen playing on the emulator and the phone. Video: the YouTube player on the emulator at r170 |
| Seven home-screen widgets | Verified | Emulator, r172 and r177: all seven added from the Widgets page and drawn with real data. Found and fixed at r177 (`cc5cf24e`): a page shared into Lede did not reach the Read later widget until the app was opened; seen fixed for a save and for a delete. That widget counts saved pages not yet read, so it says "Nothing saved" when every saved page is read (wording left to the owner) |
| Notifications and digest | Partial | Phone, r172: the test notification was posted on the new-articles channel. Emulator, r177: "Digest at set times" set to 23:45 with one fast feed notifying; at 23:45:00 one notification, "13 new articles", with "Mark all read" and "Triage"; the times, the mode and the feed were put back after. "Only watched words" was not switched to; no feed of the owner's notifies |
| Offline copies | Partial | Emulator, r172, airplane mode: the saved page opens with title, picture and reading time, and 116,677 characters of it are stored. Its text could not be seen there: an emulator-only line draws long web pages blank (`WebViewLayout`). Not tried with the phone's network off |
| Backup and restore | Verified | Emulator, r177: an earlier backup restored into the app with its data cleared. The feeds came back, a refresh started by itself four seconds later (new at r177, `07ab8dc9`) and the restored folder filled (140 unread); no crash lines. The app's own data was put back after. `RestoreRefreshTest`, `StarredExportTest` |
| Automatic backup to a folder | Verified | Emulator, r172: folder chosen in the system picker, a backup file written at once (10 parts: feeds, filters, starred, account, extras, stats, icons, preferences, Lede settings, manifest), the reminder card left the Feeds page. The weekly run itself was not waited for |
| In-app update | Unverified end to end | `Lede-releases` has no release to offer |
| Sync with a server account | Unverified | No test accounts |
| Filters, duplicates, saved searches | Verified (duplicates by test) | Blocked words: emulator, r169 (hidden, logged, Undo). Watched words: phone, r171 (21 found, cleared again). Saved search: phone, r171, made, listed, edited, removed. Duplicates: `StoryCopiesTest`, 10 tests; not switched on in the owner's app, where it would mark his stories read |
| Reading stats, month recap | Partial | Phone, r171: the page shows the week, the feeds read most and the month. The recap card shows only in a month's first week, so it was not seen |
| Tablet and foldable layouts | Verified earlier | Emulators, earlier rounds; not re-run |
| "Nothing on this phone could open that." | Verified by test | `OpenOrSayTest`, today |

## 4. Issues

Each issue: severity, status, where, what, why, fix, size, depends on.

### High

**SEC-01. All builds are signed with a public key.** High. Confirmed.
- Where: `signature/reader.keystore`, `signature/keystore.properties` (both tracked in git, from Read You commit `d2a315f5` "Public signature key", 2022); `app/build.gradle.kts` lines 26 to 35 and 127.
- What: the build uses `signature/keystore_release.properties` when it exists and otherwise falls back to the public keystore. No release properties file exists on the laptop. `apksigner` on the local Nightly and debug APKs both report the certificate `CN=Ashinch`, SHA-256 `7156…e4d0`, which is Read You's published key.
- Reproduce: `apksigner verify --print-certs app/build/outputs/apk/github/nightly/app-github-nightly.apk`.
- Expected: a key only the owner holds. Actual: a key anyone can download.
- Risk: Android accepts any APK with the same package name and this signature as an update, keeping Lede's data readable by it. The in-app updater (UPD-01) relies on that same check.
- Fix: create a private keystore outside git, add `signature/keystore_release.properties` (already ignored by git), and sign the next build with a rotation record from the old key to the new one (APK signature scheme v3), so phones on Android 9 and later update in place without losing data. Then remove the fallback for release and nightly builds so a missing key fails the build.
- Size: small in code; needs care in handling the key. The keystore file and its password must be backed up by the owner: losing them means no further updates.
- **Done on 24 Dec** with the owner's word ("private signing key is a must", then "yes install on my real lede"):
  - Private key (RSA 4096, alias `lede`, certificate SHA-256 `a737a80b…c63c`) in `C:\Users\Ansh\lede-signing\`, outside every repository, with its password file, the rotation record and a README. The owner must back that folder up.
  - `signature/keystore_release.properties` (ignored by git) points this checkout's builds at it. A release or nightly build without it now stops with an error (`app/build.gradle.kts`); `-PallowPublicKey=true` is the way round for someone building their own copy.
  - `tools/sign_rotated.py` signs an APK with both keys and attaches the rotation record (the new key counts from Android 9).
  - **Lede Dev** on the phone: the rotated r145 installed over it with data kept (first-install time unchanged, 853 unread, AI settings and model still there). A build signed with the old key alone was then refused: `INSTALL_FAILED_UPDATE_INCOMPATIBLE`.
  - **The real Lede Nightly** on the phone: the very build it already ran (23 Dec, byte-identical to the laptop's file) re-signed and installed over it. Signature record now `signatures:[a43f112a], past signatures:[1878470 …]`, first-install time still 9 Dec 20:20:08; it opens with its seven folders and 1,245 unread.
- What remains of the risk: a phone on Android 8.0 or 8.1 has no rotation, so the old key stays the identity there (nobody uses Lede on one). An emulator or another checkout with an old-key Lede needs one build from `tools/sign_rotated.py`, or the properties file copied in. GitHub builds need the key in the repository's secrets, which is the owner's decision.

### Medium

**SEC-03. Server logins are stored with a fixed, published cipher key.** Medium. Confirmed weakness, inherited.
- Where: `domain/model/account/security/DESUtils.kt` lines 8 to 30.
- What: account logins for sync servers are encrypted with single DES and a constant written in the source (public in Read You). It hides them from a casual look; it does not protect them.
- Mitigation already present: the database is excluded from Android backups and device transfer (`app/src/main/res/xml/backup_rules.xml`, `data_extraction_rules.xml`), and Lede's own backup file leaves logins out.
- Fix: encrypt with a key from the Android Keystore, as `brief/ai/OnlineAi.kt` lines 501 to 524 already does for the AI key, with a one-time migration of existing rows. Touches the database contents, so it needs approval and a migration test.
- **Done in r147** (`brief/accounts/LoginVault.kt`, `domain/model/account/security/SecurityKey.kt`, one query in `AccountDao`, one line in `AndroidApp`). New logins are sealed with AES-GCM under a Keystore key; a login in the old form is still read; rows in the old form are re-sealed at the next start, each only if it still holds what was read; a phone without a usable Keystore keeps the old form; the built-in Local account is never touched; a sealed login whose key is gone reads as empty instead of crashing. `LoginVaultTest` (8 tests) covers each of those, with a plain key standing in for the Keystore.
- Not verified: against a real sync server (the phone's Lede Dev has only the Local account, read from a copy of its database; the real app's database could not be read). One consequence to know: after the re-seal, a build older than r147 can no longer read a server login (the Local account is unaffected).
- Size: medium.

**TEST-01. Almost no automated safety net.** Medium. Confirmed.
- 54 unit tests in 13 files for 150,000 lines; no instrumented tests; no database migration, DAO, worker or navigation tests. Both CI workflows run only when started by hand.
- Fix: see section 9. First steps: a migration test for both databases, tests for the settings singletons' read/write round trip, and running the unit tests before every publish.

**NET-01. Many features depend on endpoints that are not official APIs.** Medium. Confirmed by behaviour.
- Reddit is already blocked. hnrss.org answered 502 and timed out in today's check. Substack's search returns an empty list to one user-agent and results to another (`brief/feeds/add/SourceDirectory.kt`). YouTube goes through NewPipe Extractor (`v0.27.1`, from JitPack), which breaks when YouTube changes its pages. Telegram reads public preview pages. Google News feeds and several directory lookups are unofficial.
- Each fails soft (an empty tab or a message), which is right. The risk is silent decay.
- Fix: a small "services check" page or debug action that calls each source once and shows which answered, plus a unit test per parser using saved replies. No behaviour change.
- Size: medium.

**ARCH-01. Settings live in 67 separate singletons and two storage systems.** Medium (maintainability). Confirmed.
- 67 `object`s in `brief/` each hold Compose state and their own SharedPreferences file (49 files); 49 need `init(context)` before first read. Inherited settings use DataStore.
- Consequences: a setting read before its `init` silently shows the default; backup has to know every file; tests need a context. Today's SEC-02 is a direct result (one secrets file was not in the exclude list).
- Fix, gradual and without a rewrite: one small base class for "a settings file with typed values" that the singletons adopt one at a time, and a single registry listing every prefs file with a flag for "holds a secret". Backup rules and backup code then read the registry.
- Size: large if done all at once; small per singleton.

**PERF-01. No release-build performance figures existed.** Medium when found; measured the same day, no defect found.
- Debug build (Lede Dev r143), after moving through settings pages: 424 frames, 15.3% slow, median 7 ms, 90th percentile 93 ms, 99th 900 ms; 678 MB total with a 288 MB swapped native heap. Debug builds are much slower and heavier than release, so these said little.
- **Release build (the real Nightly of 23 Dec, on the phone): a cold start and ten scrolls of the Feeds page, no taps.** 996 frames, 12.2% past the screen's deadline, median 7 ms, 90th percentile 24 ms, 95th 32 ms, 99th 44 ms: no long freezes. Memory: 308 MB total; Java heap 62 MB, native heap 61 MB, graphics 35 MB; one web view alive while on Feeds.
- So the large native heap was a debug-build effect. What is left to look at: the 12% of frames that miss the deadline (most likely the opening animation and the first list draw; not broken down yet), and the web view kept alive on Feeds.
- Not measured: the article list, an article page, Discover. Start-up time was not captured (the system's "Displayed" line was not in the log).
- Next: the same walk-through with a list scroll and an article open, on a build where marking read does not matter (Lede Dev signed as a nightly build).

### Low

**SEC-02. The Podcast Index key is not excluded from Android backups.** Low. Confirmed.
- Where: `brief/feeds/add/PodcastDirectory.kt` lines 89 to 95 writes the key and secret to `lede_podcast_index`; `app/src/main/res/xml/backup_rules.xml` and `data_extraction_rules.xml` exclude four other secrets files but not this one.
- Fix: add the exclude line in the three lists, and a test that fails when a secrets file is missing from them. Fixed after the audit (see section 11).

**SEC-04. Cleartext HTTP is allowed for every address.** Low. Confirmed, deliberate.
- Where: `app/src/main/res/xml/network_security_config.xml`. Reason given there: many feeds are still http.
- Risk: a sync server reached over http receives the login unencrypted. Fix: keep feeds as they are, but warn in the account form when a server address starts with `http://`. Size: small.
- **Done in r147** (`brief/accounts/HttpLoginWarning.kt`, one line in each of the three add-account forms). One line under the address: red for an address on the internet, quiet for one on the home network, nothing for https. Lede still connects either way. Seen on the phone in the FreshRSS form (all three cases; the form was cancelled, no account added). Not added to the page that edits an existing account's address.

**UPD-01. The updater checks only the package name and version.** Low on its own; depends on SEC-01.
- Where: `brief/update/UpdateDownload.kt` lines 79 to 91. It leaves the signature check to Android, which is correct once the key is private. No change needed after SEC-01.

**DATA-01. The media database wipes itself if a migration is missing.** Low. Confirmed.
- Where: `brief/media/ArticleMedia.kt` lines 145 to 146 (`fallbackToDestructiveMigration(dropAllTables = true)`); line 143 creates the database without a lock.
- What: a future version bump without a migration silently deletes playback positions and article extras. Positions are user data.
- Fix: keep the fallback (a crash at start would be worse) and add a test that opens every exported schema version and migrates to the current one. Size: small.

**LIFE-01. The main Settings page drops out of the back history after Android kills the app.** Low. Confirmed (reproduced twice on the phone, r143).
- Reproduce: Feeds → Settings → Gestures; Home; `am kill com.ay.lede.dev`; open Lede from the launcher. The Gestures page returns at the same scroll position (good). Back then goes to Feeds. Without the kill, Back from Gestures goes to Settings (control run in the same session).
- Expected: Back returns to Settings. Actual: the middle level is missing from the restored history.
- Root cause (read in the code): Settings, Discover and Front page open as an overlay above Feeds, and which one is open is a plain in-memory value in a singleton (`brief/app/LedeOverlay.kt` line 37, `var page by mutableStateOf<Page?>(null)`). The navigation history itself is saved (`infrastructure/android/MainActivity.kt` line 179), so the sub-page comes back, but the overlay under it is forgotten. The same should happen to an article opened from Discover or Front page (not tested).
- Fix: save the open overlay page with the screen state and put it back on restore. Size: small. No data is lost.

**LIFE-02. Most screen state is not saved across a kill.** Low. Potential.
- 398 `remember { mutableStateOf }` against 96 `rememberSaveable` in `brief/`; no view model uses `SavedStateHandle`. Navigation is restored (LIFE-01), so the page comes back, but typed text, open sheets and expanded sections on it do not. Acceptable for most pages; worth fixing for forms (add feed, account, filters).
- r147: six typed-text fields on pages (Web page, Telegram, Google News and "News about" in Add feed; the question on the Briefing page) are saved now. **Checked on the phone and it does not yet help after a kill**: the Add feed page is opened from a view model flag that is not saved, so the app comes back on Feeds and the text has nowhere to return to. The change still keeps the text when the activity is rebuilt in place (the switch to dark mode, a font-size or language change); that was not tested. Bringing the Add feed page itself back needs the subscribe view model to save its state, which is more than a small fix. The account forms already saved their fields.
- **r149, done for Add Feed** (the owner: "and the add feed fix"): the host composable saves "the page was open" and its search text with the screen and reopens it once on restore (`brief/feeds/AddFeedDialog.kt`, `SubscribeViewModel.restoreDrawer`). Seen on the phone after `am kill`: the Web page pane came back with its typed word; the search box came back with its text and results; a page that had been closed stayed closed. Sheets on other pages are unchanged.

**PERF-02. 47 network replies are read whole into memory with no size limit.** Low. Potential.
- Examples: `brief/foryou/ForYou.kt`, `brief/feeds/add/AddFeedsDiscover.kt`, `brief/backup/OnlineCopy.kt`. A very large or hostile reply could exhaust memory.
- Fix: a size cap inside `LedeHttp.text` (one place) and use it at these sites. Size: small to medium.

**PERF-03. 14 lazy lists have no item keys.** Informational after reading each (was listed as low). Confirmed.
- In Lede's code: `brief/ai/LedeGist.kt` lines 596 and 624, `brief/feeds/AiFolderSortUi.kt` line 302, `brief/feeds/add/AddFeedsDiscover.kt` line 528, `brief/feeds/add/PlacesLanguages.kt` line 644. Nine more in inherited code.
- Read one by one on the same day: all five of Lede's are short, fixed rows or pickers (summary styles, follow-up chips, folder names, topic tiles, places in a region) that never reorder while shown, so keys would change nothing a reader could see. No change made. The big lists (feeds, articles) already use paging with keys.

**BUG-01. Shared date formatters are not thread-safe and ignore locale.** Low. Potential, inherited.
- Where: `ui/ext/DateExt.kt` lines 15 to 17: three static `SimpleDateFormat` objects without a `Locale`, used from several threads. Possible garbled dates under load and non-Latin digits in machine-read strings.
- Fix: `Locale.ROOT` and a formatter per use, or `DateTimeFormatter`. Size: small.

**BUG-02. A saved-search folder assumes its first feed parses.** Low. Potential.
- Where: `brief/feeds/SavedSearches.kt` line 312: `SavedSearches.parse(feeds.first().url)!!`. A feed moved into that folder by hand would crash the folder header. Fix: return when it is null. Size: trivial.

**BUG-03. A JSON Feed without "date_modified" did not load.** Medium for anyone following such a feed. Confirmed by a test, fixed in r147.
- Where: `brief/feeds/JsonFeed.kt` line 42. The feed library throws on a missing "updated" date, so one item without `date_modified` (most JSON feeds have none) failed the whole feed.
- Found by the new `JsonFeedTest`, not by reading. Fix: set the dates only when the feed gives them. Not tried with a live feed on the phone.

**BUG-04. The sign-in header for a Fever server behind a web password ends in a line break.** Informational: no screen passes such a password today. Confirmed by a test, fixed in r149.
- Where: `ui/ext/StringExt.kt` line 38 (`Base64.DEFAULT`), used by `infrastructure/rss/provider/fever/FeverAPI.kt` line 31. The network library refuses a header with a line break, so the request would fail before leaving the phone. Inherited from Read You.
- Found by `FeverApiTest`. Fix: `Base64.NO_WRAP`.

**DEP-01. One shipped library has a known advisory.** Low: not reachable. Fixed.
- A scan of the 349 libraries on the Nightly's runtime classpath against the OSV database (24 Dec) found one: Guava 33.5.0-android (brought by the media library), advisory GHSA-xxph-c9ww-hj94, rated high, about reading Java-serialized Guava collections. Lede has no `ObjectInputStream` use at all, so it cannot be reached here.
- Fixed all the same: `app/build.gradle.kts` pins Guava 33.7.2-android. The Nightly builds and the 112 tests pass with it. The scan was done by hand; it is not yet part of the publish script.

**A11Y-01. Tappable areas rarely say what they are.** Low. Confirmed by count, not by TalkBack.
- 401 `clickable` uses, 36 with a role or click label. Icons are mostly labelled (505 with a description, 248 decorative; no icon-only button without a label was found). 264 text sizes are fixed in `sp`, which is fine, but nothing was checked at large font scale.
- Fix: a TalkBack pass over the five main screens first; then add roles where it reads badly.

**ARCH-05. Two web view packages.** Low. Confirmed.
- `ui/component/webview/` (inherited) is still used by `brief/webview/` and `ui/page/home/reading/BottomBar.kt`, beside Lede's newer copy. The inherited `WebViewClient.kt` opens two connections with no timeouts. Fix: move the three still-used pieces across and delete the rest. Size: small.

### Informational

**ARCH-02.** Nine files mix drawing and network code (3,050 lines): `ForYou.kt` (794), `PlacesLanguages.kt` (792), `RedditKey.kt`, `YouTubePlayer.kt`, `AddFeedsWeb.kt`, `OwnServices.kt`, `PodcastExtras.kt`, `DirectSiteIcons.kt`, `ShortsCheck.kt`. Split each into a fetch file and a screen file when next touched.

**ARCH-03.** 48 files are over 600 lines; two are over 1,000 (`FlowPage.kt`, one 960-line function; `ArticleDao.kt`). Known from pick 19.

**ARCH-04.** 155 of the 379 inherited files carry Lede edits. Taking future Read You changes will be slow. Decide whether Lede still follows Read You; if not, stop paying for the separation.

**ARCH-06.** About a dozen small files appear unused (roughly 700 lines), for example `ui/component/reader/ClickableTextWithInlineContent.kt`, `brief/ui/style/GlassLookPager.kt`, `ui/page/home/flow/ScrollToPositionFab.kt`, `brief/reading/ArticleLanguage.kt`, `brief/motion/RubberDots.kt`. Found by a name search, so each needs a compile check before removal. R8 already drops them from release builds.

**SEC-05.** The `googlePlay` flavour has its own older manifest (`app/src/googlePlay/AndroidManifest.xml`) with `usesCleartextTraffic` and no backup rules. It is not built today. Delete the flavour or bring it in line before it is ever used.

**REL-01.** No crash reporting leaves the phone (a local crash page exists: `infrastructure/android/CrashHandler.kt`). Right for a private app; say so in the privacy text.

## 5. Security assessment

Good, and checked:

- Certificate errors are refused in both web view clients (`brief/webview/WebViewClient.kt` line 228, `ui/component/webview/WebViewClient.kt` line 82). OkHttp checks certificates (`infrastructure/di/OkHttpClientModule.kt` line 73; the trust-all branch exists but its switch defaults to off).
- The reader page carries `script-src 'nonce-…'` (`brief/webview/BriefWebViewHtml.kt` line 30), so scripts inside an article do not run. The three JavaScript bridges expose only "picture tapped", "page ready" and a timing note.
- The AI key is encrypted with a key held in the Android Keystore.
- All six notification intents are immutable. The player service rejects untrusted controllers (`brief/player/PlayerService.kt` lines 107 to 117).
- Backup reading accepts only known entry names, caps sizes, and never writes entries to disk by name.
- No hardcoded API keys, no secrets in logs, no world-readable files.
- Permissions are the minimum for the features; storage permission stops at Android 9.

Weak: SEC-01 (high), SEC-03, SEC-02, SEC-04.

## 6. Performance assessment

No confirmed performance defect. Release-build figures for start-up and the Feeds page are good (PERF-01); lists and article pages are not measured yet. Structure is sound: paging for lists, indexes on the article table, Coil for pictures, no blocking calls on the main thread found in Lede's code (0 `runBlocking`, 0 `.commit()`), work off the main thread uses IO dispatchers. APK: 41.8 MB (Nightly, R8), 82.7 MB (debug).

## 7. UI/UX assessment

Covered by three earlier design audits (`docs/DESIGN-AUDIT.md`, `docs/DESIGN-REVIEW-R8.md`) and daily phone checks; contrast is machine-checked (`tools/contrast_check.py`). Today's check found and fixed one defect (settings preview corners in Expressive). The app has a clear, consistent identity across its three styles. Open: the device checks listed in `docs/OWNER-NOTES-21DEC.md`.

## 8. Build and release assessment

- Debug and Nightly builds work (Nightly built 23 Dec with R8 and resource shrinking; installed over the previous one on the phone with data kept, install date unchanged since 9 Dec).
- Signing: SEC-01.
- Versioning: `versionCode` 48 fixed for local builds; CI adds a build number.
- Database upgrade path: main database migrations 5 to 9 are registered and schemas exported; not tested automatically (DATA-01, TEST-01).
- CI: manual only, by the owner's choice (to save build minutes).

## 9. Test coverage and what to add

Existing: 54 tests. Parsers and helpers (Ask tools, communities, clusters, research feed, OPML, RSS helper, Google Reader ids, starred export) and 10 screen-piece tests.

Add, in this order, all with tools already in the project (JUnit, Robolectric, Compose test, Room testing):

1. Migration tests for `Reader` (5 to 9) and `brief_media` (1 to 2).
2. Backup rules test: every secrets file is excluded (added today).
3. Round-trip tests for the settings singletons (write, re-init, read).
4. Parser tests with saved replies for each outside source (NET-01).
5. DAO tests for the article list queries (unread, starred, older-than counts).
6. Worker tests for digest and auto-backup scheduling.
7. Screen tests for whole pages once the database can start inside a test.

Not recommended now: Espresso or a second mocking library.

## 10. Scores

Each score reflects only what was checked; where little was checked the score says so.

| Area | Score | Reason |
|---|---|---|
| Functionality | 7 | No placeholders or fake data; about a third of the features were seen working in the last two days; half were not re-run; one is broken for outside reasons. JSON feeds without a "date modified" field did not load at all until r147 (BUG-03). |
| Architecture | 6 | Sensible layers for the size; let down by 67 settings singletons, two settings stores and UI files that fetch. |
| Code quality | 6.5 | Few forced not-nulls that matter, no global scopes, comments explain intent; 48 long files and about 700 lines of likely dead code. |
| Stability | 8.5 | No crash records and no error lines from the app on the phone. After Android closes the app in the background, Settings (LIFE-01) and Add Feed with its typed text (LIFE-02) now come back; both seen on the phone. Not tried from an article page or Discover. |
| Security | 9 | Was 5 while every build was signed with a public key. The private key is on both installed apps, server logins are sealed with the phone's Keystore (SEC-03), the account form warns about an unencrypted server address (SEC-04), and all 349 shipped libraries were checked against the OSV database (one advisory, in Guava, not reachable here and pinned to the fixed version). Left: the login change has not been run against a real sync server. |
| Performance | 7 | Sound structure; the release build on the phone shows a 7 ms median frame and a 44 ms 99th percentile on start-up and Feeds scrolling; lists and article pages not measured yet. (Was 6 before the release build was measured.) |
| UI/UX | 8 | Three audits and constant device checking; consistent identity. |
| Accessibility | 6 | Icons labelled; roles sparse; never run with TalkBack or large fonts. |
| Testing | 6.5 | Was 3 (54 tests). Now 112: migrations for both databases, the mark-as-read and older-than queries, the Fever sync client against a small local server, saved searches, JSON feeds, Telegram, YouTube searches, podcasts, link helpers, a setting's round trip, the login vault, backup rules. `tools/check.sh` is the gate; `tools/publish.sh` will not build without it. The new tests found two real bugs (BUG-03, BUG-04). Still none for the refresh worker, the Google Reader client or whole pages. |
| Production readiness | 7.5 | Was 5. The signing key, the release-build measurements, a test gate and a publish script that was run end to end (`tools/publish.sh`) are done; a clean Lint run is still missing, and GitHub builds have no key. |

## 11. Repair plan

Order follows the brief: security and data first.

| Step | Issue | Needs approval? | State |
|---|---|---|---|
| 1 | SEC-02 backup exclude + test | No | Done today |
| 2 | SEC-01 private key with rotation | **Yes** (given 24 Dec) | Done: Lede Dev and the real Nightly both carry the new signature |
| 3 | DATA-01 migration tests for both databases | No | Done (r146) |
| 4 | BUG-02, BUG-01 | No | Done (r144, r146) |
| 5 | LIFE-01 trace and fix (confirmed twice) | No | Done (r145) |
| 6 | PERF-01 measure the Nightly | No (read-only) | Done for start-up and Feeds; lists and articles still to measure |
| 7 | SEC-03 logins under the Android Keystore | **Yes** (given 24 Dec: "do the fixes") | Done (r147), built so that no stored login can be lost; unit-tested, not run against a real server |
| 8 | NET-01 services check + parser tests | No | Parser tests for JSON feeds and saved searches done (r147); the services check and the other sources later |
| 9 | PERF-02 size cap in `LedeHttp` | No | Done for the shared helper (r146); 47 own-read sites left |
| 10 | SEC-04 http warning in the account form | Yes (given 24 Dec) | Done (r147), seen on the phone |
| 11 | ARCH-05, ARCH-06 remove duplicates and dead files | No | Three of Lede's unused files removed (r146); the rest later |
| 12 | A11Y-01 TalkBack pass | No | Later |
| 13 | PERF-03 list keys | No | Read: not needed (short fixed lists) |
| 14 | ARCH-01 settings registry | Yes (broad) | Later |

## 12. How to raise each score

Ordered by how much each step moves the number. "Now" is the score after today's fixes.

| Area | Now | What raises it | To |
|---|---|---|---|
| Security | 9 | 1. (Done) the private key on the real Lede. 2. (Done) server logins sealed with the Android Keystore. 3. (Done) a warning for `http://` server addresses. 4. (Done once, by hand) a scan of the shipped libraries; make it part of `tools/publish.sh`. 5. Try the login change against a real FreshRSS or Fever server. | 9.5 |
| Testing | 6.5 | 1. (Done) `tools/check.sh` before every build that leaves the laptop. 2. (Done) tests for the list queries. 3. (Done for Fever) the sync clients against a local server; the Google Reader client next. 4. (Done: JSON feeds, saved searches, Telegram, YouTube searches, podcasts) parser tests for the outside sources; communities and research already had some. 5. One emulator smoke test of first run. 6. A test for the refresh worker (needs the `work-testing` library). | 7.5 |
| Production readiness | 7.5 | 1. (Done) the signature on the real app. 2. (Done) `tools/publish.sh`: committed sources, tests, Nightly build, signer check, a rotated copy; it never installs or uploads. 3. A clean Android Lint run. 4. The key in GitHub's secrets if GitHub builds are to be used again. | 8.5 |
| Accessibility | 6 | 1. A TalkBack pass over Feeds, the list, an article, Add feed and Settings. 2. Roles and click labels where it reads badly (401 tappable areas, 36 labelled). 3. A check at 130% and 200% font size. | 8 |
| Architecture | 6 | 1. One registry of settings files (name, "holds a secret") that backup rules and backup code read. 2. Split the nine files that both draw and fetch. 3. Fold the inherited web view package into Lede's. | 7.5 |
| Code quality | 6.5 | 1. Break up `FlowPage.kt`'s 960-line function. 2. Remove the remaining unused files (three removed today). 3. Fix what Lint reports. | 7.5 |
| Performance | 7 | 1. Measure the article list and an article page on a release build. 2. Find which frames miss the deadline at start-up. 3. Decide whether the web view kept alive on Feeds is worth its memory. | 8.5 |
| Functionality | 7 | 1. Run the unverified half of the feature matrix once. 2. A "services check" action that calls every outside source. 3. The first-run checks on an emulator. | 8.5 |
| Stability | 8.5 | 1. (Done) Add Feed and its typed text return after a background kill. 2. The same kill test from an article page and from Discover. 3. Open sheets on other pages (filters, a folder's sheet). | 9 |
| UI/UX | 8 | The device checks still owed: the dark launch fade, first run, the tour in Classic and E-ink. | 9 |

## Fixes made after the audit

| Build | Issue | Change | Check |
|---|---|---|---|
| r144 | SEC-02 | `lede_podcast_index.xml` added to the exclude lists in `backup_rules.xml` and `data_extraction_rules.xml` (cloud backup and phone transfer) | New `BackupRulesTest` (3 tests) fails if any of the five secrets files, or the database, is missing from a list |
| r144 | BUG-02 | `brief/feeds/SavedSearches.kt` line 312 returns instead of forcing a not-null | Compiles; not reproduced on a device before or after |
| r145 | LIFE-01 | `brief/app/LedeOverlay.kt`: the open overlay page (Settings, Discover, Front page) is saved with the screen state and put back, fully open, after a background kill | Phone, r145: Feeds → Settings → Gestures, Home, `am kill`, reopen: Gestures returns; Back goes to Settings, Back again to Feeds |
| r146 | SEC-01 | Private key, rotation script, build guard (details under SEC-01) | Phone: both installed apps carry the new signature with data kept; an old-key build is refused on Lede Dev; r146, signed with the new key alone, installs over the rotated Lede Dev |
| r146 | DATA-01 | New `DatabaseMigrationTest`: builds each database as Room made it at every exported older version (main 5 to 8, media 1) and opens it with today's code; the media test also checks its rows survive, without the wipe fallback | 2 tests pass |
| r146 | PERF-02 | `LedeHttp.text` stops at 16 MB unpacked and answers null beyond it (`brief/net/LedeHttp.kt`). Covers every caller of the shared helper; the sites that read replies themselves are unchanged | New `LedeHttpCapTest` (4 tests, one with a small gzip that unpacks to 8 MB) |
| r146 | BUG-01 | `ui/ext/DateExt.kt`: a formatter per use with `Locale.ROOT` instead of three shared ones | Compiles; backup page opens on the phone |
| r146 | ARCH-06 | Removed three unused files of Lede's own: `brief/reading/ArticleLanguage.kt`, `brief/motion/RubberDots.kt`, `brief/ui/style/GlassLookPager.kt` (212 lines) | The build passes without them |

63 unit tests pass on r146 (57 on r144 and r145). On the phone r146 opens with its data (865 unread), Settings and the Backup page open, no crash record and no error lines from the app itself.

| Build | Issue | Change | Check |
|---|---|---|---|
| r147 | SEC-03 | Server logins sealed with the Android Keystore; old form still read; one-time re-seal | `LoginVaultTest` 8/8; Lede Dev opens with its data and nothing changed in its database (Local account only); not run against a real server |
| r147 | SEC-04 | A warning line for `http://` server addresses in the three add-account forms | `HttpLoginRiskTest` 3/3; seen on the phone for internet, home and https addresses |
| r147 | BUG-03 | JSON feeds without `date_modified` load | `JsonFeedTest` 4/4 (two of them failed before the fix) |
| r147 | LIFE-02 | Six typed-text fields saved | Does not help after a kill on Add feed (seen on the phone); see LIFE-02 |
| r147 | TEST-01 | `ArticleDaoTest` (6), `SavedSearchesTest` (6), `JsonFeedTest` (4), `LinkHelpersTest` (3), `TopCardSettingTest` (3), `tools/check.sh` | The gate was run twice and stopped both times as it should (a compile error, then the two JSON feed failures) |
| r147 | SEC-01 | The build guard, tested with the key file moved aside for a moment | A nightly build stops with the error; a debug build still configures |

96 unit tests pass on r147. On the phone r147 opens with its data (865 unread), no crash record and no error lines from the app itself.

| Build | Issue | Change | Check |
|---|---|---|---|
| r149 | LIFE-02 | Add Feed and its typed text come back after a background kill | Seen on the phone (r148 file, same code): three cases |
| r149 | BUG-04 | The Basic sign-in header no longer ends in a line break | `FeverApiTest` (failed before the fix) |
| r149 | TEST-01, NET-01 | `FeverApiTest` (8), `TelegramFeedTest` (4), `YouTubeAndPodcastsTest` (4) | 112 tests pass |
| after r149 | DEP-01 | Guava pinned to 33.7.2-android | Nightly built; 112 tests pass |
| after r149 | Release | `tools/publish.sh` | Run end to end: stopped once on a mistake in its own fingerprint check (fixed), then produced `dist/Lede-nightly-a29bcc2b.apk` and its rotated copy. Neither is installed anywhere |
| after r149 | PERF-01 | `-PperfAsDev=true` builds the release-type variant under Lede Dev's app ID | Built (not debuggable, Lede's key). **Not installed and not measured: the phone was disconnected** |

Still waiting on a device: the article-list and article-page figures (phone), and the first-run checks, the tour in Classic and E-ink, TalkBack, large fonts and a real sync server (emulator; another session's emulator held the laptop's memory).

## Addendum: Android Lint

First try: stopped after about 50 minutes without a result (0.9 GB of memory free, other sessions building).

Second try, with the laptop free: finished in about five and a half minutes. **69 errors, 575 warnings, 54 hints.**

| Error | Count | What was done |
|---|---|---|
| NewApi | 3 | **BUG-05 (High): `PackageInfo.longVersionCode` does not exist before Android 9, and Lede allows Android 8.0 and 8.1.** Two call sites (the style store and the update download) ran at start, so the app would have crashed on opening there. Now `PackageInfoCompat.getLongVersionCode`. Not tried on such a device (none here) |
| LocalContextGetResourceValueCall | 28 | Strings read through `LocalResources`, so they follow a language or font change |
| NonObservableLocale | 15 | New `ledeLocale()`; dates and month names follow a language change at once |
| RememberReturnType, StateFlowValueCalledInComposition, SuspiciousIndentation, UnsafeOptInUsageError, WrongConstant, RestrictedApi, ByteOrderMark | 17 | Fixed or, where the code is right and Lint cannot see it, marked with the reason |
| MissingQuantity | 6 | Left: plurals in translations that are not shipped |

Third run, after the fixes: **7 errors** (the six plurals above and one in the new locale helper, fixed in r152), 575 warnings, 54 hints. The warnings are mostly unused resources (186), KTX suggestions (123) and plain `Log` calls (44); none was a defect on reading.

## Addendum: the afternoon of 24 Dec (r150 to r152)

**Measured on the phone with a release-type build** (`perf-as-dev.apk`, not debuggable, on Lede Dev's data):

| Screen | Frames | Slow | p50 | p90 | p95 | p99 |
|---|---|---|---|---|---|---|
| Start and ten Feeds scrolls | 387 | 2.33% | 5 ms | 6 | 10 | 30 |
| Article list, open and eleven scrolls | 977 | 0.20% | 5 | 7 | 8 | 12 |
| Article page, open and nine scrolls | 727 | 0.96% | 5 | 7 | 8 | 19 |

Memory on the article page: 389 MB in all, four web views alive (not looked into). No crash records.

**Accessibility (A11Y-01).** Eleven screens read on the phone the way a screen reader sees them (uiautomator, about 170 tappable items). Without a name: 13 switches that sit beside their own text, the Add Feed search box, the Discover picture. All named in r151 and seen again on the phone. Not done: listening with TalkBack, large fonts, and a few targets a little under 48 dp (Feeds bar actions 44 dp, style chips 46 dp, "More topics" 44 dp, Discover's "More options"), which would move the layout.

**Settings files (ARCH-01).** `brief/backup/SettingsFiles.kt` names all 102 settings files: 5 secret, 13 in Lede's own backup, 84 on this phone only. Lede's backup and the backup-rules test read it; `SettingsFilesTest` reads the sources and fails for a settings file the list does not name. What is backed up did not change. Open for the owner: only 13 of the 102 are in Lede's backup file, so a restore on a new phone loses looks such as the top card, feed layouts and article buttons.

**Unused code (ARCH-06).** 14 inherited files removed in all (3 in r146, 11 in r151).

**Scores after r152:** Security 9, Performance 8.5, Stability 8.5, UI/UX 8, Production readiness 8, Functionality 7, Code quality 7, Accessibility 7, Testing 6.5 (116 tests), Architecture 6.5.

**After r154 (24 Dec, afternoon).** Lede's backup carries the looks: `SettingsFiles` is now 5 secret, 38 in the backup, 59 on this phone only (`LedeSettingsBackupTest`, 3 tests). Google Reader sync client covered (`GoogleReaderApiTest`, 8 tests): 127 tests, 0 failed. Memory on Lede Dev (debug): graphics about 160 MB, code 44, native heap 33, Java heap 28, about 370 MB swapped out; web views 1 on Feeds, 3 in an article, 1 again after leaving (no leak; the third one in an article is not identified). Signing key copied to the owner's Google Drive, checksums matched, upload seen in Drive's index. Lint not rerun.

**Scores after r154:** Security 9, Performance 8.5, Stability 8.5, UI/UX 8, Production readiness 8, Functionality 7.5, Code quality 7, Accessibility 7, Testing 7 (127 tests), Architecture 6.5.

**After r155 (24 Dec, later).** PERF: the memory question is answered. About 500 MB of the app's footprint is the on-device AI model prepared at start (native about 340 MB, graphics about 160 MB); without it a cold start is about 330 MB and an article page about 340 MB on the debug build. No leak; web views return to 1. ARCH-01: settings files are opened one way (`ledePrefs`, 109 files). ARCH-02/03: `ArchitectureGuardTest` freezes the draw-and-fetch (11), draw-and-database (9) and over-1,000-line (2) lists. TEST-01: `RefreshScheduleTest`. 135 tests, 0 failed. A11Y: tap targets under 48 dp measured on four screens, picture with the owner.

**Scores after r155:** Security 9, Performance 8.5, Stability 8.5, UI/UX 8, Production readiness 8, Functionality 7.5, Code quality 7.5, Accessibility 7, Testing 7.5 (135 tests), Architecture 7.

**After r159 (24 Dec, the review).** An adversarial pass over r153 to r155. Eight faults confirmed and fixed, each with a test where a test can reach it: two in the E-ink openings (steps skipped on a slow start; the first colour, where the first correction was itself wrong and a recording caught it), three in the settings backup (a number JSON cannot hold; one broken entry losing a whole file; a value of another kind), the missing "reopen Lede" message after a restore, a "0 of your topics" box, and a wrong count in Advanced settings. A11Y: the four controls measured under 48 dp now read 48 dp on the phone, in E-ink and Classic. 142 tests, 0 failed. Still open: restore merges instead of replacing, "Glass · 2" shown in E-ink, the inherited sync-choice fault; the unverified list is in the owner notes.

**Scores after r159:** Security 9, Performance 8.5, Stability 8.5, UI/UX 8, Production readiness 8, Functionality 7.5, Code quality 7.5, Accessibility 7.5, Testing 7.5 (142 tests), Architecture 7.

## Addendum: the second full pass (r160 to r164, 24 Dec afternoon)

The owner: "install and do the checks properly for all the things and do a full audit after everything is done". This pass was run on r162 to r164. Where it says "seen", it was seen on the emulator (Android API 37, Lede Dev with real feeds); the phone was locked for the whole pass, so nothing here was seen on the phone's screen.

**What changed since r159**

| Build | Change | How it was checked |
|---|---|---|
| r160 | **Restore reads Lede's own settings back.** Backups have carried them since 22 Nov, and a restore never read that part: `readZip` did not know its name. | `BackupPartsTest` reads every part a backup writes and checks a restore unpacks it; it failed against the old code. Seen: a real backup restored on existing data and on a brand-new install. |
| r160 | **"Replace my current looks"** in the restore dialog. Off (as before): the backup's settings are added. On: the 28 look files end up exactly as in the backup. | 5 tests. Seen on a new install set to Classic: after the restore and a reopen it was in the backup's look; all 12 values in the backup matched the device and no look file held a key the backup did not have. |
| r160 | Three sync choices lost their default if one of their values was named before the list was read (inherited). | `SyncChoicesTest`, which failed against the old code. |
| r160 | E-ink's Advanced settings no longer lists a Glass group that leads to nothing. | Seen in all three looks: E-ink "Start-up 1" and no Glass; Classic and Expressive keep Motion and Glass. |
| r160 | AI code: deprecated calls replaced; "AI picks" reads a light row instead of whole articles. | `RecentLightTest`; build. Not seen working with a model (none on the emulator). |
| r161 | 182 unused resources removed: 174 texts with their 2,795 translation lines, one colour, 7 pictures. | Build, tests; Lint's unused-resource count went from 186 to 6. |
| r162 | 6,259 full names in the code became imports, in 416 files. | Every one of the 4,882 compiled classes was rebuilt and the set of classes, methods, fields and texts it refers to compared with the set recorded before: identical for all. |
| r162 | The Pocket AI picture was offered to a screen reader as a button with no name. | Seen: the AI model page went from one unnamed item to none. |
| r164 | First run for a screen reader: the look previews offered 12 dead buttons; a picked topic did not say it was picked; the tour's nine page marks had no names. | `FirstRunAccessTest`. Seen: Pick your style offers 4 named items (was 16); a picked topic reports checked; the marks read "Page 3 of 9". |
| r164 | "Where do your feeds live?": the clock and status icons were dark on the dark banner. | Seen in Classic on a first start: white over the banner, dark again on the next page. |

**The phases again, with this pass's evidence**

- **Security.** No key file or secret-looking text in the tracked sources (the only tracked keystore is Read You's public one, handled by SEC-01). 11 exported parts: the main and share activities, the player service, the media-button receiver and 7 widget receivers. Android's own backup leaves out the database, the AI model and the five secret settings files. Plain http stays allowed on purpose (home servers). The in-app web views expose four small calls to pages (picture tapped, page ready, video playing, a timing note in Nightly); file access is on only when the reader uses a font file of their own. Lint's security kinds: one exported service (the player, as intended) and the plain-http allowance. Nothing new.
- **Stability.** No crash record across two first starts, three restores, three look changes and a font-size change. The restore fault above was a silent one: no crash, the settings simply did not come back.
- **Functionality.** A whole first start was walked in Classic: opening, Pick your style, Welcome, feeds, topics (two followed, 24 feeds added), Hold for more, the nine tour pages, Feeds. The notification question came only after the tour. A backup made by the app was restored three times (see the table).
- **Accessibility.** Read the way a screen reader sees them: Feeds, article list, article, Settings, Backup, AI model, Add feeds, Reading stats, every first-run page and every tour page. After r164 nothing tappable on them lacks a name. At 1.5 times font size Feeds, Settings and Colour & style stay usable and nothing drops under 48 dp. Still under 48 dp on the first-run pages, left because those pages were fitted by hand: topic cells in Classic (45 dp), the three look tabs (38 dp), the tour's page marks (13 by 32 dp; swiping and the Next button do the same).
- **Performance.** Not measured again in this pass (it needs the phone). The r152 and r155 figures stand.
- **Code.** 767 Kotlin files, about 153,000 lines. 555 compiler warnings, 292 of them one inherited deprecation in the preference files. Lint at r162: 6 errors, 396 warnings (was 577), 54 hints. The 6 errors are plural forms missing in the Czech and Slovak translations; they need someone who writes those languages.
- **Architecture.** The guard had been blind to two files: `ForYou.kt` and `NotificationsPage.kt` draw a screen and read the database, but named the database class by its full name, which the guard's pattern could not see. With imports it can; the list is now 11, and it is the honest number. `ArticleItem.kt` is over 1,000 lines through import lines alone.
- **Tests.** 156, 0 failed (142 at r159). New: backup parts, exact restore, sync choices, the light query, first-run accessibility.
- **Build and release.** The publish script ran on the last app commit (`e7e16623`, r164): 156 tests, 0 failed; a signed Nightly was built (`dist/Lede-nightly-e7e16623.apk`, 42.1 MB, sha256 `51a75755...0e27`) with its key-rotation copy, and the script checked that both are signed by Lede's own key. Neither is installed anywhere. The debug build is 87 MB. GitHub still builds only when started by hand.

**Found, not changed**

1. Lede asks for the notification permission on every start until it is answered; closing the question is not an answer. Android itself stops showing it after two refusals, so this mostly shows on a first day.
2. After a restore on a new phone the folders it brought have no articles until the first refresh, so the Unread view does not show them (All does). Starting a refresh after a restore would fix it; that touches syncing, so it waits for a yes.
3. The 62 other inherited preference classes share the sync choices' pattern. Nothing in the app trips it.
4. Widgets and Add feeds still read whole articles where a light row would do.
5. A screen reader reads each tour page as one item (the page's backdrop swallows taps and so groups everything on it).
6. On "Where do your feeds live?", scrolled to the end, the heading slides under the clock.
7. Two more unused texts (`wiki_link`, `telegram_link`) and the four kept for commented-out code.

**Not verified**

- Anything on the phone's screen for r160 to r164 (it was locked; r164 is installed on Lede Dev and starts are still to be seen there).
- TalkBack itself (not installed on the emulator); this pass read the accessibility tree instead.
- The first run in E-ink and Expressive on r164 (only Pick your style was seen there); the status icons with the banner scrolled away; the feeds page opened from Refresh & accounts.
- Android 8, tablets and landscape, a real sync server, the openings at night on the vivo, AI summaries after the AI tidy.

**Scores after r164:** Security 9, Performance 8.5 (not remeasured), Stability 8.5, UI/UX 8, Production readiness 8, Functionality 8 (was 7.5: a restore now brings Lede's settings back, seen end to end), Code quality 8 (was 7.5: imports, unused resources, Lint warnings down by a third), Accessibility 8 (was 7.5: first run and tour; TalkBack itself still not run), Testing 8 (was 7.5: 156 tests), Architecture 7.

### r164 on the phone (24 Dec, about 2:45 pm)

Seen on Lede Dev on the owner's phone, in Classic, before the push.

- Advanced settings: Classic "Motion · 6" and "Glass · 2"; E-ink "Start-up · 1", no Glass. Look switched back; the four look files are identical to the copies taken before.
- Tappable items without a name: Feeds 0 of 26, article list 0 of 13, article page 0 of 15, Settings 0 of 11, AI model 0 of 10, "Where do your feeds live?" 0 of 5, Backup & move 1 of 12 (a strip at the bottom edge, not looked into).
- Under 48 dp: the "Filters" link on Settings (32 dp high) and the tour's page marks (18 dp wide).
- Status icons on the feeds page: white over the banner, dark again on the page behind.
- AI summary after the tidy: the headline-only answer on a short item, a full summary on a long one. The engine that wrote it was not checked.
- Restore opens the system file screen (nothing picked). Cold start clean. No crash records. The real Lede (r159) starts; its first-install time is unchanged.
- Found: no loading mark was visible while the full article was fetched (under two seconds); the shimmering shape shows only on slower fetches.

This takes "anything on the phone's screen for r160 to r164" and "AI summaries after the AI tidy" off the not-verified list. TalkBack, first run in E-ink and Expressive, Android 8, tablets, a real sync server and the openings at night stay on it.

### r166 and two crash records (24 Dec, about 4:30 pm)

- r166 (commit `43815a93`, on Lede Dev only): the full-article fetch shows it is working (button and page), the bar's icons are evened against Smart RSS, three list options are searchable. 165 tests. Seen on the phone in Classic and on the emulator in all three looks; see the owner notes of 4:30 pm.
- **New findings, not yet looked into (STAB):** the phone's crash log holds two crashes of Lede Dev r165 from today. An out-of-memory stop at 3:22 pm at the 256 MB limit while the app was in use, and a layout fault at 3:54 pm (corrected in the evening: the app had been in front for 59 seconds, since 3:53:30, not one second) (`IllegalStateException: layout state is not idle before measure starts`, inside the Material adaptive library's `ThreePaneScaffold`, with no frame of Lede's own). Earlier checks today found 0 crash records, so both are new since about 2:55 pm. They count against Stability until explained.

## Addendum: the evening of 24 Dec (r170 to r173): both crashes fixed, the rest of the feature table

Ten commits on the laptop, none pushed: `2f8fc92e`, `3ce98295`, `8c353117`, `f4401d4b`, `5ab5630a`, `dba619e1`, `19ad16a5`, `a12e3155`, `282b8cf4`, `31c87c3d`, and the bar heights after them. 214 unit tests, 0 failed (was 165). r172 is on Lede Dev on the phone and on the emulator; the real Lede is untouched (first-install time unchanged).

### The two crashes

**Out of memory (3:22 pm, r165): cause found and fixed (`2f8fc92e`, `8c353117`).** Add Feed's previews downloaded and parsed whole feeds, six at a time; a podcast feed can be 26 MB and needs 128 to 176 MB while it is read. A preview now reads the first megabyte and cuts it after the last whole story; long feeds are parsed two at a time.

- Emulator (192 MB limit), Add Feed › Podcasts in card view, same steps. r169: memory pinned at 190 to 192 MB, four `OutOfMemoryError` in 16 seconds. r170: none, highest 146 MB.
- Phone (256 MB limit), same page. r170: highest 145 MB, none thrown. r171 (two at a time): highest 128 MB, none thrown.
- Four real feeds of 5 to 28 MB give the same first twelve stories from their first megabyte as from the whole feed (`FeedHeadTest`, 12 tests).
- **Not changed, needs the owner's yes:** following a feed and the refresh still read whole feeds (sixteen at once in the refresh). That is feed reading and the background job. **Changed at r177 with his yes** (`7ac6d1a0`): a feed longer than a megabyte waits its turn and only one such feed is read at a time; nothing is cut. Emulator, the same data: a refresh took 45.3 s at r176 and 21.1 s and 17.2 s at r177, with no out-of-memory lines, so reading long feeds one at a time did not slow it (the faster times may be the network, not the change).

**Layout fault (3:54 pm, r165): its precondition removed (`3ce98295`); the fault itself was never reproduced.** The stored report shows a YouTube web view holding the focus while Compose removed it from a list; the focus search that follows re-measures the list in the middle of its own update. A web view inside a list can no longer take the focus from a touch (`noTouchFocus()`, and a guard test names the three places). Seen on the emulator: before, a tap inside the player focused the web view; after, it does not, and the player's own controls still answer. Six attempts to reproduce the crash on r169 failed, so "fixed" here means the state in the report can no longer arise by touch. A keyboard can still focus these web views.

### Faults the feature checks found, all fixed

| Fault | Where seen | Fix | Seen fixed |
|---|---|---|---|
| A podcast episode would not play: "Couldn't play this episode" (`Response code: 302`). The player refused a redirect that changes between http and https | Phone, r171, BBC Global News Podcast | `a12e3155` | Emulator and phone, r172: the same episode plays |
| Back from a story restored after Android closed the app led to all feeds, not its folder | Phone, r170 | `5ab5630a` | Phone, r171: Technology |
| The notification question came on every start until answered | Emulator, r169 | `5ab5630a` | Emulator, r172: once, then not on two more starts; once at the end of each first run |
| Podcast chapter and transcript notes were written under throwaway ids at every refresh and the whole file was emptied at 1,500 notes | Read in the code | `f4401d4b` | `PodcastExtrasTest`, 5 tests. Not seen on a device |
| Episode tiles under Watch & listen were plain though the mini player had the cover | Phone, r171 | `282b8cf4` | Emulator and phone, r172 |
| A summary ended in the words "&nbsp;" | Phone, r171, Triage, a Mint story | `31c87c3d` | Phone, r172: a Mint card ends cleanly (whether that card held the code was not checked); `SummaryTextTest` |
| "duplicates" broke as "duplicate / s"; "Add a blocked word" was cut | Emulator, 360 dp, r169 | `dba619e1` | Emulator, r172 |
| "Hide duplicate stories" had no test | | `19ad16a5` | `StoryCopiesTest`, 10 tests |

### Found, not changed (for the owner)

- One saved article cannot be removed again; only a whole feed can be cleared. **Fixed at r177** (`87f7eb33`), seen on the emulator and the phone.
- The big title of a list breaks a long single word in the middle ("Lemmy.Worl / d - science"). **Fixed at r177** (`836f1346`, `60d08e7b`), seen on the emulator.
- After "Save this search as a feed" the card looks the same; only the Undo bar says it worked.
- On the Filters page the "21 found" mark stays after the watched word is removed.
- At 360 dp the hint "Add a word or phrase" wraps to two lines in its field.
- A long page in the web renderer is blank on an emulator (`WebViewLayout` asks for a software layer on emulator hardware; "too large to fit into a software layer" in the log). Phones are not affected; it limits what an emulator can prove.
- A restore does not start a refresh, so restored folders look empty in the Unread view until the next one. **Fixed at r177** (`07ab8dc9`), seen on the emulator.

### What the checks did on the owner's phone (Lede Dev only)

Marked read by opening: four stories (two from The Register, one from Android Authority, one from Mint). Added and removed again: one saved YouTube search, three community feeds, one watched word and its list. Online AI was switched off for one summary and the file put back byte for byte. Read aloud spoke for about ten seconds and a podcast for about two, at the phone's volume 4 (the phone refused a volume change over adb). One test notification was left in the shade and one paused episode in the mini player. One tap may have landed in the owner's own app when it came to the front; that screenshot was deleted. No look file changed.

### Still not verified

As of 25 Dec, 1:40 am (r179): the in-app update (needs a release in `Lede-releases`), a sync server, the phone with its network off, Piper's engine speaking, "Only watched words" alerts, the month recap card, TalkBack, Android 8 (an Android 8 emulator, `Lede_A26`, is set up and was never started), tablets and foldables in this pass. Closed since this list was first written: the dark launch fade on vivo, Classic's first run, the other five widgets, the digest at set times, the Kokoro voice, backup and restore.

**Scores after r173:** Stability 9 (was 8.5: both crash records explained, one reproduced and measured fixed), Functionality 8.5 (was 8: the feature table is run, and the one broken feature it found plays), Testing 8.5 (was 8: 214 tests, filters and feed reading covered), Performance 8.5, Security 9, UI/UX 8, Production readiness 8, Code quality 8, Accessibility 8, Architecture 7.

## Addendum: the night of 24 to 25 Dec (r177 to r179): the owner's six approvals, the rest of the feature table, the openings on a phone in night mode

**Built with the owner's yes (r177).** A refresh and a follow no longer hold several long feeds in memory at once (`7ac6d1a0`, `LongFeedsTest`); one refresh after a restore that brought feeds (`07ab8dc9`); one saved page can be deleted from its hold menu (`87f7eb33`, `SavedDeleteTest`); list pictures start per look and a big list title keeps its words whole (`836f1346`, `60d08e7b`, `ListPicturesTest`); Classic's first start has the look picker's circle behind the name (`f1621bf2`); widgets follow a save and a delete at once (`cc5cf24e`).

**r178.** Pinch to resize the list starts off in every look, and a stored choice is kept (`7b4bb26e`, `PinchDefaultTest`, 4 tests; the switch was seen off on the phone, the gesture itself cannot be made over adb). Calm Classic's description says what the switch does today (`5e5fb923`). A voice's sample button goes back to play when the sample ends (`a23033ed`, not seen on a device).

**r179, found by recording cold starts on the phone in night mode.**

| Fault | Where seen | Fix | Seen fixed |
|---|---|---|---|
| The dark launch page fade of 24 Dec never ran: it asked the app's own night mode, which says "day" whenever Lede's look is light | Phone, r178, Expressive, both openings | `9c978f9c`: the colour is read off the launch view as it is handed over | Phone, r179: Expressive By style twice and the Icon opening once, 15 steps from dark to light |
| Expressive's and Classic's By-style openings ran their clocks under the launch page, so the L's rise, half of the ring's sweep and Classic's first rings were never seen on a cold start | Phone, r178 | `9c978f9c`: they wait for the launch page to lift | Phone, r179 |
| Expressive's ring grew to a part-open size, stood for over a second and faded where it stood (the owner: it "was supposed to open completely and reveal the screen") | Phone, r178 | `9c978f9c`: it creeps on by 12 % while the picture stands (1.2 s, was 1.6 s), then opens past the farthest corner with Feeds showing through it | Phone, r179, twice: off the screen about 4.5 s after the launch page lifts |
| A first try held every late frame of the opening to 50 ms; with the phone busy at the reveal the opening ran in slow motion | Phone, a build that was never committed | `9c978f9c`: only the first 700 ms are held, for 400 ms of waiting at most (`HeldClock`) | Phone, r179, twice: 45 frames in each half second through the stay, 16 to 37 during the reveal, nothing moving after 5.5 s |
| Classic's By-style page went from dark to grey in a single frame | Phone, r179 before `d655e538` | `d655e538` | Phone, twice: 12 steps |

Tests: 292, none failing (`LedeOpeningClockTest` 13, `EinkOpeningRulesTest` 4). Not seen: these openings on a phone that paints a light launch page, in a dark look, on a tablet, or with animations switched off in the phone's settings.

**On the owner's phone (Lede Dev only).** One test page was shared in and deleted again. Looks were switched for pictures and recordings and put back byte for byte each time (four settings files, compared by checksum). No story was marked read. The real Lede was not touched after its r176 install (22:41:53).

**Scores.** Unchanged from r173 except Functionality 9 (was 8.5: backup and restore, all seven widgets, the digest at set times, Classic's first run and the dark start are now seen working, and four of the "found, not changed" items are fixed) and Testing 8.5 (292 tests).

## Addendum: 25 Dec, 2:50 am (r180 and r181): readability, the phone offline, TalkBack, Android 10+

| Row | Before | Now | How it was checked |
|---|---|---|---|
| Story bar icon contrast | 3.5 : 1, empty star 2.35 : 1 on a middle-tone pill | 7.1 : 1 and 4.55 : 1 (`b353c4b2`) | Phone, same story before and after, measured from screenshots; `ReadabilityTest` |
| Front page banner at night | chips 1.2 : 1, status bar clock 1.2 : 1 | banner's ink on the chips, light status bar icons (`b353c4b2`) | Phone, Classic, night; `ReadabilityTest` for every sky |
| Folder count with TalkBack | read figure by figure | one number (`b353c4b2`) | Screen's tree on the phone; `ReadabilityTest`. Speech not run again |
| No connection | raw "Unable to resolve host" in the AI card, translation, Add feed | plain words (`6653bbd0`) | Phone offline for Summarize; `PlainErrorsTest` for the rest |
| The phone with its network off | not verified | Verified on r179: opens, reads stored stories, reads aloud, saves a shared link | Phone, Wi-Fi and data off |
| TalkBack | not verified | Partly: Feeds, a list, a story page | Phone, Tab-key stepping, speech shown on screen |
| Month recap card | not verified | Rule verified (`d5027f2d`); drawing not seen | `MonthRecapRuleTest`, six tests |
| Android 8 | not verified | Not applicable: minSdk 29 (`17de4541`) | Package manager on the phone reports minSdk=29 |

Found and not changed: Summarize offline does not use the ready on-device model; "Parse full content" offline replaces the stored text; a failed refresh has no words with the numbers or art top card; a page saved offline blames the site; on a story page the Tab key stops at the star.

Still not verified: Piper's engine speaking, "Only watched words" alerts (both need the phone's network), TalkBack on settings pages, sheets, first run, Classic and E-ink, tablet and foldable (the phone refuses to run an app on its simulated display), the in-app update, a sync server.

Tests: 313, none failing.

## Addendum: 25 Dec, late morning (r182 to r185): the smaller build checked, four faults it showed, updates from the phone

| Row | Before | Now | How it was checked |
|---|---|---|---|
| App size | 61.6 MB | 37.9 MB (`3bfe4016`) | The published file; `ShrinkRulesTest` for what is found by name |
| Lede's voices, first story after a start | silent, player says "playing" | reads to the end (`0dc7653a`) | Fault seen twice on the phone; fix on the emulator; `VoiceLoadTest` fails with the old line |
| Story bar headphones while reading | no pause | pause, go on, hold for speed (`0dc7653a`) | Emulator; `ReadAloudBarTest` |
| "Only watched words" alerts | not verified | Verified; a story was listed twice, now once (`7c515a81`) | Alert seen on the phone before the fix; `DigestLinesTest` for the fix |
| Refresh after switching accounts | the old account with the open one's kind and login; failed each time | keeps to its own account and times (`1ab61a74`) | Emulator with a local, a FreshRSS and a Fever account and a stand-in server; `OwnAccountRefreshTest` |
| A server failing midway | not kept, not tried again | kept as an error and tried again (`1ab61a74`) | `OwnAccountRefreshTest` |
| Widgets in the shrunk build | all seven showed the same list (never published) | each its own (`1e6fa6ab`) | Emulator, seven widgets; `ShrinkRulesTest` |
| In-app update | not verified; could not have worked (the tag held no version, every build had code 48) | Verified (`4913ab25`) | Emulator, published build, from the card on Feeds to "App updated"; `PublishedUpdateTest` |
| A sync server | not verified | Verified: FreshRSS and Fever sign-in, wrong password, sync, stars sent | Emulator, stand-in server on the laptop (not a real FreshRSS) |
| Offline: summary, refresh, full article, saved page | raw or missing words | plain words, stored text kept, summary by the phone's AI (`02672e89`, `aa155726`) | Phone with Lede Dev alone cut off: summary, refresh, Follow; unit tests for the rest |
| Tablet and foldable | not verified on this build | Expressive verified by screen size; similar stories were missing from every tile layout, fixed (r186) | Emulator at 1280 x 800 dp and 841 x 700 dp; `SimilarStoriesTest` fails on the old code. Not a real fold; Classic and E-ink not run again |
| Story page by keyboard | stopped at the star | every button reached, one stop each (`72b7f684`) | Unit test and emulator; TalkBack's speech not run again |

Still not verified: TalkBack on Settings pages, sheets, first run, Classic and E-ink; Classic and E-ink at tablet size, a real fold; the month recap card on a device; the read-aloud and alert fixes on the phone itself.

Tests: 364 in the first published build's gate, none failing; 368 with r186.
