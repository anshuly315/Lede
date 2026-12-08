"""Lede: turns the drawn Explore covers into the app's pictures (372x456 WebP, no name and no dark foot:
the app draws those itself)."""
import re, sys, asyncio, io
import os; sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from art import W, T, S, SP, M, F
from art2 import H, TR, MO, G, MU, BK, SPC, AI
from playwright.async_api import async_playwright
from PIL import Image

COVERS = {'world': W, 'tech': T, 'science': S, 'sport': SP, 'movies': M, 'food': F, 'health': H, 'travel': TR,
          'money': MO, 'gaming': G, 'music': MU, 'books': BK, 'space': SPC, 'ai': AI}
OUT = sys.argv[1]

def bare(svg):
    svg = re.sub(r'<text [^>]*>[^<]*</text></svg>$', '</svg>', svg)
    svg = re.sub(r'<rect width="124" height="152" fill="url\(#f[^)]*\)"/></svg>$', '</svg>', svg)
    svg = svg.replace('width="248" height="304" style="border-radius:24px"', 'width="372" height="456"')
    assert '<text' not in svg and 'url(#f' not in svg.split('</defs>')[1], 'cover not stripped'
    return svg

async def main():
    async with async_playwright() as p:
        b = await p.chromium.launch()
        page = await b.new_page(viewport={'width': 372, 'height': 456})
        for name, svg in COVERS.items():
            await page.set_content(f'<body style="margin:0">{bare(svg)}</body>')
            png = await page.screenshot(clip={'x': 0, 'y': 0, 'width': 372, 'height': 456})
            Image.open(io.BytesIO(png)).convert('RGB').save(f'{OUT}/topic_{name}.webp', 'WEBP', quality=88, method=6)
        await b.close()
asyncio.run(main())
