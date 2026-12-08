"""Makes Lede's launcher icons from the glass icon art ("bright stars", Dec 2026), used as sent.

Run from the repo root: python3 tools/icon/make_launcher_icons.py
Needs cairosvg and Pillow. Sources (512 full-bleed art): ic_lede_glass_light.svg (Lede),
ic_lede_glass_dark.svg (Lede Nightly) and ic_lede_glass_round_minimal.svg (Lede's round icon).
The 512 art fills the adaptive icon's 72dp visible area (a 768-unit, 108dp canvas, art at +128);
only the backdrop is stretched to the canvas edge, so the launcher's mask and parallax never show a
seam. Writes ic_launcher_background_art / ic_launcher_foreground (and the _round_ pair), the
widget's ic_launcher_pure tile and the 512 Play Store icon. The themed icon
(drawable/ic_launcher_monochrome.xml) is edited by hand to match.
"""
import io
import os
import re

import cairosvg
from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
DENSITIES = {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}
# (source svg, res folder, drawable name prefix)
SETS = [
    ("ic_lede_glass_light.svg", "app/src/main/res", "ic_launcher"),
    ("ic_lede_glass_round_minimal.svg", "app/src/main/res", "ic_launcher_round"),
    ("ic_lede_glass_dark.svg", "app/src/nightly/res", "ic_launcher"),
]


def layers(svg):
    defs = re.search(r"<defs>.*?</defs>", svg, re.S).group(0)
    lines = [s.strip() for s in svg.split("</defs>", 1)[1].rsplit("</svg>", 1)[0].splitlines() if s.strip()]
    back = [s for s in lines if s.startswith('<rect x="0"') and 'width="512" height="512"' in s]
    front = [s for s in lines if s not in back]
    head = '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 768 768">' + defs
    return (head + '<g transform="scale(1.5)">' + "".join(back) + "</g></svg>",
            head + '<g transform="translate(128 128)">' + "\n".join(front) + "</g></svg>")


def png(svg, size):
    data = cairosvg.svg2png(bytestring=svg.encode(), output_width=size, output_height=size)
    return Image.open(io.BytesIO(data)).convert("RGBA")


def tile(svg, size):
    """The whole icon as a rounded tile with a small margin (the widget's icon)."""
    margin = round(size * 13 / 432)
    inner = size - 2 * margin
    art = png(svg, inner)
    mask = Image.new("L", (inner * 4, inner * 4), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, inner * 4 - 1, inner * 4 - 1), radius=inner * 4 * 0.1875, fill=255)
    art.putalpha(mask.resize((inner, inner), Image.LANCZOS))
    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    out.paste(art, (margin, margin), art)
    return out


for src, res, name in SETS:
    svg = open(os.path.join(HERE, src)).read()
    back, front = layers(svg)
    for density, k in DENSITIES.items():
        size = round(108 * k)
        folder = os.path.join(res, f"drawable-{density}")
        png(back, size).save(os.path.join(folder, f"{name}_background_art.png"), optimize=True)
        png(front, size).save(os.path.join(folder, f"{name}_foreground.png"), optimize=True)
        if src == "ic_lede_glass_light.svg":
            tile(svg, size).save(os.path.join(folder, "ic_launcher_pure.png"), optimize=True)
    if src == "ic_lede_glass_light.svg":
        store = png(svg, 512).convert("RGB")  # Play wants a full square with no transparency
        for path in ("app/src/main/ic_launcher-playstore.png", "app/src/googlePlay/ic_launcher-playstore.png"):
            store.save(path, optimize=True)
print("done")
