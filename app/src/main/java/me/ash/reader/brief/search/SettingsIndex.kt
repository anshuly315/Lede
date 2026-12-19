// Brief You: generated list of settings for the settings search (see tools/settings_index.py).
package me.ash.reader.brief.search

import me.ash.reader.R
import me.ash.reader.ui.page.nav3.key.Route

/** One searchable setting: its name, an optional description, the page it is on, and that page's path. */
class SettingsEntry(val title: Int, val desc: Int?, val route: Route, val page: Int, val path: List<Int>)

object SettingsIndex {
    val entries: List<SettingsEntry> = listOf(
        SettingsEntry(R.string.interaction, null, Route.Interaction, R.string.interaction, listOf()),
        SettingsEntry(R.string.color_and_style, null, Route.ColorAndStyle, R.string.color_and_style, listOf()),
        SettingsEntry(R.string.dark_theme, null, Route.DarkTheme, R.string.dark_theme, listOf(R.string.color_and_style)),
        SettingsEntry(R.string.feeds_page, null, Route.FeedsPageStyle, R.string.feeds_page, listOf()),
        SettingsEntry(R.string.lists_page, null, Route.FlowPageStyle, R.string.lists_page, listOf(R.string.hidden_settings)),
        SettingsEntry(R.string.bottom_bar, null, Route.BottomBar, R.string.lede_bar_and_buttons, listOf()),
        SettingsEntry(R.string.reading_page, null, Route.ReadingPageStyle, R.string.reading_page, listOf(R.string.color_and_style)),
        SettingsEntry(R.string.bold_characters, null, Route.ReadingBoldCharacters, R.string.bold_characters, listOf(R.string.color_and_style, R.string.reading_page)),
        SettingsEntry(R.string.title, null, Route.ReadingPageTitle, R.string.title, listOf(R.string.color_and_style, R.string.reading_page)),
        SettingsEntry(R.string.text, null, Route.ReadingPageText, R.string.text, listOf(R.string.color_and_style, R.string.reading_page)),
        SettingsEntry(R.string.images, null, Route.ReadingPageImage, R.string.images, listOf(R.string.color_and_style, R.string.reading_page)),
        SettingsEntry(R.string.videos, null, Route.ReadingPageImage, R.string.videos, listOf(R.string.color_and_style, R.string.reading_page)),
        SettingsEntry(R.string.ai_settings, null, Route.AiModel, R.string.ai_settings, listOf()),
        SettingsEntry(R.string.filters_settings, null, Route.Filters, R.string.filters_settings, listOf()),
        SettingsEntry(R.string.stats_title, null, Route.ReadingStats, R.string.stats_title, listOf()),
        SettingsEntry(R.string.tips_and_support, null, Route.TipsAndSupport, R.string.tips_and_support, listOf()),
        SettingsEntry(R.string.lede_refresh_and_accounts, null, Route.Accounts, R.string.lede_refresh_and_accounts, listOf()),
        SettingsEntry(R.string.initial_page, null, Route.Notifications, R.string.start_and_feeds, listOf(R.string.start_and_feeds)),
        SettingsEntry(R.string.initial_filter, null, Route.Notifications, R.string.start_and_feeds, listOf(R.string.start_and_feeds)),
        SettingsEntry(R.string.hide_empty_groups, null, Route.FeedsPageStyle, R.string.feeds_page, listOf(R.string.feeds_page)), // Lede (19 Dec): moved
        SettingsEntry(R.string.swipe_to_start, null, Route.Interaction, R.string.interaction, listOf(R.string.interaction)),
        SettingsEntry(R.string.swipe_to_end, null, Route.Interaction, R.string.interaction, listOf(R.string.interaction)),
        SettingsEntry(R.string.mark_as_read_on_scroll, null, Route.Interaction, R.string.interaction, listOf(R.string.interaction)),
        SettingsEntry(R.string.pull_from_bottom, null, Route.Interaction, R.string.interaction, listOf(R.string.interaction)),
        SettingsEntry(R.string.initial_open_app, null, Route.Interaction, R.string.interaction, listOf(R.string.interaction)),
        SettingsEntry(R.string.open_link_specific_browser, null, Route.Interaction, R.string.interaction, listOf(R.string.interaction)),
        SettingsEntry(R.string.shared_content, null, Route.Interaction, R.string.interaction, listOf(R.string.interaction)),
        SettingsEntry(R.string.player_mark_read, null, Route.Interaction, R.string.interaction, listOf(R.string.interaction)),
        SettingsEntry(R.string.player_read_aloud_voice, R.string.player_read_aloud_voice_desc, Route.Interaction, R.string.interaction, listOf(R.string.interaction)),
        SettingsEntry(R.string.triage_auto_action, null, Route.Notifications, R.string.start_and_feeds, listOf(R.string.start_and_feeds)),
        SettingsEntry(R.string.triage_auto_delay_setting, null, Route.Notifications, R.string.start_and_feeds, listOf(R.string.start_and_feeds)),
        SettingsEntry(R.string.dark_theme, null, Route.ColorAndStyle, R.string.color_and_style, listOf(R.string.color_and_style)),
        SettingsEntry(R.string.basic_fonts, null, Route.ColorAndStyle, R.string.color_and_style, listOf(R.string.color_and_style)),
        SettingsEntry(R.string.lists_page, R.string.lists_page_desc, Route.ColorAndStyle, R.string.color_and_style, listOf(R.string.color_and_style)),
        SettingsEntry(R.string.bottom_bar, R.string.bottom_bar_page_desc, Route.ColorAndStyle, R.string.color_and_style, listOf(R.string.color_and_style)),
        SettingsEntry(R.string.reading_page, null, Route.ColorAndStyle, R.string.color_and_style, listOf(R.string.color_and_style)),
        SettingsEntry(R.string.primary_color, null, Route.ColorAndStyle, R.string.color_and_style, listOf(R.string.color_and_style)),
        SettingsEntry(R.string.glass_effect_title, null, Route.ColorAndStyle, R.string.color_and_style, listOf(R.string.color_and_style)),
        SettingsEntry(R.string.glass_refraction, null, Route.ColorAndStyle, R.string.color_and_style, listOf(R.string.color_and_style)),
        SettingsEntry(R.string.glass_reading, null, Route.ColorAndStyle, R.string.color_and_style, listOf(R.string.color_and_style)),
        SettingsEntry(R.string.glass_outline, null, Route.ColorAndStyle, R.string.color_and_style, listOf(R.string.color_and_style)),
        SettingsEntry(R.string.amoled_dark_theme, null, Route.DarkTheme, R.string.dark_theme, listOf(R.string.color_and_style, R.string.dark_theme)),
        SettingsEntry(R.string.tonal_elevation, null, Route.FeedsPageStyle, R.string.feeds_page, listOf(R.string.feeds_page)),
        SettingsEntry(R.string.always_expand, null, Route.FeedsPageStyle, R.string.feeds_page, listOf(R.string.feeds_page)),
        SettingsEntry(R.string.feed_favicons, null, Route.FlowPageStyle, R.string.lists_page, listOf(R.string.hidden_settings, R.string.lists_page)),
        SettingsEntry(R.string.feed_names, null, Route.FlowPageStyle, R.string.lists_page, listOf(R.string.hidden_settings, R.string.lists_page)),
        SettingsEntry(R.string.article_images, null, Route.FlowPageStyle, R.string.lists_page, listOf(R.string.hidden_settings, R.string.lists_page)),
        SettingsEntry(R.string.article_desc, null, Route.FlowPageStyle, R.string.lists_page, listOf(R.string.hidden_settings, R.string.lists_page)),
        SettingsEntry(R.string.article_date, null, Route.FlowPageStyle, R.string.lists_page, listOf(R.string.hidden_settings, R.string.lists_page)),
        SettingsEntry(R.string.article_date_sticky_header, null, Route.FlowPageStyle, R.string.lists_page, listOf(R.string.hidden_settings, R.string.lists_page)),
        SettingsEntry(R.string.grey_out_articles, null, Route.FlowPageStyle, R.string.lists_page, listOf(R.string.hidden_settings, R.string.lists_page)),
        SettingsEntry(R.string.sort_unread_articles, null, Route.FlowPageStyle, R.string.lists_page, listOf(R.string.hidden_settings, R.string.lists_page)),
        SettingsEntry(R.string.list_look_shorten, null, Route.FlowPageStyle, R.string.lists_page, listOf(R.string.hidden_settings, R.string.lists_page)),
        SettingsEntry(R.string.style, null, Route.BottomBar, R.string.lede_bar_and_buttons, listOf(R.string.lede_bar_and_buttons)),
        SettingsEntry(R.string.horizontal_padding, null, Route.BottomBar, R.string.lede_bar_and_buttons, listOf(R.string.lede_bar_and_buttons)),
        SettingsEntry(R.string.bottom_bar_compact, null, Route.BottomBar, R.string.lede_bar_and_buttons, listOf(R.string.lede_bar_and_buttons)),
        SettingsEntry(R.string.content_renderer, null, Route.ReadingPageStyle, R.string.reading_page, listOf(R.string.color_and_style, R.string.reading_page)),
        SettingsEntry(R.string.bold_characters, null, Route.ReadingPageStyle, R.string.reading_page, listOf(R.string.color_and_style, R.string.reading_page)),
        SettingsEntry(R.string.reading_fonts, null, Route.ReadingPageStyle, R.string.reading_page, listOf(R.string.color_and_style, R.string.reading_page)),
        SettingsEntry(R.string.auto_hide_toolbars, null, Route.ReadingPageStyle, R.string.reading_page, listOf(R.string.color_and_style, R.string.reading_page)),
        SettingsEntry(R.string.title, R.string.title_desc, Route.ReadingPageStyle, R.string.reading_page, listOf(R.string.color_and_style, R.string.reading_page)),
        SettingsEntry(R.string.text, R.string.text_desc, Route.ReadingPageStyle, R.string.reading_page, listOf(R.string.color_and_style, R.string.reading_page)),
        SettingsEntry(R.string.images, R.string.images_desc, Route.ReadingPageImage, R.string.reading_page, listOf(R.string.color_and_style, R.string.reading_page)),
        SettingsEntry(R.string.videos, R.string.videos_desc, Route.ReadingPageImage, R.string.reading_page, listOf(R.string.color_and_style, R.string.reading_page)),
        SettingsEntry(R.string.tonal_elevation, null, Route.ReadingPageStyle, R.string.reading_page, listOf(R.string.color_and_style, R.string.reading_page)),
        SettingsEntry(R.string.tidy_newsletters, R.string.tidy_newsletters_desc, Route.ReadingPageStyle, R.string.reading_page, listOf(R.string.color_and_style, R.string.reading_page)),
        SettingsEntry(R.string.use_bold_characters, null, Route.ReadingBoldCharacters, R.string.bold_characters, listOf(R.string.color_and_style, R.string.reading_page, R.string.bold_characters)),
        SettingsEntry(R.string.bold, null, Route.ReadingPageTitle, R.string.title, listOf(R.string.color_and_style, R.string.reading_page, R.string.title)),
        SettingsEntry(R.string.upper_case, null, Route.ReadingPageTitle, R.string.title, listOf(R.string.color_and_style, R.string.reading_page, R.string.title)),
        SettingsEntry(R.string.alignment, null, Route.ReadingPageTitle, R.string.title, listOf(R.string.color_and_style, R.string.reading_page, R.string.title)),
        SettingsEntry(R.string.font_size, null, Route.ReadingPageText, R.string.text, listOf(R.string.color_and_style, R.string.reading_page, R.string.text)),
        SettingsEntry(R.string.bold, null, Route.ReadingPageText, R.string.text, listOf(R.string.color_and_style, R.string.reading_page, R.string.text)),
        SettingsEntry(R.string.letter_spacing, null, Route.ReadingPageText, R.string.text, listOf(R.string.color_and_style, R.string.reading_page, R.string.text)),
        SettingsEntry(R.string.line_height_multiple, null, Route.ReadingPageText, R.string.text, listOf(R.string.color_and_style, R.string.reading_page, R.string.text)),
        SettingsEntry(R.string.horizontal_padding, null, Route.ReadingPageText, R.string.text, listOf(R.string.color_and_style, R.string.reading_page, R.string.text)),
        SettingsEntry(R.string.alignment, null, Route.ReadingPageText, R.string.text, listOf(R.string.color_and_style, R.string.reading_page, R.string.text)),
        SettingsEntry(R.string.rounded_corners, null, Route.ReadingPageImage, R.string.images, listOf(R.string.color_and_style, R.string.reading_page, R.string.images)),
        SettingsEntry(R.string.horizontal_padding, null, Route.ReadingPageImage, R.string.images, listOf(R.string.color_and_style, R.string.reading_page, R.string.images)),
        SettingsEntry(R.string.maximize, null, Route.ReadingPageImage, R.string.images, listOf(R.string.color_and_style, R.string.reading_page, R.string.images)),
        SettingsEntry(R.string.rounded_corners, null, Route.ReadingPageImage, R.string.videos, listOf(R.string.color_and_style, R.string.reading_page, R.string.videos)),
        SettingsEntry(R.string.horizontal_padding, null, Route.ReadingPageImage, R.string.videos, listOf(R.string.color_and_style, R.string.reading_page, R.string.videos)),
        SettingsEntry(R.string.maximize, null, Route.ReadingPageImage, R.string.videos, listOf(R.string.color_and_style, R.string.reading_page, R.string.videos)),
        SettingsEntry(R.string.ai_settings_article_prompt, null, Route.AiModel, R.string.ai_settings, listOf(R.string.ai_settings)),
        SettingsEntry(R.string.ai_settings_gist_prompt, null, Route.AiModel, R.string.ai_settings, listOf(R.string.ai_settings)),
        SettingsEntry(R.string.ai_settings_card_prompt, null, Route.AiModel, R.string.ai_settings, listOf(R.string.ai_settings)),
        SettingsEntry(R.string.filters_reset_undone, null, Route.Filters, R.string.filters_settings, listOf(R.string.filters_settings)),
        SettingsEntry(R.string.filters_add_watched, null, Route.Filters, R.string.filters_settings, listOf(R.string.filters_settings)),
        SettingsEntry(R.string.filters_add_keyword, null, Route.Filters, R.string.filters_settings, listOf(R.string.filters_settings)),
        SettingsEntry(R.string.bug_report, null, Route.TipsAndSupport, R.string.tips_and_support, listOf(R.string.tips_and_support)),
        SettingsEntry(R.string.add_accounts, R.string.add_accounts_desc, Route.Accounts, R.string.lede_refresh_and_accounts, listOf(R.string.lede_refresh_and_accounts)),
        SettingsEntry(R.string.auto_backup_title, null, Route.BackupMove, R.string.backup_and_move, listOf(R.string.backup_and_move)),
        SettingsEntry(R.string.auto_backup_folder, null, Route.BackupMove, R.string.backup_and_move, listOf(R.string.backup_and_move)),
        SettingsEntry(R.string.auto_backup_keep, null, Route.BackupMove, R.string.backup_and_move, listOf(R.string.backup_and_move)),
        SettingsEntry(R.string.auto_backup_now, null, Route.BackupMove, R.string.backup_and_move, listOf(R.string.backup_and_move)),
        SettingsEntry(R.string.backup_everything, null, Route.BackupMove, R.string.backup_and_move, listOf(R.string.backup_and_move)),
        SettingsEntry(R.string.restore_from_backup, null, Route.BackupMove, R.string.backup_and_move, listOf(R.string.backup_and_move)),
        SettingsEntry(R.string.offline_copies_title, null, Route.Accounts, R.string.lede_refresh_and_accounts, listOf(R.string.lede_refresh_and_accounts)),
    )

    /**
     * Lede: settings added after the generated list, written out by hand. [path] is where they live,
     * [words] are other words people type for them ("font", "dark", "API key"...).
     */
    class Extra(val title: String, val route: Route, val path: String, val words: String = "", val isPage: Boolean = false)

    val extras: List<Extra> = listOf(
        // Pages
        Extra("Pictures & videos", Route.ReadingPageImage, "Reading page › Advanced (hold)", "images videos photos pictures corners padding maximize full width", isPage = true), // Lede (13 Dec)
        Extra("Glass", Route.Glass, "Color and style", "liquid blur frosted crystal transparent effect", isPage = true),
        Extra("Read aloud", Route.ReadAloud, "", "voice speech tts listen speak audio", isPage = true),
        Extra("Widgets", Route.Widgets, "", "home screen widget headlines card briefing read later listen streak night day colours", isPage = true), // Lede (10 Dec)
        Extra("AI actions", Route.AiActions, "AI", "prompts templates explain", isPage = true),
        Extra("AI instructions", Route.BriefingPrompts, "AI", "daily brief", isPage = true),
        Extra("Saved words", Route.SavedWords, "Languages", "learn vocabulary flashcards", isPage = true),
        Extra("Languages", Route.Languages, "", "translate translation app language", isPage = true),
        Extra("Front page", Route.Briefing, "", "briefing brief digest summary of the day", isPage = true),
        Extra("For You", Route.ForYou, "", "recommendations interests", isPage = true),
        // Glass
        Extra("Look", Route.Glass, "Glass", "soft frosted crystal liquid preset"),
        Extra("Fine-tune", Route.Glass, "Glass", "blur frost tint saturation grain shine rim"),
        Extra("Refraction", Route.Glass, "Glass", "lens bend"),
        Extra("Stay readable", Route.Glass, "Glass", "contrast text legible"),
        Extra("Sliding tabs", Route.BottomBar, "Bar & buttons › Look (hold)", "animation pill bottom bar"),
        Extra("Bottom bar", Route.Glass, "Glass › Where the glass shows", "navigation"),
        Extra("Article page", Route.Glass, "Glass › Where the glass shows", "reading bar"),
        Extra("Floating buttons", Route.Glass, "Glass › Where the glass shows", "fab"),
        // Bottom bar
        Extra("Bar style", Route.BottomBar, "Bar & buttons", "compact icons labels navigation"),
        Extra("Icon to label gap", Route.BottomBar, "Bar & buttons", "space distance tab name"),
        Extra("Thickness", Route.BottomBar, "Bar & buttons", "height size"),
        Extra("Distance from the sides", Route.BottomBar, "Bar & buttons", "margin width"),
        Extra("Distance from the bottom", Route.BottomBar, "Bar & buttons", "margin"),
        Extra("Pill thickness", Route.BottomBar, "Bar & buttons › Article page bar", "reading bar height size"),
        // Lists page
        Extra("Find missing pictures", Route.FlowPageStyle, "Advanced › List defaults", "images thumbnails photos"),
        Extra("Group similar stories", Route.FlowPageStyle, "Advanced › List defaults", "duplicates cluster"),
        Extra("Pinch to resize the list", Route.FlowPageStyle, "Advanced › List defaults", "zoom gesture size"),
        // Interaction
        Extra("Haptics", Route.Interaction, "Gestures", "vibration vibrate haptic feedback strong light"),
        Extra("Notifications", Route.NotificationAlerts, "Startup & alerts › Notifications", "feeds notify alerts digest android when times watched words test"),
        // Lede (12 Dec): these live under Reading page › Advanced (hold), not in Gestures
        Extra("Play YouTube in Lede", Route.ReadingPageStyle, "Reading page › Advanced (hold) › YouTube", "video player"),
        Extra("Videos as cards", Route.ReadingPageStyle, "Reading page › Advanced (hold) › YouTube", "video thumbnail"),
        Extra("Autoplay videos in lists", Route.ReadingPageStyle, "Reading page › Advanced (hold) › YouTube", "video play inline list muted wifi auto play"),
        Extra("Swipe left", Route.Interaction, "Gestures", "gesture next article swipe between articles star share"),
        Extra("Swipe right", Route.Interaction, "Gestures", "gesture previous article swipe between articles star share"),
        Extra("Pull on the article", Route.Interaction, "Gestures", "gesture summary back"),
        Extra("Pull down at the top", Route.Interaction, "Gestures", "gesture summary close"),
        Extra("Pull up at the end", Route.Interaction, "Gestures", "gesture back list close"),
        Extra("Reopen the last article", Route.ReadingPageStyle, "Reading page › Advanced (hold)", "resume continue"),
        // AI
        Extra("Online AI", Route.AiModel, "AI", "api key gemini openai claude provider cloud base url"),
        Extra("Model", Route.AiModel, "AI › Online AI", "gemini gpt llm"),
        Extra("AI writes in", Route.AiModel, "AI model", "summary language translate summarise"),
        Extra("Auto AI action", Route.AiActions, "AI actions", "automatic summary when article opens"),
        Extra("Browse templates", Route.AiActions, "AI actions", "prompts"),
        Extra("AI picks after each refresh", Route.AiActions, "AI actions", "featured recommendations star"),
        // Read aloud
        Extra("Voice", Route.ReadAloud, "Read aloud", "speech tts accent"),
        Extra("Engine", Route.ReadAloud, "Read aloud", "speech engine tts google"),
        Extra("Lede's voices", Route.ReadAloud, "Read aloud", "piper kokoro kitten studio quick narrators natural light classic offline"),
        Extra("Mark as read button", Route.BottomBar, "Bar & buttons › Buttons", "mark all read floating corner where"), // Lede (19 Dec)
        Extra("AI button", Route.BottomBar, "Bar & buttons › Buttons", "gist triage spark sparkle floating where"), // Lede (19 Dec)
        Extra("AI button tap", Route.BottomBar, "Bar & buttons › Buttons", "gist card pop-out triage"), // Lede (19 Dec)
        Extra("Feeds page title", Route.FeedsPageStyle, "Feeds page", "logo name wordmark header top of feeds"), // Lede (12 Dec)
        Extra("Start page", Route.Notifications, "Startup & alerts", "open first discover front page start"),
        Extra("Pronunciation", Route.ReadAloud, "Read aloud", "say word name pronounce"),
        Extra("Equalizer", Route.ReadAloud, "Read aloud", "bass treble vocal warm sound"),
        Extra("Uneven layouts", Route.FlowPageStyle, "Advanced › List defaults › Article display mode (hold)", "pinboard masonry columns rhythm magazine cards text tiles"), // Lede (9 Dec)
        Extra("Folders show each feed's own look", Route.FlowPageStyle, "Advanced › List defaults › Article display mode (hold)", "mixed folder layout per feed"), // Lede (9 Dec)
        Extra("Two columns of stories on wide screens", Route.FlowPageStyle, "Advanced › List defaults › Article display mode (hold)", "tablet foldable landscape grid columns"), // Lede (adaptive UI)
        Extra("Navigation rail on wide screens", Route.FlowPageStyle, "Advanced › List defaults › Article display mode (hold)", "tablet foldable landscape rail sidebar"), // Lede (adaptive UI)
        Extra("Second language", Route.ReadAloud, "Read aloud", "speech tts bilingual"),
        Extra("Sleep timer", Route.ReadAloud, "Read aloud", "stop reading after"),
        Extra("Phone's speech settings", Route.ReadAloud, "Read aloud", "not working install voices tts"),
        // Lede (owner, 9 Dec): options held open under the row they belong to (they were folds in Advanced settings)
        Extra("Motion level", Route.ColorAndStyle, "Color and style › Motion", "animation speed reduce motion"),
        Extra("Opening animation", Route.ColorAndStyle, "Color and style › Motion", "splash start logo intro"),
        Extra("Confetti when all caught up", Route.ColorAndStyle, "Color and style › Motion", "celebration zero unread"),
        Extra("Bar motion", Route.BottomBar, "Bar & buttons › Look (hold)", "hide scroll bottom bar"),
        Extra("Glow", Route.BottomBar, "Bar & buttons › Look (hold)", "halo glow pill edge tint glass"),
        Extra("Glass looks and fine-tuning", Route.ColorAndStyle, "Color and style › Surfaces (hold)", "blur tint refraction"),
        Extra("\"more\" at the end of a story's text", Route.FlowPageStyle, "Advanced › List defaults › Article display mode (hold)", "inline more read more expand"),
        Extra("Up next card", Route.ReadingPageStyle, "Reading page › Advanced (hold)", "next article end"),
        Extra("Feeds page layout", Route.FeedsPageStyle, "Feeds page › Feeds page (hold)", "folders grid standard"),
        Extra("Folder side line", Route.FeedsPageStyle, "Feeds page › Feeds page (hold)", "folder colour color line edge"),
        Extra("Soft row tint", Route.FeedsPageStyle, "Feeds page › Feeds page (hold)", "folder colour color wash tint row"),
        Extra("Saved folder look", Route.FeedsPageStyle, "Feeds page › Feeds page (hold)", "bookmark starred card"),
        Extra("Watch & listen", Route.FeedsPageStyle, "Feeds page › Feeds page (hold)", "youtube podcasts top bottom"),
        Extra("Trending on the Front page", Route.FeedsPageStyle, "Feeds page › Feeds page (hold)", "trending story"),
        Extra("Hide Discover", Route.FeedsPageStyle, "Feeds page › Feeds page (hold)", "for you remove"),
        Extra("Hide Front page", Route.FeedsPageStyle, "Feeds page › Feeds page (hold)", "briefing remove"),
        Extra("Podcast Index key", Route.HiddenSettings, "Advanced settings › Keys", "podcasts search indie api"),
        Extra("Reddit app key", Route.HiddenSettings, "Advanced settings › Keys", "reddit subreddit api key blocked lemmy"), // Lede (owner, 19 Dec)
        Extra("RSSHub address", Route.HiddenSettings, "Advanced settings › Your own services", "rsshub route self-hosted telegram"), // Lede (owner, 19 Dec, step 2)
        Extra("RSS-Bridge address", Route.HiddenSettings, "Advanced settings › Your own services", "rss-bridge bridge self-hosted web page"),
        Extra("SearXNG address", Route.HiddenSettings, "Advanced settings › Your own services", "searxng search web self-hosted channels"),
        Extra("Add feeds: order of More topics", Route.Notifications, "Startup & alerts › On start (hold)", "topics sort"),
        Extra("Where the AI summary shows", Route.AiModel, "AI › At start (hold)", "summary box placement"),
        Extra("Pocket AI look", Route.AiModel, "AI › At start (hold)", "brain star icon"),
        Extra("Plain headlines", Route.AiModel, "AI › At start (hold)", "clickbait titles rewrite"),
        // Synonyms for older pages
        Extra("Fonts", Route.ColorAndStyle, "Color and style", "typeface typography text"),
        // Lede (9 Dec): shown by holding the Colour card; the page opens them when the search picks one.
        Extra("Colour mood", Route.ColorAndStyle, "Color and style › Colour (hold)", "tonal vibrant expressive rainbow fruit salad monochrome palette color colour scheme style tonal spot fidelity neutral content balanced true quiet vivid playful tinted accent medley ink mood"),
        Extra("Contrast", Route.ColorAndStyle, "Color and style › Colour (hold)", "contrast level high medium readable"),
        Extra("Dark theme", Route.DarkTheme, "Color and style", "night black amoled mode"),
        // Lede (owner, 12 Dec): Feeds & sync split into Refresh & accounts and Backup & move
        Extra("Backup & move", Route.BackupMove, "", "backup restore export import opml move switch reader save online copy drive", isPage = true),
        Extra("Refresh & accounts", Route.Accounts, "", "feeds sync refresh interval wifi charging keep articles account server", isPage = true),
        Extra("Backup", Route.BackupMove, "Backup & move", "restore export import save"),
        Extra("Export feeds", Route.BackupMove, "Backup & move › Feeds", "opml feed list move another reader"),
        Extra("Import feeds", Route.BackupMove, "Backup & move › Feeds", "opml feed list move another reader"),
        Extra("Save settings", Route.BackupMove, "Backup & move › Settings only", "export json backup"),
        Extra("Load settings", Route.BackupMove, "Backup & move › Settings only", "import json restore"),
        Extra("Export starred articles", Route.BackupMove, "Backup & move › Starred articles", "export markdown csv json saved"),
        Extra("Online copy", Route.BackupMove, "Backup & move", "nextcloud webdav cloud google backup"),
        Extra("Refresh every", Route.Accounts, "Refresh & accounts", "sync interval background how often"),
    )
}
