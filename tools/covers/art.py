# Lede: drawn options for the app icon and for the six Explore topics tiles (8 Dec). Rendered with a browser.
import os
OR1,OR2='#FF931E','#F25200'
def waves(cx,cy,k=1.0,stroke=None):
    s=stroke or 'url(#or)'
    return (f'<circle cx="{cx}" cy="{cy}" r="{13*k}" fill="{s}"/>'
            f'<path d="M{cx} {cy-44*k}a{44*k} {44*k} 0 0 1 {44*k} {44*k}" fill="none" stroke="{s}" stroke-width="{17*k}" stroke-linecap="round"/>'
            f'<path d="M{cx} {cy-80*k}a{80*k} {80*k} 0 0 1 {80*k} {80*k}" fill="none" stroke="{s}" stroke-width="{17*k}" stroke-linecap="round"/>')
DEFS='''<defs>
<linearGradient id="or" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#FFA23A"/><stop offset="1" stop-color="#F25200"/></linearGradient>
<linearGradient id="bl" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#3B8BFF"/><stop offset="1" stop-color="#0A3FB8"/></linearGradient>
<linearGradient id="nv" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#17346F"/><stop offset="1" stop-color="#071634"/></linearGradient>
<linearGradient id="pg" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#E6ECF8"/><stop offset="1" stop-color="#FFFFFF"/></linearGradient>
<linearGradient id="pg2" x1="1" y1="0" x2="0" y2="0"><stop offset="0" stop-color="#E6ECF8"/><stop offset="1" stop-color="#FFFFFF"/></linearGradient>
<radialGradient id="glow" cx=".5" cy=".85" r=".7"><stop offset="0" stop-color="#8FB8FF" stop-opacity=".75"/><stop offset="1" stop-color="#8FB8FF" stop-opacity="0"/></radialGradient>
<radialGradient id="glowd" cx=".5" cy=".85" r=".7"><stop offset="0" stop-color="#2C5FD0" stop-opacity=".8"/><stop offset="1" stop-color="#2C5FD0" stop-opacity="0"/></radialGradient>
<filter id="sh" x="-20%" y="-20%" width="140%" height="150%"><feDropShadow dx="0" dy="10" stdDeviation="12" flood-color="#0A1E4A" flood-opacity=".28"/></filter>
</defs>'''
def bg(dark): 
    return (f'<rect width="432" height="432" fill="{"url(#nv)" if dark else "#F7F9FE"}"/><rect width="432" height="432" fill="url(#{"glowd" if dark else "glow"})"/>')
def icon(inner, dark=False):
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 432 432" width="300" height="300" style="border-radius:66px">{DEFS}{bg(dark)}<g filter="url(#sh)">{inner}</g></svg>'
# A: an open book, the signal rising from the fold
A=('<path d="M216 150c-34-22-74-26-104-18v150c30-8 70-4 104 18z" fill="url(#pg)"/><path d="M216 150c34-22 74-26 104-18v150c-30-8-70-4-104 18z" fill="url(#pg2)"/>'
   '<path d="M104 146v146c0 6 5 10 11 9 30-6 68-2 101 19 33-21 71-25 101-19 6 1 11-3 11-9V146" fill="none" stroke="url(#bl)" stroke-width="16" stroke-linejoin="round" stroke-linecap="round"/>'
   '<path d="M216 152v148" stroke="#B9C8E6" stroke-width="4"/>'
   '<g opacity=".55" stroke="#A9B9D8" stroke-width="6" stroke-linecap="round"><path d="M134 176c18-3 38-1 56 6M134 202c18-3 38-1 56 6M134 228c18-3 38-1 56 6"/><path d="M242 182c18-7 38-9 56-6M242 208c18-7 38-9 56-6M242 234c18-7 38-9 56-6"/></g>'
   + waves(200,132,.72))
# B: a closed book standing, a ribbon, the signal on its cover
B=('<path d="M128 108h150a26 26 0 0 1 26 26v176a26 26 0 0 1-26 26H128z" fill="url(#bl)"/>'
   '<path d="M128 108h-4a26 26 0 0 0-26 26v176a26 26 0 0 0 26 26h4z" fill="#0A2E86"/>'
   '<path d="M120 318h170a14 14 0 0 1 0 28H120a14 14 0 0 1 0-28z" fill="#fff"/><path d="M128 326h160M128 338h160" stroke="#C9D5EC" stroke-width="3"/>'
   '<path d="M250 108h30v74l-15-14-15 14z" fill="url(#or)"/>'
   + waves(160,268,.9,'#fff'))
# C: today's mark made bookish: a cover that wraps real pages, page edges showing, a ribbon
C=('<path d="M118 112a22 22 0 0 1 22-22h152a22 22 0 0 1 22 22v188a22 22 0 0 1-22 22H140a22 22 0 0 1-22-22z" fill="url(#bl)"/>'
   '<path d="M118 112a22 22 0 0 1 22-22h10v232h-10a22 22 0 0 1-22-22z" fill="#0A2E86"/>'
   '<rect x="162" y="104" width="140" height="204" rx="12" fill="#fff"/>'
   '<path d="M302 116h8v180h-8M306 122v168" stroke="#C9D5EC" stroke-width="2.5" fill="none"/>'
   '<g stroke="#D3DDF0" stroke-width="7" stroke-linecap="round"><path d="M250 126h34M262 144h22"/></g>'
   '<path d="M176 308h28v40l-14-12-14 12z" fill="url(#or)"/>'
   + waves(188,272,.86))
# D: a book seen from above, opened like a fan of pages, with the signal as its "light"
D=('<path d="M92 300c40-16 84-16 124 4 40-20 84-20 124-4v26c-40-16-84-12-124 8-40-20-84-24-124-8z" fill="#0A2E86"/>'
   '<path d="M100 172c38-14 78-12 116 8v124c-38-20-78-22-116-8z" fill="url(#pg)"/><path d="M332 172c-38-14-78-12-116 8v124c38-20 78-22 116-8z" fill="url(#pg2)"/>'
   '<path d="M216 180v124" stroke="#B9C8E6" stroke-width="4"/>'
   '<g opacity=".5" stroke="#A9B9D8" stroke-width="6" stroke-linecap="round"><path d="M124 204c22-4 44-2 66 8M124 230c22-4 44-2 66 8M242 212c22-10 44-12 66-8M242 238c22-10 44-12 66-8"/></g>'
   + waves(216,150,.62))

# ---- Explore tiles: drawn covers, 124 x 152 at 3x ----
def tile(label, body, a, b):
    name = ''.join(ch for ch in label if ch.isalnum())
    label = label.replace('&', '&amp;')
    return (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 124 152" width="248" height="304" style="border-radius:24px">'
            f'<defs><linearGradient id="g{name}" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="{a}"/><stop offset="1" stop-color="{b}"/></linearGradient>'
            f'<linearGradient id="f{name}" x1="0" y1="0" x2="0" y2="1"><stop offset=".5" stop-color="#000" stop-opacity="0"/><stop offset="1" stop-color="#000" stop-opacity=".62"/></linearGradient></defs>'
            f'<rect width="124" height="152" fill="url(#g{name})"/>{body}<rect width="124" height="152" fill="url(#f{name})"/>'
            f'<text x="10" y="141" font-family="Inter, Arial, sans-serif" font-weight="700" font-size="13" fill="#fff">{label}</text></svg>')
W=tile('World',
  '<circle cx="92" cy="30" r="46" fill="#FFD27A" opacity=".35"/><circle cx="92" cy="30" r="24" fill="#FFE2A6"/>'
  '<circle cx="62" cy="80" r="40" fill="#1E6FE0"/><path d="M62 40a40 40 0 0 0 0 80M62 40a40 40 0 0 1 0 80M22 80h80M28 60h68M28 100h68" stroke="#BFE0FF" stroke-width="1.6" fill="none" opacity=".9"/>'
  '<ellipse cx="62" cy="80" rx="18" ry="40" stroke="#BFE0FF" stroke-width="1.6" fill="none" opacity=".9"/>'
  '<path d="M40 66c6-8 16-8 20-2s10 6 14 0 12-2 10 8-12 8-18 14-18 2-24-4-6-10-2-16z" fill="#35C28A" opacity=".9"/>',
  '#0B2A6B','#F2994A')
T=tile('Technology',
  '<g stroke="#7CF3FF" stroke-width="1.6" fill="none" opacity=".8"><path d="M0 38h30l8 8h20M124 30H96l-8 8H74M0 104h24l10-10h14M124 112H98l-8-8H78M62 0v26M40 152v-30l10-10M84 152v-26"/></g>'
  '<g fill="#7CF3FF"><circle cx="58" cy="46" r="2.4"/><circle cx="74" cy="38" r="2.4"/><circle cx="48" cy="94" r="2.4"/><circle cx="78" cy="104" r="2.4"/><circle cx="62" cy="26" r="2.4"/></g>'
  '<rect x="38" y="46" width="48" height="48" rx="10" fill="#0D0B2A" stroke="#B48CFF" stroke-width="2.4"/><rect x="48" y="56" width="28" height="28" rx="5" fill="#B48CFF"/>'
  '<g stroke="#B48CFF" stroke-width="2.4" stroke-linecap="round"><path d="M46 40v6M56 40v6M68 40v6M78 40v6M46 94v6M56 94v6M68 94v6M78 94v6M32 54h6M32 64h6M32 76h6M32 86h6M86 54h6M86 64h6M86 76h6M86 86h6"/></g>',
  '#2A1466','#0A1030')
S=tile('Science',
  '<g fill="#fff"><circle cx="18" cy="20" r="1.2"/><circle cx="46" cy="12" r="1"/><circle cx="104" cy="26" r="1.3"/><circle cx="84" cy="10" r="1"/><circle cx="110" cy="70" r="1"/><circle cx="12" cy="64" r="1"/><circle cx="30" cy="44" r=".9"/></g>'
  '<circle cx="64" cy="74" r="30" fill="#FFB25E"/><path d="M36 66c18 8 38 8 56 0M38 82c16 6 36 6 52 0" stroke="#E07A2C" stroke-width="4" fill="none" opacity=".7"/>'
  '<ellipse cx="64" cy="74" rx="52" ry="12" fill="none" stroke="#FFE4B8" stroke-width="3.2" transform="rotate(-18 64 74)"/>'
  '<circle cx="104" cy="44" r="6" fill="#8FD3FF"/>',
  '#07213F','#0E6B6B')
SP=tile('Sport',
  '<path d="M0 108h124v44H0z" fill="#1E8A3C"/><g stroke="#fff" stroke-width="1.6" fill="none" opacity=".7"><path d="M0 120h124M62 108v44"/><circle cx="62" cy="130" r="12"/></g>'
  '<g fill="#FFF6C9" opacity=".95"><rect x="8" y="14" width="26" height="12" rx="3"/><rect x="90" y="14" width="26" height="12" rx="3"/></g>'
  '<path d="M21 26L8 108h26zM103 26l-13 82h26z" fill="#FFF6C9" opacity=".16"/>'
  '<path d="M20 100C40 40 84 40 104 92" stroke="#fff" stroke-width="1.8" stroke-dasharray="3 5" fill="none" opacity=".8"/>'
  '<circle cx="88" cy="66" r="13" fill="#fff"/><path d="M88 58l6 4-2 7h-8l-2-7zM88 53v5M100 62l-6 0M95 78l-3-9M81 78l3-9M76 62h6" stroke="#1B1B1B" stroke-width="1.6" fill="#1B1B1B" stroke-linejoin="round"/>',
  '#0B3B6B','#0E5A3A')
M=tile('Film & TV',
  '<path d="M26 60L124 20v84L26 76z" fill="#FFE9A8" opacity=".28"/><path d="M26 62L124 40v44L26 74z" fill="#FFF3C9" opacity=".3"/>'
  '<rect x="6" y="56" width="26" height="24" rx="5" fill="#1A0E18"/><circle cx="12" cy="50" r="8" fill="#1A0E18"/><circle cx="26" cy="48" r="10" fill="#1A0E18"/><circle cx="12" cy="50" r="2.4" fill="#C0392B"/><circle cx="26" cy="48" r="3" fill="#C0392B"/>'
  '<g fill="#FFD166"><path d="M92 24l2 5 5 .5-4 3.400 1.300 5-4.300-2.800-4.300 2.800 1.300-5-4-3.400 5-.5z"/><path d="M70 96l1.500 3.600 3.900.4-3 2.600 1 3.800-3.400-2.100-3.400 2.100 1-3.800-3-2.600 3.900-.4z"/></g>'.replace('.400','.4').replace('.300','.3')
  +'<g fill="#1A0E18" opacity=".9"><path d="M40 120a8 8 0 0 1 16 0v32H40zM62 124a8 8 0 0 1 16 0v28H62zM84 120a8 8 0 0 1 16 0v32H84zM18 126a8 8 0 0 1 16 0v26H18z"/></g>',
  '#7A1232','#2B0A2E')
F=tile('Food',
  '<circle cx="62" cy="84" r="46" fill="#FFF4E0" opacity=".2"/>'
  '<g stroke="#fff" stroke-width="3" stroke-linecap="round" fill="none" opacity=".75"><path d="M48 44c-6-8 6-12 0-20M62 40c-6-8 6-12 0-20M76 44c-6-8 6-12 0-20"/></g>'
  '<path d="M22 68h80a40 40 0 0 1-80 0z" fill="#fff"/><path d="M22 68h80" stroke="#E8D5B5" stroke-width="3"/>'
  '<path d="M30 68c4-12 14-16 20-10s10-10 20-6 6 10 14 8 10 4 10 8z" fill="#F2C14E"/><circle cx="46" cy="62" r="5" fill="#E4572E"/><circle cx="74" cy="60" r="4.500" fill="#3FA34D"/><circle cx="62" cy="56" r="3.500" fill="#E4572E"/>'.replace('.500','.5')
  +'<rect x="50" y="108" width="24" height="6" rx="3" fill="#fff" opacity=".9"/>',
  '#F2994A','#C0392B')
html='''<html><head><meta charset="utf-8"><link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Inter:wght@400;600;700&display=swap">
<style>body{margin:0;background:#E6EBF3;font-family:Inter,Arial,sans-serif;color:#111827} .row{display:flex;gap:28px;padding:20px 36px} .c{display:flex;flex-direction:column;align-items:center;gap:10px;font-size:20px;font-weight:600} h2{margin:0;padding:30px 36px 0;font-size:26px} .n{font-size:15px;font-weight:400;color:#566074;max-width:300px;text-align:center}</style></head><body>
<h2>App icon: four ways to make it read as a book</h2><div class="row">'''
for name,svg,note in [('A · open book',A,'Open pages, the signal rising from the fold'),('B · closed book',B,'Blue cover, white signal, orange ribbon'),('C · today\'s, made bookish',C,'A cover around real pages, page edges and a ribbon'),('D · book lying open',D,'Seen from the front, signal above')]:
    big = icon(svg)
    small_dark = icon(svg, True).replace('width="300" height="300"', 'width="96" height="96"').replace("border-radius:66px", "border-radius:22px")
    small_round = icon(svg).replace('width="300" height="300"', 'width="96" height="96"').replace("border-radius:66px", "border-radius:48px")
    html += '<div class="c">' + big + '<div style="display:flex;gap:10px">' + small_dark + small_round + '</div>' + name + '<span class="n">' + note + '</span></div>'
html+='</div><h2>Explore topics: six drawn covers</h2><div class="row">'+''.join(f'<div class="c">{t}</div>' for t in [W,T,S,SP,M,F])+'</div></body></html>'
if __name__ == '__main__': open('art.html','w').write(html)
if __name__ == '__main__':
    for n,svg in [('icon_a',A),('icon_b',B),('icon_c',C),('icon_d',D)]: open(n+'.svg','w').write(icon(svg))
if __name__ == '__main__':
    for n,svg in [('world',W),('tech',T),('science',S),('sport',SP),('movies',M),('food',F)]: open('tile_'+n+'.svg','w').write(svg)
