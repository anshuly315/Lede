"""Makes Lede's launcher icons from the glass icon art ("bright stars", Dec 2026).

Run from the repo root: python3 tools/icon/make_launcher_icons.py
Needs cairosvg and Pillow. Sources: ic_lede_glass_light.svg (Lede) and ic_lede_glass_dark.svg
(Lede Nightly), 512 full-bleed Play Store art. Writes, for each build:
  - ic_launcher_background_art.png: the backdrop, gradient glow and glass sheen (full bleed);
  - ic_launcher_foreground.png: pages, L, RSS mark and stars, 8% smaller and with the stars
    pulled in so they stay inside the adaptive icon's safe zone on round launchers;
and for Lede only ic_launcher_pure.png (the widget's rounded tile) and the 512 Play Store icon.
The themed icon (drawable/ic_launcher_monochrome.xml) uses the same SCALE and PULL by hand.
"""
import io
import os
import re

import cairosvg
from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
RES = {"main": "app/src/main/res", "nightly": "app/src/nightly/res"}
SRC = {"main": "ic_lede_glass_light.svg", "nightly": "ic_lede_glass_dark.svg"}
DENSITIES = {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}
SCALE = 0.92  # foreground art size
PULL = 0.85   # how far the stars sit from the centre, compared with the art


def split(svg):
    defs = re.search(r"<defs>.*?</defs>", svg, re.S).group(0)
    bg, mark, stars, after_sheen = [], [], [], False
    for line in svg.split("</defs>", 1)[1].rsplit("</svg>", 1)[0].splitlines():
        s = line.strip()
        if not s or s.startswith("<!--"):
            continue
        if 'width="512" height="512"' in s:
            bg.append(s)
        elif "M 0 0 L 512 0" in s:  # the sheen
            bg.append(s)
            after_sheen = True
        elif s.startswith('<rect x="10"'):  # the rim: the launcher's mask replaces it
            continue
        elif after_sheen:
            stars.append(s)
        else:
            mark.append(s)
    return defs, bg, mark, stars


def centre(el):
    m = re.search(r'cx="([\d.]+)" cy="([\d.]+)"', el)
    if m:
        return float(m[1]), float(m[2])
    nums = [float(n) for n in re.findall(r"[\d.]+", re.search(r'd="([^"]*)"', el)[1])]
    xs, ys = nums[0::2], nums[1::2]
    return (min(xs) + max(xs)) / 2, (min(ys) + max(ys)) / 2


def layers(svg):
    """The 512 art inside a 708-unit adaptive canvas (108dp), at +98 like before."""
    defs, bg, mark, stars = split(svg)
    pulled = []
    for el in stars:
        cx, cy = centre(el)
        pulled.append(
            f'<g transform="translate({(cx - 256) * (PULL - 1):.1f} {(cy - 256) * (PULL - 1):.1f})">{el}</g>'
        )
    head = '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 708 708">' + defs
    back = head + f'<g transform="scale({708 / 512})">' + "".join(bg) + "</g></svg>"
    off = 98 + 256 * (1 - SCALE)
    front = head + f'<g transform="translate({off} {off}) scale({SCALE})">' + "".join(mark + pulled) + "</g></svg>"
    return back, front


def png(svg, size):
    data = cairosvg.svg2png(bytestring=svg.encode(), output_width=size, output_height=size)
    return Image.open(io.BytesIO(data)).convert("RGBA")


def tile(svg, size):
    """The whole icon as a rounded tile with a small margin (the widget's icon)."""
    margin = round(size * 13 / 432)
    inner = size - 2 * margin
    art = png(svg, inner)
    mask = Image.new("L", (inner * 4, inner * 4), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, inner * 4 - 1, inner * 4 - 1), radius=inner * 4 * 0.22, fill=255)
    art.putalpha(mask.resize((inner, inner), Image.LANCZOS))
    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    out.paste(art, (margin, margin), art)
    return out


for build, res in RES.items():
    svg = open(os.path.join(HERE, SRC[build])).read()
    back, front = layers(svg)
    for density, k in DENSITIES.items():
        size = round(108 * k)
        folder = os.path.join(res, f"drawable-{density}")
        png(back, size).save(os.path.join(folder, "ic_launcher_background_art.png"), optimize=True)
        png(front, size).save(os.path.join(folder, "ic_launcher_foreground.png"), optimize=True)
        if build == "main":
            tile(svg, size).save(os.path.join(folder, "ic_launcher_pure.png"), optimize=True)
    if build == "main":
        store = png(svg, 512).convert("RGB")  # Play wants a full square with no transparency
        for path in ("app/src/main/ic_launcher-playstore.png", "app/src/googlePlay/ic_launcher-playstore.png"):
            store.save(path, optimize=True)
print("done")
