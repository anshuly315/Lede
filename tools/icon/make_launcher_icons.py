"""Makes Lede's launcher icons from the glass icon art ("soft sparkles, soft stars", Dec 2026).

Run from the repo root: python3 tools/icon/make_launcher_icons.py
Needs cairosvg and Pillow. Sources (512 Play Store art, a glass badge on a pale backdrop):
ic_lede_glass_light.svg (Lede), ic_lede_glass_dark.svg (Lede Nightly) and
ic_lede_glass_round_minimal.svg (Lede's round icon).

On a launcher the badge is fitted to the icon: it fills the adaptive icon's 72dp visible area
(768-unit, 108dp canvas) and the launcher's mask takes the place of the badge's own rim, so no
pale ring shows around the icon. The badge's glass and sheen become the background layer (its
outer colour runs on to the canvas edge for parallax), and everything on the glass (pages, RSS,
ribbon, stars) is the foreground. The widget tile (ic_launcher_pure) is the fitted badge too.
The 512 Play Store icon is not made here: it is Anshul's "full sparkle" PNG
(playstore_full_sparkle_512.png), copied as is to app/src/main and app/src/googlePlay. The themed icon uses
the same fitting, made from the high-contrast ic_lede_glass_monochrome.svg (drawable-*/ic_launcher_monochrome.png).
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


def parse(svg):
    defs = re.search(r"<defs>.*?</defs>", svg, re.S).group(0)
    body = svg.split("</defs>", 1)[1].split("Crisp Glass Rim")[0]
    inner = body.split('<g clip-path="url(#badgeClip)">', 1)[1]
    inner = inner[: inner.rindex("</g>")]  # the badge group's own end
    lines = [s for s in inner.splitlines() if s.strip()]
    badge = next(s for s in lines if 'fill="url(#glassGrad)"' in s)
    sheen = next(s for s in lines if 'fill="url(#diagSheen)"' in s)
    content = [s for s in lines if s not in (badge, sheen)]
    if "<circle" in badge:  # round art: badge is a circle
        cx, cy, r = (float(re.search(f'{k}="([\\d.]+)"', badge)[1]) for k in ("cx", "cy", "r"))
        box = (cx - r, cy - r, 2 * r)
    else:
        x, y, w = (float(re.search(f' {k}="([\\d.]+)"', badge)[1]) for k in ("x", "y", "width"))
        box = (x, y, w)
    stops = re.search(r'id="glassGrad".*?</radialGradient>', defs, re.S).group(0)
    outer = re.findall(r'stop-color="(#[0-9A-Fa-f]{6})"', stops)[-1]
    return defs, box, sheen, content, outer


def layers(svg):
    defs, (bx, by, bw), sheen, content, outer = parse(svg)
    k = 512 / bw
    t = f"translate({128 - bx * k:.3f} {128 - by * k:.3f}) scale({k:.5f})"
    head = '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 768 768">' + defs
    back = (head + f'<rect width="768" height="768" fill="{outer}"/>' + f'<g transform="{t}">'
            + f'<rect x="{bx}" y="{by}" width="{bw}" height="{bw}" fill="url(#glassGrad)"/>' + sheen + "</g></svg>")
    front = head + f'<g transform="{t}">' + "\n".join(content) + "</g></svg>"
    return back, front


def png(svg, size):
    data = cairosvg.svg2png(bytestring=svg.encode(), output_width=size, output_height=size)
    return Image.open(io.BytesIO(data)).convert("RGBA")


def tile(back, front, size):
    """The fitted badge as a rounded tile with a small margin (the widget's icon)."""
    margin = round(size * 13 / 432)
    inner = size - 2 * margin
    big = round(inner * 1.5)  # render the 108dp canvas, keep its 72dp middle
    art = png(back, big)
    art.alpha_composite(png(front, big))
    c = (big - inner) // 2
    art = art.crop((c, c, c + inner, c + inner))
    mask = Image.new("L", (inner * 4, inner * 4), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, inner * 4 - 1, inner * 4 - 1), radius=inner * 4 * 0.23, fill=255)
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
            tile(back, front, size).save(os.path.join(folder, "ic_launcher_pure.png"), optimize=True)
# The themed icon: the high-contrast monochrome art (ink lines on paper), fitted like the launcher
# icon. The system tints by alpha, so the dark ink (outlines, text, RSS, ribbon, stars) becomes the
# glyph and the white paper is left clear; its pale grey leaves keep a faint tone.
mono = open(os.path.join(HERE, "ic_lede_glass_monochrome.svg")).read()
mono_lines = [s for s in mono.split("\n")[1:] if s.strip() and "</svg>" not in s]
frame = ('<rect x="0" y="0" width="512"', '<rect x="64" y="64"', '<rect x="75" y="75"')  # backdrop and frame
mono_body = "\n".join(s for s in mono_lines if not s.strip().startswith(frame))
k = 512 / 384
mono_svg = ('<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 768 768"><rect width="768" height="768" fill="#FFFFFF"/>'
            f'<g transform="translate({128 - 64 * k:.3f} {128 - 64 * k:.3f}) scale({k:.5f})">{mono_body}</g></svg>')
for density, k in DENSITIES.items():
    size = round(108 * k)
    ink = png(mono_svg, size).convert("L")
    alpha = ink.point(lambda v: max(0, min(255, (235 - v) * 255 // 200)))
    glyph = Image.new("RGBA", (size, size), (255, 255, 255, 0))
    glyph.putalpha(alpha)
    glyph.save(os.path.join("app/src/main/res", f"drawable-{density}", "ic_launcher_monochrome.png"), optimize=True)
print("done")
