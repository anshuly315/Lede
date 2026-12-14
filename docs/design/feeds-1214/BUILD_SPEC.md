# Build spec, 14 Dec 2026: colour looks, Colour mood tile, Feeds top card, glass, folder list, hold menu

Owner approved all of this ("compile whatever we have done till now and update the build", 14 Dec 2:21 PM IST).
Mockups beside this file: `feeds-mockup.html` (open in a browser: Day/Night, Glass, Pinch in/out, "Show the
long-press menu"), `colour-card-mockup.html`, `colour-mood-mockup.html`. Where this text and a mockup differ, this text wins.
The mockup phones are narrow (about 250 px); do not copy pixel sizes, use the dp values here.

Rules: preserve all existing behaviour and callbacks; no database schema change; no new libraries; one focused
commit per numbered item; compile `githubNightly` after each; do not push, do not install until told.
Check every shared component you touch across Expressive, Classic, E-ink and Glass, day, night and AMOLED.

## 0. Already written
Commit `a9aa0b2` on `origin/claude/project-thread-x559uh` (SettingsHeader.kt: whole round full moon at night
via `fullMoon()`, Classic, Expressive/Glass and PlainMark). Never compiled. Cherry-pick it first and fix any compile error.

## 1. Colour looks: ten instead of three
`ColourLook` (brief/ui/MaterialYouScheme.kt) becomes ten looks, page / ink / accent:

Day row: Paper and ink `#F4EFE6 #1A1A1A #F25200` (unchanged, key `paper_ink`); Broadsheet `#EFE4CF #2B2118 #A3261C`;
Sage `#E7ECE4 #1E2A22 #C27A12`; Terracotta `#F3E7DD #2A2420 #C2552D`; Linen `#F5F5F1 #0E244D #2D7FF9`.

Night row (the twin sits under its day look): Night ink `#000000 #EDE8DD #F25200`; Midnight `#0B0E14 #EFE9DA #D9A441`;
Forest `#0F1712 #E4EADF #D49A3A`; Graphite `#161616 #E6E6E6 #FF7A2E`; Slate `#1B2128 #E3E8EE #3FB3B0`.

- Build each scheme the way Ember/PaperInk/Dusk are built today (same function, same roles), with a matching `glassWash`.
- Ember and Dusk are removed. Saved value `ember` maps to Night ink, `dusk` maps to Midnight (keep reading the old
  keys in `colourLook()` so nobody lands on a blank theme).
- ColourCard.kt: row 1 unchanged (Lede, Blend 1-3, More → Custom). Looks show as two rows of five (day row, night row).
  Opened card: Custom, the looks, then `LedeNamedColours` in two rows of five. Same selection style as today.

## 2. Colour mood tile
`SchemePreview` (brief/ui/style/StyleOptions.kt): keep the filled tile like the Glass/Fonts rows, but draw a pale
disc with a white rim and the coloured symbol on it, so the icon is clearly readable in every colour and at night.

## 3. Feeds top card (FeedsBanner.kt → ui/component/base/Banner.kt)
Keep today's card, layout, texts and tap behaviour. Add:
- Artwork behind the content, per style, like the Settings banner: Classic = sun by day (golden radial disc, warm
  concentric rings centred on it, thin orange arc), full moon + halo rings + a few stars at night; Expressive =
  golden scalloped (9-lobe cookie) sun by day over a soft wave, dark cookie holding a full moon + stars at night;
  Glass on = the same art of the current style under the frosted card (`lookCardFill`); E-ink = no art.
  Reuse the drawing code in SettingsHeader.kt (extract shared helpers rather than copying). Sun/moon near top right, mostly visible.
- Big icon (`BannerCookie`, brief/ui/PressFeel.kt): same shape as today (circle in Classic, Cookie9Sided otherwise),
  but a SOLID tile for readability: `primary` fill with `onPrimary` icon by day, the light primary tone with a dark
  icon at night; E-ink ink/paper. Tapping the icon pops it (scale 1 → 1.12 → 1, about 220 ms) and plays ONE slow
  loop of the art (about 5 s: rings ripple / arc redraws; cookie turns once / wave flows; moon glows). No motion in
  E-ink or when App animations is off. Card tap still opens the list as today.
- Long hold on the arrow: the arrow turns into two small round icons, Triage and Gist (existing actions); hold again
  or leave the page to go back. Long hold on the "N unread items" line: a second line appears, "N new since last
  refresh · Busiest: <folder>". Both follow the hidden-options rule (hold only, never tap).
- Glass on: lighter frost with a little more colour, a 1 dp light line on the top edge, faint inner shadow at the
  bottom, very light grain, and one subtle slow sheen pass on tap (white at most 18% by day, 7% at night).

## 4. Glass, whole app (same language as the card above)
On every glass bar, sheet and card: 1 dp light edge line on the top edge; lighter frost with more of the content
colour showing; faint grain; tint from the current colour look (`glassWash`); bars frost more as content scrolls
under them. Keep it cheap: no extra blur layers per list item, reuse the existing glass modifiers and change them in one place.

## 5. Folder list (brief/feeds/FeedsLayouts.kt, GroupItem.kt, GroupTile.kt, FeedItem.kt, Pinch.kt)
- Row order stays as today: round open arrow, folder icon, name. The folder's unread count is ALWAYS a pill on the
  right, in every step (compact list, all Standard steps, new step, tiles). Constant min width, tabular figures.
- Classic (Glass on or off): folder rows have NO card background, only hairlines between rows.
- Expressive: folder row is a tonal card as today. Feeds inside an open folder are drawn as lighter cards on the
  folder's card (new option `FeedsLayoutPrefs.feedsInFolder`: Lighter cards (default) / As today).
- Folder colour: side line stays on by default (`folderLine`). Folder tint (`folderTint`) stays OFF by default and is
  only an extra option; when on, rows, Expressive cards and tiles take a soft wash of the folder colour.
- Standard roomy polish: 36 dp folder icon tile (radius 11, 13 in Expressive), name 15.5 sp SemiBold (Classic: the
  serif at 17.5 sp), sub-line "N feeds" 12 sp, count pill 12.5 sp bold, 14 dp vertical padding.
- NEW pinch step "Roomy + feed icons" between Standard roomy and Folder tiles (`FeedsPinch` 5 → 6 steps, tiles become
  the last step; migrate the saved step so nobody's view changes). Same row as roomy, with small overlapping feed
  icons (16-18 dp) under the name before "N feeds": at most 3 (2 + a "+N" chip when more). The name column is clipped
  to its own width and must never draw under the count pill; "N feeds" ellipsizes last.
- Folder tiles: same layout as today (icon left, count pill right, name, "N feeds", overlapping feed icons) and NOT
  taller than today. Polish: 30 dp icon tile, same name type as roomy, up to 6 feed icons (5 + "+N").
  Classic tile = plain hairline tile with a short 36 dp colour tab at the top left.
- E-ink: no colour; feed icons are separate small square outlined initial boxes with a gap, never overlapping
  (rows: at most 2 boxes then "N feeds"; tiles: up to 6).

## 6. Long-press menu on a folder (replaces `FeedsHoldItems` DropdownMenu for folders; FeedsPage.kt:486/523)
One card anchored right under the held folder (above it when there is no room below, never covering it when
avoidable); the held row/tile lifts slightly and the rest dims. Folder-colour edge on the card. Contents:
1. Header: folder icon tile (display only), name, "N unread · N feeds", pencil button = rename (existing rename).
2. Four round actions with one-line labels: Open, Mark read (existing mark-all-as-read with its confirm), Clear
   (existing clear articles with its confirm), More (opens today's `GroupOptionDrawer` with everything else: move
   to folder, allow notification, parse full content, open in browser, delete).
3. Colour: "A" (automatic) + the GroupColours palette, one row that scrolls sideways; applies at once.
4. Icon: folder + 4 quick icons, and an "All icons" grid button at the end that opens the full icon picker of today.
5. "Show colour as (all folders)": chips Side line, Row tint, and in Expressive "Light feeds".
E-ink: rows 3 and 5 are not shown. Feeds (not folders) keep today's hold menu. The separate "Colour and icon" entry
goes away because it is all here; nothing else is removed.

## After compiling
Report per item: commit id, files, anything that could not be done as written, and what still needs a phone check.
