# Credits and licences

Lede is free software under the [GNU GPL 3.0](../LICENSE). It stands on the work of many people; thank you all.

## Where Lede comes from

Lede grew out of [Brief You](https://github.com/Humorist2601/BriefYou), itself a fork of
[Read You](https://github.com/ReadYouApp/ReadYou) by Ashinch and contributors. Thanks to them, and to
the projects Lede learnt from: [Kyant's Backdrop](https://github.com/Kyant0/AndroidLiquidGlass)
(glass), [Capy Reader](https://github.com/jocmp/capyreader) (compact bar) and
[Lobe Icons](https://github.com/lobehub/lobe-icons) (AI provider logos, MIT).

## Code, designs and ideas

Glass and motion ideas come from [SimpMusic](https://github.com/maxrave-dev/SimpMusic) (liquid
glass, sliding tab bar; GPL-3.0), Kyant's [backdrop](https://github.com/Kyant0/AndroidLiquidGlass)
library, and [Feeder](https://github.com/spacecowboy/Feeder) (thumbnails from the article page, model
lookup for online AI; GPL-3.0).
The catalogue draws on [ZetFeed](https://zetfeed.com/feeds), [RSS Aggregator](https://rssaggregator.com/) and
ResearchBuzz's [GLAM RSS feeds](https://github.com/ResearchBuzz/GLAM-RSS-feeds).
Batch E's motion is adapted from [Zenith](https://github.com/rezapranata089-bit/Zenith) (the hold menu,
the article growing from its row, the dock; GPL-3.0) and [GlassCast](https://github.com/anixitea/GlassCast-for-Android)
(the hold menu's look; GPL-3.0), with the bottom bar's spring pill, its glow and Discover's picture
colours after [SolCube](https://github.com/HerrKaizer/SolCube) (ideas only, no code copied).
The 9 Dec motion is ported from iOS libraries in the
[fantastic-ios-animation](https://github.com/roberthein/fantastic-ios-animation) list, all MIT-licensed:
AMWaveTransition and BubbleTransition (Andrea Mazzini), JTNumberScrollAnimatedView (Jonathan Tribouharet),
DisplaySwitcher and Koloda (Yalantis), folding-cell, preview-transition and animated-tab-bar (Ramotion),
RQShineLabel (gk), DOFavoriteButton (Daiki Okumura), ZFDragableModalTransition (Amornchai Kanokpullwad),
SwiftMessages (SwiftKick Mobile), DGElasticPullToRefresh (Danil Gontovnik), TKRubberIndicator (TBXark),
TKSubmitTransition (Takuya Okamoto), SAConfettiView (Sudeep Agarwal), PopMenu (Cali Castle),
and TOMSMorphingLabel (Tom König) with LTMorphingLabel (Lex Tang); the flip-in hold menu follows Yalantis'
Context-Menu.iOS (Apache-2.0). Their timings, curves and keyframes were rewritten in Compose, with no iOS code
shipped (licences in `app/src/main/assets/licenses/MotionLibraries-MIT.txt`). The second batch follows
[Material-Animations](https://github.com/lgvalle/Material-Animations) (Luis G. Valle, MIT), Facebook's Shimmer (BSD),
CHTCollectionViewWaterfallLayout (Nelson Tai), TLMotionEffect (Javier Venegas) and JSAnimatedImagesView (Javier Soto),
all MIT, plus ideas only from [YouXianMing's Animations](https://github.com/YouXianMing/Animations), which has no
licence, so none of its code was used. The gestures and haptics batch follows compose-flight, android/platform-samples'
haptics samples (both Apache-2.0) and nanihadesuka's LazyColumnScrollbar (MIT), rewritten.
Podcast search and charts follow [GlassCast](https://github.com/anixitea/GlassCast-for-Android)'s use of
Apple's iTunes Search API (GPL-3.0). Layouts studied by looking at other apps, with no code copied:
Inoreader (Discover and Add feeds), NewsBlur (source cards, Web Feed, Google News), Smart RSS (Help & about,
Languages, the list widget) and FeedMe (the View menu).

The catalogue of newsletters, subreddits, podcasts, YouTube channels and sites with their categories
and reader counts is [NewsBlur](https://github.com/samuelclay/NewsBlur)'s popular-feeds list (MIT;
licence in `app/src/main/assets/licenses`). Ideas from the [RSS toolbox](https://toolbox.rss.here.now/):
Kill the Newsletter, RSS-Bridge, Feed Canary (the broken-feed note) and Podcast Index.

Merriweather, Noto, Alegreya, PT Serif, IBM Plex Sans and Lato are under the SIL Open Font License, Roboto and
Roboto Slab under Apache 2.0, Ubuntu under the Ubuntu Font Licence (all from github.com/google/fonts).
The country lists are from the Plenary app's [awesome-rss-feeds](https://github.com/plenaryapp/awesome-rss-feeds) (CC0). The article repairs follow [Feedsweep](https://github.com/macieklamberski/feedsweep).
The topic icons in Add feeds are Microsoft's [Fluent Emoji](https://github.com/microsoft/fluentui-emoji)
(3D, MIT) and the source buttons' icons its
[Fluent UI System Icons](https://github.com/microsoft/fluentui-system-icons) (MIT; both licences in
`app/src/main/assets/licenses`); the YouTube, Reddit and Bluesky marks are from
[Simple Icons](https://github.com/simple-icons/simple-icons) (CC0) and belong to their owners. The Explore topics
covers are drawn for Lede ([photo credits](photo-credits.md)).
