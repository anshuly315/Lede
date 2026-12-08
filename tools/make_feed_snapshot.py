"""Lede: packs the newest stories of every site in Add feeds' catalogue into the app.

Fetches each catalogue feed and keeps its newest 10 stories (title, link, picture address, first
lines, date), its title, description and posts per week, in
app/src/main/assets/feed_snapshot.json.gz. Add feeds shows these at once, then refreshes the sites on
screen in the background. Run by .github/workflows/feed-snapshot.yaml.

Android's build unpacks the .gz and packs it as feed_snapshot.json; the app reads that name.
"""
import concurrent.futures, gzip, html, json, os, re, time

import feedparser

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
CATALOGUE = os.path.join(ROOT, "app/src/main/assets/feed_catalogue.json")
OUT = os.path.join(ROOT, "app/src/main/assets/feed_snapshot.json.gz")
UA = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36"
IMG = re.compile(r"""<img[^>]+src=["']([^"']+)["']""", re.I)
TAG = re.compile(r"<[^>]+>")


def text(s, n):
    s = html.unescape(TAG.sub(" ", s or ""))
    return re.sub(r"\s+", " ", s).strip()[:n]


def picture(e, body):
    for enc in e.get("enclosures", []) + e.get("media_content", []):
        if (enc.get("type") or "").startswith("image") or enc.get("medium") == "image":
            return enc.get("href") or enc.get("url")
    for t in e.get("media_thumbnail", []):
        if t.get("url"):
            return t["url"]
    m = IMG.search(body)
    return m.group(1) if m else None


def fetch(url):
    try:
        f = feedparser.parse(url, agent=UA, request_headers={"Accept": "application/rss+xml, application/atom+xml, */*"})
        items = []
        for e in f.entries[:12]:
            body = (e.get("content") or [{}])[0].get("value", "") + (e.get("summary") or "")
            t = e.get("published_parsed") or e.get("updated_parsed")
            img = picture(e, body)
            items.append([
                text(e.get("title"), 300) or "(no title)",
                e.get("link") or "",
                img if img and img.startswith("http") else None,
                int(time.mktime(t)) * 1000 if t else 0,
                text(body, 220),
            ])
        items.sort(key=lambda i: -i[3])
        items = items[:10]
        if not items:
            return url, None
        dated = [i[3] for i in items if i[3] > 0]
        per_week = 0
        if len(dated) >= 2:
            span = max(dated[0] - dated[-1], 86_400_000)
            per_week = max(1, int((len(dated) - 1) * 7 * 86_400_000 / span))
        feed = f.get("feed", {})
        return url, {"t": text(feed.get("title"), 200), "d": text(feed.get("subtitle"), 300), "w": per_week, "i": items}
    except Exception:
        return url, None


def main():
    urls = list(dict.fromkeys(f["url"] for f in json.load(open(CATALOGUE))["feeds"]))
    out = {}
    with concurrent.futures.ThreadPoolExecutor(24) as pool:
        for url, data in pool.map(fetch, urls):
            if data:
                out[url] = data
    blob = json.dumps({"made": int(time.time() * 1000), "feeds": out}, ensure_ascii=False, separators=(",", ":")).encode()
    with gzip.open(OUT, "wb", compresslevel=9) as g:
        g.write(blob)
    print(f"{len(out)} of {len(urls)} feeds; {os.path.getsize(OUT) // 1024} KB")


if __name__ == "__main__":
    main()
