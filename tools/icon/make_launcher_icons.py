"""Makes the widget's Lede tile (drawable-*/ic_launcher_pure.png) from the glass icon art.

Run from the repo root: python3 tools/icon/make_launcher_icons.py
Needs cairosvg and Pillow.

The launcher icon itself is Anshul's ready-made adaptive icon, as vectors (Dec 2026, "soft
sparkles, soft stars" v2): drawable/ic_launcher_background(_dark).xml, ic_launcher_foreground.xml
and ic_launcher_monochrome.xml (high-contrast line art for themed icons), wired up in
mipmap-anydpi-v26 and mipmap-night-anydpi-v26 (dark background in dark mode). Nightly always uses
the dark background (app/src/nightly/res/mipmap-anydpi-v26). The 512 Play Store icon is Anshul's
"full sparkle" PNG (playstore_full_sparkle_512.png), copied as is to app/src/main and
app/src/googlePlay; lede_hero_art (Tips & Support, splash) is that picture cut to its badge.

The widget needs a bitmap, so this draws the glass badge of ic_lede_glass_light.svg filling a
rounded tile with a small margin.
"""
import io
import os
import re

import cairosvg
from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
DENSITIES = {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}

svg = open(os.path.join(HERE, "ic_lede_glass_light.svg")).read()
# Show only the badge (64..448 of the 512 art), so no pale backdrop rings the tile.
svg = re.sub(r'viewBox="[^"]*"', 'viewBox="70 70 372 372"', svg, count=1)

for density, k in DENSITIES.items():
    size = round(108 * k)
    margin = round(size * 13 / 432)
    inner = size - 2 * margin
    data = cairosvg.svg2png(bytestring=svg.encode(), output_width=inner, output_height=inner)
    art = Image.open(io.BytesIO(data)).convert("RGBA")
    mask = Image.new("L", (inner * 4, inner * 4), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, inner * 4 - 1, inner * 4 - 1), radius=inner * 4 * 0.23, fill=255)
    art.putalpha(mask.resize((inner, inner), Image.LANCZOS))
    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    out.paste(art, (margin, margin), art)
    out.save(os.path.join("app/src/main/res", f"drawable-{density}", "ic_launcher_pure.png"), optimize=True)
print("done")
