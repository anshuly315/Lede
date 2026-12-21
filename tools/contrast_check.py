"""Lede contrast check (round 1, 21 Dec 2026).

Measures text contrast in phone screenshots against WCAG's 4.5:1 for normal text.
Feed it lines of  name,screenshot.png,x1,y1,x2,y2  on stdin, one box around one piece of text each:

    python -I tools/contrast_check.py < boxes.txt

For each box it takes the most common colour as the background and the most contrasting common colour as the
text, and prints the ratio with ok / low (3 to 4.5) / LOW (under 3). Coordinates are full-resolution screenshot
pixels (the owner's phone is 1216x2640). Use it before a release on Feeds, a list and an article, in Light and
Dark, for each colour look.
"""
import sys
from PIL import Image
from collections import Counter
def lum(c):
    def f(v):
        v/=255; return v/12.92 if v<=0.03928 else ((v+0.055)/1.055)**2.4
    return 0.2126*f(c[0])+0.7152*f(c[1])+0.0722*f(c[2])
def ratio(a,b):
    la,lb=lum(a),lum(b); return (max(la,lb)+0.05)/(min(la,lb)+0.05)
def measure(path,box):
    im=Image.open(path).convert('RGB').crop(box); px=list(im.get_flattened_data() if hasattr(im, "get_flattened_data") else im.getdata())
    cnt=Counter(px); bg=cnt.most_common(1)[0][0]
    rs=sorted(((ratio(p,bg),p) for p,n in cnt.items() if n>=3),reverse=True)
    if not rs: return bg,bg,1.0
    r,fg=rs[min(len(rs)-1,max(0,len(rs)//50))]
    return bg,fg,r
if __name__=='__main__':
    for line in sys.stdin:
        line=line.strip()
        if not line: continue
        name,path,x1,y1,x2,y2=line.split(',')
        bg,fg,r=measure(path,tuple(map(int,(x1,y1,x2,y2))))
        print('%-34s %5.2f  %s  text #%02X%02X%02X on #%02X%02X%02X'%(name,r,'ok ' if r>=4.5 else ('LOW' if r<3 else 'low'),*fg,*bg))
