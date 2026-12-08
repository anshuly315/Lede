#!/usr/bin/env python3
"""Builds app/src/main/assets/interests.json for the first-run "What do you read about?" page.

Source: NewsBlur's Android app (MIT), clients/android/NewsBlur/app/src/main/assets/
onboarding_catalog.json (50 interests, up to 15 feeds each) and onboarding_exclusions.json
(addresses NewsBlur itself leaves out of an interest). Usage:

    python3 tools/make_interests.py <onboarding_catalog.json> <onboarding_exclusions.json>

Output: a list, in the order the page shows it, of
    {"key": "technology", "name": "Technology", "feeds": [{"u": address, "t": title, "k": kind}]}
with kind one of rss, youtube, reddit, podcast, newsletter.
"""
import json, re, sys

NAMES = {
    "psychology & mental health": "Psychology", "food & cooking": "Food", "film & television": "Film & TV",
    "health & fitness": "Health", "books & reading": "Books", "space & astronomy": "Space",
    "environment & sustainability": "Environment", "pets & animals": "Pets", "law & legal": "Law",
    "automotive": "Cars", "news & politics": "News & politics", "arts & culture": "Arts & culture",
    "anime & manga": "Anime & manga", "career & job market": "Careers", "comedy & humor": "Humour",
    "cryptocurrency & web3": "Crypto", "data science & analytics": "Data science", "diy & crafts": "DIY & crafts",
    "entrepreneurship & startups": "Startups", "fashion & beauty": "Fashion & beauty",
    "hobbies & collections": "Hobbies", "home & garden": "Home & garden",
    "internet culture & social media": "Internet culture", "military & defense": "Defence",
    "productivity & organization": "Productivity", "relationships & dating": "Relationships",
    "religion & spirituality": "Religion", "weather & climate": "Weather & climate",
    "wellness & self-care": "Wellness", "true crime": "True crime", "real estate": "Property",
}
# The ones most people look for come first; the rest follow by name.
FIRST = ["technology", "science", "psychology & mental health", "finance", "food & cooking", "travel", "sports",
         "news & politics", "health & fitness", "books & reading", "film & television", "music", "gaming",
         "photography", "space & astronomy", "history"]


def main():
    catalogue = json.load(open(sys.argv[1], encoding="utf-8"))
    excluded = json.load(open(sys.argv[2], encoding="utf-8"))
    keys = [k for k in FIRST if k in catalogue] + sorted(k for k in catalogue if k not in FIRST)
    out = []
    for key in keys:
        drop = set(excluded.get(key, []))
        feeds, seen = [], set()
        for f in catalogue[key]:
            url = f["url"].strip()
            if url in drop or url in seen or not url.startswith(("http://", "https://")):
                continue
            seen.add(url)
            title = re.sub(r"\s+", " ", f["title"]).strip()
            feeds.append({"u": url, "t": title or url, "k": f.get("source", "rss")})
        if feeds:
            out.append({"key": key, "name": NAMES.get(key, key[:1].upper() + key[1:]), "feeds": feeds})
    path = "app/src/main/assets/interests.json"
    json.dump(out, open(path, "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
    print(len(out), "interests,", sum(len(i["feeds"]) for i in out), "feeds ->", path)


if __name__ == "__main__":
    main()
