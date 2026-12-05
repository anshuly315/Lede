"""Lede: packs a small icon for every site in the Add feeds catalogue into the app.

For each site (one per web address) it looks at the home page's icons (apple-touch-icon, icon
links, the web app manifest is skipped) and the usual /apple-touch-icon.png and /favicon.ico,
takes the biggest roughly square picture, and saves it as a 64 x 64 WebP in
app/src/main/assets/site_icons/<host>.webp. Icons already there are kept, so a run only fetches
new sites; --all fetches every one again. Run by .github/workflows/site-icons.yaml.
"""
import concurrent.futures, html.parser, io, json, os, sys, urllib.parse, urllib.request

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
CATALOGUE = os.path.join(ROOT, "app/src/main/assets/feed_catalogue.json")
OUT = os.path.join(ROOT, "app/src/main/assets/site_icons")
UA = {"User-Agent": "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36"}
SIZE = 64


def host_of(url):
    h = (urllib.parse.urlparse(url if "://" in url else "https://" + url).hostname or "").lower()
    return h[4:] if h.startswith("www.") else h


def get(url, limit=600_000):
    req = urllib.request.Request(url, headers=UA)
    with urllib.request.urlopen(req, timeout=12) as r:
        return r.geturl(), r.read(limit)


class Links(html.parser.HTMLParser):
    def __init__(self):
        super().__init__()
        self.found = []

    def handle_starttag(self, tag, attrs):
        if tag != "link":
            return
        a = dict(attrs)
        rel = (a.get("rel") or "").lower()
        if "icon" in rel and "mask" not in rel and a.get("href"):
            size = 0
            for s in (a.get("sizes") or "").split():
                if "x" in s.lower():
                    try:
                        size = max(size, int(s.lower().split("x")[0]))
                    except ValueError:
                        pass
            if size == 0 and "apple-touch" in rel:
                size = 180
            self.found.append((size, a["href"]))


def picture(data):
    im = Image.open(io.BytesIO(data))
    if getattr(im, "n_frames", 1) > 1 or im.format == "ICO":
        # an .ico holds several sizes: take the biggest
        sizes = getattr(im, "ico", None) and im.ico.sizes()
        if sizes:
            im.size = max(sizes)
    im = im.convert("RGBA")
    w, h = im.size
    if w < 16 or h < 16 or max(w, h) > 1.4 * min(w, h):
        return None
    return im


def fetch(host, site):
    tries = []
    try:
        base, page = get(site)
        p = Links()
        p.feed(page.decode("utf-8", "ignore"))
        for size, href in sorted(p.found, key=lambda x: -x[0]):
            tries.append(urllib.parse.urljoin(base, href))
    except Exception:
        base = "https://" + host + "/"
    tries += [urllib.parse.urljoin(base, "/apple-touch-icon.png"), urllib.parse.urljoin(base, "/favicon.ico")]
    best = None
    for url in dict.fromkeys(tries):
        if url.startswith("data:"):
            continue
        try:
            im = picture(get(url)[1])
        except Exception:
            continue
        if im and (best is None or im.size[0] > best.size[0]):
            best = im
        if best and best.size[0] >= 128:
            break
    if best is None:
        return host, False
    best.resize((SIZE, SIZE), Image.LANCZOS).save(os.path.join(OUT, host + ".webp"), "WEBP", quality=80)
    return host, True


def main():
    refresh = "--all" in sys.argv
    os.makedirs(OUT, exist_ok=True)
    feeds = json.load(open(CATALOGUE))["feeds"]
    sites = {}
    for f in feeds:
        h = host_of(f["url"])
        if h and h not in sites:
            sites[h] = "https://" + h + "/"
    todo = {h: s for h, s in sites.items() if refresh or not os.path.exists(os.path.join(OUT, h + ".webp"))}
    # Icons of sites no longer in the catalogue go.
    for name in os.listdir(OUT):
        if name.endswith(".webp") and name[:-5] not in sites:
            os.remove(os.path.join(OUT, name))
    ok = 0
    with concurrent.futures.ThreadPoolExecutor(16) as pool:
        for host, got in pool.map(lambda kv: fetch(*kv), todo.items()):
            ok += got
            print(("ok   " if got else "none ") + host, flush=True)
    total = sum(os.path.getsize(os.path.join(OUT, n)) for n in os.listdir(OUT))
    print(f"{ok} of {len(todo)} fetched; {len(os.listdir(OUT))} icons, {total // 1024} KB in all")


if __name__ == "__main__":
    main()
