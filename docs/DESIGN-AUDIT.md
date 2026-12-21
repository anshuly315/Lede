# Lede design audit and direction (20 Dec 2026)

Phase 1 to 3 of the owner's "Apple-level design" brief, done with the apple-design skill
(`C:\Users\Ansh\.claude\skills\apple-design`). Pages read before writing: `SKILL.md`,
`references/cross-platform.md`, `references/code-audit.md`, and from `references/hig/`:
`liquid-glass.md`, `materials.md`, `typography.md`, `color.md`, `accessibility.md`, `layout.md`,
`tab-bars.md`, `motion.md`, `dark-mode.md`, `settings.md`, `branding.md`, `design-principles.md`
(headings), `lists-and-tables.md` (headings).

Lede is an Android app (Kotlin, Jetpack Compose, Material 3). Per the skill, an Android app gets
Apple's principles and foundations (accessibility, color, typography, layout, writing, materials),
translated to Compose; Apple's platform conventions are advice, not rules. Android names are used
throughout: TalkBack for VoiceOver, `sp` for Dynamic Type, `NavigationBar` and `NavigationRail` for
tab bar and sidebar, `ModalBottomSheet` for sheets.

What was checked: the code (726 Kotlin files, counted below) and phone screenshots taken in this
session (Feeds, Settings, the notification shade, the widget picker), in the default look
after the owner's reset and in the owner's AMOLED Classic look. Not checked on a phone yet: font
scale 200 %, TalkBack order, tablet and foldable widths. Those are marked "unverified".

## Round 1 result and corrections (20 Dec, after reading the code more closely)

Round 1 (the floor) is done in code; it also showed that parts of this audit were too harsh:

- **Text floor (item 1): fixed.** Six places raised to 11 sp through the new `LedeText.Floor`. The seventh,
  `brief/share/Newspaper.kt`, is a share picture drawn as an image, not interface; left as it is.
- **Screen-reader labels (item 2): mostly a false alarm.** The shared buttons (`TonalCircleButton`,
  `RoundAction`, `LedeCardButton`, `FeedbackIconButton`) already require a label, and the 340 unlabelled
  icons sit beside a text label. One real gap found and fixed: the AI model page's menu button. A
  TalkBack pass on the phone is still owed.
- **Tap targets (item 16): mostly fine already.** Compose stretches a small tap area to 48 dp by itself,
  so the 28 to 38 dp controls are reachable. One real gap fixed: the 18 dp cross on a For You topic chip
  sat inside a chip that swallowed the stretch; the whole chip now removes the topic.
- **Text contrast (item 9): no faded text found.** Text uses the scheme's roles, which Material keeps at
  4.5:1; no text colour is dimmed below that in code. Still unverified per colour mood on the phone.
- **Design system (Phase 3): one already exists** (`brief/ui/LedeTokens.kt`, `Corner` in `Groups.kt`,
  `LedeMotion`, from 9 Dec) and is barely adopted (4 uses of the tokens). So the work is adoption, not a
  new file: `LedeText` and `LedeIcon` were added there, and the later rounds move screens onto it.
- **Skeletons (item 15):** a `brief/motion/Shimmer.kt` exists; round 2 checks where it is and isn't used.
- `tools/design_check.py` now fails on text under 11 sp or an unlabelled icon button, for the Phase 5 audit.

## Round 3 survey (21 Dec, code only, before the reader's mock-up)

The reader already has what items 14 and 20 asked for: a capped text width (`Content.kt`,
`widthIn(max = textContentWidth)`), a progress bar under the top bar with the time left
(`ReadingTopBar.kt`), toolbars that hide while reading, and its own text settings. So round 3 is about
type, spacing and the header on the real screen, judged from phone screenshots, not about adding those.

## Summary

Rating: **Needs work** (two Critical findings, several High).

Lede's thesis is clear and good: *a calm reader that turns a flood of feeds into a front page you
can finish.* Its strongest moments are editorial: serif folder names, the Front page, the Classic
look's ink rule. What dilutes it is quantity, not taste. The code shows 32 corner radii, 28 text
sizes, 526 hard-coded colours and 33 animation durations. Three looks, glass, colour moods and
held-down hidden options all draw from no shared system. Each screen was polished on its own, so
the app reads as many good screens rather than one product.

## Critical

1. **Text below the legible floor.** Seven places set 9 to 10.5 sp: `brief/share/Newspaper.kt:609`
   (9 sp), `brief/looks/LookStage.kt:182` (9.5 sp), `ui/component/FeedIcon.kt:115` (10 sp, the letter
   in a feed's fallback icon), `brief/feeds/FeedsLayouts.kt:402`, `brief/feeds/add/AddFeedsTopics.kt:257`,
   `brief/looks/EinkTour.kt:130` and `brief/looks/StyleBridge.kt:245`.
   - *Why:* `typography.md › Ensuring legibility`: minimum 11 pt on mobile, and avoid light weights
     at small sizes.
   - *Fix:* raise the floor to 11 sp through the type tokens (Caption = 12 sp, Micro = 11 sp). The
     fallback letter in FeedIcon becomes 11 sp Medium.
2. **Icon-only controls without a TalkBack label.** 340 `Icon(..., null)` / `contentDescription =
   null` calls. Most are decorative beside a text label, which is fine. Some are the only content
   of a button (round actions, the reader's top bar, Add feeds tiles). *Unverified which ones*
   until a TalkBack pass.
   - *Why:* `accessibility.md › Vision`: describe the interface for the screen reader; every
     icon-only control needs a label.
   - *Fix:* the shared buttons (`TonalCircleButton`, `RoundAction`, `LedeCardButton`,
     `FeedbackIconButton`) require a `label: String` and pass it as `contentDescription`. Decorative
     icons next to text keep `null`.

## Improvements

3. **High: glass in the content layer.** The Feeds top card (Lede art, and since 20 Dec Greeting
   and Plain too) draws glass on a content card (`FeedsBannerArt.kt`, `HomeHero.kt`,
   `FeedsBanner.kt`).
   - *Why:* `liquid-glass.md › Where the material belongs`: "Don't use Liquid Glass in the
     content layer."
   - *Fix:* glass only on the floating layer: the bottom bar, the top bar once content scrolls
     under it, the reader's floating actions, and sheets. The top card becomes a solid "raised"
     surface. Its tap sheen stays as motion, not material. This reverses part of my own 20 Dec work.
4. **High: no scroll edge effect; solid bars.** Bars paint an opaque colour over the list instead
   of letting content pass beneath. *Fix:* on Android 12+, a `RenderEffect` blur over a bottom fade
   (or the existing `GlassLookPager` path), tinted at 72 % of surface. Below 12, or with the
   system's reduce-transparency equivalent, an opaque surface. `liquid-glass.md › Review
   checklist` items 5 and 6.
5. **High: 526 hard-coded colours.** The same orange means unread count, brand rule, warning and
   accent. *Why:* `color.md › Best practices`: "Avoid using the same color to mean different
   things." *Fix:* semantic colour tokens (below). Brand orange is kept for unread and the one
   primary action; brand violet for brand moments only (icon, opening, Front page masthead).
6. **High: no type scale.** 28 sizes, 125 `FontWeight.Bold`, 61 `.uppercase()`. *Why:*
   `typography.md › Conveying hierarchy`: weight, size and colour carry hierarchy; few typefaces.
   *Fix:* one editorial scale (below). Serif only for content (headlines, folder names, the reader).
   UI is sans in Regular, Medium and Semibold. Bold only for the reader's display title. Section
   labels go to sentence case.
7. **High: 32 corner radii.** *Fix:* per look, a 4-step scale (control, card, sheet, pill),
   referenced everywhere through `LedeShape.*`; `ledeButtonShape()` becomes one of them.
8. **High: in-app appearance controls in three places** (Settings → Dark theme, AMOLED, the
   reader's ⋮ Day / Night). *Why:* `dark-mode.md › Best practices`: avoid an app-specific
   appearance setting. *Android judgement:* readers commonly offer one, and the owner uses AMOLED,
   so keep it, but default to "Follow phone" and show the choice in one place (Color & style). The
   reader's Day / Night stays as a shortcut to the same setting.
9. **High: contrast drift across colour moods and AMOLED** (unverified; follows from the fixed colours). *Fix:* every
   text token is checked at 4.5:1 (body) or 3:1 (18 sp+) against its surface in light, dark and
   AMOLED. The proposed tokens below are computed. Colour moods tint surfaces only, never text
   tokens below the floor.
10. **High: settings sprawl.** 35 settings pages (counted by `*Page.kt`), plus options revealed by holding.
    *Why:* `settings.md › Best practices`: minimize settings; respect system settings. *Fix* (no
    feature removed): each page opens with its 3 to 5 most used rows; the rest sit under one
    "More" disclosure per page. The 20 Dec clean-up already removed the duplicates.
11. **Medium: Starred / Unread / All behave as filters, not destinations.** *Why:*
    `tab-bars.md › Best practices`: "a tab bar to support navigation, not to provide actions."
    *Fix (proposal, owner's call):* keep the floating bar, but make it hold destinations (Feeds,
    Front page, Discover, Search) and move Starred / Unread / All to a segmented control under the
    page title. Navigation changes need the owner's approval, so this is only proposed.
12. **Medium: motion budget.** 33 durations, 77 springs, a multi-second opening animation. *Why:*
    `motion.md › Best practices`: brief, precise, cancellable, rare on frequent interactions.
    *Fix:* motion tokens (below). The opening skips on tap and plays once per update by default.
    Frequent actions (tab switch, mark read) use the short duration only.
13. **Medium: brand repeats.** Wordmark in the top bar, art in the top card, opening animation.
    *Why:* `branding.md › Best practices`: branding defers to content; resist repeating the logo.
    *Fix:* the wordmark stays small in the top bar. The top card leads with the reader's own
    numbers and folder, and its art is quieter.
14. **Medium: reader width on wide screens.** *Why:* `layout.md › Visual hierarchy / Adaptability`.
    *Fix:* body measure capped at about 68 characters (`widthIn(max = 640.dp)`) and centred on
    tablets, foldables and landscape. Images may run wider, up to 840 dp. *Unverified on a tablet.*
15. **Medium: loading states.** Lists show a bare spinner or a moving line. *Fix:* skeleton rows in
    the shape of the real row (feed list, article list, Add feeds results), with a 1 s shimmer that
    is off when motion is reduced.
16. **Medium: tap targets under 48 dp.** For example the 28 dp sort and expand control in
    `FeedsPage.kt`, and 36 dp tiles and buttons in `AddFeedsDiscover.kt` and `UpdateCard.kt`.
    *Why:* the skill's cross-platform note: 48 dp on Material. *Fix:* keep the glyph size and pad
    the hit area with `minimumInteractiveComponentSize()`.
17. **Medium: unread shown by colour alone in places** (orange count pills). *Why:*
    `accessibility.md › Vision`: convey information with more than colour. *Fix:* unread rows use
    weight plus a dot. Counts are neutral, with the accent kept for the folder total only.
18. **Medium: empty and error states are terse.** *Fix:* each says what happened and the next step,
    with one button (for example "Nothing new. Pull to refresh, or add feeds"), per the skill's
    Lens 5.
19. **Low: mixed capitalization and spelling.** "LOOK & FEEL" in capitals beside sentence-case
    rows; "Color & style" beside "Colour tint". *Fix:* sentence case everywhere and one spelling.
    The owner's copy uses "colour", but the page title comes from Read You's string; I suggest
    "Colour & style".
20. **Low: no reading progress in the reader.** *Fix:* a 2 dp accent line under the floating top
    bar while reading. It is hidden when the bar is hidden, and announced as a percentage to
    TalkBack.

## Craft notes

- **Point of view:** keep it. Lede's is *the front page*: ink, rule, serif. The risk the skill names
  is the template "warm cream, high-contrast serif, terracotta accent". Lede is near it by default.
  It stays clear by having no cream (true paper white and true black), keeping the orange for
  unread only, and spending its one signature element on the ink rule (below).
- **Remove one accessory:** the top card's decorative art in Classic. The numbers and the folder
  sentence already carry it.

## What works (keep)

- The three looks as a concept: Classic (editorial), Expressive (Material Expressive), E-ink
  (paper). E-ink is a genuine accessibility and device win.
- Serif folder names and headlines, and the Classic ink rule.
- One-handed reach: bottom bar, pull gestures, swipe actions.
- Haptics with per-kind switches, and reduced motion respected in E-ink.

---

# Phase 2: Lede's identity: "The edition"

One sentence: **Lede looks like a well-set newspaper page lit from behind: ink on paper, one rule, one
accent, and glass only where your hand is.**

- **Content layer** (paper): stories, folders and the reader. Serif headlines, generous measure and
  hairline rules, with no glass and no shadows.
- **Functional layer** (glass): the floating bottom bar, the top bar once you scroll, the reader's
  action capsule, sheets and menus. Regular glass over text; clear glass only over photos in the
  reader's image viewer.
- **Signature:** *the ink rule*, a hairline with a short accent bar beneath it. It sits under the
  page title and marks the selected tab. It's the one place brand colour lives outside the unread
  state.
- **Not iOS:** Material components and Android back, sheets and system bars stay. Apple's
  principles shape restraint, hierarchy and materials. Nothing copies iOS controls.

# Phase 3: design system (tokens)

Lives in the existing `brief/ui/LedeTokens.kt` (plus `Corner` and `LedeMotion`). Every screen reads it, and
the three looks differ only by the values marked "per look".

**Colour** (roles; contrast computed against `bg` / `surface`):

| Role | Light | Dark / AMOLED | Use | Contrast L / D |
| --- | --- | --- | --- | --- |
| bg | #FBFBFA | #000000 | page | n/a |
| surface | #FFFFFF | #121214 | raised card, sheet base | n/a |
| ink | #151515 | #F2F2F0 | headlines, body | 17.6 / 18.7 |
| ink2 | #5C5C5A | #A8A8A4 | metadata, secondary | 6.5 / 8.8 |
| ink3 | #6F6F6B | #8C8C88 | tertiary, timestamps | 4.9 / 6.2 |
| rule | #E4E3DF | #2A2A2C | hairlines | n/a (non-text) |
| accent | #C2410C | #FF8A4C | unread, the one primary action, signature rule | 5.0 / 9.0 |
| brand | #5B3FD0 | #A996FF | icon, opening, masthead moments only | 6.6 / 8.5 |

Colour moods and the "Lede" colour keep working. They tint `bg` and `surface` only, and every text
token is re-checked at 4.5:1 when a mood is chosen.

**Type** (sp; serif = the existing serif family, sans = Google Sans Flex):

| Token | Size / line | Face, weight | Use |
| --- | --- | --- | --- |
| display | 34 / 40 | serif 600 | page titles (Feeds, Front page) |
| title | 26 / 32 | serif 600 | reader headline |
| headline | 18 / 24 | serif 500 | story headline in lists |
| body | 17 / 27 | serif 400 | reader body (user can change) |
| ui | 16 / 22 | sans 400 | rows, buttons |
| label | 14 / 20 | sans 500 | buttons, section labels (sentence case) |
| meta | 13 / 18 | sans 400, ink2 | source, time |
| caption | 12 / 16 | sans 500 | counts, chips |
| micro | 11 / 14 | sans 500 | floor; badges only |

**Spacing:** 4, 8, 12, 16, 24, 32 dp. Page margin 16 dp on phones, 24 dp at 600 dp and wider.

**Radii** (per look): control, card, sheet, pill. Classic 6 / 10 / 16 / 999; Expressive 12 / 20 /
28 / 999; E-ink 0 / 2 / 2 / 2.

**Elevation:** 0 (paper), 1 (raised: surface plus a hairline, no shadow in dark mode), glass
(functional layer only).

**Icons:** 20 dp in rows, 24 dp in bars, 48 dp hit area. Outlined at rest, filled when selected.

**Motion:** quick 150 ms (press, toggle), standard 250 ms (tab, sheet), emphasized 400 ms (page,
shared element). Spring standard (damping 0.9, medium stiffness); bouncy (damping 0.7) for
Expressive only; E-ink is still. Every animation reads the reduce-motion setting.

## Additions agreed in a side chat (docs/DESIGN-ADDITIONS.md, added to the plan 21 Dec)

Nothing existing is replaced; these sit beside the bar styles, Glass switches and top card looks Lede has.

- **"Numbers" top card look** (round 2 follow-up, built 21 Dec): the count in serif and the busiest folder,
  no artwork; a fourth choice in Settings, Feeds page, Top card. Plain, Greeting and Lede art are unchanged.
- **"Places" bottom bar option** (its own round after the reader, mock-up of each destination first, needs
  the owner's approval): Feeds, Front page, Discover and Search in the bar; Starred, Unread and All in a
  small switch under the top bar. Off by default. This replaces audit item 11's proposal.
- **Only if the owner asks:** a short orange mark under the chosen tab, as a choice in "Line along the top".
- Not to do: replace the existing bar, remove the ink and orange line, or remove the top card's art.

## Round 2 follow-up (owner, 21 Dec)

- "Count pills" switch (Settings, Feeds page): the pills behind the counts, as before; off by default.
- The "Feeds" label, the day headers and the source's name are back in colour; in ink they blended in.
- The day header stays pinned while scrolling by default (the existing setting, now on unless switched off).

# Phase 4: order of work (one build and phone check per round)

1. Tokens file plus the accessibility floor (text sizes, labels, 48 dp targets, contrast). Little
   visible change.
2. Home feed: type, rows, unread treatment, skeletons, top card without glass, glass bottom bar
   with scroll edge.
3. Article reader: measure, header, image treatment, progress line, floating action capsule.
4. Add feeds and discovery (Reddit, Telegram, YouTube, places and languages), search,
   subscriptions.
5. Settings, sheets and dialogs: sentence case, progressive disclosure, one spelling.
6. Wide screens: rail, two panes, reader measure on tablets and foldables.
7. The "Places" bottom bar option (see the additions above), if the owner approves its mock-up.
8. Phase 5: run the skill again on the result, then fix what it finds.

Each round keeps all functionality, adds no dependencies and changes no data or navigation
structure. Item 11 (bar destinations) waits for the owner's word.

## Status (21 Dec, evening)

| Round | State |
| --- | --- |
| 1 Tokens and accessibility floor | Done. Leftovers done 21 Dec: switch labels, target scan, contrast in all ten looks Light and Dark (unread pill and Lede date heading fixed). TalkBack by ear still to do. |
| 2 Home feed | Done, with follow-ups. |
| 3 Article reader | Built and seen in all three looks (picture first, kicker, Classic picture below the bar by default, no top caption). |
| 4 Add feeds | Kept today's page; More topics tiles soft tints, AMOLED outlines. Seen. |
| 5 Settings, sheets | Drop-down for short choices, sheet for long lists. Seen. |
| 6 Wide screens | Bars per pane, tap-only story, resizable split, folder icons in the strip. Emulator; drag still to try. |
| 7 Places bar | Owner: leave as it is. |
| 8 Review again | Started 21 Dec afternoon: compared against Smart RSS and Folo; article bar (Arrows / Smart RSS / Sideways) and the up/down change built; tablet divider and sidebar checked. Written review still to do. |

Details: docs/OWNER-NOTES-21DEC.md, "21 Dec daytime".
