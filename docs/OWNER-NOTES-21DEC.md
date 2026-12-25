# Owner's notes, 21 Dec 2026 (29 items; there is no item 5)

Recorded as given, sorted by kind. Status is updated as each one is done. Anything that changes how a
screen looks gets a mockup first (owner's rule); "check" items are investigated before anything is changed.

## A. Bugs (fix first)

| # | Note | Status |
| --- | --- | --- |
| 25 | Sharing some sites (from the Beaky app, via the "open in Lede" bar) crashes Lede, though the article is still saved for later | same crash as the pictures one below (log, 20 Dec 22:31 to 22:48); fixed with it |
| 24 | Portrait videos show as landscape in the list (e.g. Rishabh Bidhuri, YouTube, 18 Dec 9:30 pm); keep each video's own shape | done (seen on the phone): Shorts from channel feeds show upright, including as the list's first (lead) story |
| 26 | Reddit doesn't work: don't load the feed page with its entries; leave it blank or show what is needed (the app key) | done (21 Dec, seen on the phone): with no key the Reddit tab shows only the key notice, no list. Beaky News 6.6 shows Reddit posts frozen at 17 Nov with no warning, so nothing to copy |
| 6 | Top card glass look doesn't work properly | seen on the phone (Glass on, Liquid): nothing behind the card to see through, so it reads as a paler card; the art is faded to 80%; the grain shows as specks; the tap sheen is too faint to see. Mockup to make |
| 7 | Top card wave animation doesn't loop; it ends abruptly | fixed: one full repeat per loop. Seen on the phone (screen recording, 21 Dec): the wave ends where it started, no snap |
| 27 | In some feeds the article's photo isn't at the top, and opening the story the list's photo expands toward the top and never arrives. Cause: the flight goes to a guessed spot and only then checks whether the page has a top picture. Fix: wait briefly for the page's picture; with none, fade in place instead of flying | done (screen recording on the phone): no flight to a top picture that isn't there |
| - | (found 21 Dec) Importing a ZIP (a Lede backup) through Import feeds crashed instead of saying it isn't an OPML file (20 Dec, 09:57) | to fix (needs a check in the OPML import, owner's OK) |
| - | (found 21 Dec) Opening an article with pictures crashed: jsoup 1.24 lacks `org.jsoup.helper.StringUtil` (also the Beaky share crash, 25) | fixed; seen on the phone |
| 30 | (owner, 21 Dec) The top card's count leaves out Watch & listen; Watch & listen shows its own small count beside its name | done in code, build pending |
| 31 | (found 21 Dec) Add feeds: the status bar's clock and icons are white on the light page | fix written, next build |

## B. Settings: what is where (reorganise and rename)

| # | Note |
| --- | --- |
| 1 | Colour & style › Design style: reorganise and rename the menu. In E-ink only "Triage cards" shows, and it is still only under Motion |
| 18 | "Triage cards" appears both in Design style and in Startup & alerts; keep one place |
| 2 | Soft background shows only when Glass is on, and only for the whole app in light theme. Its deeper settings only go from off to on (with a shorter description) |
| 16 | The long-press menu in Surfaces should only be available when the glass effect is on |
| 21 | Settings home: the last section "You" (Reading stats, Backup, Help & info). Move Reading stats under Reading & AI, Backup under Feeds, and Help & info last on its own |
| 22 | Tiles view of Settings: revisit which settings share a row and which have a row to themselves |
| 17 | Gestures page needs better organisation, especially Haptics; it looks bad in Expressive |
| 19 | Backup & move: every option has icons on both sides; Classic shows boxes inside boxes; explanations are cut off in places **Status:** explanations cut off: fixed (whole text), build pending. Icons on both sides and Classic's boxes: mockup to make |
| 20 | Help & info page needs a better look and better names (keep the GPL-3.0 credits to Read You and Brief You) |

## C. Visual changes (mockup first)

| # | Note |
| --- | --- |
| 3 | Settings rows in the compact and title looks: outlined (hollow) icons instead of filled, which look too bold (Classic and Expressive; mockup for E-ink). In compact, no sun and moon beside Settings at the top |
| 4 | Colours card: the colour circles span the card's whole width; Custom moves from the top to the last circle; the top gets another wallpaper blend ("Blend 4") so it is even; make the card collapsible again |
| 8 | Feeds page settings: when does Colour tint (tonal elevation) apply, in Classic, Expressive, E-ink, Glass? Rework the whole Feeds page settings: the top preview, which options are hidden and which visible, a preview for the filter bar and for the hidden settings, and say what each changes |
| 9 | Bar & buttons: only the AI and Mark as read buttons have options; offer more, including buttons from the article page |
| 10 | AI button placed beside the bar causes problems: remove that position; keep top left, top right and title **Status:** done in code: "By the bar" no longer offered; a saved "By the bar" becomes "Beside title" (not yet seen on the phone) |
| 11 | The pop-ups from the Mark as read and AI buttons can look better in Classic, Expressive and Glass |
| 13 | Expressive: holding Design style opens cards (Opening a story, Triage cards, Hold menu) with only two options each in a whole sheet; and the card background is uneven (a small bar between the top four and the last two) |
| 14 | The same uneven card background when holding Advanced on Colour & style › Reading, in Expressive |
| 15 | Better arrangement of the options that pop up when holding Advanced on Colour & style › Reading |
| 23 | Check the bottom bar motions against their mockups |
| 28 | Captioned lead photos stay below the headline (The Conversation), so there is no photo at the top. Proposal: lift the list photo to the top with its caption, shown once (mockup: _scratch/lede-mockups-2026-12-20/hero-caption-mockup.png) | done (owner's OK; seen on the phone on the tuna article, as the mockup) |
| 29 | Long feed names don't fit at the top of a feed's list ("Health News, Wellbeing Tips, Diseases, Treatment and Nutrition \| The Hindu"). Offer AI-suggested shorter names, as an option. Renaming exists (Rename dialog); the suggestion would fill it in, nothing changes until accepted | whole-word cut done (seen on the phone: "Climate change…", "Health News, Wellbeing Tips…"). AI shorter names: mockup to make |
| 12 | First start: hints on the home screen for what is there (long presses too), and on the first article for what each button does, including long presses |

## Order of work (proposed)

1. Bugs A (crash fix first, then 25, 24, 26, 6, 7), one build.
2. Settings B, as one mockup of the new arrangement, then one build.
3. Visual C in small groups, each with its own mockup: (3, 4), (8, 9, 10, 11), (13, 14, 15), 23, 12.
4. Then the critical design review asked for on 21 Dec (screens scored, fixed, reviewed again).

## Owner's picks, 21 Dec late (built in round 10, not yet checked on the phone)
- Note 6, glass top card (board 3): both. Frosty looks (Soft, Frosted, frost 25 % or more) get A, a frosted pane over the art; clear looks (Crystal, Liquid) get B, sharp art with light on the edges. Grain removed. `brief/feeds/FeedsBannerArt.kt`.
- Unread line under a list's title (board 2): B, a small grey line with the accent dot; ink, no dot, in E-ink. `brief/list/UnreadLine.kt`.
- Note 19, Backup & move (board 1 B): the row button is now words ("Back up", "Export", "Restore"…), no second icon; Classic shows each section as one outlined card with lines between rows. `brief/ui/LedeActionCard.kt` (used only by Backup & move and Accounts).
- Note 4, Colours card (board 1 C): Blend 4 at the top (the wallpaper's 2nd and 3rd colours mixed, kept as a picked colour, so no theme change), Custom as the last small circle, circles spread across, card folds (remembered). `brief/ui/style/ColourCard.kt`.
- Note 29, shorter names (board 1 D): Rename on a feed with a name over 22 characters offers "Shorter names" when an AI is set up; a chip fills the box, Save keeps it. `brief/feeds/ShorterNames.kt`, `ui/component/RenameDialog.kt`, `TextFieldDialogExtra`.
- Mockups: `_scratch/lede-mockups-2026-12-21/board1-mockup.png`, `board2-mockup.png`, `board3-glass-mockup.png`.
- Startup spec (owner, 21 Dec): `startup-v2/BUILD_SPEC_V2.md` (14 Dec) was found only in the Recycle Bin on the laptop; read in place, not restored. Phases 2–8 are already in main. It says nothing on bar motion, so note 23 still needs the owner to name its mockup.
- Seen on the phone, 02:30: Shorter names suggests "The Hindu Health", "Hindu Wellbeing", "Health News" for the Hindu feed (cancelled, name unchanged). Unread line B and the Colours card's fold row are in.
- Opening animation: the owner is handing it to someone else (21 Dec, 02:3x). Don't work on it. The comparison is in `lede-patches/for-duet/startup-visuals/compare-2026-12-21/`. The owner liked the old later-start timing, curves, glow and swish.
- Note 23: the mockups are in `lede-patches/for-duet/bottom-bar-styles/` (built 12 Dec) and `classic-bar-motion/` (four ideas, none picked; build nothing until he picks).
- Open: the design style switched from Expressive to Classic between 02:10 and 02:15 with no known cause. The title ✦ moves with the title's width (mockup to come). The Unread list header counts Watch & listen (776 vs 229).

## 21 Dec daytime: design rounds 3–6 built, phone and tablet fixes (builds r30–r57)

Seen on the phone unless marked *(not seen)*.

**Article page (round 3)**
- Picture first, then the kicker (source · reading time, wraps to two lines), the larger serif title, ink rule and byline.
  Expressive keeps its rounded picture and source chip; E-ink puts the picture below the bar, whole, grey, no fade.
- Classic: the picture now sits **below the top bar by default** (owner's pick). Colour & style › Reading page ›
  Pictures & videos › "Picture behind the top bar" (Classic only) brings back the picture under the status bar with
  the buttons on small patches over it.
- No caption under the top picture (owner); pictures inside the article keep theirs.
- The top picture stays after "Parse full content" in all three looks (counted `ReaderHero.enter/leave`).
- Pictures that turn out to be scraps (≤ 120 px both ways, e.g. a promo or author thumbnail) take no room, in both
  renderers. In the web view a small picture inside a line of text (emoji, icon) stays.
- Quieter links: the text's own ink, underlined; links with no address are plain text (both renderers).
- The Hindu: the real photo is taken from `<picture><source>` (its `<img>` is a 1×1 blank) and its caption joins it,
  also when the caption is only a "| Photo Credit:" line after fetching the full text.

**Lists, Feeds, buttons**
- Mark as read pop-up: the boxes show how many unread articles each choice would mark in the open list (was 7, 3, 1).
- Saved links that couldn't be fetched (NYT): titled from the link's words ("Eisenkot violent protests netanyahu"),
  the row says "nytimes.com · saved link, opens the page", and they open in a browser tab over Lede, not in a separate
  browser app. The words the sharing app sends with a link are kept above it *(r57, not seen)*.
- Folders without an icon of their own wear one picked for their name: common words by a fixed list, the rest by one
  AI request when AI is on; your own icon always wins (`brief/feeds/FolderAutoIcons.kt`). Tablet strip *(seen on the
  emulator)*; phone Feeds *(r57, not seen)*.
- Card pictures are cropped by at most about a quarter; wider pictures show nearly whole (`GentleCrop`) *(r57, not seen)*.

**Add feeds (round 4)**: More topics tiles are soft tints; on AMOLED black tiles with a coloured outline (seen Light, Dark, AMOLED).

**Settings (round 5)**: short choices drop down from their row as a menu (≤ 5 options), long lists keep a sheet. The
folded Colour card shows the chosen colour's own drawing with "In use · tap to change".

**Tablet (round 6)** *(emulator)*
- Classic's bar is a strip across its pane on every wide window; no empty gap above the title in two panes.
- A story opens only when tapped (the list no longer opens with its first story).
- The divider between list and story is a handle: stops at the list's usual width, 40, 50, 60 %, and either edge
  (story or list full width). The split is remembered separately upright and on its side *(drag not yet tried)*.
- Feeds keeps its full width after Back from a list.
- Folded sidebar: folder rows 40 dp with an unread dot; when they don't fit, "+N" lists the rest with names and counts.
- Emulator only: the article web view draws in software, to avoid the RenderThread crash on leaving an article
  (`Build.HARDWARE` ranchu/goldfish) *(crash not re-tried)*.

**Accessibility and contrast (round 1 leftovers)**
- Switches are named after their row for screen readers (settings rows and the view menu) *(not tried with TalkBack)*.
- Touch targets and labels scanned on 11 screens (uiautomator): every control has a name; the slim view-menu chips
  (36–46 dp) are left as approved.
- Contrast measured on the phone for all ten colour looks, Light and Dark (`tools/contrast_check.py`). The unread
  pill failed in four looks (white on orange, 3.5–3.9:1); its fill is now deepened until its figures reach 4.5:1 in
  every look. The Lede look's list date headings went from 4.39 to 4.5:1. Everything else passes.

**Open**
- Phone data reads 41.4 MB (was 2665 MB through r35); it changed before the r38 install, firstInstallTime unchanged,
  so not caused by an install.
- Round 8 (re-run the design review on the result) is next.

## 21 Dec afternoon: saved pages, Smart RSS and Folo comparisons, article bar (builds r58–r66)

Seen on the phone (r61) or the tablet emulator (r62–r66, also at phone size); *(not seen)* where not.

**Saved pages**
- Lede's own reader no longer breaks a line at a bold word: TechRadar's key points showed each dot on its own line
  (`AnnotatedString.kt`: a paragraph style only over whole paragraphs).
- The line above the title names the site for saved pages ("NOMADICMATT.COM", not "Saved articles"). A byline given as a
  web address becomes a name ("…/author/demi-williams" → "Demi Williams").
- Publisher-marked clutter is removed: newsletter boxes, "You may like", "Follow us", Google "preferred source" links.
- Hidden browser view (`brief/readlater/HiddenPage.kt`): when a free site refuses Lede's plain request (The Times of
  India), the page is loaded once in a browser view nobody sees. Saving uses it; opening a link-only page tries it again
  ("Loading the page…") and shows the story when it works. A page with almost no text counts as failed, so paywalls and
  sign-ins stay links. Seen: TOI's real title, photo and author came through (r60).
- When Readability keeps the wrong block (TOI gave the author's bio), the page's own "articleBody" is used if it is much
  longer; saved pages with under 500 characters are quietly fetched again on opening *(r61, not seen)*.
- A saved page's top picture is the story's own first picture, not the site's share picture (Nomadic Matt's was an
  advert screenshot) *(not seen)*.

**Pictures**: Colour & style › Reading page › Pictures & videos › "Top picture edge to edge" (Classic): off puts the top
picture inside the margins with rounded corners *(not seen)*.

**Comparisons** (phone, 21 Dec): Smart RSS shows the same TechRadar page with the clutter left in, so only its list
rendering was worth matching. Folo's ↑ ↓ (recorded): old story cut, new one fades in over ~0.7 s. Lede's › took ~1.8 s.

**Article bar** (mock-up `lede-patches/for-duet/mockups/2026-12-21/article-buttons.png`; owner: arrows in the bar, with
Smart RSS's circles, both styles offered)
- Bar & buttons › The article's bar: **Arrows** (default: read/unread, star, AI, full text in soft circles, ↑ ↓ joined on
  the right), **Smart RSS** (Read, Star, AI, Full text, Next with words), **Sideways** (‹ › as before). The sample bar on
  that page follows the choice.
- ↑ ↓ change the story up or down: the old one goes at once, the new one fades in from a little below or above, done in
  about half a second (recorded on the emulator). Motion off: instant. ‹ › and swipes keep the sideways slide.
- Fixed on the way: the page leaving showed the next story's picture before its title changed.

**Tablet (emulator)**
- "+N" in the folded sidebar lists the extra folders with icons and counts (seen).
- Dragging the divider works and the split is remembered; the list's bottom bar now follows the list's width (it kept the
  old width, seen and fixed).
- A tapped story opens beside the list; Settings opens; leaving articles didn't crash.
- The emulator can't look up some picture servers (BBC), so pictures there are grey; card crops not checked.

**Laptop**: ffmpeg (winget) and OpenCV for Python installed for screen-recording checks.

## 21 Dec evening (builds r67 to r84)

**Round 8 review** (docs/DESIGN-REVIEW-R8.md): all seven fixed. Grid B (columns that fill, measured), blurred backdrop behind
pictures that don't fill their frame, Settings chosen-row contrast 4.5:1, Watch & listen names whole, fade under the status bar.

**Counts**: Lede orange #F25200 on light pages.

**Article bar**
- Buttons are picked per bar style (Arrows, Round arrows, Sideways): a switch list with ≡ handles, and hold-and-drag on the
  pinned preview. ↑ ↓ change the story up or down, ‹ › sideways; the joined pair is narrower; only arrows get a solid ring.
- Words under the buttons is a switch (off). Buttons not in the bar move into the ⋮ menu.
- Star mock-up B3: no ○. The star is blue while unread (its blue outline fills up from the bottom), grey once read, gold when
  starred (a blue edge while unread). Tap stars, hold marks read/unread. ○ left the saved bars once; it can be added back.
- Arrows nudge in their direction on a tap.
- Read aloud's grey disc shows only while it reads.

**Bar & buttons page** (mock-up G): one pinned preview with List bar / Article page boxes; it follows the scroll both ways.
Look (Bar style pop-up, top line, sizes), Chosen tab (each mark its own switch, Motion pop-up: Style, Still, Glide, Spring),
Pill (Glow, Glow size, Tint, Edge for the plain pill too), List buttons, article bar and buttons, and a reset at the end.
The article preview is one framed mini page and answers taps.

**Titles**: Classic and E-ink put page titles in the top bar (E-ink: serif with a rule under the bar). The main Settings page
and the Feeds page keep theirs.

**Feeds**: the folder button beside "Feeds" uses the folder arrows' circle (outline in Classic/E-ink, grey in Expressive); a
hold still opens Sort.

**Saved pages**: shared-in pages open in the web renderer. The hidden browser takes the page as soon as the story is there
(polled every 0.7 s, gives up at 15 s) instead of waiting for the whole page. Smart RSS gets "Access Denied" from The Times
of India too now.

**AI**: no summary for a story that is only a headline; it says to open the full article first.

**Still open**: the NYT "Eisenkot vows not to surrender" article; light feeds showing off on the phone; timing a new
link-only save; the sliding pill's plain edge; device checks of Words, Round arrows, ⋮ extras, Sideways and E-ink titles.

## 21 Dec night (builds r85 to r90)

**Classic and E-ink lists**: the list title sits small in the top bar with the unread count beside it; the bar stays put.

**Saved pages (the NYT "Eisenkot" blank page)**: the site sent its page frame without the story, and Lede kept it as a
full save with an empty body. Now a page with no story is loaded in the hidden browser (on saving and on opening), where
Mozilla's Readability 0.6.0 (assets/readability, Apache-2.0, credited in Licences) reads the live page, as Smart RSS does;
its story is used when it holds more than Lede's own reader found. Late-loading pictures are kept. If that fails too, the
reader shows a card instead of an empty page: "Load it inside Lede" ("Do the check here" when the page asked for a human
check) opens the site's page in Lede with a Done button that loads the story again, and "Open the page". Lede answers no
check itself. Emulator: a fresh NYT link got its story in 3.6 s on opening. Not yet seen on the phone.

**AI**: the headline-only check also covers a summary written earlier and the in-article AI box.

**How a story opens** (mock-up open-mode): Settings › Colour & style › Reading page › "When I tap a story" (Reader, Page
inside Lede, Browser); feed options › "Stories from this feed open as"; article ⋮ › "Show the page", and a "Reader" button
on the site's page. Left: grey AI and full article on the site's page; the old "In browser" tile is still beside the boxes.

**Smart RSS, how it reads pages** (from its app, v1.2.61): native display; a plain request first, then a hidden browser
running Readability on the live page; a "human check" step the owner completes; it remembers which sites need the browser.

**Mock-up waiting**: ai-titles (AI titles for the app, a folder, a feed or one story; Plain and Shorter prompts).

**Still open**: phone checks of r84 to r90; light feeds off on the phone. (The sliding pill's edge: done in r95.)

## 21 Dec late night (builds r91 to r96; not committed yet)

**AI titles** (r91, mock-up ai-titles): Settings › AI › "AI titles" opens in place: Off / Only titles that need it /
Every title; Plain and Shorter each with a switch and an editable prompt ("Lede's wording" puts it back); a word limit
(8 to 24, starts at 14). Feed and folder options get "AI titles: Same as the app / On / Off" (feed beats folder beats
app). The story menu has "Rewrite title · plain" and "Rewrite title · shorter". A story with only a headline is skipped.

**Saved pages** (r92, r93): the "couldn't get the whole story" card counts only text you can see, shows while it retries
and gives up after 30 s. A saved page no longer opens an old "full article" copy (that copy was the empty NYT page behind
the blank Eisenkot story); the full-article button on a saved page reloads it through the hidden browser instead.

**As Smart RSS reads pages** (r94, owner: "i want those both", "i want those too"): `brief/readlater/BrowserSites.kt`.
- A story's page is asked for in the phone's own browser's name (feeds are not; Reddit is left out).
- A site that needed the hidden browser is remembered for two weeks and skips the plain try.
- The full-article button and "Full content" feeds try the hidden browser with Readability once when the plain page has
  no story. Only when a story is opened; the background fetch keeps to plain requests.

**Small ones** (r95): AI and full article are greyed while the site's page shows; a feed's sheet no longer has the
"In browser" tile (the four boxes have Browser; a folder's sheet keeps it); the Edge setting draws on the sliding pill too.

**Each look's own defaults** (r95, r96; all changeable, a picked value always wins):
- Already by look: fonts, tab marks, bar motion and shape, picture corners, glass values, page titles, list top bar.
- Arrow buttons: Expressive nudges 5 dp with a spring and the ring fills for a moment; Classic nudges 3 dp and eases
  back; E-ink stays still.
- Plain pill edge: Classic starts on Soft; Expressive and E-ink start on Off.

**Checked on the phone (r91)**: the Eisenkot story was still blank (cause above); another saved page read fine.
**Not checked on any screen**: everything in r92 to r96; AI titles settings; open mode's flip back and feed boxes.
**Mistake to know of**: two Back presses and the text "AI titles" went into Strata when it came to the front mid-check;
it went from its Network page to its home screen, nothing else.

## 22 Dec, after midnight (builds r97 to r99; not committed yet)

**Classic list would not scroll** (r97; the fault was in r85 to r96, so also in what is on GitHub): the plain small
title bar has no scroll behaviour, and the list still handed its scroll to the unattached one, which swallowed every
swipe. E-ink had it too. Seen fixed on the phone.

**Folders start folded** (r97): the "folders open when Lede starts" switch now starts off. Seen.

**Lighter cards by day** (r98, mock-up 2026-12-22/lighter-cards, pick A): the 19 Dec "visible step" rule in
`MaterialYouScheme.separated()` asks for half the step in light mode (cards 1.1 : 1, raised 1.14 / 1.19); dark and AMOLED
keep 1.2 / 1.3 / 1.4. Measured on the phone, Lede colour: cards #E3E4EE to #EEEEF5, folder headers #DADCE5 to #E9EAF1.

**Calm Classic** (r98, r99; `brief/ui/style/ClassicCalm.kt`; owner: "classic was light and quiet", "go with your pick").
One switch, on to start: hold "Feeds page" in Settings, "Calm Classic". Classic only:
- lists have no coloured side line until the Colour line tile is tapped (View menu);
- folder and feed counts are grey; no rings round the fold arrows or the folder button;
- Settings tiles: one-ink icons on a plain disc, grey status lines;
- the chosen tab's defaults are the bold name alone (no pill). Marks picked by hand still win.
On the owner's phone the saved marks were changed by hand to match: Pill off, Underline off, Bold name on.

**Phone checks done (r96 to r99)**: Eisenkot story opens with text (the NYT preview; the rest is behind their paywall);
AI titles settings and prompt editor; feed sheet has the AI titles and "open as" boxes and no In browser tile; "Show the
page", greyed AI and full article, "Reader" back. **Not seen**: arrow animations, the sliding pill's edge, a human-check
page, AI title rewriting and the headline-only message (no model on the phone), E-ink.

## 22 Dec, 1 to 2 am (builds r100 to r102; not committed yet)

**Calm Classic, trimmed** (r100, owner: "keep the settings options colored only and the count colored too"): the counts
are orange again and the Settings icons and status lines keep their colours. Calm Classic now means: no rings round
the fold arrows or the folder button, the chosen tab in bold only, no coloured side line in lists.

**Each look keeps its own list layout** (r101, `BriefLook.mode`): saved as `mode_classic` / `mode_expressive` /
`mode_eink`. Classic starts in Titles, Expressive in Magazine; the layout picked before stays Expressive's and E-ink's.

**Article page** (r101, owner's order): the bar's start is listen, full article, next story (↓), AI, star, for the
Arrows and Round arrows styles (applied once on update; it can be rearranged again). The top has ✕, then translate,
share and ⋮; the headphones leave the top while Listen is in the bar. ⋮ no longer has "Mark as unread" (hold the star)
or "Open in browser" (hold the full-article button; "Show the page" is still there).

**Folder picker in the feed and folder sheets** (r102, mock-up 2026-12-22/move-to-folder, pick B): the same choice
boxes as the rest of the sheet, three across, in place of the pills. The last box read "+ Create ne…"; it is "+ New"
in the source, not built yet.

**Seen on the phone (r102, Classic)**: all of the above. **Not done**: Magazine "without summaries, feed icon and name
only" (the owner's ask; those are the View menu's Summary and Time tiles, shared by every look).

## 22 Dec, 2 to 3 am (builds r103 to r105)

**Each look's list settings** (r103, the table the owner approved; `BriefStyle.switchLists`): the summary, picture,
feed icon, feed name, time, density and title size are kept per look, like the fonts. A look never visited starts
from the table; leaving a look saves what it had. On the update, the look in use took its row once.
- Expressive: Magazine, picture on the right, feed icon and name, no time, no summary, Comfortable, 100%.
- Classic: Titles, feed icon, time, no summary, Compact, 100%.
- E-ink: Text, feed name and time, one summary line, no picture, Comfortable, 110%.
Seen in all three on the phone. Classic shows Magazine there: the owner's own pick, kept.

**Cards by day, between A and B** (r104, owner after the expressive-b-light mock-up): the light-mode steps are now
cards 1.07 : 1, raised 1.11 / 1.15. Measured in Expressive: cards #F1F1F9, folder headers #ECEDF4, page #F9F9FE.
Mock-up A and the phone had matched (cards #EDEFF7 vs #EEEEF5); no setting of the owner's was darkening them.

**Settings search box** (r105): by day it takes the cards' colour (it was #E7EAF2, the darkest thing on the page).
The box on the Settings home is drawn in `SettingsHeader.kt`, not `SettingsSearch.kt` (r105 changed only the in-page
one); r106 changes the home one too. Built and installed, not yet looked at on the phone.
**r107**: r106 also missed: under the wavy Expressive banner the box had a fixed #E6EAF3; it now takes the cards'
colour. Measured: search box #F1F1F9 = cards. Phone round in Expressive and E-ink: lists, folder boxes and the article
bar match the table and the owner's order. The Settings home rows (not tiles) are its pinch step, not a build change.

## 22-23 Dec: opening, first start, defaults (r108-r112, owner's direct requests; these supersede the line above about not working on the opening)

- **Opening (first start and after an update):** the app icon morphs into the Night edition book (`brief/looks/BookPrologue.kt`).
  The painted pieces are bitmap meshes bent from the icon's three sheets (thin-plate spline through each traced outline);
  no cover, no swap. Mock-up: `lede-patches/for-duet/mockups/2026-12-22/opening-morph/`. Plays at 1.4x (`BOOK_SPEED`).
  Seen on an emulator only as far as "starts as the icon, ends as the book, no crash"; the morph itself has not been
  watched on a real phone yet.
- **First start:** style picker (soft spring between shapes, no orbiters), per-style tours rebuilt to the approved
  mock-up (`ExpressiveTour`, `ClassicTour`, `EinkTour`), feeds banner per style (`FeedsBanner`), E-ink runs on frame-driven
  soft fades (`fadeTo`; E-ink switches animations off, so `animateTo` ends at once there), E-ink ending and later-start
  masthead print in stages and hold. E-ink sun is the mock-up's (`drawPaperSun`). Expressive topics: "A little of
  everything" is a wide row of its own, 12 more tiles under it.
- **What's new page** after an update (`brief/tour/WhatsNew.kt`). Not verified: a local install never counts as an update.
- **New defaults:** glass off at first start; Settings opens Compact; top card look Numbers (also changes installs that
  never picked one); Classic bar: pill on the chosen tab, icons only, line along the top, 58 thick, no edge, and
  horizontal padding 12 (padding only when Classic is picked at first start).
- **Bar sliders** (thickness, distance from bottom, gaps) are back (r109); date headings fix (r108).
- **GitHub workflows** run only when started by hand.
- **Open:** phone drawing on the feeds card and the dotted-word part of the Hold demo are not built; the notification
  prompt still appears over the opening on a fresh install; Pagemark-style feature tour is only an idea so far.

## 23 Dec, later: first start follow-ups and tips

- Notification request: no longer at launch. On a new install it comes on Feeds a few seconds after the tour; on later starts, after the opening.
- Top card: Numbers for new installs only; existing installs keep the art card.
- Expressive ending: the two small shapes travel to the centre with the big one. E-ink final page holds a shorter time.
- Tips are no longer floating bubbles.
  - A line in the page (orange edge, small cross to close): under the top card on Feeds, and at the top of Settings (dotted words).
  - Said on first use, in Lede's own message card, once: folders (first tap), the list's AI gist / Triage button, the article bar (first tap on the AI button), Triage (after the first card, when the AI is ready).
  - "Show hints again" in Help still brings them all back.
- Numbers top card: hold the count for what is new; hold the arrow for the gist and Triage (it had neither).
- Greeting top card: hold the card and its corner offers AI gist and Triage; hold again to go back (it had Triage only, and only with a large backlog).
- Settings search: about forty settings that typing did not find are added by hand (Top card, bar tints, haptics rows, widget rows, and others).
- Not checked on the phone yet: everything in the tips, top card and search items above (the phone was not connected).

## 23 Dec, evening: list defaults, the answer engine, Front page, Discover, research feeds (r116 to r118; not committed yet)

**List defaults per look** (owner: "just change the default in classic articles in phones rest expressive and eink is okay")

- Classic's list on a phone is the newspaper list: a lead story in serif, hairline rules, two lines of summary (`PaperList.calm`, `BriefLook.mode` → `Text`). A stored "Headlines" for Classic is reset once (`mode23Dec` in `BriefLook.init`); picked again afterwards, it stays.
- E-ink: the Front page and Discover are buttons on Feeds by default, not swipes (`LedeGestures`, until the owner picks). On a tablet or foldable the E-ink list runs in newspaper columns (`PaperColumns`).
- Watch and Listen: podcast rows show the cover with the play button under it and the title in full (`AudioRow`); stories in the Podcasts folder take the audio row unless a layout was picked.
- Seen on the phone: the Classic newspaper list. Not seen: E-ink buttons, podcast rows, any wide layout.

**Ask about it: the answer engine** (`brief/ai/AskEngine.kt`, `AskTools.kt`, `AskWeb.kt`, `AskSettings.kt`)

- The question is answered from the paragraphs it is about (from the whole article, not its first 10,000 characters), other outlets' reports of the same story, earlier coverage as background, and, when the reader chooses "My feeds and the web", a search outside: Google News and Bing News for more reports, Wikipedia (Wikidata as a one-line fallback) for who and what, Europe PMC for the paper behind a study. Gemini's own web search is a separate switch, off by default.
- Code, not the AI, then looks for the answer's numbers and quotes in what was read and lists the ones that are not there.
- Settings: AI actions → "Ask about it" (Answers read from: The article only / My feeds / My feeds and the web; one switch a source). The same three as chips above the question box.
- A search sends the names in the article and a few headline words. The article's text and the question are not sent to the search places.
- Seen on the phone: the settings section and its switches. **Not seen: any answer** (Lede Dev has no AI model). Gemini's own search has never been run.

**Front page** (`brief/intel/`)

- It read up to 1,500 whole articles to show their headlines and grouped them on the main thread. Now it reads headlines and opening lines only (`BriefArticleDao.queryRecentLight`) and groups off the main thread; the grouping compares only headlines that share a word (`StoryClusters.group`; same groups, checked by `StoryClustersTest`).
- "Where sources differ" goes through the answer engine (`AskEngine.compare`): one report an outlet (up to five; three for a small on-device model), each read in its own words with the paragraphs that carry figures first, each outlet's version side by side with its tag, and the same check for numbers and quotes. A line under it says what was read. It was the headline and 300 characters of each.
- The Front page's own Ask reads the three best matches in their own words where the model has the room.

**Discover** (`brief/foryou/ForYou.kt`, `DiscoverKept.kt`)

- The page fetched every topic again at each opening and each return from a story. It now opens with the list it showed last (kept in the cache folder), fetches behind it, and leaves a list younger than ten minutes alone. A return from a story finds the same list at the same place.
- A new list is not put under a reader who has scrolled on; it is there at the next opening. A failed refresh keeps the old list and says so.
- Each story's card shows two or three lines of what the story's own page says it is about (og:description), read in the request that already fetched the picture. Left out: a site's blurb repeated across stories, the headline over again, sign-in and cookie lines.
- Pictures and summaries are kept with the list (300 stories at most), so reopening does not ask the pages again.

**Research papers as a feed** (`brief/discover/ResearchFeed.kt`)

- In Add feeds, typing words offers "Research papers on …": new papers whose title or abstract has the words, from Europe PMC (PubMed, PubMed Central, preprints), as an ordinary feed. No account, no key.
- Each item: title, journal, kind of paper, publication date, the abstract (structured ones keep their headings), authors, DOI. Preprints say "Preprint, not peer reviewed". Items are dated by the day Europe PMC took them in.
- It is a saved search: hold the feed → Edit search to change the words, leave words out, or choose "Journals only". All the words of one entry must be there; an entry in quotes is a phrase.
- 40 papers a refresh; a very broad subject can bring more than that in a day, and the rest are then missed.

**Left as they were, on purpose**

- The "AI picks after each refresh" job still reads whole articles (a background job; not touched without the owner's word).
- Discover's gist still reads titles only (AI summarisation; same reason).

## 24 Dec: tour timing, night bars, startup hand-over, Communities (r125 to r133)

**The tour** plays once, by itself, after the first-run pages (`LedeTour.planAfterFirstStart`, `playAfterFirstStart`; `BriefActivity` waits for the opening to end). The notification request comes after the tour closes.

**Without glass** (`SettingsHeader.kt`, `Glass.kt`, `BriefFilterBar.kt`, `ReadingBar.kt`): Expressive's Settings search box keeps a fill and an edge on the scrolled bar; the floating bars have a fill and a hairline in Dark and AMOLED; the bar preview's star stays readable on the blue bar.

**Startup** (`themes.xml`, `lede_splash_icon_*.xml`, `IconOpening.kt`, `BriefActivity.kt`, `StylePicker.kt`)

- The system launch screen shows Lede's icon (it was blank), at the size the opening's icon starts at, and the opening takes over from it in place (`LaunchIcon`). Measured on the phone: the icon holds its place and size across the change, then glides up.
- The owner's phone (vivo) paints its own dark launch page when the phone is in night mode, whatever Lede's theme says, so the page behind the icon still cuts from dark to light in one frame there. Not fixed (see the proposals).
- "Pick your style": the heading comes in after the hand-over, not half-way through it. Not yet seen on a device.
- Rejected by the owner and reverted: picture covers on the first-run topics ("current emoji is good").

**Lemmy** (`LemmyProvider.kt`): a search that fails on lemmy.world asks three other servers; the last good list is kept.

**Communities** (`discover/CommunityProviders.kt`, `feeds/add/AddFeedsCommunities.kt`; mock-up in `lede-patches/for-duet/mockups/2026-12-24/communities`)

- Why: Reddit answers no app without a key and no longer gives new accounts one. The Reddit tab in Add feeds is now Communities (Fluent "people community" icon, MIT).
- Sources without a key: Lemmy, Hacker News (front page; word feeds by hnrss.org), Mastodon hashtags (mastodon.social), Stack Exchange (sites by name, audience or address word; Stack Overflow tags through its public API, 300 requests a day from one address).
- Nothing typed: eight places to start. Searching: a chip per source; under All each source shows five rows and "All N from …".
- Browse Reddit opens reddit.com in a browser tab over Lede; holding it opens the Reddit key dialog. Reddit's own search and its search feed show only for someone with a key.
- Refused by the owner: an entry for coming from Folo (OPML import already covers it).

**Settings, Feeds page**: the preview draws the chosen top card itself (`brief/feeds/TopCardPreview.kt`); it was a pill that named it.

**Discover**: a strip in the page's colour sits behind the status bar once the picture has scrolled away (stories ran under the clock); room under the last story for the AI Gist button.

## 24 Dec, later: the owner's picks from the review ("go ahead with all your picks apart from 6 and 10")

The review listed twenty proposals; the owner took all but 6 (Discover's mixed picture and text cards) and 10 (the blurred photo behind a scrolled article's title), which stay as they are.

- **1, launch page** (`IconOpening.kt`, `LaunchIcon`): on vivo and iQOO phones in night mode the opening starts on the maker's dark launch page (#080C12, sampled) and fades to Lede's light page in 260 ms. Other makers untouched.
- **2, "Where do your feeds live?"**: mock-up only so far (`lede-patches/for-duet/mockups/2026-12-24/first-run-sheet`). The sky, wave and clouds are the owner's approved banner of 23 Dec and stay; the proposal changes the fonts, the subtitle's place, the button's word ("Continue") and shows the service names in full.
- **3, topic grid** (`ExpressiveTour.kt`): the grid keeps the rows it first showed when the summary row appears; tiles get shorter (62 dp at least) instead.
- **4, arrival on Feeds** (`LedeTour.holdsTips`, `FeedsPage.kt`, `SafetyNet.kt`): the tip line waits for the first-run tour; the backup card waits for the tour and for the tip to be closed (for two days at most).
- **5, AI Gist on Discover** (`ForYou.kt`): the wide button becomes a round icon once the stories scroll under it.
- **7, "Swipe for earlier pictures"**: shown on three runs, then not again (`ForYouStore.swipeHint`).
- **8, time in Expressive's rows** (`BriefStyle.listTable`): on for a look never visited. An install that already has Expressive keeps what it had (View menu, Time).
- **9, headlines**: three lines at most in the ordinary list (was four without a summary). Classic's newspaper list, E-ink's columns and video cards still show them whole.
- **11, pictures in the look pickers**: mock-up first; waits for a device to take the real screenshot it must be drawn on.
- **12, the two start settings**: "Startup page" is "Open Feeds as"; "Start page" is "Open Lede on" and comes first.
- **13, Triage's settings**: a page of their own (`TriageSettingsPage.kt`, `Route.TriageSettings`), opened from one row on Startup & alerts and found by the settings search.
- **14, Add feed's box**: "Name or link".
- **15, leftovers removed**: the card tour the nine-page tour replaced (377 lines of `LedeTour.kt`), the Front page pill in `BriefFeeds.kt` that nothing could show, `lede_splash_blank.xml`.
- **16, one network helper** (`brief/net/LedeHttp.kt`): the plain requests of Add feeds' search, Lemmy, Communities and the podcast directory go through `LedeHttp.text`, and Lede tells sites three names instead of thirteen: `APP` for services with an API, `PAGE` for web pages, `BROWSER` for the few readers that need the page a phone's browser gets. Left alone on purpose: YouTube's search, Reddit's own form of name, the feed and sync fetching (OkHttp) and the web view. Checked from the laptop with the new names on 24 Dec: Bluesky, Apple's podcast search, top list and lookup, Lemmy, Europe PMC, Google News, Wikimedia, Stack Exchange, Mastodon and the voice downloads all answer. **Substack's search returns an empty list to the long `APP` name**, so Add feeds' search sends `PAGE`. hnrss.org is unsteady with any name (a 502, then fine).
- **18, a tap that fails says so** (`brief/ui/LedeOpen.kt`, `Context.openOrSay`): the twelve taps that open something outside Lede (a link, the comments page, Android's voice settings, the release page, a picture's source, Reddit's app page) caught the error and did nothing. They now show "Nothing on this phone could open that." The other silent catches were read by kind: most guard parsing or a missing value where falling back is the right thing, and were left.
- **19, long files split**: nine files over 1,000 lines became 26, none over 850, by moving whole functions (no line inside one changed; checked line for line against the commit before, then by the compiler and the unit tests). `TriageScreen.kt` 3,387 → seven files; `AddFeedsDiscover.kt` → + `SourceTab.kt`, `DescribePane.kt`; `ForYou.kt` → + `ForYouPage.kt`, `DiscoverPictureTile.kt`; `AddFeedPage.kt` → + `TopicCard.kt`, `PlatformShortcuts.kt`; `FiltersPage.kt` → + `DuplicateGroupCard.kt`; `SummarySheet.kt` → + `LedeGist.kt`; `ViewMenu.kt` → + `MarginsPicture.kt`; `SettingsHeader.kt` → + `HeaderSearch.kt`; `PlayerUi.kt` → + `NowPlayingPill.kt`. A new file is named after the largest piece in it and says at its top where it came from. About a hundred `private` pieces used from a sibling file became `internal`. **Not split:** `FlowPage.kt` (one 960-line function) and `ArticleDao.kt` (one interface): moving cannot split those; they would need rewriting, which was not asked.
- **20, on-screen texts into resources**: 442 `Text("…")` texts in `brief/` (344 distinct) moved by a script into `res/values/strings_lede_ui.xml` as `lede_t_…` names, so they can be translated; the English is unchanged. Only plain literals were taken (no `$` values, no escapes); texts built from values, texts passed through variables, enum labels and the widgets (Glance) still sit in the code, and are the next step if translation is ever wanted. No translations were added: the other 55 languages show these in English, as before.
- **17, the first tests that draw the app** (`app/src/test/.../brief/screens/ScreenPiecesTest.kt`, Robolectric 4.17): eight tests that run on the laptop with the other unit tests (`:app:testGithubDebugUnitTest`), never on a phone. They draw the pieces of the four main screens with made-up stories: the Feeds top card in its four looks, a row of the article list in Classic and Expressive and its tap, an article's source and date lines, Add feeds' tiles and the Communities tab, and the Triage settings row. **Not covered: whole pages** (Feeds, the list, an article, Add feeds as a person meets them); those need the database and accounts started inside the test, which is the next step. Two things to know: the test run passes Java two flags (`app/build.gradle.kts`, `testOptions`) because Android Studio's Java 25 otherwise stops Robolectric; and a card that animates for ever (Lede art) must be tested with the clock stepped by hand. Never run `connectedAndroidTest` against the phone: Gradle removes the app under test afterwards, and its data with it.
- **2, built (owner: "yes go ahead", 24 Dec)** (`AccountChooser.kt`, r139): outside E-ink the heading and "On this phone" are in Lede's own font; the heading is one line, set a line lower, with "Lede reads them wherever they are kept." close under it; the banner keeps its height, so the approved sky and wave do not move. First run's button reads "Continue". "My server" lists all six names on two lines. E-ink keeps its serif heading and spacing. Seen on the phone from Settings → Refresh & accounts → Add an account; the first-run version ("Continue", the sky banner) still needs a first run on an emulator.
- **Seen on the phone, r138/r139 (24 Dec, morning):** the Feeds page preview draws the real top card at its own size in Lede art and Numbers (5 of the checks owed); "Open Lede on" then "Open Feeds as"; the Triage row and its page; "Name or link"; Letters search returns Substack results; Discover's AI Gist shrinks to an icon once scrolled, with the strip behind the clock; a long headline in the list stops at three lines. **Not seen:** pick 1's fade (the phone left night mode at 07:00; check after 22:00), picks 3 and 4 (first run), pick 7's hint, pick 18's message (needs a phone with no browser).
- **adb on this laptop, 24 Dec:** the usual server (port 5037) stopped listing the phone after an install hung; the phone is attached to a second server on port 5099. `adb -P 5099 -s <serial> …` reaches it. Neither server was stopped.
- **11, answered (owner, 24 Dec): no pictures in the pickers.** "The simple drop down with the top preview having the actual thing is okay, but the preview is still big; make it slightly compact, and the top preview is supposed to be representative of it, not the whole thing itself." So the pickers stay words only, and the Feeds page settings preview is drawn as a miniature (`FeedsPagePreview.kt`, `MINI = 0.74`: the same pieces at a smaller density inside a narrower outlined "screen" on the tinted strip). Built as r140 and **seen on the phone** (24 Dec, 07:57): the framed miniature is about a fifth shorter than the full-size preview, stays pinned while the rows scroll under it, and shows the Numbers card, a folder and the bar. The other settings previews (Bar & buttons, article page) are full size still.
- **Feeds page preview, second pass (owner, 24 Dec: "the one on phone is okay, but it is not edge to edge here and the bottom bar is touching the lower border")**, r142: the miniature "screen" spans the page, in line with the cards under it (the strip's side margin went from 24 to 16 dp), still at 0.74 scale. A floating bar (Expressive, or the compact bar) gets 18 dp under it, the room the gesture area gives it on the real page; a docked bar (Classic, E-ink) sits on the screen's bottom edge as it does there. **Seen on the phone in E-ink only** (the owner had switched Lede Dev to E-ink); Expressive and Classic not yet seen at this size. The Bar & buttons previews stay as they were (the owner: "the one on phone is okay").
- **r143, the same preview in all three looks (owner: "switch to expressive and check, then switch back")**: in Expressive r142 showed the frame's rounded corners cut off (the frame's corner had shrunk with the miniature while the strip around it clips at full size); the frame now uses the full-size corner. Seen on the phone in Expressive (corners whole, a gap under the floating bar), Classic (docked bar on the bottom edge) and E-ink; the miniature was also seen with Lede art, Greeting and Plain, then Numbers restored. Lede Dev was switched Expressive, Classic and back to E-ink (Sepia) for this.
- **Pick 18 is now checked on the laptop**: `OpenOrSayTest` (2 tests) shows the message "Nothing on this phone could open that." when nothing takes the link, and nothing when it opens. 54 unit tests pass.
- **Cleanup (owner: "cleanup the leftovers")**: removed from the phone this thread's 20 screen recordings (`/sdcard/lede_*.mp4`, `r131-cold.mp4`, `cold139.mp4`) and its 10 mockup pictures and videos in Download (the originals are in `lede-patches/for-duet/mockups`). Left alone: `ui.xml`, `.lede_ui.xml` and the icons zip, which this thread did not make.

## 24 Dec, morning: the technical audit and Lede's own signing key (r144 to r146)

- **Audit**: the owner sent a full audit brief. Report with what was and was not checked, 24 issues, scores, a repair plan and "how to raise each score": `docs/AUDIT-24DEC.md`. Android Lint was started and stopped (the laptop was short of memory); still to run.
- **Signing key (SEC-01, the owner: "private signing key is a must", "yes install on my real lede")**: every build had been signed with Read You's public key. Lede's private key now lives in `C:\Users\Ansh\lede-signing\` (key, password file, rotation record, README): **the owner must back that folder up**. `signature/keystore_release.properties` (not in git) points this checkout at it; a release or nightly build without it stops with an error. `tools/sign_rotated.py` signs with both keys plus the rotation record, which an install still on the old key needs once.
  - Lede Dev and the real Nightly on the phone both carry the new signature now, data kept (the real app got the very build it already ran, re-signed; first-install time still 9 Dec).
  - A build signed with the old key alone is refused on the phone (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`). That is intended. Another checkout (`D:\Repos\Lede`) needs the properties file copied into its `signature` folder before its builds install; emulators with an old-key Lede need one build from `tools/sign_rotated.py`.
- **Fixes**: the Podcast Index key stays out of Android backups (with a test); Back returns to Settings after Android closes the app in the background (the open overlay page is saved now; seen on the phone); database migration tests for both databases; a 16 MB limit on replies read by the shared network helper; backup file names no longer depend on the phone's language; three unused files removed. 63 unit tests pass.
- **Measured on the real app** (release build, start-up and ten scrolls of Feeds, no taps): median frame 7 ms, 90th percentile 24 ms, 99th 44 ms, 308 MB.
- **Cleanup**: three side-copy folders, 181 build logs, 153 scratch APKs, and this thread's 31 files on the phone.
- **Still owed**: Android Lint; first-run checks on an emulator (picks 3, 4, 7, the sheet's "Continue"); the dark launch fade after 22:00; the unverified half of the feature matrix; SEC-03 (logins under a fixed cipher key) needs the owner's yes.

## 24 Dec, later: more tests and the remaining small fixes (r147)

The owner: "improve the score with needed test", "do the fixes and tell me what will change if anything after that".

- **Tests, 63 to 96**: the mark-as-read and "older than" queries on a real in-memory database, saved searches (address written and read back), JSON feeds, link helpers, a setting's round trip, the login vault, the http warning. `bash tools/check.sh` runs them and stops on a failure (`--nightly` builds the Nightly after them).
- **A bug the tests found**: a JSON Feed whose items have no "date_modified" did not load at all. Fixed (`brief/feeds/JsonFeed.kt`).
- **Server logins** (FreshRSS, Fever, Google Reader accounts) are sealed with the phone's Keystore instead of Read You's published cipher key. Old values are still read and are re-sealed at the next start; the Local account is untouched. Not run against a real server. A build older than r147 cannot read a re-sealed login.
- **A warning under the server address** in the add-account forms when it starts with `http://` (red for the internet, quiet for the home network). Seen on the phone. Built without a mockup on the owner's "do the fixes"; show him the screenshot.
- **Typed text** on four Add feed panes and the Briefing question is saved, but after Android closes the app the Add feed page itself does not come back, so this does not help there yet (seen on the phone).
- Lede Dev runs r147. The real Lede still runs the 23 Dec build (re-signed); nothing since then is on it and nothing is pushed.

## 24 Dec, late morning: Add Feed after a kill, more tests, publish script (r149)

The owner: "yes go ahead with your picks and the add feed fix".

- **Add Feed comes back** after Android closes the app in the background, with what was typed (search box and the panes). Seen on the phone.
- **Tests, 96 to 112**: the Fever sync client against a small server on the laptop, Telegram, YouTube searches, podcasts. They found a dormant inherited bug (the sign-in header for a Fever server behind a web password ended in a line break); fixed.
- **Library scan**: 349 shipped libraries against the OSV database; one advisory (Guava, not reachable in Lede); pinned to the fixed version.
- **`bash tools/publish.sh`**: stops unless sources are committed, tests pass, the Nightly builds and is signed by Lede's key; leaves the APK and a rotated copy in `dist/`. It never installs or uploads. A Nightly from `a29bcc2b` is there now, not installed.
- **Waiting on a device**: the phone went offline before the release-type measuring build (`perf-as-dev.apk` in the scratch folder, built with `-PperfAsDev=true`) could be installed on Lede Dev; an emulator could not start (1.2 GB free, another session's emulator running). Lede Dev on the phone runs r148 (r149 differs only by the dormant header fix).

## 24 Dec, midday: Lint, measuring, screen-reader names, the settings list (r150, r151)

The owner: "yes do the small steps and the settings list too and also phone is free and also do the accessibility improvement".

- **Android Lint finally ran** (five and a half minutes with the laptop free): 69 errors. One was real: Lede would not have opened on Android 8.0 or 8.1 (a version call that only exists from Android 9). Fixed in code, not tried on such a device. 63 of the 69 fixed; the last six are plurals in translations that are not shipped.
- **Measured with a release-type build on the phone**: Feeds 2.33% slow frames, the article list 0.20%, an article page 0.96%; the worst frame in a hundred took 30 ms. The debug build was put back afterwards.
- **Names for a screen reader**: 13 switches, the Add Feed search box and the Discover picture had none. Seen again on the phone after the change. TalkBack itself and large fonts are still to do (emulator).
- **One list of all 102 settings files** (`SettingsFiles.kt`) with a test that fails when a new settings file is not classified. Nothing about backups changed. Only 13 of them are in Lede's own backup file; whether to add the looks is the owner's call.
- 11 more unused inherited files removed.
- Two articles in Lede Dev were opened, and so marked read, while measuring and checking.

## 24 Dec, noon: each look's own shapes and numbers, the masthead's right box (r152)

The owner: "in filters eink the shapes are from expressive i think we missed those shapes"; then "go ahead, do classic too and check on phone and also do the celebration ticks and big numbers and also that eink masthead that appers was supposed to have that another box on the right like the image i sent".

- **Badges**: E-ink gets its nearly square icon tile and Classic a circle on Filters, the filter log, Reading stats and the banners (they were Expressive's cookie). Expressive unchanged.
- **Corners**: the counter tiles and Triage's "next" card follow the look.
- **Celebration ticks** ("all caught up", Triage done) wear the same badge; E-ink's appears without the spin or the glow.
- **Big numbers**: serif in E-ink, the app's own font in Classic, the wide font only in Expressive (`ledeFigureFont()`).
- **E-ink masthead**: the right box was drawn but never given a number. It now reads "News in N of your topics": how many folders have unread news from the last 24 hours.
- **Seen on the phone**: Filters and Reading stats in Classic and in E-ink; the masthead on a cold start with both boxes (13 and 6). **Not seen**: the two celebration ticks, the month recap, the filter log cards (nothing was filtered).
- **Not built, waiting for the owner's yes on the storyboard**: an icon opening for E-ink. Today the launch screen (pale blue, plain icon, about two seconds) cuts hard to the paper masthead. Proposed: the page and icon lose their blue in a hard step, the icon prints in ink on paper, steps up and travels along as the print head leaving "Lede", and its waves stay as the orange curves; then boxes, sun, date and tagline as now. He called the idea good before seeing the pictures.
- Lede Dev runs r152 and is in Classic, where the owner had put it. The real Lede still runs the 23 Dec build (re-signed only). Nothing is pushed.

## 24 Dec, afternoon: E-ink openings, the backup carries the looks, signing key in Drive (r153, r154)

The owner: "in the eink icon opening only the icon would be there that goes without the masthead , the masthead opening with that icon thing can be the opening animation by style"; "lede backup can carry the looks, do the small code wokr"; "back up the lede-signing to my google account".

- **E-ink, Icon opening (the default)**: the launch page and icon lose their blue in one step, the icon is printed in ink (front page, back pages, orange line, waves), steps to the Feeds bar in four jumps and "Lede" prints out of it. Seen on the phone from a cold start.
- **E-ink, By style and after an update**: the masthead, with the ink icon building in the middle and then leading the name as the print head. Seen on the phone both ways (the update opening, and a cold start with By style). In r154 the icon sits clear of the letter just printed.
- **Found, not changed**: in E-ink nothing leads to the Icon / By style choice (holding "Design style" is off there since 21 Dec, notes 1 and 18). It can be picked in Classic or Expressive and stays when switching to E-ink. A fix needs the owner's yes on a picture.
- **Lede's backup** now carries 25 more settings files: the top card, Feeds and list layouts, the article and floating buttons, colours, glass, motion, haptics, the opening, tablet layout. Left on the phone on purpose: anything keyed by a feed, folder or article (those IDs differ on another phone), pane widths, voices, caches, and all keys and passwords. Text-set values are still not written. Tested on the laptop (round trip, secrets stay out); **not tried on the phone** (a restore overwrites settings).
- **Signing key backup**: the six files of `C:\Users\Ansh\lede-signing\` are copied to Google Drive, My Drive, folder "Lede signing key backup 2026-12-24". Every checksum matches and Drive's own index shows all six uploaded. The password file sits beside the key there in plain text, so the Google account's sign-in is what guards it.
- **Memory looked into**: on Lede Dev (debug) graphics hold about 160 MB, code 44, native heap 33, Java heap 28; the phone had swapped out about 370 MB more. Web views: 1 on Feeds (the spare), 3 in an article, back to 1 after leaving, so none leak. Which screen holds the pictures is not measured yet; nothing changed.
- **Tests 116 to 127**: eight for the Google Reader sync client, three for the backup. Nine deprecated icons replaced. **Not done**: refresh worker tests, the unused resources, the tap targets under 48 dp (pictures first), Lint after r152.
- Lede Dev runs r154, is back in Classic with the Icon opening. The real Lede still runs the 23 Dec build (re-signed only). Nothing is pushed.

## 24 Dec, later: E-ink can choose its opening, where the memory goes, guard tests (r155)

The owner, on the picture of the E-ink row and the list of steps: "yes go ahead with your picks, phone is free"; "and also do the other things worth doing".

- **E-ink opening choice**: holding "Design style" in Colour & style now works in E-ink too and shows one row, "Start-up animation" (it names what plays: "Icon, printed in ink" or "Masthead"). It opens the Opening page. Search finds "Opening animation" in E-ink again. Seen on the phone, with the search path.
- **Where the memory goes (measured on the phone, debug build)**: it is the on-device AI model, not pictures. With "Prepare the model at start" on (the default) the app holds about 830 MB after a cold start: about 340 MB of native memory and about 160 MB of graphics memory belong to the model and its GPU engine. With the switch off the same start is about 330 MB (graphics 33 MB, native 46 MB), an article list 324 MB, an article page about 340 MB. The model is kept while the app is open and dropped three minutes after leaving, by design. Web views: 1 on Feeds, 2 to 4 for a moment in an article, 1 again afterwards. **Nothing changed** (AI code is the owner's call); the switch was put back on.
- **One way to open a settings file**: `context.ledePrefs(name)` in 109 files (197 places). Same files, keys and behaviour. A test fails if a file is opened any other way or is missing from `SettingsFiles`.
- **Backup**: lists of text now travel too. A restore on a device is still not tried.
- **Guard test** (`ArchitectureGuardTest`): the 11 files that draw and fetch, the 9 that draw and read the database and the 2 over 1,000 lines are listed as they stand. A new one fails the test. Splitting them (steps 4 and 5) stays undone: no visible gain, a real chance of small regressions; the owner asked what would happen and was told so.
- **Refresh scheduling test**: interval, Wi-Fi only, charging only, replaced not doubled, "refresh now" stays one job. The fetching itself is not run in a test.
- **Found, not changed (inherited)**: the sync choices (`SyncOnlyOnWiFiPreference` and its siblings) lose their default if one of their values is named in code before the list is read. The app reads the list first everywhere I looked, so nothing shows today; a test tripped it.
- **Tap targets under 48 dp, picture shown, waiting for a yes**: the three Feeds bar buttons (44 dp wide), "More topics" in Add feed (44 dp tall), the holdable headings in Colour & style (44 dp tall), the look chips (46 dp tall). Discover could not be read by the tool (the page never settles).
- Tests 127 to 135. Lede Dev runs r155, Classic, Icon opening, model prepared at start. The real Lede is untouched. Nothing is pushed.

## 24 Dec: tap targets, and a hard review of the day's work (r156 to r159)

The owner: "yes build the tap targets and push, phone is free", with a request to review everything just built as another engineer would, break it, fix what is confirmed, add tests and report.

- **Tap targets, measured on the phone at r159**: the Feeds bar's Discover, Front page and Filters, and "More topics" in Add feed, are no longer under 48 dp. The held headings in Colour & style and the look chips both read 48.0 dp, in E-ink and in Classic. What moved to get there: the three Feeds bar icons sit a little further left, a held heading's row is a few dp taller, and what follows "More topics" sits 4 dp lower. The picture had said "touch area only" for headings and chips; that was not possible, the row had to grow. Discover is still unmeasured (the tool cannot read that page).
- **Found by recording a cold start with dark paper**:
  - On a slow start the app drew nothing for about half a second while the opening's clock ran on, so the grey step and the first ink page were never shown: the launch page cut straight to the drawn icon. On paper a late frame now counts as 50 ms at most, so a picture is held instead of skipped. Recorded again for both openings: launch page, one grey step, ink icon, then the rest.
  - The masthead picked its first colour by its own rule. My first correction (r156) was wrong too: with dark paper it began on near-black after a dark blue launch page, a visible jump. The recording caught it; both openings now share one rule (`LaunchIcon.pageColour`) and a dark look starts on Lede's dark launch colour.
- **Found by reading the code**:
  - Backup: one number JSON cannot hold (not-a-number, infinity) stopped the whole backup. It is left out now.
  - Restore: one broken entry in a backup file stopped that whole file's restore; it is skipped and the rest comes back. A value of another kind (text where the app keeps a number) is never written, because the app would stop the next time it read it.
  - After a restore that brought settings, the message now says to close and reopen Lede. The looks are read once at start, so before this the restored looks seemed not to have arrived.
  - The masthead's right box printed "News in 0 of your topics" when nothing matched; the box is left out then.
  - Advanced settings said "Motion · 7"; there are six rows. In E-ink it has one and is named "Start-up · 1". Both seen on the phone. The search result for "Opening animation" now says where the row is ("Colour & style › hold Design style"); seen.
- **Checked and found sound**: the 197 `ledePrefs` swaps (each one an exact swap), none of the 25 look files that now travel in a backup holds a key, address or token, both openings give up waiting for the launch page after 2 seconds, and the inherited sync-choice fault cannot be reached from the app's own code.
- **Found, not changed**:
  - A restore merges: a look changed on this phone that the backup left at its default is not put back. An exact restore means clearing the look settings first, which needs the owner's yes.
  - Advanced settings in E-ink still lists "Glass · 2", which leads to nothing there.
  - The inherited sync-choice fault (r155 note) is still in the code.
- **Not verified**: the openings at night on the vivo (its own dark launch page), a backup restore on a device, tablets and landscape, Android 8, TalkBack and large fonts, first run and the tour after these changes, a real sync server, celebration ticks and the month recap in E-ink and Classic, Discover's tap targets.
- GitHub had one commit this branch did not: the robot's weekly feed list for Add feeds (one data file). It was merged in before the push.
- Tests 135 to 142, 0 failed. Lede Dev runs r159 and is back in Classic with the Icon opening, Sepia paper and the model prepared at start; for the checks it was in E-ink with dark paper and the masthead opening for some minutes. The real Lede is untouched (still the 23 Dec build).

## 24 Dec, afternoon: the ten decisions, a restore that works, and the second full audit (r160 to r164)

The owner answered ten open points, then: "phone is free, install and do the checks properly for all the things and do a full audit after everything is done".

**The ten answers**: keep "Prepare the model at start" on; restore exactly, with a switch; tidy the imports only; fix the sync fault; tidy both pieces of AI code; drop the Classic bar motion idea; skip signing on GitHub; put r159 on the real Lede (done, first-install date unchanged); hide Glass in E-ink's Advanced settings; drop the E-ink banners idea.

- **A fault that had been there since 22 Nov**: a backup wrote Lede's own settings into the file, and a restore never read them back (it did not know that part's name). So "the backup carries the looks" (r154) was true for saving only. Fixed in r160, with a test that reads every part a backup writes and checks a restore unpacks it.
- **Restore dialog**: a new switch, "Replace my current looks", off by default. Off: the backup's settings are added to what is here. On: Lede's 28 look files end up exactly as in the backup. Which files count as looks is one list (`SettingsFiles.looks`); player, gestures, read aloud, translation, the digest and the like are never cleared.
- **Seen on the emulator** (a backup made by the app, r161 to r162):
  - On existing data, switch off: a look from the backup came back, a look set afterwards stayed. Switch on: the later look went back to Lede's own.
  - On a brand-new install set to Classic, switch on: after a reopen the app was in the backup's look; all 12 values matched; all 16 feeds were there. Folders the backup brought show under All, and under Unread only after the first refresh.
- **Sync choices** (inherited): Wi-Fi only, charging only and the interval no longer lose their default when a value is named first. The other 62 preference classes have the same shape and were left.
- **E-ink Advanced settings**: no Glass group. Seen in all three looks.
- **AI code**: deprecated calls replaced; "AI picks" reads a light row, not whole articles. Not seen with a model running.
- **Tidying**: 182 unused resources removed (174 texts and their 2,795 translation lines, a colour, 7 pictures). 6,259 full names in the code became imports in 416 files; proved harmless by comparing what each of the 4,882 compiled classes refers to, before and after (identical). `AnimatedVisibility` stays written in full: inside a row or column the short name means something else, and the compiler caught that.
- **The guard test told the truth for the first time**: two more screens read the database (`ForYou.kt`, `NotificationsPage.kt`); they had named the database class in full, which the guard could not see. The list is 11 now.
- **Found by walking a first start on the emulator and reading what a screen reader is offered** (r164, nothing looks different):
  - Pick your style: the three small previews offered their own Skip, Begin and Restore as buttons that do nothing. A screen reader now passes over them; the three tabs are read as tabs with the chosen one.
  - Topics: a picked topic now says it is picked, in all three looks.
  - The tour: its nine page marks have names ("Page 3 of 9").
  - AI model page: the Pocket AI picture was a button with no name.
  - "Where do your feeds live?": the clock and status icons were dark on the dark banner; they are white there now.
- **Large fonts** (1.5 times, emulator): Feeds, Settings, Colour & style usable. The font size was put back to normal.
- **Lint at r162**: 6 errors (plural forms missing in Czech and Slovak, inherited), 396 warnings (577 before), 54 hints.
- **Found, not changed**: the notification question returns on every start until answered; a restored folder is hidden in Unread until the first refresh; topic cells (45 dp), the look tabs (38 dp) and the tour's page marks are under 48 dp on pages that were fitted by hand; widgets and Add feeds still read whole articles.
- **Not verified**: anything on the phone's screen for r160 to r164 (the phone was locked for the whole afternoon pass); TalkBack itself; first run in E-ink and Expressive on r164; Android 8; tablets and landscape; a real sync server; the openings at night on the vivo.
- **The emulator** was used as a test device: its Lede Dev data was copied out, cleared twice for first starts, and put back (186 unread, same folders and look). One test backup file stays in its Downloads. Opening an article there marked it read.
- Tests 142 to 156, 0 failed. Lede Dev on the phone runs r164 (installed over its data; its look was not touched in this pass). The real Lede runs r159. A signed Nightly of r164 is built and checked (`dist/Lede-nightly-e7e16623.apk`), installed nowhere. GitHub is at r159: nothing from r160 on is pushed.

## 24 Dec, about 2:45 pm: r164 seen on the phone, then pushed

The owner: "phone is free, do the checks and push". All of this was seen on Lede Dev (r164) on the phone, in Classic.

- **Advanced settings**: Classic lists "Motion · 6" and "Glass · 2". After switching to E-ink it lists "Start-up · 1" and no Glass. Switched back to Classic; the four look files are byte for byte what they were before.
- **AI model page**: 10 things to tap, none without a name, none under 48 dp. The Pocket AI picture still swells on a tap.
- **"Where do your feeds live?"** (Refresh & accounts, Add): the clock and status icons are white over the banner and dark again after Back.
- **Restore** opens the system file screen. Left with Back; no file picked, no restore run on the phone.
- **Names for a screen reader**: Feeds 26 to tap, 0 unnamed; article list 13, 0; article page 15, 0; Settings 11, 0 (the "Filters" link is 32 dp high); Backup & move 12, 1 unnamed (a strip at the bottom edge, most likely the next row cut off by the screen; not looked into).
- **AI summary** after the AI tidy: a short item answers "This story is only a headline here"; a full article (The Register) got "The gist" and its points. Which engine wrote it was not checked (the on-device model is ready and online AI is on).
- **Tour** (Help, "Everything Lede does"): the marks read "Page 1 of 9" to "Page 9 of 9", the open one selected. They are 18 dp wide, still under 48.
- **Cold start**: the icon opening, then Feeds. No crash records for either app.
- **The real Lede** was opened once and not touched: r159 starts. Its first-install time is unchanged (9 Dec).
- Three articles were marked read by opening them (unread 985 to 982).
- **Asked by the owner while this ran**: is there a spinner while an article loads. Fetching the full article finished within two seconds and three pictures taken in that time show no loading mark, only a blank moment in the fade. The code shows a shimmering article shape, and only when the fetch lasts longer than a tenth of a second. There is no spinner.
- **Still not seen**: TalkBack itself; first run in E-ink and Expressive on r164; Android 8; tablets and landscape; a real sync server; the openings at night.

## 24 Dec, about 3 pm: the icon opening's timings (r165, on Lede Dev, not pushed)

The owner: "optimise the timings of icon start in all three styles, its faster in expressive i think, eink takes longer".

- **By the opening's own clock** (from the moment the launch screen lifts): Expressive 2.35 s, kept as the measure. Classic 2.9 s, now 2.6 s: Signal's moment starts 150 ms earlier, while the last wave still goes out, and the glide to the bar takes 550 ms. E-ink 2.9 s on a cold start, now 2.35 s: the two hard steps to paper take 300 ms (were 500), the parts print 200 ms apart (were 250), the jump and the printing of the mark are 50 ms shorter each.
- **Recorded on the phone** (Lede Dev, two cold starts each, before and after): the moving part went 2.3 s to 2.0 s in Classic and 1.9 s to 1.67 s in E-ink; Expressive gave 1.9 s both times. Both new openings play every step in order (frames looked at).
- **Tap to Feeds** on Lede Dev: Classic 5.2 s before and after (the saving was lost in a slower start), Expressive 4.9 to 5.0 s, E-ink 4.9 to 4.45 s. About 3 s of that is the still icon while the test build loads: the system's own log gives 1.7 to 1.9 s to the first frame for Lede Dev and 0.37 s for the real Lede on the one start seen (it may not have been a fully cold one). Not measured on the real Lede.
- E-ink is stored as design "Classic" with `paper` on; choosing Classic again clears it (the look files were byte for byte the owner's after the test).
- Tests 156, 0 failed. The real Lede is untouched (r159).
- **Loading mark while an article is fetched** (owner asked): a two-choice mockup was shown (A, a ring and "Fetching the full article…" above the shining lines; B, a ring turning round the full-article button). Waiting for his pick; nothing built.
- **"TL;DR" on an Android Authority article** (owner asked): it is the site's own box, already in the feed's text before the full article is fetched. Lede's code holds no such words.
- One more article was marked read by opening it.

## 24 Dec, 3:20 pm: how Smart RSS shows loading (looked at, mockup shown, nothing built)

The owner: "see how it is smart rss too its not just in fetching full article but there is small animation in the bottom bar too which btw looks more polished there".

- **Seen on the phone today** (Smart RSS left open by the owner on an article; one tap on its full-article button, recorded): the button's icon becomes four dots that turn, close into one dot, come out as four small dots, turn and close again, about 2.2 s a round. The page text stays where it is. That fetch ended in Smart RSS's own notice that the page needs a human check; it was dismissed with Cancel and nothing else was touched.
- **Seen in the 21 Dec recordings** (two saved articles opening): an empty page with Material's shape-changing loading mark in a dark circle, for 1.3 s and 2.4 s.
- **From Smart RSS's package**: the dots are the Flutter package `loading_animation_widget` ("four rotating dots"; "wave dots" is compiled in too and was not seen on screen); the page mark is Material's contained loading indicator.
- **Lede today**: `PillButton` in `brief/reading/ReadingBar.kt` has a `working` motion that no caller switches on, so no bar button moves while its job runs. The page shows the shining lines once a fetch lasts longer than 0.1 s.
- **Mockup shown** (real Smart RSS frames, Lede today, and the proposal on a real Lede screenshot): the tapped bar button becomes the four dots while its job runs (full article, AI summary, read aloud), drawn in Compose with no new library; Classic in ink with an even turn, Expressive in Lede blue with a small bounce, E-ink one black dot stepping round. On the page the headline stays and the look's own spinner with a line of words sits above the shining lines from the first moment. Waiting for the owner's word; nothing built.

## 24 Dec, 3:45 pm: bar icons measured against Smart RSS; other choices for the loading marks (mockups, nothing built)

The owner asked whether Smart RSS's bar icons are better and slightly smaller, wanted something other than four dots for the full-article button and for the page, and asked what "a working motion that nothing switches on" means.

- **Measured on real screenshots of both apps on the phone** (3 px = 1 dp): both bars are 74 dp high. Smart RSS: icons 18 to 22 dp, every line 2 dp, one dark grey ink (70, 70, 75), 70 dp apart, 62 dp from the edges. Lede (Classic): icons 20 dp, lines 2.3 dp on headphones and page in near-black (25, 27, 34), the arrow's ring 36 dp with a 1.7 dp line, 81 dp apart, 40 dp from the edges. So Smart RSS's are lighter and more even more than they are smaller.
- **Mockup 1** (`bar-icons-compare`): Lede's bar tidied: headphones and page at 18 dp (lines come to 2 dp), the three dark icons one step softer, the ring 32 dp with a 2 dp line; places unchanged.
- **Mockup 2** (`fetch-choices`): the full-article button while it fetches: A its three lines write themselves (my pick), B it fills from the bottom, C a ring runs round it; each ends in the filled icon. The page: P1 the headline's orange rule travels along its line (my pick), P2 a thin line under the top bar, P3 the look's spinner and words; the shining lines show from the first moment in all three.
- **The "working" motion**: commit `d347ce14` (29 Nov) gave the bar's buttons a slow turn and breath for the AI button while the AI wrote; `c881eb21` the same day moved that to the "Thinking" row in the summary box and stopped asking for it. The motion's code is still in `ReadingBar.kt` (`working`, `workingMotion()`), unused.
- **What moves in the bar today, from the code**: the AI button bursts and turns blue when its summary opens. The read-aloud progress ring (`ReadAloudRing`) is drawn on the Listen buttons of the summary box and sheets; the bar's own headphones button is a plain icon. Not checked on screen (it would speak aloud on the owner's phone).
- Owner's picks (24 Dec, about 3:50 pm): "go ahead with your picks and the tidied icons": button A, page P1, the tidied bar.

## 24 Dec, 4:30 pm: the loading marks and the tidied bar are built (r166, on Lede Dev, not pushed)

Commit `43815a93`. 165 tests pass (9 new, `FetchMarksTest`).

**What changed**
- **Full-article button while it fetches**: the page icon keeps its outline and writes its three lines one after another, rests, clears and starts again; it ends in the filled icon. It shows for at least 0.6 s, so a quick fetch does not flicker. The same while a saved page is loaded again through the hidden browser. E-ink and motion off: a whole line at a time.
- **The page while it fetches**: the picture and the headline stay where they were (it used to turn into a page of grey placeholders that slid up after a blank beat). The orange rule under the headline travels along its line and back (Classic 1.1 s each way; E-ink in hops). Shining lines take the text's place from the first moment. Expressive has no rule under its headline, so a short bar in the page's colour travels above the lines there (my addition, not in the mock-up, which was Classic only). The reading time beside the feed's name stays as it was.
- **Bar icons**: headphones and page 18 dp of ink (were 20), all plain icons one step softer (84 % of the page's ink; E-ink keeps full black), the arrow's ring 32 dp with a 2 dp line (was 36 dp, 1.5 dp; E-ink keeps its 1 dp line). The preview in Bar & buttons follows.
- **Settings search** finds "Picture size", "Corner roundness" and "Picture on the left".
- Removed: the unused "working" motion of 29 Nov, and the whole-page article placeholder (nothing calls it now).

**Where the picture options are** (the owner could not find them): the list's ⋮ View menu › Layout › hold "On each story" opens the hidden page "List defaults"; under "Pictures and corners" are Picture size and Corner roundness, and further down the switch Picture on the left (Magazine layout only). Seen on the phone.

**Seen**
- Phone, Lede Dev, Classic (a recording, the Hindu story "'Uriyadi' Vijay Kumar…", now marked read): on the tap the lines show at once, the picture, headline and "1 MIN" stay, the rule travels, the icon writes line by line; after about a second the text is there and the icon is filled. Measured on the screenshot: headphones and page 18 dp, ring 32 dp, ink (60, 61, 62) where it was (24, 26, 33).
- Phone: typing "picture" in settings search lists Picture size and Picture on the left; the result opens List defaults.
- Emulator, with its network slowed: Classic, Expressive and E-ink each recorded once (the first build of the day; the rebuild only changed how the reading time is kept).
- Phone after the check: the four look files byte for byte as before (Classic, the owner's own switch back from Expressive some time after 3:47 pm); the real Lede untouched (first install 9 Dec).

**Found on the way**
- First build: the "1 MIN" beside the feed name dropped out while fetching. Cause: one slot held the reading time, and the pages of the neighbouring stories (drawn for the swipe) overwrote it. Now kept per story (the last twelve). Fixed before the phone install.
- **Two crashes of Lede Dev (r165) on the phone today, both before this build, neither mentioned by the owner.** (1) 3:22:50 pm: out of memory (the 256 MB limit) while the app was in use; the stack only shows the network thread that asked last, not what filled the memory. (2) 3:54:29 pm: one second after the app came to the front, "layout state is not idle before measure starts" inside the list-and-article layout of the Material library (`ThreePaneScaffold`), no line of Lede's own in the stack. The full log is kept in the scratchpad (`ph/crash-24dec.txt`). **Not looked into yet.**
- The emulator shows a long article's text blank in the web renderer: the app draws web views in software on emulators (`WebViewLayout.kt`) and a tall page does not fit ("too large to fit into a software layer"). Emulator only; older than today.

**Not seen**: the saved-page path (the button on a saved page); Expressive and E-ink on the phone; TalkBack; dark theme; a fetch that fails.

## 24 Dec, 4:40 pm: two proposals shown (pictures in the list; a circle in Classic's opening), nothing built

- **Pictures in the story list** (owner: Classic's picture "can be placed back but on the left with corners as per classic style", and bigger in both looks). Found: the app's starting size is already 80 dp, but the phone stores 56 dp, because pinching from the text list into Magazine starts the picture at the band's smallest size. Real emulator screens shown: Classic today (newspaper list), Classic with the picture on the left at 80 and at 92 dp with its 8 dp corners, Expressive at 56 and 80 dp. My pick: 80 dp in both; Classic's starting layout becomes Magazine with the picture on the left (the switch still flips it); a pinch never takes the picture below 72 dp; stored sizes under 72 dp are raised once.
- **Classic's opening "By style"** (owner: can the circle from Pick your style be behind it, "or something similar"). Mock-ups on real frames of the opening: A the picker's circle as it is there (pale disc, dashed ring, broken white ring, slow rings going out, the orange point); B fine rings only; C a still circle with Classic's orange rule and a hairline. My pick: A.
- Waiting for the owner's word on both.

## 24 Dec, 5:20 pm: the "By style" openings stay on; fine rings in Classic; Expressive without choices (r167, on Lede Dev, not pushed)

Owner, in order: "the fine rings only in the opening by style animation"; "i feel that by style opening staying on long like in eink is better, icon style would be shorter and by style can be longer"; "for the expressive it can orange final ring reveal in the form of shapes and no background"; "now you have to think of a way how the classic and expressive make equivalent to eink thing and if something can be added there", "to make the expressive and classic more infomrative", "like how eink is showing some details".

**Built**
- **Classic, By style**: behind the name, Pick your style's dashed ring is drawn round once with its orange point leading, between two hairline rings; the point then travels slowly on. The whole picture (name, curves, tagline, rings) stays two seconds, then the rings let go as the name flies to the Feeds logo. 4.55 s in all (was 2.95 s). The times are in `brief/splash/SignalClock.kt` (`SIGNAL_LATER`); the first start's hand-over shares the drawing and keeps the times approved on 22 Dec (`SIGNAL_FIRST`), without rings.
- **Expressive, By style**: one opening without choices: the orange final ring, the shapes reveal, no background. Its timeline is unchanged (3.6 s) but stands still 1.6 s while the whole picture is there, so the name and tagline stay two seconds as in Classic; the ring's wobble settles and it keeps turning slowly meanwhile. 5.2 s in all (`LedeOpeningClock.kt`).
- **The Opening page**: the three rows Final ring, Reveal and Background are gone; Icon / By style stays. Values saved for the three earlier stay in the settings file, unread.
- **Removed with the choices**: the blue ring, the lens, the headline ticker, the old-newspaper collage, their four fonts (`res/font/opening_*`, 106 KB) and the three licence texts and names on the Licences page that belonged to those fonts only.
- **E-ink**: not touched (the owner prefers its long stay).
- Icon openings: not touched (they are the short ones).

**Measured on the phone** (Lede Dev, cold starts from the home screen, "By style", the part that moves): Classic 1.85 s before, 3.2 s after (two runs each); Expressive 2.93 s before, 4.4 s after (one clean run after); E-ink 5.5 s before and after. From tap to Feeds: Classic 4.8 to 6.1 s, Expressive 6.1 to 7.2 s, E-ink 8.7 s. About 3 s of each is the debug build's still launch icon.

**Seen in the recordings**: Classic's ring drawn round, whole as the tagline lands, the point moving on for two seconds, the rings fading as the name leaves; Expressive's orange ring growing from the waves' point, standing and gently turning, then fading as the shapes open onto Feeds; E-ink as before. 175 tests pass (10 new: `SignalClockTest`, `LedeOpeningClockTest`).

**Not seen**: dark theme; a tablet; motion switched off; the Opening page and the Licences page after the change; the first start (its code path is shared with Classic's opening; the test holds its times).

**For the owner to decide (pictures shown, nothing built)**
- Details in Classic's and Expressive's openings, as E-ink's masthead has (the date, "N new since you last read", "news in N of your topics"; the app already keeps all three). Classic: A one quiet line under the rings, B the date between rules and two numerals (my pick). Expressive: A three stickers in the reveal's shapes that pop in and open first (my pick), B a row of chips under the ring. A part with no number yet would be left out, as in E-ink.
- Classic's first start with the picker's circle growing from the hand disc behind the name, as Expressive's shape does.
- In Expressive's stay the orange ring crosses the L and the word "NEWS," (it is centred on the waves' point, as before; it only passed there quickly until now). Offered: centre it round the name.

**On the way**
- The owner had Lede Dev open on the Opening page (Expressive, By style, Orange, Shapes, None) when I installed; his two settings files were saved first and put back byte for byte. The app was left closed, on the home screen.
- The phone's 10-minute screen timeout fell inside one recording: its lock screen showed, and my helper's Home key woke the phone, which opened without asking for the fingerprint. Nothing was entered. The helper now sends no key when the screen is asleep or locked.
- The emulator was switched off during the work (not by me); its test app may be left on a trial look. It is not needed for now.
- Lede Dev on the phone has the first r167 build (4:54 pm). The last rebuild only tidied the Licences page (the three removed fonts' names and texts); it was not installed because the owner was using the phone by then. Scratchpad copy of the final build: `r167dev-final.apk`.

## 24 Dec, 5:30 pm: the date and the counts in Classic's and Expressive's openings (r168, on Lede Dev, not pushed)

The owner's picks from the pictures: "get stickers and two figures". Both are built in the "By style" openings only (the icon opening and the first start are as they were).

**Classic, two figures** (`efb2444f`): under the rings, once the name has landed, the day and date between two hairlines, then two Newsreader numerals with small capitals under them ("NEW SINCE YOU LAST READ", "OF YOUR TOPICS HAVE NEWS") and a short orange rule. They leave with the tagline as the name flies up. On a short screen the whole picture moves up just enough for them (`signalLift`); with no room they are left out.

**Expressive, stickers** (`df15e569`): a date pill above the name on the left ("Thu 24 Dec"), a scalloped cookie with the new stories and a rounded square with the topics below, in the look's shape colours softened so the navy words read. They pop in one after another while the orange ring grows, stay with the picture, and are the first shapes to open onto Feeds. One with no number, or with no room (a phone or tablet on its side, the small preview in settings), is left out.

The numbers are the ones E-ink's masthead shows (`OpeningDetails.kt` makes the same calls), so the three looks agree. New words: `lede_t_opening_new`, `lede_t_opening_new_since`, plurals `lede_t_opening_topics` and `lede_t_opening_topics_news`.

**Checked**: the build passed with 184 unit tests, 0 failed (`OpeningDetailsTest`, 9 new). On the phone, Lede Dev, cold starts recorded twice each: Classic 6.57 and 6.77 s from tap to Feeds (3.30 and 3.27 s of it moving), Expressive 7.73 and 7.67 s (4.47 and 4.50 s moving), the same as r167 within the icon's own spread. Seen in the frames: Classic's date line, "20" and "8" with their words and the orange rule, fading in under the rings and out with the tagline; Expressive's three stickers ("Thu 24 Dec", "20 new", "8 topics") popping in with the ring, standing through the stay, and opening as windows onto Feeds.

**Not seen**: dark theme; a short phone, a tablet or a foldable (the tests hold the placement rules, no device was tried); a first day with no count yet; large font sizes (Classic's words follow the font size up to 1.3 times; the stickers' words are sized from the sticker); languages other than English.

**Shown as pictures, nothing built (the owner asked what else I would suggest)**
- Expressive: the first start's soft sky (lilac with the orange and blue patches) behind the opening. My pick, with the next point.
- Expressive: the orange ring centred round the name and tagline, so it frames them and no longer crosses the L and "NEWS,". The ring would grow from the middle of the name, not from the waves' point.
- Classic: the Welcome page's two soft lights (warm where the curves start, cool from the top right). Offered, but my pick is to leave Classic's page plain: the rings are its background.
- Still waiting from before: Classic's first start with the picker's circle.

**On the way**
- The first install printed nothing and the app's update time had not moved (the phone had dropped off adb for a moment), so the first four recordings were of the build before. Seen from the update time; installed again (5:16 pm, "Success"), recorded again. Only the second set is used above.
- The owner's two settings files in Lede Dev (Expressive, By style) were saved before and put back byte for byte after both sets. The app was left closed, on the home screen. The real Lede was not touched (first installed 9 Dec, 8:20 pm, as before).
- Lede Dev on the phone now has r168 (its Licences page is tidy too, since this build includes the last r167 rebuild). Scratchpad copy: `r168dev.apk`.

## 24 Dec, 5:40 pm: backgrounds for the two openings (r169, on Lede Dev, not pushed)

The owner's picks from the pictures: "suggested one in expressive and classic own lights in classic". Read as: suggestion 1 for Expressive (the soft sky alone; the ring stays where it is, not centred) and the Welcome page's lights for Classic. Commit `091d87d6`.

- **Expressive**: the soft sky of its first-start pages (`drawExpressiveSky`) is the opening's page now, in place of the plain page and its white glow. It rises in over the system splash's flat colour in the first 450 ms.
- **Classic**: the two coloured lights of its Welcome page, same colours and sizes: cool blue from the top right, warm orange at the point the wordmark's curves start from. Light page only, as on Welcome; the dark page is as it was. They fade with the page as the name lands.
- Only the openings "By style" changed. The icon opening and both first starts are as they were (Classic's first start does not pass the new flag).

**Checked**: the build passed with 184 unit tests, 0 failed (no new tests: this is drawing only). On the phone, Lede Dev, cold starts recorded twice each: Classic 6.63 and 6.63 s from tap to Feeds (3.30 s moving), Expressive 7.70 and 8.10 s (4.50 and 4.40 s moving; the longer one is a longer still icon). Seen in the frames: Classic's warm light rising in round the curves over about a quarter second with no step from the icon's page, the blue at the top right, both gone with the page as Feeds comes; Expressive's lilac, orange and blue patches behind the L, the name, the ring and the stickers, opened through the shapes onto Feeds as before.

Looked into: every Expressive recording, before and after, has one gap of 0.07 to 0.2 s in its frames about half a second in. The frames either side show the picture standing still there: it is the opening's own pause (the L in its finished ring, between the sweep ending at 1.0 and the unwinding starting at 1.25 on its clock), not lost frames. Frames slower than 34 ms in the five seconds: 7 and 10 of about 266 before, 5 and 11 of about 250 after.

**Not seen**: dark theme (Expressive's night sky is the first start's deep violet, where the opening's page was navy until now; Classic's dark page has no lights and did not change); a tablet or foldable; the small preview and "Play full screen" on the Opening page.

**Still waiting on the owner**: Classic's first start with the picker's circle (picture shown earlier); the ring centred round the name in Expressive was shown and not picked.

**On the way**: the owner's two settings files in Lede Dev (Expressive, By style) were saved before and put back byte for byte after. The app was left closed, on the home screen. The real Lede was not touched. Lede Dev on the phone has r169 (5:25 pm); scratchpad copy `r169dev.apk`.

## 24 Dec, 8:20 pm: crashes fixed, the feature table run, thinner bars, a smaller ring (r170 to r173, on the laptop, not pushed)

The owner's words: "yes go ahead with crashes first then the emulator pass", "after this do the resst of feature matrix audit and correction that is left", "emulator runsslowly check the things on mobile if needed", then "make the default size of the bottom bar bit thinner in feeds and article view in all the views since they look big with empty space in them" and "that circle around the arrow can be smaller matching the nearby icons ... in the article bottom bar".

**Crashes and the feature table (r170 to r172).** Everything is in `docs/AUDIT-24DEC.md`, addendum "the evening of 24 Dec": both crash records explained and fixed (Add Feed's previews read whole feeds; a web view in a list took the focus), eight faults the checks found and fixed (a podcast that would not play through a redirect, the folder lost after Android closes the app, the notification question on every start, podcast notes wiped by refreshes, plain episode tiles, "&nbsp;" in a summary, two labels at 360 dp, tests for duplicates), and the table's rows with where each was seen. 214 unit tests.

**Thinner bars and the ring (r173).** Only what the app uses when nothing is set moved; a thickness set on the Bar & buttons page is kept.

| | Was | Now |
|---|---|---|
| Feeds bar, Expressive (floating) | 76 dp (88 with names) | 64 (78) |
| Feeds bar, Classic strip | 58 (the owner's on 23 Dec) | 52 |
| Feeds bar, E-ink strip | 72 | 62 |
| Compact bar option | 56 | 52 |
| Edge-to-edge strip (sideways, beside a story) | 64 | 58 |
| Article bar, all looks | 56 round 48 dp buttons | 50 round the same 48 dp buttons |
| Ring round the arrow | 32 dp, arrow 15 dp | 24 dp, arrow 12 dp |

- `BriefLook.autoBarHeight`, `READING_BAR_DEFAULT`, `READING_BAR_EDGE`, `COMPACT_BAR_DEFAULT`; `LedeEdgeBarHeight`; `RING_PART`, `RING_ARROW` in `ReadingBar.kt`. The article bar's slider moves in 2 dp steps now so the default sits on one.
- A stored article-bar thickness keeps its thickness; its buttons come out 6 dp larger than before, since the bar is now 2 dp thicker than its buttons, not 8.
- **Seen** on the emulator (360 dp wide), before and after, Feeds, a list and a story in each of the three looks, the compact bar, and Classic's strip with the screen sideways. **Not seen**: on the phone (the owner was using it), a tablet, dark theme, the Bar & buttons previews.

**Mockups shown, nothing built** (drawn on emulator pictures, scratchpad `em/mock-feed-sheet.png`, `em/mock-folder-sheet.png`, `em/mock-mini.png`, script `sheetmock.py`):
- The feed's sheet (long press, Options): today 685 dp tall at 360 dp wide. A: one joined list with drop-downs (AI titles, Opens as, Full content, Notify, Folder), 500 dp. B: one tap each (two toggles, segments, a folder drop-down), 450 dp. My pick: A.
- The folder: its long-press panel stays; its "More" page repeats Colour and Icon and scrolls. Proposed: AI titles, the three "set for every feed" boxes, "Move its feeds to", Clear and Delete, 421 dp.
- Classic's mini player: a square play button in a round bar. A: the bar takes Classic's corners. B: the bar stays round and the button is round. My pick: A.
- Seen in passing at 360 dp: the chosen box "Same as the app" is cut to "Same as the" in both sheets; a list's title is cut to "A little..." in Classic and "A..." in E-ink beside the bar's buttons.

**A slip on the phone, told to the owner at once.** At 7:48 pm I tapped where the Feeds page had been six minutes earlier without looking first. The owner had picked the phone up and had Android Authority's option sheet open; the tap landed on "Business" under Move to group and moved that feed from Technology to Business (seen in a copy of the app's database, which I then deleted: Technology 244 to 138 unread, Business 233 to 339). One tap on Technology in that sheet puts it back; I did not tap again because he was using the phone. Rule for next time: after any pause, take a picture before the first tap.

**Where things are**: Lede Dev on the phone has r172 (7:25 pm); the real Lede is untouched; the emulator has r173 and was left running. Nothing after r164 is pushed.

## 24 Dec, 8:35 pm: Classic's mini player takes Classic's corners (r174, on the laptop, not pushed); picks and new mockups

The owner's words after the pictures: "classic mini player a ,feed options comination of one tap and drop downs and folder long press is good as today just some reorganisation on that box that opens up", then "also the expressive style miniplayer should be gave different styles of buttons as per it".

- **Built (r174, `50d6274a`)**: in Classic the mini player and the red strip behind it are a 12 dp rounded rectangle (`pillShape` in `NowPlayingPill.kt`), so its rounded-square play button no longer sits in a pill's round end. Expressive and E-ink did not change. Seen on the emulator in Classic, paused and playing. 214 unit tests.
- **Shown, waiting for his word, nothing built**:
  - The feed's sheet as a mix (`em/mock-feed-mix.png`): two toggles on one line (Full content, Notify), AI titles as three one-tap segments (App, On, Off), "Opens as" and "Folder" as drop-downs, then Clear articles and Unsubscribe. 432 dp against 685 today at 360 dp wide.
  - The folder's long-press box reorganised (`em/mock-folder-box.png`): 1, Colour, then "Show colour as", then Icon (today Icon sits between the two colour parts); 2, the same without the third heading.
  - Expressive's mini player, play-button shapes (`em/mock-mini-exp.png`, script `minimock.py`): cookie, clover, burst, soft square that stretches while it plays. Seen while making it: in Expressive no button shape is visible while an episode plays, only the pause mark on the blue bar.
- The folder's "More" page was not picked ("folder long press is good as today"); it still repeats Colour and Icon.
- Lede Dev on the phone still has r172. The emulator has r174 and was shut down after the pictures.

## 24 Dec, 8:45 pm: Expressive's mini player gets the cookie (r175, on the laptop, not pushed)

The owner, from the picture of four shapes: "the play button can be cookie shaped or like expressive style". Then: "i am removing the mobile , do the things on emulator if needed".

- **Built**: in Expressive the mini player's play button is the big player's nine-sided cookie while paused too. While it plays it is drawn in the bar's text colour with the bar's colour for its mark; before, it had the bar's own colour and only the pause mark showed. `PlayButton(cookieAlways, playingColors)` in `PlayerUi.kt`, passed only by `NowPlayingPill.kt` in Expressive. Read aloud uses the same bar, so it gets the cookie too.
- **Seen** on the emulator: Expressive paused (accent cookie, play mark), loading, playing (white cookie, blue pause mark on the blue bar); Classic unchanged. **Not seen**: dark theme, other colour themes, E-ink, the phone. 214 unit tests.
- Still waiting for his word, nothing built: the feed sheet's mix, the folder box 1 or 2 (pictures above).
- The phone was unplugged with r172 on Lede Dev, and with Android Authority still in Business unless he moved it back.

## 24 Dec, 10:30 pm: feed options as the mix, the folder box in order 2, the folder's More page without repeats (r176, on the laptop and Lede Dev, not pushed)

The owner's words: "folder box 2,rest as your pick", then "phone is connected", "its idle go ahead on phone", and while it was being built "in the folder option more you had proposed no repeats do that too, i forgot to see it".

- **Built (`6f0c4395`, `827a904d`)**:
  - A feed's sheet (`brief/feeds/FeedSheet.kt`, `FeedSheetMix`, used only by `FeedOptionDrawer.kt`): Full content and Notify side by side; AI titles as three segments (App, On, Off); "Opens as" and "Folder" as drop-downs with the choice in use ticked and "New folder" at the end of the folder list; Clear articles and Unsubscribe as before. Measured on the phone: 769 dp before, 465 dp now.
  - The shared controls are in `brief/ui/SheetControls.kt`: `SheetToggle`, `SheetTap`, `SheetTapRow`, `SheetLine`, `SheetSegments`, `SheetDropDown`. Each is 48 dp tall and follows the look (round in Expressive, the look's small corner in Classic, ink lines in E-ink).
  - A folder's long-press box (`FolderHoldCard.kt`): Colour, then the Side line, Row tint and Light feeds chips right under it with no heading, then Icon. A screen reader hears "Show colour as" with each chip.
  - A folder's "More" page (`brief/feeds/FolderSheet.kt`, `FolderSheetMix`, in `GroupOptionDrawer.kt`): opened from the box it has no Colour or Icon (`FolderMore.fromCard`, set in `FeedsPage.kt`); opened on its own (Saved, YouTube, Podcasts, or any folder with the hold menu off) it keeps them, because there it is the only place for them. The switch "Colour its stories too" is kept either way (`GroupColourStoriesRow`); the box never had it. The three "for every feed" tiles are one line, AI titles is the same three segments, "Move feeds" is a drop-down. Each still asks before it applies. Measured on the phone from the box: 417 dp; it was a full page that scrolled.
  - What a tap does is unchanged: the same view-model calls and the same notes in `AiTitles` and `OpenMode`. The pick rules are now plain functions there (`scopePick`, `scopeFor`, `feedPick`, `ownFor`, `PICK_BROWSER`). The two old rows of boxes (`AiTitlesScopeRow`, `FeedOpenModeRow`) are removed. Add feed's sheet still uses `FeedOptions` and is not changed.
- **Tests**: `FeedSheetTest`, 25 new (239 in all, none failing). They tap the controls and check the action called or the note kept, in the three looks.
- **Seen on the phone (Lede Dev, Expressive, 405 dp)**: the feed sheet before and after; the Folder menu (tick on the folder in use, New folder under a line) and a real move; the "Opens as" menu, opened and closed with Back; the folder box in order 2; its More page. Also r175 for the first time on the phone: thinner Feeds, list and article bars, and the arrow's ring the size of the icons beside it.
- **Seen on the emulator (360 dp)**: all three pieces in Expressive, Classic and E-ink; both toggles on and off; the three segments; every "Opens as" choice shown in its box; a move to another folder and back; the New folder, Clear articles and Unsubscribe dialogs; the More page's three tiles and its move each asking first (cancelled every time); the More page opened directly on YouTube, with Colour and Icon.
- **Fault found and fixed while checking**: at 360 dp the More page's three tiles were cut to "In brow…" and "Not…" as three equal boxes. `SheetTapRow` now shares the width by what each one's words need and steps the type down one size when the row is tight.
- **Not seen**: dark theme, a tablet, TalkBack, large font sizes, Classic and E-ink on the phone, the mini players on the phone (they need a podcast playing).
- **The phone**: Lede Dev has r176 (installed 22:22:17, data kept); the real Lede was not touched (first install still 2026-12-09 20:20:08). His look files were not changed. One story was marked read by the check (The Register, the Curiosity rover story). **Android Authority is back in Technology** (moved with the new Folder drop-down; Technology 245 unread and 5 feeds, Business 240), which undoes the stray tap of 7:48 pm.
- **A new trap on the phone**: when I launched Lede Dev the notification shade was open over it, and "which activity is in front" cannot see the shade. The picture caught his notifications; it was deleted unread and nothing in the shade was touched. The shade was closed with `cmd statusbar collapse`. The tap guard now also refuses while the shade has focus (`shade` and `fg` in scratchpad `p37b.sh`). The phone is on the adb server on port 5037 since it was plugged back in.
- The screen dump on Android 17 does not report on, off or chosen for these controls (every node says false), so state was judged from pictures.
- Still not pushed: everything after r164. Nothing newer than r159 is on the real Lede.

## 25 Dec, 1:40 am: his six approvals built, pinch off, the ring that opens completely, the dark start (r177 to r179, on the laptop and Lede Dev, not pushed)

The owner's words: "* refresh and follow reading whole feeds * one automatic refresh after a restore * a way to delete a single saved article * the big list title breaking a long word * Classic's first start with the picker's circle * the list-pictures proposal ( show me ) go ahead with tem", then "go ahead with your picks 80 and 92", "do the feature audits that still left", "use the mobile and do the things needed". On 25 Dec: the pinch request (below), "vivo is in dark mode,also that orange ring in the expressive opening was supposed to open completely and revel the screen , not hold up there longer , maybe that can be improved", "in explressive opening i had chosen stickers but i feel that row of chips was better or if you can suggest something else" and, after the mock-up, "keep the current opening only".

- **r177 (`7ac6d1a0`, `07ab8dc9`, `87f7eb33`, `836f1346`, `f1621bf2`, `60d08e7b`, `cc5cf24e`)**:
  - Long feeds (`brief/feeds/LongFeeds.kt`, used in `RssHelper.kt`): the first megabyte of a reply is read as before; a feed that goes on past it waits its turn, and only one such feed at a time is downloaded to its end and parsed. Nothing is cut. This is feed reading and the refresh job, done with his explicit yes.
  - A restore that brought feeds starts one refresh (`BackupService.kt`, `BackupSettings.kt`).
  - A saved page's hold menu ends with "Delete this saved page", then "Tap again to delete" (`brief/readlater/SavedDelete.kt`). Only for pages of the Saved and For you lists.
  - List pictures start per look (`BriefLook.kt`): Classic is Magazine with the picture on the left at 92 dp in 8 dp corners, Expressive 80 dp on the right, E-ink keeps the newspaper list. A pinch no longer takes the picture under 72 dp. A size he never chose is forgotten once.
  - A big list title keeps its words whole and its lines close when it is shrunk (`brief/ui/WordCut.kt`).
  - Classic's first start: the hand disc grows into the look picker's circle behind the name (`LedeSplash.kt`, `SignalClock.kt`).
  - A saved or deleted page redraws Lede's widgets at once (`ReadLater.kt`).
- **r178 (`7b4bb26e`, `5e5fb923`, `a23033ed`)**:
  - His request: "Pinch resizing is now off by default in all looks (owner's request, 25 Dec)". The edit in `BriefLook.kt` was already there (not mine); I added `PinchDefaultTest` (4 tests) and made two texts say "pinch" only while pinch is on.
  - Calm Classic (hold "Feeds page" in Settings): its description now says what it does today, "no rings round the fold arrows and the folder button". Its other half (the chosen tab in bold only) ended on 23 Dec when he asked for Classic's pill.
  - A voice's "Hear" button goes back to play when the sample ends (`PiperVoicesSection.kt`). Not seen on a device.
- **r179 (`9c978f9c`, `d655e538`)**, found by recording cold starts on his phone, which is in night mode:
  - Expressive's ring (`LedeOpening.kt`, `ledeRingGrowth` in `LedeOpeningClock.kt`): it used to grow to a part-open size, stand for over a second and fade where it stood. Now it creeps on by 12 % while the picture stands, then opens faster and faster until the whole band is past the farthest corner, with Feeds showing through it. The stay is 1.2 s (was 1.6 s), the opening 4.8 s (was 5.2 s). Both are one number each (`LEDE_STAY`, `LEDE_RING_CREEP`) if he wants them otherwise.
  - The dark start: the fade built on 24 Dec had never run on his phone. It asked the app's own night mode, and Lede sets that from its look, so it said "day". The launch page's colour is now read off the launch view when Android hands it over (`launchColourOf` in `BriefActivity.kt`, `LaunchIcon.seenArgb`, `darkStart`, `pageColour`). The Icon opening, Expressive's and Classic's start on that colour and turn to their own in 260 ms.
  - Expressive's and Classic's By-style openings waited for nothing: their first second played under the launch page. They now wait for it to lift (`LaunchIcon.lifted`), as the Icon opening and E-ink already did.
  - `HeldClock` and `playHeld` (`looks/StartupStyle.kt`): a real-time clock; only in its first 700 ms a late frame counts as 50 ms, for 400 ms of waiting at most. A first try held every late frame, and one recording showed the opening in slow motion while the phone was busy; that build was never committed.
- **Tests**: 292, none failing (239 at r176).
- **Recorded on the phone (Lede Dev, cold starts, night mode, his light look)**: Expressive By style twice, the Icon opening once, Classic By style three times, E-ink By style and E-ink Icon once each. Dark to light takes 12 to 15 steps where it was one; E-ink steps through grey to paper as designed. Expressive's ring is off the screen about 4.5 s after the launch page lifts. Pictures: scratchpad `ph/r179c-sheet.png`, `ph/r179c-trials.png`, `ph/r179d-trials.png`.
- **Also seen on the phone**: the saved-page delete (one test page shared in and removed); list pictures at 80 dp in his Expressive look and on the left in Classic; the way back to Classic's old list (a list's ⋮, View, Layout, the "Magazine" drop-down, "Text only", with Summary on and Thumbnail on for the lead story's big photo); "Pinch to resize the list" off under List defaults.
- **Seen on the emulator before it closed (about 00:17)**: Classic's first run with the circle; a restore followed by its own refresh; all seven widgets; the digest at a set time; Kokoro's voice speaking; refresh times (45 s at r176, 21 s and 17 s at r177, the same data).
- **Mock-up shown, nothing built**: where Expressive's opening shows the date and the two counts: the stickers of today, a row of chips, chips on the ring, one joined pill (scratchpad `info/chipmock.py`, `info/facts-choices.png`). His answer: "keep the current opening only". The stickers stay.
- **Not seen**: the openings on a phone that paints a light launch page, in a dark look, on a tablet, with animations off; the pinch gesture itself (adb has no two fingers); the sample-button fix; Piper's engine speaking.
- **The phone**: Lede Dev has r179 (`d655e538`, installed 01:27:31, data kept). The real Lede has r176 (22:41:53; first install still 2026-12-09 20:20:08) and was not opened. His four look files are as he left them (checksums compared after every trial). No story was marked read. The phone moved to the adb server on port 5099 at about 1:15 am (helper `p99b.sh`).
- **The emulator**: it shut down by itself and was not restarted (the laptop had 2 GB free with another session's emulator running). Left on it: Lede Dev r177, Read aloud on "Lede's voices" with two voices downloaded, five extra widgets on its home screen, possibly a trial look (`emrestore` puts the originals back). An Android 8 emulator, `Lede_A26`, is set up and was never started.
- **Feature table, still open**: Piper's engine, "Only watched words" alerts, the month recap card, TalkBack, Android 8, tablet and foldable re-run (all need an emulator); the phone with its network off, the in-app update, a sync server (need him).
- **Waiting for his word**: pushing anything after r164 (46 commits with these notes); anything newer than r176 on the real Lede (needs a signed Nightly from `tools/publish.sh` first); the Read later widget saying "Nothing saved" when every saved page is read; the bar title cut at 360 dp in Classic and E-ink.

## 25 Dec, 2:50 am: r180 and r181: readable story bar and Front page top, the phone with its network off, TalkBack, Android 10+

- **His words**: "improve readability in article bottom bar and in front page in classic", "in the frommt page its in the top"; "phone entwork is off now, why cant you do the piper voices,alerts,recap card tlakback on phone, i dont care about lede dev or nightly for that matter i will do a fresh install afterwards when all isdone"; "for the foldables andall can yuo simulate them on phone and check"; "i want it to run on andoird higher than 9 only then would it need audit ?".
- **r180, readability (`b353c4b2`)**, measured on his phone before and after:
  - Story bar. The plain icons were the bar's ink at 84 % and the empty star at 60 % of that, whatever the pill's colour. The pill's colour follows each story's picture, so on some stories it is a middle tone: 3.5 : 1 and 2.35 : 1 on the story measured. The icons now know the fill they sit on (`LocalBarGround`, `barInkOn`, `fainterInkOn` in `brief/reading/ReadingBar.kt`): same story 7.1 : 1, star 4.55 : 1. Classic's bar keeps its 9.4 : 1; its star goes 4.3 to 4.6. On a pill where neither black nor white reaches 7 : 1 the icons take the better of the two (seen: white, 4.67 : 1). Glass and E-ink unchanged.
  - Front page top. By night the sky is navy in every theme; the chips not chosen kept the page's dark ink (1.2 : 1) and so did the status bar's clock. Chips on the banner take the banner's ink (`LocalBannerInk` in `brief/ui/Selected.kt`) and the status bar's icons are light while a dark sky is at the top (`BriefingHeader.kt`). Same header in Expressive and For you.
  - A folder's count was read by TalkBack figure by figure ("Default. 3. 4. 3"): `RollingNumber` is one text to a reader. Seen in the screen's tree on the phone as one "342"; TalkBack's speech was not run again.
- **r180, plain words for no connection (`6653bbd0`)**: `Throwable.plainMessage()` in `brief/ui/PlainErrors.kt`. The AI card, a translation and Add feed showed "Unable to resolve host ...". Seen on the phone, offline: Summarize now says "Couldn't reach the server. Check your internet connection." Translation and Add feed are covered by the unit test only.
- **r181 (`17de4541`)**: minSdk 26 to 29, Android 10 and newer only (his choice). Android 8 is off the audit list. On Lede Dev the package manager reports minSdk=29.
- **Recap card (`d5027f2d`)**: `MonthRecapRuleTest`, six tests of when the card shows and what it counts. The phone's clock was not moved. Not seen: the card drawn on a device.
- **Tests**: 313, none failing (292 at r179).
- **The phone with its network off (Lede Dev, before r180)**: opens to Feeds with stored stories; a stored story opens with its picture; read aloud with the phone's voice works; Front page works from stored stories; Discover says to check the connection; a shared link is kept as a link.
- **Found offline, not fixed**: Summarize does not fall back to the ready on-device model (AI area, needs his yes); "Parse full content" replaces the stored text with "The page couldn't be loaded" (a second tap brings it back); a failed refresh says nothing in words with the numbers or art top card (three seconds of grey waves); a page saved offline says the site "didn't let Lede fetch the text"; a podcast says "Couldn't play this episode".
- **TalkBack on the phone (Lede Dev, stepped with the Tab key, speech read from the screen)**: Feeds, a list and a story page have labels on every stop reached. Found: the count read figure by figure (fixed above); on a story page the Tab key stops at the star, so Read aloud, Parse full content, Next story and Summarize are not reached by keyboard (not fixed). Not done: real swipe order, settings pages, sheets, first run, Classic and E-ink.
- **Foldable on the phone**: Developer options can make a simulated display, but this phone refuses to start an app on it ("Permission Denial") and to picture it. It was switched off again. With the phone lying sideways Lede showed its wide layout (side rail, two columns) for one picture. A proper tablet and foldable pass still needs an emulator.
- **This phone refuses every `settings put` over adb**, so TalkBack was switched on by its own switch and off by stopping it; his two accessibility services are as before.
- **On his phone**: Lede Dev has r181 (installed 02:43:05; opened, Feeds with 1264 unread, no new crash record). The real Lede has r181 too: his words "check all the things you need and once all is done install the build on my phone"; signed Nightly from `c972d092` installed over r176 at 02:56:20, data kept (first install still 2026-12-09 20:20:08), not opened. Its APK is 62 MB, was 42: from Android 9 up the build stores the code uncompressed (31.6 MB, was 12 MB packed); nothing was added. His four look files are back exactly (checksums). Marked read by these checks: "PebbleOS gains watch face plugins" (Android Authority), "Silent killer: On the Odisha asphyxiation deaths" (The Hindu), "ARTEX agents posed as an Air Force colonel" (The Register), "Delimitation and the risk of erasing a..." and "Karnataka in 2026: A year in focus" (Default folder). Still in his Saved list: the test page "en.wikipedia.org/wiki/News_style". A podcast episode sits in the mini player as failed.
- **Still open**: Piper's engine speaking and "Only watched words" alerts (both need the phone's network on); TalkBack's remaining screens; tablet and foldable on an emulator; the in-app update; a sync server.
- **Waiting for his word**: pushing anything after r164; the offline items above.

## 25 Dec, morning: r182 to r185: the five fixes, the smaller app, what the phone check found, and updates from the phone

- **His words**: "yes fix all five and push, internet is on now"; "fix the things found and the audits remaining,"; "no do properly for the code so that the app isnt too large"; "check on phone"; "When things are done push on GitHub so I can update from phone only".
- **The five offline and keyboard fixes** (`02672e89`, `aa155726`, `72b7f684`, `24fd3758`, `ebc800e8`): a refresh, the full article and a saved page say in plain words that there is no internet and keep what is there; Summarize falls back to the AI on the phone and says so; every story bar button is reached by keyboard and is one stop for TalkBack; a server at home can be added on Android 17; Lede's voices are named as six languages.
- **Smaller app (`3bfe4016`)**: 61.6 to 37.9 MB. Lede's own code is shrunk too (one keep rule had kept all of it), R8 runs in full mode and the code is zipped in the APK. `ShrinkRulesTest` guards the list of classes that are found by name.
- **Found by checking the small build, and fixed**:
  - Lede's voices were silent on the first story after every start (`0dc7653a`): loading the voice cancelled the reading that had asked for it. In the older builds too. The story bar's headphones now also pause and go on; hold them for the speed.
  - A story with a watched word stood in the alert twice, once under its feed (`7c515a81`).
  - After switching accounts the background refresh stayed with the old account but used the kind and login of the open one (`1ab61a74`): it failed every time, and between two servers of the same kind it would have mixed their feeds. It does not touch a phone with one account. Also there: a server failing midway is now kept as an error and tried again, deleting another account leaves you where you are, and the error card speaks plainly.
  - All seven widgets showed the same list (`1e6fa6ab`): the shrinker had joined their classes. Only in the small build, which was never published.
- **Updates from the phone (`4913ab25`)**: the Nightly's check could never have found an update. It read the release tagged "nightly", whose tag holds no version, and every build had version code 48. Now `tools/publish.sh` numbers a build by the commits so far, `tools/upload.sh <notes.md>` puts it in the `builds` branch of `anshuly315/Lede-releases` (one commit, replaced each time; `main` there with the starter feed is not touched), and the app reads `builds/release.json`. The r181 on his phone still has the old check, so the first of these builds has to be opened from the download page once.
- **Published**: `1.1.0.2071` (built from `4913ab25`, 37.9 MB; the file GitHub serves was downloaded back and has the same SHA-256). `main` was pushed first (`8f19e07b` to `4913ab25`, 11 commits). First install: the link on https://github.com/anshuly315/Lede-releases/tree/builds. After that the app offers the next build itself.
- **Second build published**: `1.1.0.2073` (from `85a7eac2`, 368 tests, 11:23 am), with the similar-stories fix. It replaced 2071 on the `builds` branch, so the 2071 link no longer works; the page https://github.com/anshuly315/Lede-releases/tree/builds always has the newest. A phone on 2071 is offered it by the app.
- **The update tried from end to end on the emulator**: the same code numbered 2070 showed "Lede 1.1.0.2071 is out" on Feeds, downloaded it with its percent, Android asked once to allow installs from Lede, Play Protect asked to scan (50 seconds, "This app looks safe"), then "App updated". Opening Lede while the scan runs cancels the install ("App not installed"); tapping Install again works.
- **Also seen in the small build on the emulator**: r181 to 2071 over the top with data kept, the book opening ending on What's new (25 Dec); first run and tour; YouTube search; OPML out and in; full backup and restore; the check in Help & info; FreshRSS and Fever sign-in, sync and stars reaching the server; switching between three accounts and a refresh asking only the open one's server; all seven widgets.
- **Seen on his phone (Lede Dev, 8:47 to 9:06 am, the small build before the last fixes)**: opens with everything kept; a long story shows; Lede's voice reads; the watched-word alert came; with only Lede Dev cut off from the internet, a summary in about five seconds, marked "written by the AI on your phone", and plain words for a refresh and Follow.
- **Tests**: 364 in the published build's gate, none failing.
- **Left on his phone's Lede Dev when it was unplugged**: a feed named "Lede test feed" in Default, one saved test page, Read aloud set to Lede's voices. Three of its stories were marked read by these checks (eight on 25 Dec in all). The real Lede was not opened; it still has r181 until he installs the new one.
- **The source repository `anshuly315/Lede` is public** (GitHub answers without a login). The older notes call it private. Not changed.
- **Version numbers**: a build made by hand on GitHub (`build.yaml`) is numbered by its run number, far below 2071, and would not install over a published build. Use `tools/publish.sh`.
- **Tablet and foldable (emulator, by screen size: 1280 x 800 dp and 841 x 700 dp; not a real fold)**: Feeds, a list, a story beside the list, Discover, Front page, Add feeds and Refresh & accounts lay out properly in Expressive. Found and fixed (r186): in All and Unread, stories alike to another one were left out of every tile layout (the tablet's cards, Pictures and the uneven layouts on a phone) with no strip to find them in, and a tile row that would have begun with one was missing whole. The strip now stands under the tiles, named by its lead story. `SimilarStoriesTest` fails on the old code in three layouts.
- **The background refresh after switching accounts** was seen running at its own time (10:55) against the open account's server only.
- **Still open**: on the phone: the first story read by Lede's voice and the headphones' pause, the alert listed once, TalkBack on Settings, sheets, first run, Classic and E-ink; Classic and E-ink at tablet size on this build, and a real fold; the month recap card on a device.
