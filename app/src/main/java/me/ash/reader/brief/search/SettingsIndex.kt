// Brief You: generated list of settings for the settings search (see tools/settings_index.py).
package me.ash.reader.brief.search

import me.ash.reader.R
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle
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
        SettingsEntry(R.string.lede_bar_and_buttons, null, Route.BottomBar, R.string.lede_bar_and_buttons, listOf()),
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
        SettingsEntry(R.string.initial_open_app, null, Route.ReadingPageStyle, R.string.reading_page, listOf(R.string.color_and_style, R.string.reading_page)),
        SettingsEntry(R.string.open_link_specific_browser, null, Route.ReadingPageStyle, R.string.reading_page, listOf(R.string.color_and_style, R.string.reading_page)),
        SettingsEntry(R.string.shared_content, null, Route.ReadingPageStyle, R.string.reading_page, listOf(R.string.color_and_style, R.string.reading_page)),
        SettingsEntry(R.string.player_mark_read, null, Route.ReadingPageStyle, R.string.reading_page, listOf(R.string.color_and_style, R.string.reading_page)),
        // Lede (owner, 24 Dec, pick 13): Triage's settings have a page of their own, opened from Startup & alerts.
        SettingsEntry(R.string.triage_auto_action, null, Route.TriageSettings, R.string.triage_settings_title, listOf(R.string.start_and_feeds, R.string.triage_settings_title)),
        SettingsEntry(R.string.triage_auto_delay_setting, null, Route.TriageSettings, R.string.triage_settings_title, listOf(R.string.start_and_feeds, R.string.triage_settings_title)),
        SettingsEntry(R.string.basic_fonts, null, Route.ColorAndStyle, R.string.color_and_style, listOf(R.string.color_and_style)),
        SettingsEntry(R.string.reading_page, null, Route.ColorAndStyle, R.string.color_and_style, listOf(R.string.color_and_style)),
        SettingsEntry(R.string.glass_effect_title, null, Route.ColorAndStyle, R.string.color_and_style, listOf(R.string.color_and_style)),
        SettingsEntry(R.string.amoled_dark_theme, null, Route.DarkTheme, R.string.dark_theme, listOf(R.string.color_and_style, R.string.dark_theme)),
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
        SettingsEntry(R.string.horizontal_padding, null, Route.BottomBar, R.string.lede_bar_and_buttons, listOf(R.string.lede_bar_and_buttons)),
        SettingsEntry(R.string.content_renderer, null, Route.ReadingPageStyle, R.string.reading_page, listOf(R.string.color_and_style, R.string.reading_page)),
        SettingsEntry(R.string.bold_characters, null, Route.ReadingPageStyle, R.string.reading_page, listOf(R.string.color_and_style, R.string.reading_page)),
        SettingsEntry(R.string.reading_fonts, null, Route.ReadingPageStyle, R.string.reading_page, listOf(R.string.color_and_style, R.string.reading_page)),
        SettingsEntry(R.string.auto_hide_toolbars, null, Route.ReadingPageStyle, R.string.reading_page, listOf(R.string.color_and_style, R.string.reading_page)),
        SettingsEntry(R.string.title, R.string.title_desc, Route.ReadingPageStyle, R.string.reading_page, listOf(R.string.color_and_style, R.string.reading_page)),
        SettingsEntry(R.string.text, R.string.text_desc, Route.ReadingPageStyle, R.string.reading_page, listOf(R.string.color_and_style, R.string.reading_page)),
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
        SettingsEntry(R.string.ai_settings_article_prompt, null, Route.BriefingPrompts, R.string.ai_settings_instructions, listOf(R.string.ai_settings, R.string.ai_settings_instructions)),
        SettingsEntry(R.string.ai_settings_gist_prompt, null, Route.BriefingPrompts, R.string.ai_settings_instructions, listOf(R.string.ai_settings, R.string.ai_settings_instructions)),
        SettingsEntry(R.string.ai_settings_card_prompt, null, Route.BriefingPrompts, R.string.ai_settings_instructions, listOf(R.string.ai_settings, R.string.ai_settings_instructions)),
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
     * [words] are other words people type for them ("font", "dark", "API key"...). [under] is the row that brings a
     * setting out; it is shown instead while the setting itself isn't there. [shown] says whether the look in use has it.
     */
    class Extra(
        val title: String, val route: Route, val path: String, val words: String = "", val isPage: Boolean = false,
        val under: String? = null, val shown: () -> Boolean = { true },
    )

    // Lede (26 Dec): which looks have a setting.
    private val ink = { BriefStyle.paper }
    private val notInk = { !BriefStyle.paper }
    private val glass = { BriefStyle.glass && !BriefStyle.paper }
    private val classic = { BriefStyle.design == DesignStyle.Classic }
    private val classicNotInk = { BriefStyle.design == DesignStyle.Classic && !BriefStyle.paper }
    private val notClassic = { BriefStyle.design != DesignStyle.Classic }

    val extras: List<Extra> = listOf(
        // Lede (owner, 23 Dec): settings that typing did not find.
        Extra("Top card", Route.FeedsPageStyle, "Feeds page", "banner art numbers greeting plain unread card look sun moon top of feeds header"),
        Extra("Top bar colour tint", Route.FeedsPageStyle, "Feeds page", "color tint header", shown = notInk),
        Extra("Bottom bar colour tint", Route.FeedsPageStyle, "Feeds page", "color tint navigation", shown = notInk),
        Extra("Line along the top", Route.BottomBar, "Bar & buttons", "chosen tab line bottom bar underline", under = "Bar style", shown = classicNotInk),
        Extra("Size and spacing", Route.BottomBar, "Bar & buttons", "thickness padding gap bottom bar sliders"),
        Extra("Pill slides between tabs", Route.BottomBar, "Bar & buttons", "sliding animation chosen tab", under = "Chosen tab", shown = notInk),
        Extra("Glow size", Route.BottomBar, "Bar & buttons › Pill", "halo", shown = notInk),
        Extra("Pill side padding", Route.BottomBar, "Bar & buttons", "horizontal padding width chosen tab", shown = notClassic),
        Extra("Use system theme", Route.ColorAndStyle, "Colour & style", "dark light automatic follow phone"),
        Extra("Day and night looks", Route.ColorAndStyle, "Colour & style", "different style by day night", shown = notInk),
        Extra("Grey pictures", Route.ColorAndStyle, "Colour & style", "black and white greyscale grayscale images e-ink", shown = ink),
        Extra("Picture behind the top bar", Route.ReadingPageImage, "Reading page › Pictures & videos", "top photo header image", shown = classicNotInk),
        Extra("Top picture edge to edge", Route.ReadingPageImage, "Reading page › Pictures & videos", "top photo full width", shown = classicNotInk),
        Extra("Colours from the article's picture", Route.ReadingPageStyle, "Reading page", "colors tint photo palette", shown = notInk),
        Extra("Open Front page from Feeds", Route.Interaction, "Gestures", "swipe briefing"),
        Extra("Open Discover", Route.Interaction, "Gestures", "swipe for you"),
        Extra("Two-finger swipe down", Route.Interaction, "Gestures", "gesture two fingers"),
        Extra("Pinch to change text size", Route.Interaction, "Gestures", "zoom font size article"),
        Extra("Taps on buttons, tiles and chips", Route.Interaction, "Gestures › Haptics", "vibration"),
        Extra("Switches and sliders (ticks)", Route.Interaction, "Gestures › Haptics", "vibration"),
        Extra("Swipes and pulls past the line", Route.Interaction, "Gestures › Haptics", "vibration"),
        Extra("Holds and menus", Route.Interaction, "Gestures › Haptics", "vibration long press"),
        Extra("AI writes in", Route.Languages, "Languages", "summary language ai writing language translate summarise"),
        Extra("Translate into", Route.Languages, "Languages", "translate into translation language"),
        Extra("Cache", Route.TipsAndSupport, "Help", "clear storage space images"),
        Extra("Saved AI summaries", Route.TipsAndSupport, "Help", "clear storage cache"),
        Extra("Show hints again", Route.TipsAndSupport, "Help", "tips tip hints bubbles reset"),
        // Lede (23 Dec, seen on the phone): typing "can do" or "tour" found nothing.
        Extra("Everything Lede does", Route.TipsAndSupport, "Help", "what lede can do features tour cards guide learn"),
        Extra("Quick tour", Route.TipsAndSupport, "Help", "tour welcome first start intro again learn"),
        Extra("What's new", Route.TipsAndSupport, "Help", "whats new changes update release notes version"),
        Extra("See-through background", Route.Widgets, "Widgets", "transparent"),
        Extra("Serif headlines", Route.Widgets, "Widgets", "font"),
        Extra("Pictures in Headlines", Route.Widgets, "Widgets", "images thumbnails"),
        Extra("Refresh the widgets now", Route.Widgets, "Widgets", "update"),
        Extra("Refresh when the app opens", Route.Accounts, "Refresh & accounts", "sync on start"),
        Extra("Keep read articles", Route.Accounts, "Refresh & accounts", "delete old archive how long"),
        Extra("Prepare the model at start", Route.AiModel, "AI model", "load warm pocket ai"),
        Extra("Summary length and style", Route.AiModel, "AI model", "short long bullet points"),
        Extra("Star the picks", Route.AiActions, "AI actions", "ai picks featured", under = "AI picks after each refresh"),
        // Lede (owner, 23 Dec): Ask about it.
        Extra("Answers read from", Route.AiActions, "AI actions", "ask about it article only my feeds web search outside background compare sources"),
        Extra("Google News", Route.AiActions, "AI actions", "ask about it web search other outlets reports sources", under = "Answers read from"),
        Extra("Bing News", Route.AiActions, "AI actions", "ask about it web search other outlets reports sources", under = "Answers read from"),
        Extra("Wikipedia and Wikidata", Route.AiActions, "AI actions", "ask about it web search background history who what", under = "Answers read from"),
        Extra("Europe PMC", Route.AiActions, "AI actions", "ask about it web search study paper research pubmed science health", under = "Answers read from"),
        Extra("Gemini's own web search", Route.AiActions, "AI actions", "ask about it google search grounding online", under = "Answers read from"),
        Extra("Send a test notification", Route.NotificationAlerts, "Startup & alerts › Notifications", "try alert"),
        // Lede (owner, 26 Dec): the app lock, the backup password and Pause.
        Extra("Lock Lede", Route.Notifications, "Startup & alerts › App lock", "app lock fingerprint face pin password biometric privacy secure"),
        Extra("Lock again", Route.Notifications, "Startup & alerts › App lock", "app lock after minutes leave", under = "Lock Lede"),
        Extra("Hide headlines in alerts", Route.Notifications, "Startup & alerts › App lock", "notification private titles lock", under = "Lock Lede"),
        Extra("Backup password", Route.BackupMove, "Backup & move", "encrypt encrypted protect secure lock"),
        Extra("Android's notification settings", Route.NotificationAlerts, "Startup & alerts › Notifications", "system permission allow"),
        Extra("Pitch", Route.ReadAloud, "Read aloud", "voice tone higher lower", under = "Who reads"),
        Extra("Play the opening", Route.HiddenSettings, "Advanced settings › For testing", "splash animation intro"),
        Extra("Play the update opening", Route.HiddenSettings, "Advanced settings › For testing", "splash animation what's new"),
        // Lede (26 Dec, after opening every result and looking for every row the search never offered).
        Extra("Back to Classic's own look", Route.ColorAndStyle, "Colour & style", "reset default defaults original new undo looks", shown = classicNotInk),
        Extra("Back to Expressive's own look", Route.ColorAndStyle, "Colour & style", "reset default defaults original new undo looks", shown = notClassic),
        Extra("Back to E-ink's own look", Route.ColorAndStyle, "Colour & style", "reset default defaults original new undo looks eink", shown = ink),
        Extra("Design style", Route.ColorAndStyle, "Colour & style", "classic expressive e-ink eink look theme"),
        Extra("Theme mode", Route.ColorAndStyle, "Colour & style", "dark light day night follow phone amoled", shown = notInk),
        Extra("Paper", Route.ColorAndStyle, "Colour & style", "white sepia dark black page colour", shown = ink),
        Extra("Colour", Route.ColorAndStyle, "Colour & style", "color primary accent custom hex wallpaper palette", shown = notInk),
        Extra("Basic fonts", Route.ColorAndStyle, "Colour & style", "font typeface typography text letters"),
        Extra("A story opens", Route.ColorAndStyle, "Colour & style › Motion", "animation article transition", shown = notInk),
        Extra("Held menus", Route.ColorAndStyle, "Colour & style › Motion", "hold long press menu animation wobble", shown = notInk),
        Extra("Tilt pictures", Route.ColorAndStyle, "Colour & style › Motion", "parallax phone tilt photos", shown = notInk),
        Extra("Soft background", Route.ColorAndStyle, "Colour & style › Surfaces (hold)", "wash gradient glass", shown = glass),
        Extra("Calm Classic", Route.FeedsPageStyle, "Feeds page › Feeds page (hold)", "rings quiet", shown = classicNotInk),
        Extra("Feeds density", Route.FeedsPageStyle, "Feeds page › Feeds page (hold)", "row height compact spacing"),
        Extra("Tablet layout", Route.FeedsPageStyle, "Feeds page › Feeds page (hold) › On tablets and foldables", "panes foldable landscape sidebar"),
        Extra("Feeds page on wide screens", Route.FeedsPageStyle, "Feeds page › Feeds page (hold) › On tablets and foldables", "tablet foldable column"),
        Extra("Trending: where it looks", Route.FeedsPageStyle, "Feeds page › Feeds page (hold)", "front page trending source", under = "Trending on the Front page"),
        Extra("Bar height", Route.BottomBar, "Bar & buttons › Article page bar", "reading bar thickness size", shown = classic),
        Extra("Tint", Route.BottomBar, "Bar & buttons › Pill", "pill colour strength", shown = notInk),
        Extra("Edge", Route.BottomBar, "Bar & buttons › Pill", "pill outline rim line", shown = notInk),
        Extra("Chosen tab", Route.BottomBar, "Bar & buttons", "pill press underline bold name tick selected"),
        Extra("Article page buttons", Route.BottomBar, "Bar & buttons", "reading bar order rearrange arrows next previous star read aloud one arrow two arrows sideways"),
        Extra("Words under the buttons", Route.BottomBar, "Bar & buttons › Article page buttons", "labels names"),
        Extra("Article display mode", Route.FlowPageStyle, "Advanced › List defaults", "layout list cards magazine compact headlines"),
        Extra("Density", Route.FlowPageStyle, "Advanced › List defaults", "row height compact spacing"),
        Extra("Text size", Route.FlowPageStyle, "Advanced › List defaults", "font bigger smaller list"),
        Extra("Pictures and corners", Route.FlowPageStyle, "Advanced › List defaults", "image photo thumbnail size round"),
        Extra("When I tap a story", Route.ReadingPageStyle, "Reading page", "reader site page browser opens as open mode"),
        Extra("Same as pictures", Route.ReadingPageImage, "Reading page › Pictures & videos", "videos corners padding"),
        Extra("Triage", Route.TriageSettings, "Startup & alerts", "cards deck", isPage = true),
        Extra("Add feeds: show suggested sites", Route.Notifications, "Startup & alerts › On start (hold)", "suggestions topics"),
        Extra("Only on Wi-Fi", Route.Accounts, "Refresh & accounts", "mobile data metered sync"),
        Extra("Only when charging", Route.Accounts, "Refresh & accounts", "battery sync"),
        Extra("Clear all articles", Route.Accounts, "Refresh & accounts", "delete remove everything"),
        Extra("Add accounts", Route.Accounts, "Refresh & accounts", "freshrss fever google reader server sign in add an account", under = "Add an account"),
        Extra("App language", Route.Languages, "Languages", "interface words hindi english"),
        Extra("Watched words", Route.Filters, "Filters", "watch a word follow alert keyword"),
        Extra("Blocked words", Route.Filters, "Filters", "mute block keyword hide add a blocked word"),
        Extra("Duplicates", Route.Filters, "Filters", "same story twice hide copies"),
        Extra("Report a problem", Route.TipsAndSupport, "Help", "bug report github issue"),
        Extra("Who reads", Route.ReadAloud, "Read aloud", "voice engine phone lede"),
        Extra("Language", Route.ReadAloud, "Read aloud", "speech tts", under = "Who reads"),
        Extra("Downloaded", Route.ReadAloud, "Read aloud", "voices storage delete", under = "Who reads"),
        Extra("Read them with", Route.ReadAloud, "Read aloud › Articles in other languages", "engine foreign language", under = "Articles in other languages"),
        Extra("Its voice", Route.ReadAloud, "Read aloud › Articles in other languages", "second language voice", under = "Second language"),
        // Pages
        Extra("Pictures & videos", Route.ReadingPageImage, "Reading page › Advanced (hold)", "images videos photos pictures corners padding maximize full width", isPage = true), // Lede (13 Dec)
        Extra("Glass", Route.Glass, "Colour & style", "liquid blur frosted crystal transparent effect", isPage = true, shown = notInk),
        Extra("Read aloud", Route.ReadAloud, "", "voice speech tts listen speak audio", isPage = true),
        Extra("Widgets", Route.Widgets, "", "home screen widget headlines card briefing read later listen streak night day colours", isPage = true), // Lede (10 Dec)
        Extra("AI actions", Route.AiActions, "AI", "prompts templates explain", isPage = true),
        Extra("AI instructions", Route.BriefingPrompts, "AI", "daily brief", isPage = true),
        Extra("Saved words", Route.SavedWords, "Languages", "learn vocabulary flashcards", isPage = true),
        Extra("Languages", Route.Languages, "", "translate translation app language", isPage = true),
        Extra("Front page", Route.Briefing, "", "briefing brief digest summary of the day", isPage = true),
        Extra("For You", Route.ForYou, "", "recommendations interests", isPage = true),
        // Glass
        Extra("Look", Route.Glass, "Glass", "soft frosted crystal liquid preset", shown = glass),
        Extra("Fine-tune", Route.Glass, "Glass", "blur frost tint saturation grain shine rim", shown = glass),
        Extra("Refraction", Route.Glass, "Glass", "lens bend", shown = glass),
        Extra("Stay readable", Route.Glass, "Glass", "contrast text legible", shown = glass),
        Extra("Bottom bar", Route.Glass, "Glass › Where the glass shows", "navigation", shown = glass),
        Extra("Floating buttons", Route.Glass, "Glass › Where the glass shows", "fab", shown = glass),
        // Bottom bar
        Extra("Bar style", Route.BottomBar, "Bar & buttons", "compact icons labels navigation"),
        Extra("Icon to label gap", Route.BottomBar, "Bar & buttons", "space distance tab name", under = "Size and spacing"),
        Extra("Thickness", Route.BottomBar, "Bar & buttons", "height size"),
        Extra("Distance from the sides", Route.BottomBar, "Bar & buttons", "margin width", under = "Size and spacing", shown = notClassic),
        Extra("Distance from the bottom", Route.BottomBar, "Bar & buttons", "margin"),
        Extra("Pill thickness", Route.BottomBar, "Bar & buttons › Article page bar", "reading bar height size", shown = notClassic),
        // Lists page
        Extra("Find missing pictures", Route.FlowPageStyle, "Advanced › List defaults", "images thumbnails photos"),
        // Lede (owner, 24 Dec: "i cant find in the settings about placing the photo in the feeds to left/right or to control its corners or the size")
        Extra("Picture size", Route.FlowPageStyle, "Advanced › List defaults › Pictures and corners", "image photo thumbnail bigger smaller larger feeds list"),
        Extra("Corner roundness", Route.FlowPageStyle, "Advanced › List defaults › Pictures and corners", "image photo thumbnail picture corners round square radius feeds list"),
        Extra("Picture on the left", Route.FlowPageStyle, "Advanced › List defaults", "image photo thumbnail left right side position place magazine feeds list"),
        Extra("Group similar stories", Route.FlowPageStyle, "Advanced › List defaults", "duplicates cluster"),
        Extra("Pinch to resize the list", Route.FlowPageStyle, "Advanced › List defaults", "zoom gesture size"),
        // Interaction
        Extra("Haptics", Route.Interaction, "Gestures", "vibration vibrate haptic feedback strong light"),
        Extra("Notifications", Route.NotificationAlerts, "Startup & alerts › Notifications", "feeds notify alerts digest android when times watched words test", isPage = true),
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
        Extra("Online AI", Route.AiModel, "AI", "api key gemini openai claude provider cloud base url model gpt llm"),
        Extra("Auto AI action", Route.AiActions, "AI actions", "automatic summary when article opens when an article opens"),
        Extra("Browse templates", Route.AiActions, "AI actions", "prompts"),
        Extra("AI picks after each refresh", Route.AiActions, "AI actions", "featured recommendations star"),
        // Read aloud
        Extra("Voice", Route.ReadAloud, "Read aloud", "speech tts accent"),
        Extra("Engine", Route.ReadAloud, "Read aloud", "speech engine tts google", under = "Who reads"),
        Extra("Lede's voices", Route.ReadAloud, "Read aloud", "piper kokoro kitten studio quick narrators natural light classic offline", under = "Who reads"),
        Extra("Mark as read", Route.BottomBar, "Bar & buttons › List buttons", "button mark all read floating corner where"), // Lede (19 Dec)
        Extra("AI button", Route.BottomBar, "Bar & buttons › List buttons", "gist triage spark sparkle floating where a tap card pop-out"), // Lede (19 Dec)
        Extra("Feeds page title", Route.FeedsPageStyle, "Feeds page", "logo name wordmark header top of feeds"), // Lede (12 Dec)
        Extra("Open Lede on", Route.Notifications, "Startup & alerts", "open first discover front page start page startup"), // Lede (24 Dec, pick 12): was "Start page"
        Extra("Triage look", Route.TriageSettings, "Startup & alerts › Triage", "cards deck headlines swipe one at a time"), // Lede (24 Dec, pick 13)
        Extra("Pronunciation", Route.ReadAloud, "Read aloud", "say word name pronounce"),
        Extra("Equalizer", Route.ReadAloud, "Read aloud", "bass treble vocal warm sound"),
        Extra("Uneven layouts", Route.FlowPageStyle, "Advanced › List defaults › Article display mode (hold)", "pinboard masonry columns rhythm magazine cards text tiles"), // Lede (9 Dec)
        Extra("Folders show each feed's own look", Route.FlowPageStyle, "Advanced › List defaults › Article display mode (hold)", "mixed folder layout per feed"), // Lede (9 Dec)
        Extra("Two columns of stories on wide screens", Route.FlowPageStyle, "Advanced › List defaults › Article display mode (hold)", "tablet foldable landscape grid columns", shown = notInk), // Lede (adaptive UI)
        Extra("Navigation rail on wide screens", Route.FlowPageStyle, "Advanced › List defaults › Article display mode (hold)", "tablet foldable landscape rail sidebar"), // Lede (adaptive UI)
        Extra("Second language", Route.ReadAloud, "Read aloud", "speech tts bilingual"),
        Extra("Sleep timer", Route.ReadAloud, "Read aloud", "stop reading after"),
        Extra("Phone's speech settings", Route.ReadAloud, "Read aloud", "not working install voices tts"),
        // Lede (owner, 9 Dec): options held open under the row they belong to (they were folds in Advanced settings)
        Extra("Speed", Route.ColorAndStyle, "Colour & style › Motion", "motion level animation speed reduce motion", shown = notInk),
        Extra("Start-up animation", Route.ColorAndStyle, "Colour & style › hold Design style", "splash start-up startup logo intro icon masthead opening animation by style icon"),
        Extra("Confetti", Route.ColorAndStyle, "Colour & style › Motion", "all caught up celebration zero unread", shown = notInk),
        Extra("Motion", Route.BottomBar, "Bar & buttons", "bar motion bottom bar pill press tick animation", shown = notInk),
        Extra("Glow", Route.BottomBar, "Bar & buttons › Pill", "halo glow pill edge tint glass", shown = notInk),
        Extra("Glass looks and fine-tuning", Route.ColorAndStyle, "Colour & style › Surfaces (hold)", "blur tint refraction", shown = glass),
        Extra("\"more\" at the end of a story's text", Route.FlowPageStyle, "Advanced › List defaults › Article display mode (hold)", "inline more read more expand"),
        Extra("Up next card", Route.ReadingPageStyle, "Reading page › Advanced (hold)", "next article end"),
        Extra("Feeds page layout", Route.FeedsPageStyle, "Feeds page › Feeds page (hold)", "folders grid standard"),
        // E-ink shows no folder colour, so its page has neither (the search walk in E-ink found both leading nowhere, 26 Dec).
        Extra("Folder side line", Route.FeedsPageStyle, "Feeds page › Feeds page (hold)", "folder colour color line edge", shown = notInk),
        Extra("Soft row tint", Route.FeedsPageStyle, "Feeds page › Feeds page (hold)", "folder colour color wash tint row", shown = notInk),
        Extra("Count pills", Route.FeedsPageStyle, "Feeds page › Feeds page", "unread count number badge pill bubble"),
        Extra("Saved folder look", Route.FeedsPageStyle, "Feeds page › Feeds page (hold)", "bookmark starred card"),
        Extra("Watch & listen", Route.FeedsPageStyle, "Feeds page › Feeds page (hold)", "youtube podcasts top bottom"),
        Extra("Trending on the Front page", Route.FeedsPageStyle, "Feeds page › Feeds page (hold)", "trending story"),
        Extra("Hide Discover", Route.FeedsPageStyle, "Feeds page › Feeds page (hold)", "for you remove"),
        Extra("Hide Front page", Route.FeedsPageStyle, "Feeds page › Feeds page (hold)", "briefing remove"),
        Extra("Podcast Index key", Route.HiddenSettings, "Advanced settings › Keys", "podcasts search indie api"),
        Extra("Reddit", Route.Reddit, "", "subreddit subreddits open rss redlisten communities missed posts busy free checks", isPage = true), // Lede (owner, 26 Dec)
        Extra("Redlisten key", Route.Reddit, "Reddit", "reddit subreddit free key api checks limit month busy missed posts"),
        Extra("Reddit app key", Route.Reddit, "Reddit", "reddit subreddit api key blocked lemmy"), // Lede (owner, 19 Dec)
        Extra("RSSHub address", Route.HiddenSettings, "Advanced settings › Your own services", "rsshub route self-hosted telegram"), // Lede (owner, 19 Dec, step 2)
        Extra("RSS-Bridge address", Route.HiddenSettings, "Advanced settings › Your own services", "rss-bridge bridge self-hosted web page"),
        Extra("SearXNG address", Route.HiddenSettings, "Advanced settings › Your own services", "searxng search web self-hosted channels"),
        Extra("Add feeds: order of More topics", Route.Notifications, "Startup & alerts › On start (hold)", "topics sort"),
        Extra("Where the AI summary shows", Route.AiModel, "AI › At start (hold)", "summary box placement"),
        Extra("Pocket AI look", Route.AiModel, "AI › At start (hold)", "brain star icon", shown = notInk),
        Extra("AI titles", Route.AiModel, "AI › At start (hold)", "plain headlines clickbait long titles rewrite shorter prompt"),
        // Synonyms for older pages
        // Lede (9 Dec): shown by holding the Colour card; the page opens them when the search picks one.
        Extra("Colour mood", Route.ColorAndStyle, "Colour & style › Colour (hold)", "tonal vibrant expressive rainbow fruit salad monochrome palette color colour scheme style tonal spot fidelity neutral content balanced true quiet vivid playful tinted accent medley ink mood", shown = notInk),
        Extra("Contrast", Route.ColorAndStyle, "Colour & style › Colour (hold)", "contrast level high medium readable", shown = notInk),
        Extra("Dark theme", Route.DarkTheme, "Colour & style", "night black amoled mode", isPage = true),
        // Lede (owner, 12 Dec): Feeds & sync split into Refresh & accounts and Backup & move
        Extra("Backup & move", Route.BackupMove, "", "backup restore export import opml move switch reader save online copy drive", isPage = true),
        Extra("Refresh & accounts", Route.Accounts, "", "feeds sync refresh interval wifi charging keep articles account server", isPage = true),
        Extra("Export feeds", Route.BackupMove, "Backup & move › Feeds", "opml feed list move another reader"),
        Extra("Import feeds", Route.BackupMove, "Backup & move › Feeds", "opml feed list move another reader"),
        Extra("Save settings", Route.BackupMove, "Backup & move › Settings only", "export json backup"),
        Extra("Load settings", Route.BackupMove, "Backup & move › Settings only", "import json restore"),
        Extra("Export starred articles", Route.BackupMove, "Backup & move › Starred articles", "export markdown csv json saved"),
        Extra("Online copy", Route.BackupMove, "Backup & move", "nextcloud webdav cloud google backup"),
        Extra("Refresh every", Route.Accounts, "Refresh & accounts", "sync interval background how often"),
    )
}
