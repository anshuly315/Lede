"""Lede (owner, 23 Dec: "new images for the explore topics", pick A "lit scenes"): turns the drawn covers in
tools/covers/lit/*.svg into the app's pictures (372x456 WebP, no name and no dark foot: the app draws those).

Each cover is drawn on a 124 x 152 canvas, the card's own size in dp, with its subject in the upper
two thirds because the app lays a dark foot and the topic's name over the rest. The blur and grain
filters every cover shares live in lit/_defs.svg and are put in where a cover says <!--shared-->.

    python tools/covers/export_lit.py app/src/main/res/drawable-nodpi [sheet.png]

Needs Chrome (set CHROME to its path if it is elsewhere) and Pillow. They are drawn for Lede, not
photos, so nothing is owed to anyone.
"""
import glob, io, os, subprocess, sys, tempfile
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
CHROME = os.environ.get('CHROME', r'C:\Program Files\Google\Chrome\Application\chrome.exe')
W, H = 372, 456


def render(svg, defs, tmp):
    svg = svg.replace('<!--shared-->', defs).replace('<svg viewBox', '<svg width="%d" height="%d" viewBox' % (W, H), 1)
    page = os.path.join(tmp, 'c.html'); shot = os.path.join(tmp, 'c.png')
    io.open(page, 'w', encoding='utf-8').write('<body style="margin:0;background:#000;overflow:hidden">' + svg + '</body>')
    # Chrome will not open a window narrower than about 500 px, so take a wider one and cut the cover out.
    subprocess.run([CHROME, '--headless=new', '--disable-gpu', '--hide-scrollbars', '--window-size=640,%d' % H,
                    '--force-device-scale-factor=1', '--screenshot=' + shot, 'file:///' + page.replace('\\', '/')],
                   check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    return Image.open(shot).convert('RGB').crop((0, 0, W, H))


def main():
    out = sys.argv[1]
    defs = io.open(os.path.join(HERE, 'lit', '_defs.svg'), encoding='utf-8').read()
    done = []
    with tempfile.TemporaryDirectory() as tmp:
        for path in sorted(glob.glob(os.path.join(HERE, 'lit', '*.svg'))):
            name = os.path.splitext(os.path.basename(path))[0]
            if name.startswith('_'):
                continue
            im = render(io.open(path, encoding='utf-8').read(), defs, tmp)
            im.save(os.path.join(out, 'topic_%s.webp' % name), 'WEBP', quality=90, method=6)
            done.append((name, im))
    print('%d covers written to %s' % (len(done), out))
    if len(sys.argv) > 2:  # a sheet of them all, to look over
        cols = 7; rows = (len(done) + cols - 1) // cols; tw, th = 186, 228
        sheet = Image.new('RGB', (cols * (tw + 8) + 8, rows * (th + 8) + 8), (20, 22, 28))
        for k, (_, im) in enumerate(done):
            sheet.paste(im.resize((tw, th), Image.LANCZOS), (8 + (k % cols) * (tw + 8), 8 + (k // cols) * (th + 8)))
        sheet.save(sys.argv[2])


main()
