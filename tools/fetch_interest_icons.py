"""Lede: packs an icon for every feed offered on the first-run "What do you read about?" page.

For each feed in app/src/main/assets/interests.json it looks for the feed's own picture:
  YouTube   the channel's avatar (the channel page's og:image)
  Reddit    the community's icon (about.json)
  the rest  the picture the feed names itself (podcast artwork, <image>, <logo>, <icon>), then the
            icons of the site the feed links to, then the site's icon by its name
and saves it as a 56 x 56 WebP in app/src/main/assets/interest_icons/<key>.webp, where <key> is the
first 12 hex characters of the SHA-1 of the feed's address (the app works out the same name).
Icons already there are kept, so a run only fetches what is missing; --all fetches every one again.
Run by .github/workflows/interest-icons.yaml (the sandbox the app is written in cannot reach the sites).
"""
import concurrent.futures, hashlib, html, json, os, re, sys, urllib.parse

from PIL import Image, ImageFile

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from fetch_site_icons import Links, get, picture  # noqa: E402

ImageFile.LOAD_TRUNCATED_IMAGES = True
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
INTERESTS = os.path.join(ROOT, "app/src/main/assets/interests.json")
OUT = os.path.join(ROOT, "app/src/main/assets/interest_icons")
SIZE = 56
# Feed addresses on these hosts belong to a hosting company, not to the feed's own site.
HOSTING = ("feedburner.com", "megaphone.fm", "simplecast.com", "libsyn.com", "art19.com", "buzzsprout.com", "anchor.fm",
           "podbean.com", "transistor.fm", "acast.com", "omnycontent.com", "omny.fm", "audioboom.com", "soundcloud.com",
           "spreaker.com", "captivate.fm", "redcircle.com", "blubrry.com", "pinecast.com", "fireside.fm", "rss.com",
           "podtrac.com", "feedpress.me", "feedpress.com", "pippa.io", "whooshkaa.com", "apple.com", "spotify.com",
           "googleusercontent.com")


def key(url):
    return hashlib.sha1(url.encode("utf-8")).hexdigest()[:12]


def image_at(url):
    """The picture at an address, or None (too small, not square enough, not a picture)."""
    if not url or url.startswith("data:"):
        return None
    try:
        return picture(get(url, 6_000_000)[1])
    except Exception:
        return None


def site_icon(site):
    """The best icon a site's home page offers (as tools/fetch_site_icons.py chooses it)."""
    tries = []
    try:
        base, page = get(site)
        links = Links()
        links.feed(page.decode("utf-8", "ignore"))
        for _, href in sorted(links.found, key=lambda x: -x[0]):
            tries.append(urllib.parse.urljoin(base, href))
    except Exception:
        base = site
    tries += [urllib.parse.urljoin(base, "/apple-touch-icon.png"), urllib.parse.urljoin(base, "/favicon.ico")]
    best = None
    for url in dict.fromkeys(tries):
        im = image_at(url)
        if im and (best is None or im.size[0] > best.size[0]):
            best = im
        if best and best.size[0] >= 96:
            break
    return best


def site_of(url):
    """The site a feed address belongs to by its name, or None for a hosting company's address."""
    host = (urllib.parse.urlparse(url).hostname or "").lower()
    for prefix in ("www.", "feeds.", "feed.", "rss.", "api."):
        if host.startswith(prefix):
            host = host[len(prefix):]
    if "." not in host or any(host == h or host.endswith("." + h) for h in HOSTING):
        return None
    return host


def youtube(url):
    m = re.search(r"channel_id=([\w-]+)", url)
    if not m:
        return None
    try:
        page = get("https://www.youtube.com/channel/" + m.group(1), 900_000)[1].decode("utf-8", "ignore")
    except Exception:
        return None
    m = re.search(r'<meta property="og:image" content="([^"]+)"', page) or re.search(r'<link rel="image_src" href="([^"]+)"', page)
    return image_at(html.unescape(m.group(1))) if m else None


def reddit(url):
    m = re.search(r"reddit\.com/r/([^/?#.]+)", url)
    if not m:
        return None
    try:
        data = json.loads(get("https://www.reddit.com/r/" + m.group(1) + "/about.json")[1].decode("utf-8", "ignore")).get("data", {})
    except Exception:
        return None
    for field in ("community_icon", "icon_img"):
        im = image_at(html.unescape(data.get(field) or "").split("?")[0])
        if im:
            return im
    return None


IMAGE_MARKS = (
    r'<itunes:image[^>]*\bhref="([^"]+)"',
    r"<image>.*?<url>\s*(?:<!\[CDATA\[)?\s*([^<\]\s]+)",
    r"<(?:webfeeds:)?logo>\s*([^<\s]+)",
    r"<(?:webfeeds:)?icon>\s*([^<\s]+)",
)


def from_feed(url):
    """(picture or None, the site's address the feed links to or None)."""
    try:
        base, body = get(url, 400_000)
    except Exception:
        return None, None
    text = body.decode("utf-8", "ignore")
    cut = len(text)
    for mark in ("<item", "<entry"):
        at = text.find(mark)
        if at > 0:
            cut = min(cut, at)
    head = text[:cut]
    for pattern in IMAGE_MARKS:
        m = re.search(pattern, head, re.S | re.I)
        if m:
            im = image_at(urllib.parse.urljoin(base, html.unescape(m.group(1).strip())))
            if im:
                return im, None
    site = None
    m = re.search(r"<link>\s*(?:<!\[CDATA\[)?\s*(https?://[^<\]\s]+)", head, re.I)
    if m:
        site = html.unescape(m.group(1))
    else:
        for tag in re.findall(r"<link\b[^>]*>", head, re.I):
            if 'rel="self"' in tag or "application/" in tag:
                continue
            h = re.search(r'href="(https?://[^"]+)"', tag)
            if h:
                site = html.unescape(h.group(1))
                break
    return None, site


def find(feed):
    url, kind = feed["u"], feed.get("k", "rss")
    if kind == "youtube":
        return youtube(url)
    if kind == "reddit":
        return reddit(url)
    im, site = from_feed(url)
    if im:
        return im
    for candidate in dict.fromkeys(filter(None, [site, site_of(url) and "https://" + site_of(url) + "/"])):
        im = site_icon(candidate)
        if im:
            return im
    # Sites that refuse GitHub's computers (Substack does): the icon services fetch the site's icon themselves.
    name = (urllib.parse.urlparse(site).hostname if site else None) or site_of(url)
    if not name:
        return None
    return (image_at("https://www.google.com/s2/favicons?sz=128&domain=" + name)
            or image_at("https://icons.duckduckgo.com/ip3/" + name + ".ico"))


def save(feed):
    try:
        im = find(feed)
    except Exception:
        im = None
    if im is None:
        return feed, False
    w, h = im.size
    side = min(w, h)
    im = im.crop(((w - side) // 2, (h - side) // 2, (w - side) // 2 + side, (h - side) // 2 + side))
    im.resize((SIZE, SIZE), Image.LANCZOS).save(os.path.join(OUT, key(feed["u"]) + ".webp"), "WEBP", quality=74)
    return feed, True


def main():
    refresh = "--all" in sys.argv
    os.makedirs(OUT, exist_ok=True)
    feeds = {}
    for interest in json.load(open(INTERESTS, encoding="utf-8")):
        for f in interest["feeds"]:
            feeds.setdefault(f["u"], f)
    wanted = {key(u) + ".webp" for u in feeds}
    for name in os.listdir(OUT):  # icons of feeds no longer offered go
        if name not in wanted:
            os.remove(os.path.join(OUT, name))
    todo = [f for u, f in feeds.items() if refresh or not os.path.exists(os.path.join(OUT, key(u) + ".webp"))]
    ok, missed = 0, {}
    with concurrent.futures.ThreadPoolExecutor(16) as pool:
        for feed, got in pool.map(save, todo):
            ok += got
            if not got:
                missed[feed.get("k", "rss")] = missed.get(feed.get("k", "rss"), 0) + 1
            print(("ok   " if got else "none ") + feed.get("k", "rss") + " " + feed["t"], flush=True)
    total = sum(os.path.getsize(os.path.join(OUT, n)) for n in os.listdir(OUT))
    print(f"{ok} of {len(todo)} fetched (missed: {missed or 'none'}); {len(os.listdir(OUT))} icons for {len(feeds)} feeds, {total // 1024} KB in all")


if __name__ == "__main__":
    main()
