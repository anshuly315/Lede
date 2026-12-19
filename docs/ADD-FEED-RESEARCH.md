# Add Feed: research report and plan

19 Dec 2026, branch `claude/project-thread-hb7am2`. Written for the owner's "Complete Add Feed, Universal
Discovery & Search-to-Feed" prompt (Part 2 deliverable and Stage 3 plan).

**How this was checked.** Licences, last activity and archive state come from the GitHub API, read
today. "Answers today" means a request from the laptop got a real answer today. Nothing here was
tried on the phone unless it says so.

---

## 1. What Lede has today (Stage 1)

| Area | Where | State |
|---|---|---|
| Add Feed screen | `brief/feeds/add/AddFeedPage.kt`, `AddFeedsDiscover.kt`, `AddFeedsTopics.kt` (grid) | Header, OPML, Add box, 8-tile grid, "New feeds go to" |
| Shared discovery groundwork | `brief/discover/Discovery.kt` (DiscoveryProvider, Capability, SearchSpec), `VirtualFeeds.kt` | Exists; few tabs use it yet |
| Feeds Lede builds itself | `VirtualFeeds` + markers in the feed address (`#lede-tg=`, `#lede-search=`, `#lede-web`) | Kept as ordinary feed rows, so read/unread, stars, folders and the normal sync all work. **No database change was needed, and none is planned.** |
| Describe | `DescribePane` | Lede's own list first, then "Search further" (local AI picks + YouTube, Reddit, newsletters, Bluesky) |
| YouTube | `brief/discover/YouTubeSearch.kt` (NewPipeExtractor) | Channels, videos, playlists, live; newest; date; saved searches |
| Reddit | `RedditFeed.kt`, `RedditKey.kt`, `LemmyProvider.kt` | Blocked without an app key since late 2025; Lemmy works |
| Podcasts | `PodcastDirectory.kt` | Apple directory + Podcast Index (needs the owner's key) |
| Letters | `AddFeedsDiscover.kt` | All / Substack / Medium / Ghost, Kill the Newsletter |
| Telegram | `TelegramFeed.kt` | Public channels via `t.me/s/`, several channels as one feed, word filters |
| Web page | `AddFeedsWeb.kt`, `WebFeedAi.kt`, `brief/feeds/JsonFeed.kt` | Own story finder, JSON Feed, AI help, "Try RSS-Bridge" |
| Countries | `CountryFeeds.kt`, `assets/country_feeds.json` | 25 countries, 256 feeds (awesome-rss-feeds, CC0) |
| Google News | `brief/foryou/GoogleNews.kt` | 5 editions (India en/hi, US, UK, World); search feeds; topic folders |
| Catalogue | `assets/feed_catalogue.json` | 759 sites, each with a language (728 English, 31 others) |
| Local AI | `GemmaSummarizer` | `answer(system, user)`; used by Describe, Web page, topic folders |
| Background sync | Read You's existing sync worker | Virtual feeds ride on it; no second scheduler |

---

## 2. Projects studied (licence and activity checked today)

| Project | Licence | Last push | Use for Lede |
|---|---|---|---|
| RSSNext/Folo | AGPL-3.0 | 18 Dec 2026 | Ideas only: discovery flow, RSSHub use, newsletter inbox, list views. No code (AGPL, web/TS). |
| DIYgod/RSSHub | AGPL-3.0 | 19 Dec 2026 | As a **service** the owner points Lede at (his own address). Route list is the reference for Telegram, YouTube, Reddit, sites. Public `rsshub.app` answered **403** today, so Lede must not depend on it. |
| RSS-Bridge | Unlicense | 18 Dec 2026 | Already used as a fallback for Web page. Add an "own address" setting. |
| SearXNG | AGPL-3.0 | 18 Dec 2026 | As a **service**: `/search?format=json&language=xx&categories=news`. A public instance answered JSON today, but many turn JSON off; only an address the owner sets. |
| FreshRSS | AGPL-3.0 | 19 Dec 2026 | Ideas only: saved searches as labels, filter syntax (`intitle:`, `-word`), feed pausing. |
| NewPipe / NewPipeExtractor | GPL-3.0 | 15–17 Dec 2026 | Extractor already in Lede (licence fits Lede's GPL-3.0). It accepts a content country and language, which the Places & languages tab can pass on. |
| PipePipe | GPL-3.0 | 18 Dec 2026 | Reference for search filters and Shorts handling. |
| dreddit | MIT | 14 Feb 2026 | Small, quiet; reference for listing and sort parameters. |
| Redditek | no licence | Jan 2022 | **Not usable**: no licence, dead. |
| AntennaPod | GPL-3.0 | 19 Dec 2026 | Reference for Podcast Index and Apple search, `fyyd` as a third directory. |
| Kill the Newsletter (leafac) | MIT | 17 Dec 2026 | Already linked; could support an own address. |
| tdlib/td | BSL-1.0 | 10 Dec 2026 | Only for a Telegram sign-in (Mode B). Large native library; needs the owner's own API ID/hash. On hold until the owner decides. |
| Telegram-X | GPL-3.0 | 18 Dec 2026 | Reference for TDLib search. |
| Pingogram | GPL-3.0 | 19 Dec 2026 | Reference for TDLib in Compose. |
| FreshRSS TelegramChannels ext. | MIT | 28 Nov 2026 | Same method as Lede's `t.me/s/` reader; confirms it. |
| awesome-rss-feeds (Plenary) | CC0-1.0 | 5 Oct 2026 | Already the Countries list. |

**Licence rule for Lede.** Lede is GPL-3.0 (from Read You). GPL and MIT/BSD/Unlicense/CC0 code can
come in with credit. AGPL projects (RSSHub, SearXNG, Folo, FreshRSS) are used **only as services
over the network or as ideas**, never by copying their code. The credits in Help & info stay as they are.

---

## 3. Services checked today

| Service | Result | Needs |
|---|---|---|
| `t.me/s/<channel>` | 200 | nothing |
| Google News `rss?hl=&gl=&ceid=` | Works for many country + language pairs (list below) | nothing |
| Apple podcast search `country=IN` | 200 | nothing |
| Lemmy search | 200 | nothing |
| RSS-Bridge public | 200 | nothing (own address better) |
| SearXNG public JSON (searx.be) | 200 | an address the owner sets; public ones change |
| rsshub.app | **403** | own RSSHub address |
| Reddit JSON/RSS | **403/404** (blocked) | Reddit app key, approval-based since late 2025 |
| Podcast Index | key | free key the owner registers; it has a language filter on trending |

**Google News editions (checked 19 Dec, slowly, by each feed's own language tag and by comparing headlines).**
Google answers *any* pair, but for pairs it doesn't have it quietly sends another edition (Japan + Hindi
returns India's Hindi news; Nepal + English returns US news). Rapid requests also get a "Sorry" page, which
looked like "no edition" in the first check. Real editions found:
India in English, Hindi, Bengali, Marathi, Tamil, Telugu, Malayalam, Gujarati, Punjabi (Kannada, Urdu, Odia
and Assamese fall back to Hindi); about 60 countries in their main languages, plus English in Israel,
Indonesia, Canada and much of Africa. Not real: Japan/Hong Kong/Bangladesh/Gulf in English, Pakistan in
Urdu, Sri Lanka, Nepal, Myanmar, Iran. The list is in `PlacesLanguages.kt`.

So **Google News is the backbone for "country + language" news**: one search feed per pair, no key, and it
already works with Lede's search feeds and topic folders. Where a pair has no edition, Lede says so and
falls back to the catalogue and SearXNG.

---

## 4. What to build natively vs reuse

| Need | Plan |
|---|---|
| Country + language news | Google News editions (native, already used) + country list (CC0) + catalogue language field |
| Language for YouTube | NewPipeExtractor's content country/language (already a dependency) |
| Language for podcasts | Apple `country=` + Podcast Index `lang=` when a key is set |
| Telegram / Reddit / sites through a proxy | Owner's own RSSHub / RSS-Bridge address in settings; Lede builds route links |
| Web search for sources | Owner's own SearXNG address; off when blank |
| Saved searches | Keep the "virtual feed in the address" method; add one editor for all of them |
| AI | The existing local model only: suggest words in the chosen language, name feeds. Never changes a search by itself. |

---

## 5. Limits to tell the owner plainly

- **Reddit** needs his app key; without it only Lemmy works.
- **Telegram** without sign-in only reads channels' public pages: no global post search.
- **Language of a site ≠ language of every article.** Lede labels a source by its main language only.
- **Google News** feeds hold about 30–100 recent stories and their links go through Google.
- Public RSSHub/SearXNG instances block or change; Lede only uses addresses the owner types in.
- A database change is **not** needed for any of this; saved-search settings live in the feed address
  and a small prefs file, like topic folders.

---

## 6. Roadmap (each step: mockup → owner's OK → build → phone check)

1. **Places & languages** (one tab, replaces Countries). *Done 19 Dec (3b0ce52a).*
2. **Own services settings:** RSSHub, RSS-Bridge, SearXNG addresses (Advanced settings › Your own services). *Built 19 Dec:* SearXNG finds Telegram channels, news sites for languages Google News lacks (Places) and sites for Describe; RSS-Bridge replaces the public one; an RSSHub route in the Add box becomes a feed, and the Telegram tab offers "Follow through your RSSHub". (Automatic fallback of a failing channel to RSSHub was left out: it would change how feeds refresh.)
3. **Pick several, Add selected** on every result list; better loading and error states. *Built 19 Dec:* "Select" on result headings, a bar with Add N / Make a folder; loading rows; "needs a key", "didn't answer" (Retry) and "nothing found" said apart; Describe shows each source as it answers.
4. **One saved-search editor:** name, words, leave-out words, place, language, pause, edit, delete. *Built 19 Dec (round 24): Edit search on any saved search's sheet (Google News, YouTube, Reddit, Telegram, topic folders), a Saved searches list in Add feeds, Pause (refresh skips paused feeds). Saving changes the address in place, so stories stay.*
5. **Describe across sources** with source toggles, results arriving per source, one combined folder. *Built 19 Dec (round 26): source chips (remembered), Google News search, podcasts and Telegram (SearXNG) added; "Make one folder from these": the AI ticks the best across sources and names the folder, which can also be a topic folder.*
6. **Telegram batch 2:** channel search via SearXNG/RSSHub, channel cards, media-only feeds. *Built 19 Dec (round 27): channel cards (picture, subscribers, about, posts per week), "See the channel", Keep posts (all / with pictures / with links / text only), kept when a search is edited.*
7. **YouTube Shorts and language;** podcasts by language; Buttondown and Beehiiv newsletters. *Built 19 Dec (round 30): YouTube Shorts chip (two-up tiles; from YouTube's own web search with its Shorts filter, since NewPipe's search leaves Shorts out), No Shorts, a Language chip (YouTube ranks it first; no strict filter), hold a result to follow a channel's videos only / Shorts only / live only (its UULF/UUSH/UULV playlist feeds), saved searches keep Shorts and language; Podcasts language chip (from Places & languages) checks each show's own feed (shows that state no language are judged by the script of their name), Podcast Index's language field when a key is set; Buttondown links become feeds, Beehiiv pages are checked for a feed (else "By email"), both searched through your SearXNG.*
8. **Web page:** sitemaps, leave-out words, pick page parts yourself (advanced). *Built 19 Dec (round 33): "Leave out stories with…" words (kept in the address as -word, applied at every refresh); the site's sitemap (robots.txt and the usual places, news sitemaps first; a sitemap index reads its newest sitemap; titles made from addresses when it has none) offered as "Follow the sitemap", or "turns away readers" when blocked; "Pick the list yourself" lists the groups of similar links with samples.*

Telegram sign-in (TDLib) stays on hold until the owner decides on an online account.
