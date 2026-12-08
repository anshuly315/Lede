"""Makes the widget's Lede tile (ic_launcher_pure) and the themed icon (ic_launcher_monochrome).

Run from the repo root: python3 tools/icon/make_launcher_icons.py
Needs cairosvg and Pillow.

The launcher icon itself is Anshul's ready-made adaptive icon, as vectors (Dec 2026, "soft
sparkles, soft stars" v2): drawable/ic_launcher_background(_dark).xml, ic_launcher_foreground.xml, wired up in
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
# The themed icon: the soft sparkles v2 monochrome art's solid pages and stars (Anshul's pick), at
# the same size and place as the vector foreground (the 512 art at 0.165 from 11.76 in the 108dp
# canvas). The system tints by alpha: the light pages become the glyph, their dark outlines gaps.
mono = open(os.path.join(HERE, "ic_lede_glass_monochrome.svg")).read()
defs = re.search(r"<defs>.*?</defs>", mono, re.S).group(0)
inner = mono.split('<g clip-path="url(#badgeClip)">', 1)[1].split("Crisp Glass Rim")[0]
inner = inner[: inner.rindex("</g>")]
inner = "\n".join(s for s in inner.splitlines() if 'url(#glassGrad)' not in s and 'url(#diagSheen)' not in s)
mono_svg = ('<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 108 108">' + defs +
            '<rect width="108" height="108" fill="#000000"/><g transform="translate(11.76 11.76) scale(0.165)">' + inner + "</g></svg>")
for density, k in DENSITIES.items():
    size = round(108 * k)
    data = cairosvg.svg2png(bytestring=mono_svg.encode(), output_width=size, output_height=size)
    lum = Image.open(io.BytesIO(data)).convert("L")
    alpha = lum.point(lambda v: max(0, min(255, (v - 40) * 255 // 175)))
    glyph = Image.new("RGBA", (size, size), (255, 255, 255, 0))
    glyph.putalpha(alpha)
    glyph.save(os.path.join("app/src/main/res", f"drawable-{density}", "ic_launcher_monochrome.png"), optimize=True)
print("done")
