# Design review, round 8 (21 Dec 2026, build r66)

Seen on the tablet emulator (2560×1600, also set to phone size 1080×2400, light and dark). Pictures load after
restarting the emulator with its own DNS servers. Screens: scratchpad `r8b/`. Guidelines quoted from Apple's HIG pages.
Opening stories here marked a few read: "Young Conservatives See a 'Betrayal' by Trump" and the stories opened with ↓.

## Summary

Reading is now the strongest part of Lede. The two panes, serif text, quiet bar and the half-second ↑ ↓ change all work
well together. The weak spots are on the tablet's wide screens: holes in the card grid, a Feeds page that leaves half
the screen empty and cuts names short, and one selected row whose subtitle fails the contrast floor.

## Critical

1. **Holes in the tablet card grid** (seen on Unread, two columns). A tall video card ("Who saved 'The Gilded Age'?")
   sits beside a short text card, and the short side is left blank for about a third of the screen. Cards line up in
   rows, so every tall card leaves a gap. *Fix:* let each column run on by itself (a staggered grid), or keep a tall
   card's picture no taller than its neighbour's text card.
2. **Selected Settings row fails contrast** (tablet, Settings beside its page). The grey subtitle "Design, colours,
   lists, reading" on the blue selection measures **2.45:1**; the title is 4.51:1. HIG `accessibility.md`: text up to
   17 pt needs "4.5:1". *Fix:* on the selected row, use the selection's own on-colour for the title, subtitle and icon.

## Improvements

3. **Tablet Feeds page.** The feed list is a narrow column in the middle and Watch & listen sits far right, cut to
   "You…" and "Pod…" while the VIDEO / AUDIO badges repeat what the icons already say. HIG `typography.md`: "Avoid
   truncating text in scrollable regions." *Fix:* hide the badge when the name doesn't fit, or give that column more width.
4. **The ↑ ↓ pair touches the right edge** of the screen (phone and tablet). The read/star/AI/full-text circles start
   with a margin on the left; the pair has none on the right. *Fix:* the same margin on both sides.
5. **Text slides under the status bar** after the top bar hides on scrolling. The blue reading-progress line cuts through
   a line of text and the clock and battery sit on top of words. HIG `layout.md`: respect the safe area, the region "that
   isn't covered … by … the status bar". *Fix:* a short fade from the page colour under the status bar.
6. **Text pictures still cropped** (Unread, tablet). The Political Wire card shows "…ck for EEOC" and "…mber 21, 2026".
   Pictures that are mostly lettering need to be fitted whole, not cropped to fill.
7. **The ○ button has no word in the Arrows bar.** In Smart RSS it says "Read"; in Arrows a plain ring could mean
   anything. HIG `toolbars.md`: "Make sure the meaning of each control is clear." *Fix:* keep the ring but say "Mark as
   read" / "Mark as unread" in a brief tip on first use, and make sure the screen-reader label says it.

## Craft

- On opening the app, the refresh spinner floats over the big "Unread" heading for most of a minute. Under the top bar
  would be quieter.
- The circles behind the bar buttons are 8 % of the text colour: right for decoration, and they don't carry meaning.
- In the list beside an article, read stories fade to grey and the open story is boxed. Clear without colour.

## What works

- Two panes: the list keeps its place, the story gets a comfortable line length, the divider remembers its spot.
- Article type: serif title and body, red kicker, a thin rule and byline. Calm and newspaper-like at both sizes.
- ↑ ↓ change: old story gone at once, the new one rises in about half a second; ↑ greys at the top of the list.
- Smart RSS bar at phone size: five evenly spaced circles with words, nothing cut off.
- Dark mode: lists, feed icons and the Unread card stay readable; the moon replaces the sun.
- "Up next" at the end of a story, and "1 similar story" under a row, are small and useful.
