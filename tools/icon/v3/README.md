# Lede launcher icon v3 (Dec 2026)

Picked by Anshul on 19 Dec 2026: a cream front page tilted 7° with an orange first line (the
"lede") carrying three AI sparkles (big gold, two small white), a fan of two blue pages behind it
(the middle one with text lines), and orange + white feed waves. Blue tile by day, violet tile at
night (dark mode, and always in Nightly).

Files here are the source art (108dp adaptive canvas, safe zone = 66dp circle):

- `fg_day.svg`, `fg_night.svg`: foreground layers (night tints the back pages violet).
- `bg_day.svg`, `bg_night.svg`: background tiles (the XMLs in res/drawable are hand-written to match).
- `mono.svg`: themed (monochrome) icon, white glyph on transparent: front page plus the two back pages, solid with gaps (Anshul's pick, variant "solid" in `mono_variants.js`).
- `svg2vd.py`: turns `fg_*.svg` into `res/drawable/ic_launcher_foreground(_dark).xml`:
  `python3 tools/icon/v3/svg2vd.py tools/icon/v3/fg_day.svg app/src/main/res/drawable/ic_launcher_foreground.xml`
- `render_png.js`: renders an SVG to a transparent PNG with Playwright's Chromium:
  `node tools/icon/v3/render_png.js <svg> <px> <out.png>`. Used for `ic_launcher_monochrome.png`
  (108/162/216/324/432 px for mdpi..xxxhdpi), the widget tile `ic_launcher_pure.png`, and the
  512 px Play Store icon.
- `mockup_sheet.js`: the generator of the comparison sheets the design was picked from.

The old v2 "soft sparkles" art and `tools/icon/make_launcher_icons.py` are kept for reference;
that script would overwrite the v3 monochrome and widget PNGs, so don't run it.

Also from this art:

- `hero.svg` → `res/drawable-nodpi/lede_hero_art.webp` (512 px, rendered with `render_png.js`,
  saved as WebP): the icon on its blue tile with a few gold stars. Used by the Expressive Help &
  info header, the Licences page and the Night edition startup look.
- `res/drawable-anydpi/ic_notification.xml` is hand-drawn on the 24dp grid: tilted page, first
  line, two waves (no sparkles or back pages, too small there).
