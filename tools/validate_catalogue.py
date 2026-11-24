#!/usr/bin/env python3
"""Checks every address in app/src/main/assets/feed_catalogue.json.

Run it:   python tools/validate_catalogue.py          (report only)
          python tools/validate_catalogue.py --fix    (also remove the feeds that are gone)

GitHub runs it every month (.github/workflows/catalogue.yaml) and commits the result.

A feed is GOOD when it answers 200 and the start of the reply looks like RSS, Atom or RDF.
It is GONE (removed with --fix) only when the site says it doesn't exist (404, 410) or the name
doesn't resolve. Anything else (403, 429, 5xx, timeouts, a page that isn't a feed) is UNSURE and kept: many news sites block data-centre
computers like GitHub's but work fine on a phone.
"""
import json, sys, socket, urllib.request, urllib.error, concurrent.futures as cf

PATH = "app/src/main/assets/feed_catalogue.json"
UA = "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36"
FEED_MARKS = ("<rss", "<feed", "<rdf:rdf", "<channel")


def check(entry):
    req = urllib.request.Request(
        entry["url"],
        headers={"User-Agent": UA, "Accept": "application/rss+xml, application/atom+xml, text/xml, */*"},
    )
    try:
        with urllib.request.urlopen(req, timeout=25) as r:
            head = r.read(8192).decode("utf-8", "ignore").lower()
            if any(t in head for t in FEED_MARKS):
                return entry, "good", ""
            # Often a "checking your browser" page shown only to data-centre computers: keep it.
            return entry, "unsure", "answers, but not with a feed"
    except urllib.error.HTTPError as e:
        if e.code in (404, 410):
            return entry, "gone", f"HTTP {e.code}"
        return entry, "unsure", f"HTTP {e.code}"
    except urllib.error.URLError as e:
        if isinstance(e.reason, socket.gaierror):
            return entry, "gone", "name does not resolve"
        return entry, "unsure", str(e.reason)
    except Exception as e:  # noqa: BLE001
        return entry, "unsure", str(e)


def main():
    data = json.load(open(PATH, encoding="utf-8"))
    with cf.ThreadPoolExecutor(12) as pool:
        results = list(pool.map(check, data["feeds"]))
    counts = {"good": 0, "unsure": 0, "gone": 0}
    for e, verdict, why in results:
        counts[verdict] += 1
        if verdict != "good":
            print(f"{verdict.upper():7} {e['title']}  {e['url']}  -> {why}")
    print(f"{counts['good']} good, {counts['unsure']} unsure (kept), {counts['gone']} gone")
    summary = sys.argv[sys.argv.index("--summary") + 1] if "--summary" in sys.argv else None
    if summary:
        with open(summary, "a", encoding="utf-8") as out:
            out.write(f"### Feed catalogue\n\n{counts['good']} good, {counts['unsure']} unsure (kept), {counts['gone']} gone\n\n")
            for e, verdict, why in results:
                if verdict != "good":
                    out.write(f"- **{verdict}** {e['title']} ({e['url']}): {why}\n")
    if "--fix" in sys.argv and counts["gone"]:
        data["feeds"] = [e for e, verdict, _ in results if verdict != "gone"]
        json.dump(data, open(PATH, "w", encoding="utf-8"), indent=1, ensure_ascii=False)
        open(PATH, "a", encoding="utf-8").write("\n")
        print("Removed the feeds that are gone.")


if __name__ == "__main__":
    main()
