# Lede (8 Dec 23:28): today's icon, tuned (contrast, more and bigger stars), and eight more Explore covers.
import base64
from art import tile, W, T, S, SP, M, F

def star(cx, cy, r, fill, glow=None, op=1.0):
    k = r * 0.22
    p = f'M{cx} {cy-r}C{cx+k} {cy-k} {cx+k} {cy-k} {cx+r} {cy}C{cx+k} {cy+k} {cx+k} {cy+k} {cx} {cy+r}C{cx-k} {cy+k} {cx-k} {cy+k} {cx-r} {cy}C{cx-k} {cy-k} {cx-k} {cy-k} {cx} {cy-r}Z'
    g = f'<circle cx="{cx}" cy="{cy}" r="{r*1.25}" fill="{glow}" opacity=".35" filter="url(#blur)"/>' if glow else ''
    return g + f'<path d="{p}" fill="{fill}" opacity="{op}"/>'

def mark(dark, stars, page_edge=False):
    """Today's icon redrawn: the L-shaped cover, the page with the signal, the pages behind."""
    cover = 'url(#cvd)' if dark else 'url(#cv)'
    tri = '#2D7FF9'
    page = '#0E2247' if dark else '#FFFFFF'
    back = ('#22407A', '#1B3567') if dark else ('#DCE6F8', '#E9EFFB')
    line = '#3A62B8' if dark else '#C6D3EC'
    edge = f'stroke="{"#4F7BD6" if dark else "#B8C8E8"}" stroke-width="{2.4 if page_edge else 0}"'
    return f'''
<g filter="url(#sh)">
<rect x="150" y="96" width="112" height="60" rx="16" fill="{back[0]}" transform="rotate(-7 206 126)"/>
<rect x="164" y="104" width="118" height="60" rx="16" fill="{back[1]}" transform="rotate(-3 223 134)"/>
<path d="M132 140a20 20 0 0 1 40 0v96c0 22 16 38 38 38h76a16 16 0 0 1 0 32H156a24 24 0 0 1-24-24z" fill="{cover}"/>
<path d="M132 206c8 46 44 84 92 100h-68a24 24 0 0 1-24-24z" fill="{tri}"/>
<rect x="172" y="126" width="132" height="146" rx="20" fill="{page}" {edge}/>
<g stroke="{line}" stroke-width="7" stroke-linecap="round"><path d="M256 150h28M264 164h20M270 178h14"/></g>
<circle cx="201" cy="240" r="14" fill="url(#or)"/>
<path d="M188 198a55 55 0 0 1 55 55" fill="none" stroke="url(#or)" stroke-width="18" stroke-linecap="round"/>
<path d="M188 160a93 93 0 0 1 93 93" fill="none" stroke="url(#or)" stroke-width="18" stroke-linecap="round"/>
</g>{stars}'''

DEFS = '''<defs>
<linearGradient id="or" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#FFA23A"/><stop offset="1" stop-color="#F25200"/></linearGradient>
<linearGradient id="cv" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#55688F"/><stop offset=".45" stop-color="#0E1E40"/><stop offset="1" stop-color="#071226"/></linearGradient>
<linearGradient id="cvd" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#FFFFFF"/><stop offset="1" stop-color="#C9DBFF"/></linearGradient>
<filter id="sh" x="-20%" y="-20%" width="140%" height="150%"><feDropShadow dx="0" dy="8" stdDeviation="9" flood-color="#0A1E4A" flood-opacity=".30"/></filter>
<filter id="blur" x="-100%" y="-100%" width="300%" height="300%"><feGaussianBlur stdDeviation="7"/></filter>
BG</defs>'''

_n = [0]
def icon(bgdefs, bg, inner, size=300, radius=66):
    # ids are shared by every drawing on one page, so each icon gets its own
    _n[0] += 1
    svg = f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 432 432" width="{size}" height="{size}" style="border-radius:{radius}px">{DEFS.replace("BG", bgdefs)}{bg}{inner}</svg>'
    for name in ("bg", "gl", "or", "cv", "cvd", "sh", "blur"):
        svg = svg.replace(f'id="{name}"', f'id="{name}{_n[0]}"').replace(f"url(#{name})", f"url(#{name}{_n[0]})")
    return svg

def stars_set(dark, many):
    o, b, w = '#FF7A1A', ('#8FC7FF' if dark else '#2F6FE8'), ('#FFFFFF' if dark else '#7FB0FF')
    base = star(325, 100, 20, o, '#FFB066') + star(303, 93, 7, b) + star(105, 113, 9, b) + star(106, 329, 15, b, '#9CC4FF') + star(125, 343, 6, o)
    if not many:
        return base
    return (star(330, 98, 34, o, '#FFB066') + star(296, 70, 13, b) + star(354, 150, 10, w)
            + star(98, 112, 20, b, '#9CC4FF') + star(70, 160, 9, o) + star(128, 78, 8, w)
            + star(98, 334, 26, b, '#9CC4FF') + star(138, 368, 12, o) + star(62, 290, 8, w)
            + star(340, 322, 18, o, '#FFB066') + star(366, 276, 9, b) + star(312, 362, 8, w))

def bg_light(a, b, glow, gop):
    return (f'<linearGradient id="bg" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="{a}"/><stop offset="1" stop-color="{b}"/></linearGradient>'
            f'<radialGradient id="gl" cx=".5" cy=".86" r=".62"><stop offset="0" stop-color="{glow}" stop-opacity="{gop}"/><stop offset="1" stop-color="{glow}" stop-opacity="0"/></radialGradient>',
            '<rect width="432" height="432" fill="url(#bg)"/><rect width="432" height="432" fill="url(#gl)"/>')

OPT = [
    ('1 · stars only', 'Today\'s colours; more and bigger stars', bg_light('#FFFFFF', '#EEF3FF', '#8FB8FF', .8), False, False),
    ('2 · soft blue', 'A light blue behind, so the white page stands out', bg_light('#EAF2FF', '#BFD6FF', '#6FA2FF', .75), False, True),
    ('3 · clear blue', 'A stronger blue; the page gets a thin edge', bg_light('#CFE0FF', '#8DB6FF', '#3F82FF', .7), False, True),
    ('4 · night', 'For Lede Nightly: deeper navy, brighter mark', bg_light('#1B3A7A', '#050E24', '#2E6BE6', .85), True, True),
]

def cell(label, note, bgdef, dark, edge):
    big = icon(bgdef[0], bgdef[1], mark(dark, stars_set(dark, True), edge))
    small = icon(bgdef[0], bgdef[1], mark(dark, stars_set(dark, True), edge), 96, 22)
    rnd = icon(bgdef[0], bgdef[1], mark(dark, stars_set(dark, True), edge), 96, 48)
    tiny = icon(bgdef[0], bgdef[1], mark(dark, stars_set(dark, True), edge), 48, 11)
    return f'<div class="c">{big}<div style="display:flex;gap:10px;align-items:center">{small}{rnd}{tiny}</div>{label}<span class="n">{note}</span></div>'

def _shot(path):  # today's icon, for the comparison sheet only; missing on other machines
    try: return base64.b64encode(open(path, 'rb').read()).decode()
    except OSError: return ''
now = _shot('/tmp/shots/icon_main.png')
nown = _shot('/tmp/shots/icon_nightly.png')
def now_cell(data, label):
    img = lambda s, r: f'<img src="data:image/png;base64,{data}" width="{s}" height="{s}" style="border-radius:{r}px">'
    return f'<div class="c">{img(300,66)}<div style="display:flex;gap:10px;align-items:center">{img(96,22)}{img(96,48)}{img(48,11)}</div>{label}<span class="n">As it is in the app</span></div>'

# ---- eight more covers ----
H = tile('Health',
  '<circle cx="62" cy="70" r="44" fill="#fff" opacity=".12"/>'
  '<path d="M62 104C30 84 22 62 34 48c10-12 22-8 28 2 6-10 18-14 28-2 12 14 4 36-28 56z" fill="#FF6B7A"/>'
  '<path d="M14 76h24l6-14 8 30 8-22 5 6h45" stroke="#fff" stroke-width="3.2" fill="none" stroke-linecap="round" stroke-linejoin="round"/>',
  '#0E8F7A', '#0B3F5C')
TR = tile('Travel',
  '<circle cx="94" cy="34" r="20" fill="#FFE08A"/>'
  '<path d="M0 120l30-44 22 28 24-40 48 60v28H0z" fill="#1F6FA8"/><path d="M0 132l40-30 30 22 54-36v64H0z" fill="#145C86"/>'
  '<path d="M16 62c22-18 46-22 70-14" stroke="#fff" stroke-width="1.6" stroke-dasharray="3 5" fill="none" opacity=".9"/>'
  '<path d="M76 54l32-14-12 30-6-10z" fill="#fff"/><path d="M76 54l14 6 18-20z" fill="#DCEBFA"/>',
  '#58B7E8', '#F2A65A')
MO = tile('Money',
  '<g stroke="#fff" stroke-width="1" opacity=".18"><path d="M0 40h124M0 70h124M0 100h124M30 0v152M62 0v152M94 0v152"/></g>'
  '<path d="M12 104l26-20 18 10 26-34 28-14" stroke="#7CF0B0" stroke-width="4" fill="none" stroke-linecap="round" stroke-linejoin="round"/><path d="M110 46l-14 0M110 46l0 14" stroke="#7CF0B0" stroke-width="4" stroke-linecap="round"/>'
  '<g><ellipse cx="40" cy="118" rx="20" ry="6" fill="#E8B923"/><rect x="20" y="106" width="40" height="12" fill="#E8B923"/><ellipse cx="40" cy="106" rx="20" ry="6" fill="#FFD95A"/>'
  '<rect x="20" y="94" width="40" height="12" fill="#E8B923"/><ellipse cx="40" cy="94" rx="20" ry="6" fill="#FFE27A"/></g>',
  '#0F5132', '#06231A')
G = tile('Gaming',
  '<circle cx="24" cy="30" r="3" fill="#FF5DA2"/><circle cx="100" cy="24" r="2.4" fill="#5DE0FF"/><circle cx="108" cy="92" r="3" fill="#FFD166"/><path d="M14 96l6 6M20 96l-6 6" stroke="#5DE0FF" stroke-width="2"/>'
  '<path d="M36 52h52c14 0 22 10 24 26l2 16c1 10-10 16-18 8l-10-10H38l-10 10c-8 8-19 2-18-8l2-16c2-16 10-26 24-26z" fill="#F3F0FF"/>'
  '<path d="M40 64v14M33 71h14" stroke="#5B3FD6" stroke-width="4" stroke-linecap="round"/><circle cx="80" cy="66" r="4" fill="#FF5DA2"/><circle cx="90" cy="76" r="4" fill="#5DE0FF"/>',
  '#5B2BD6', '#1B0B4A')
MU = tile('Music',
  '<circle cx="62" cy="68" r="40" fill="#111"/><circle cx="62" cy="68" r="30" fill="none" stroke="#333" stroke-width="2"/><circle cx="62" cy="68" r="22" fill="none" stroke="#333" stroke-width="2"/><circle cx="62" cy="68" r="12" fill="#FF7A59"/><circle cx="62" cy="68" r="3" fill="#111"/>'
  '<g fill="#fff" opacity=".85"><rect x="12" y="116" width="6" height="14" rx="3"/><rect x="24" y="106" width="6" height="24" rx="3"/><rect x="36" y="112" width="6" height="18" rx="3"/><rect x="82" y="110" width="6" height="20" rx="3"/><rect x="94" y="102" width="6" height="28" rx="3"/><rect x="106" y="114" width="6" height="16" rx="3"/></g>',
  '#C2185B', '#311B92')
BK = tile('Books',
  '<rect x="26" y="88" width="72" height="14" rx="3" fill="#2D7FF9"/><rect x="30" y="91" width="64" height="8" fill="#fff" opacity=".85"/>'
  '<rect x="20" y="72" width="78" height="16" rx="3" fill="#E4572E"/><rect x="24" y="76" width="70" height="8" fill="#fff" opacity=".85"/>'
  '<rect x="32" y="56" width="64" height="16" rx="3" fill="#1F8A4C"/><rect x="36" y="60" width="56" height="8" fill="#fff" opacity=".85"/>'
  '<path d="M62 30c-10-6-22-7-30-4v22c8-3 20-2 30 4z" fill="#fff"/><path d="M62 30c10-6 22-7 30-4v22c-8-3-20-2-30 4z" fill="#F3EBDD"/><path d="M62 30v22" stroke="#C9B894" stroke-width="1.4"/><path d="M78 26v14l-3-2.400-3 2.400V27z" fill="#E4572E"/>'.replace('.400','.4'),
  '#F4D9A8', '#B5651D')
SPC = tile('Space',
  '<g fill="#fff"><circle cx="16" cy="18" r="1.2"/><circle cx="40" cy="40" r="1"/><circle cx="108" cy="20" r="1.3"/><circle cx="96" cy="64" r="1"/><circle cx="14" cy="80" r="1"/><circle cx="70" cy="12" r="1"/></g>'
  '<circle cx="96" cy="36" r="16" fill="#E8E6F0"/><circle cx="90" cy="32" r="3" fill="#C9C6D8"/><circle cx="101" cy="42" r="4" fill="#C9C6D8"/>'
  '<g transform="rotate(35 54 80)"><path d="M54 42c12 10 16 30 12 50H42c-4-20 0-40 12-50z" fill="#F3F0FF"/><circle cx="54" cy="68" r="6" fill="#5DE0FF"/><path d="M42 84l-10 12h12zM66 84l10 12H64z" fill="#FF5D5D"/><path d="M48 92h12l-6 20z" fill="#FFB25E"/></g>',
  '#1B1464', '#05051A')
AI = tile('AI',
  '<g stroke="#9FE8FF" stroke-width="1.8" opacity=".85" fill="none"><path d="M30 50l32 20 32-22M30 50l8 44 24-24 26 26 6-48M38 94h50"/></g>'
  '<g fill="#fff"><circle cx="30" cy="50" r="5"/><circle cx="94" cy="48" r="5"/><circle cx="38" cy="94" r="5"/><circle cx="88" cy="96" r="5"/></g><circle cx="62" cy="70" r="11" fill="#FFD166"/>'
  '<path d="M62 20l3 9 9 3-9 3-3 9-3-9-9-3 9-3z" fill="#fff"/>',
  '#0AA5C9', '#5B2BD6')

html = '''<html><head><meta charset="utf-8"><link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Inter:wght@400;600;700&display=swap">
<style>body{margin:0;background:#E6EBF3;font-family:Inter,Arial,sans-serif;color:#111827} .row{display:flex;gap:26px;padding:20px 36px;flex-wrap:wrap} .c{display:flex;flex-direction:column;align-items:center;gap:10px;font-size:20px;font-weight:600} h2{margin:0;padding:30px 36px 0;font-size:26px} .n{font-size:15px;font-weight:400;color:#566074;max-width:300px;text-align:center}</style></head><body>
<h2>App icon: today's design, tuned</h2><div class="row">''' + now_cell(now, 'Now') + ''.join(cell(*o) for o in OPT[:3]) + '</div><div class="row">' + now_cell(nown, 'Now · Nightly') + cell(*OPT[3]) + '''</div>
<h2>Explore topics: the first six</h2><div class="row">''' + ''.join(f'<div class="c">{t}</div>' for t in [W, T, S, SP, M, F]) + '''</div>
<h2>Eight more</h2><div class="row">''' + ''.join(f'<div class="c">{t}</div>' for t in [H, TR, MO, G, MU, BK, SPC, AI]) + '</div></body></html>'
if __name__ == '__main__': open('art2.html', 'w').write(html)
