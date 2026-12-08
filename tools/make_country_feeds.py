import sys, json, re, html, urllib.request, urllib.parse, xml.etree.ElementTree as ET
out = sys.argv[1]
names = ["Australia","Bangladesh","Brazil","Canada","Germany","Spain","France","United Kingdom","Hong Kong SAR China","Indonesia","Ireland","India","Iran","Italy","Japan","Myanmar (Burma)","Mexico","Nigeria","Philippines","Pakistan","Poland","Russia","Ukraine","United States","South Africa"]
NICE = {"sebi.gov.in": "SEBI", "thehindu.com": "The Hindu", "indiatoday.in": "India Today", "indianexpress.com": "The Indian Express",
 "news18.com": "News18", "dnaindia.com": "DNA India", "firstpost.com": "Firstpost", "business-standard.com": "Business Standard",
 "moneycontrol.com": "Moneycontrol", "economictimes.indiatimes.com": "The Economic Times", "oneindia.com": "Oneindia",
 "thehindubusinessline.com": "The Hindu BusinessLine", "gujaratsamachar.com": "Gujarat Samachar (ગુજરાતી)", "maharashtratimes.com": "Maharashtra Times (मराठी)",
 "loksatta.com": "Loksatta (मराठी)", "lokmat.news18.com": "News18 Lokmat (मराठी)", "amarujala.com": "Amar Ujala (हिन्दी)",
 "navbharattimes.indiatimes.com": "Navbharat Times (हिन्दी)", "api.patrika.com": "Patrika (हिन्दी)", "jansatta.com": "Jansatta (हिन्दी)",
 "feed.livehindustan.com": "Live Hindustan (हिन्दी)", "bhaskar.com": "Dainik Bhaskar (हिन्दी)", "divyabhaskar.co.in": "Divya Bhaskar (ગુજરાતી)",
 "NDTV News - Topstories": "NDTV", "BBC News - India": "BBC News, India", "India | The Guardian": "The Guardian, India"}
BRANDS = {"huffpost.com": "HuffPost", "huffingtonpost.com": "HuffPost", "washingtonpost.com": "The Washington Post", "latimes.com": "Los Angeles Times",
 "cnbc.com": "CNBC", "politico.com": "Politico", "wsj.com": "The Wall Street Journal", "a.dj.com": "The Wall Street Journal", "foxnews.com": "Fox News", "cnn.com": "CNN",
 "bbci.co.uk": "BBC News", "theguardian.com": "The Guardian", "dailymail.co.uk": "Daily Mail", "express.co.uk": "Daily Express", "nytimes.com": "The New York Times",
 "abc.net.au": "ABC News (Australia)", "smh.com.au": "The Sydney Morning Herald", "cbc.ca": "CBC News", "theglobeandmail.com": "The Globe and Mail", "reuters.com": "Reuters",
 "aljazeera.com": "Al Jazeera", "news.com.au": "news.com.au", "independent.co.uk": "The Independent", "rte.ie": "RTÉ News", "irishtimes.com": "The Irish Times",
 "dawn.com": "Dawn", "thenews.com.pk": "The News International", "japantimes.co.jp": "The Japan Times", "scmp.com": "South China Morning Post", "yahoo.com": "Yahoo News"}
res = []
for n in names:
    u = "https://raw.githubusercontent.com/spians/awesome-RSS-feeds/master/countries/with_category/" + urllib.parse.quote(n) + ".opml"
    try:
        data = urllib.request.urlopen(u, timeout=25).read().decode("utf-8", "replace")
    except Exception as e:
        print("skip", n, e); continue
    feeds = []
    for tag in re.findall(r"<outline\b[^>]*xmlUrl=[^>]*>", data):
        at = dict(re.findall(r'(\w+)="([^"]*)"', tag))
        x = at.get("xmlUrl")
        if not x: continue
        x = html.unescape(x)
        t = re.sub(r"\s+", " ", html.unescape(html.unescape(at.get("title") or at.get("text") or ""))).strip()
        t = re.split(r" [\-|:,] | – | : ", t)[0].strip() if len(t) > 44 else t
        d = re.sub(r"\s+", " ", html.unescape(html.unescape(at.get("description") or ""))).strip()
        d = "" if d == t else (d[:107] + "…" if len(d) > 110 else d)
        if "feeds.bbci.co.uk" in x: x = x.replace("http://", "https://")
        host = urllib.parse.urlparse(x).netloc.lower().removeprefix("www.")
        t = NICE.get(host) or NICE.get(t) or t
        if len(t) > 34 or t.lower() in ("home page", "home", "news", "rss", "top stories news", "india news"):
            t = re.split(r" [\-|:,–] |: | \| ", t)[0].strip()
            if len(t) > 34 or len(t) < 3 or t.lower() in ("home page", "home", "news", "rss"): t = host
        if re.match(r"(?i)^(world|news|home|top|latest|headlines|u\.?s\.?|uk|national|politics|business|front ?page|breaking|playbook|rss)\b", t) and host not in NICE:
            base = [b for b in host.split(".") if b not in ("feeds", "rss", "feed", "www", "feedproxy", "api", "rssfeeds")]
            site = ".".join(base[-3:]) if len(base) >= 3 and base[-2] in ("co", "com", "net", "org", "gov", "ac") and len(base[-1]) == 2 else ".".join(base[-2:])
            t = BRANDS.get(site) or BRANDS.get(".".join(base[-2:])) or (t if site.split(".")[0] in t.lower().replace(" ", "") else (site if len(t) > 24 else t + " · " + site))
        if not t.strip(): t = host
        feeds.append([t[:40], x, d])
    res.append({"name": {"Hong Kong SAR China": "Hong Kong", "Myanmar (Burma)": "Myanmar"}.get(n, n), "feeds": feeds})
    print(n, len(feeds))
json.dump({"source": "github.com/plenaryapp/awesome-rss-feeds (CC0)", "countries": res}, open(out, "w"), ensure_ascii=False, separators=(",", ":"))
