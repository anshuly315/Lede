package me.ash.reader.brief.backup

import android.content.Context
import android.content.SharedPreferences
import me.ash.reader.BuildConfig
import timber.log.Timber

/**
 * Lede (audit, 24 Dec, ARCH-01): every settings file the app keeps (SharedPreferences), in one place, with what
 * may happen to it. Before this, the list of files that hold secrets lived in two XML files and a test, the list
 * of files that go into Lede's own backup lived in [LedeSettingsBackup], and nothing knew about the rest.
 *
 * A new settings file must be added here: `SettingsFilesTest` reads the app's sources and fails when a file is
 * used that this list does not name, so the question "does it hold a secret, does it belong in a backup" is
 * answered when the file is made, not after a key has leaked into a cloud backup.
 *
 * Read You's own settings (the "settings" DataStore) are not in this list; Android backs that file up as a whole.
 */
object SettingsFiles {
    /**
     * Keys, passwords and logins. Never in Android's cloud backup or a phone-to-phone transfer (both rule files
     * under res/xml must exclude each one; `BackupRulesTest` checks) and never in Lede's own backup file.
     */
    val secret: List<String> = listOf(
        "brief_online_ai", "lede_cloud_backup", "lede_reddit_key", "lede_redlisten_key", "lede_own_services", "lede_podcast_index",
        "lede_backup_lock", // Lede (owner, 26 Dec): the backup password; in no backup, or it would open itself
    )

    /** Written into Lede's own backup file (`lede_settings.json`) and put back on restore. */
    val inBackup: List<String> = listOf(
        "brief_look", "brief_style", "brief_glass", "brief_player", "lede_ai_actions", "lede_gestures",
        "read_aloud", "translate", "notification_digest", "lede_learn", "lede_pronunciation", "lede_voice_eq",
        "lede_settings_header",
        // Lede (owner, 24 Dec: "lede backup can carry the looks"): how the app looks and moves. Fixed key names only,
        // nothing keyed by a feed, folder or article (those IDs differ on another phone).
        "lede_top_card", "lede_feeds_layout", "lede_feed_density", "lede_list_look", "lede_list_shapes",
        "lede_motion_extras", "lede_look_pairs", "lede_colour_card", "lede_colours", "lede_article_buttons",
        "lede_buttons", "lede_classic_calm", "lede_briefing_look", "lede_glass_piece", "lede_soft_background",
        "lede_summary_box", "lede_tab_marks", "lede_reader_hero", "lede_motion", "lede_haptics",
        "lede_opening", "lede_switches", "lede_advanced", "lede_desk", "lede_adaptive",
    )

    /**
     * Stay on this phone as far as Lede's own backup goes: caches, counters, what was dismissed, anything keyed by
     * a feed, folder or article, and things that would be wrong on another phone (pane widths, voices). Android's cloud backup
     * still carries them. Moving a file from here to [inBackup] changes what a restore brings back.
     */
    val thisPhoneOnly: List<String> = listOf(
        "lede_app_lock", // Lede (owner, 26 Dec): a restored backup doesn't lock a phone that may have no screen lock
        "ai_settings", "auto_backup", "brief_ask", "brief_cleanup", "brief_feed_pictures",
        "brief_feed_pictures_chosen", "brief_filters", "brief_foryou", "brief_hints", "brief_migration",
        "brief_picture_hosts", "brief_video_shapes", "direct_site_icons", "feed_accent_v3",
        "feed_icon_overrides", "feed_order", "folder_auto_icons", "group_colours", "group_icons",
        "icon_lookups", "lede_add_feeds", "lede_add_recent", "lede_ai_folder_sort", "lede_ai_title_settings",
        "lede_alerts", "lede_artwork", "lede_browser_sites", "lede_describe", "lede_documents", "lede_feed_health",
        "lede_follow_alias", "lede_full_articles", "lede_inline_more", "lede_media_folders", "lede_open_mode",
        "lede_panes", "lede_paused", "lede_picks", "lede_pictures", "lede_piper", "lede_places",
        "lede_pocket_ai", "lede_podcast_extras", "lede_profile", "lede_reddit_routes", "lede_saved", "lede_server_marks", "lede_shorts",
        "lede_summary_length", "lede_topic_folders", "lede_tour", "lede_update_card", "lede_voice_gender",
        "new_since_refresh", "newsletters", "offline_copies", "online_copy", "reading_stats", "safety_net",
        "splash_night_mode", "triage", "update_check",
    )

    /**
     * Lede (owner, 24 Dec: "Exact, with a switch"): the files of [inBackup] that are not about how Lede looks and
     * moves: AI actions, gestures, read aloud, translation, the digest, pronunciations, the player, and the two
     * switches for reading stats and the AI model. "Replace my current looks" never clears these.
     */
    private val notLooks = setOf(
        "brief_player", "lede_ai_actions", "lede_gestures", "read_aloud", "translate", "notification_digest",
        "lede_learn", "lede_pronunciation", "lede_voice_eq", "lede_switches",
    )

    /** How Lede looks and moves: what a restore with "Replace my current looks" sets back before it writes. */
    val looks: List<String> get() = inBackup.filter { it !in notLooks }

    val all: List<String> get() = secret + inBackup + thisPhoneOnly
}

/**
 * Lede (audit, 24 Dec, ARCH-01): the one way the app opens a settings file. It opens the same file the same way
 * as before; in a test build it also says so in the log when the file is not named in [SettingsFiles], which
 * means nobody has decided yet whether it holds a secret or belongs in a backup.
 */
fun Context.ledePrefs(file: String): SharedPreferences {
    if (BuildConfig.DEBUG && file !in knownFiles) Timber.w("settings file not in SettingsFiles: %s", file)
    return getSharedPreferences(file, Context.MODE_PRIVATE)
}

private val knownFiles: Set<String> by lazy { SettingsFiles.all.toSet() }
