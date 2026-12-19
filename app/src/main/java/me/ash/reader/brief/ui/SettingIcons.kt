package me.ash.reader.brief.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import me.ash.reader.brief.ui.glass.glassActive
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.brief.ui.style.DesignStyle

/**
 * Brief You: the icon beside a settings row (like Smart RSS's settings). Rows that don't give an
 * icon get one picked from their title; the icon sits in a tile that follows the design style:
 * Expressive a soft rounded tile in the theme colour, Glass a see-through tile, Classic a plain
 * coloured icon with no tile.
 */
/**
 * Lede: an icon chosen for each settings row by its exact title, so every row shows what it does
 * (the word guess below gave many rows the same slider icon). Titles are lower case.
 */
private val EXACT_ICONS: Map<String, ImageVector> by lazy {
    mapOf(
        "ai actions" to Icons.Outlined.AutoAwesome,
        "ai instructions" to Icons.Outlined.EditNote,
        "ai picks after each refresh" to Icons.Outlined.Recommend,
        "add accounts" to Icons.Outlined.PersonAdd,
        "alignment" to Icons.AutoMirrored.Outlined.FormatAlignLeft,
        "always expand" to Icons.Outlined.UnfoldMore,
        "app animations" to Icons.Outlined.Animation,
        "app when link is clicked" to Icons.AutoMirrored.Outlined.OpenInNew,
        "article descriptions" to Icons.AutoMirrored.Outlined.Notes,
        "article images" to Icons.Outlined.Image,
        "article publication time" to Icons.Outlined.Schedule,
        "auto ai action" to Icons.Outlined.AutoMode,
        "auto-advance delay" to Icons.Outlined.Timer,
        "automatic backup" to Icons.Outlined.EventRepeat, // Lede: on a schedule
        "automatically hide toolbars" to Icons.Outlined.UnfoldLess,
        "back up everything" to Icons.Outlined.Backup,
        "back up now" to Icons.Outlined.CloudUpload,
        "back up settings" to Icons.Outlined.SettingsBackupRestore,
        "backup folder" to Icons.Outlined.Folder,
        "bar style" to Icons.Outlined.CallToAction,
        "basic fonts" to Icons.Outlined.FontDownload,
        "black dark theme" to Icons.Outlined.Contrast,
        "block list" to Icons.Outlined.Block,
        "bold" to Icons.Outlined.FormatBold,
        "bold characters" to Icons.Outlined.FormatBold,
        "bottom bar" to Icons.Outlined.CallToAction,
        "bottom bar motion" to Icons.Outlined.Animation,
        "browse templates" to Icons.AutoMirrored.Outlined.LibraryBooks,
        "browser" to Icons.Outlined.Public,
        "clear all articles" to Icons.Outlined.DeleteSweep,
        "colour scheme style" to Icons.Outlined.Palette,
        "colour mood" to Icons.Outlined.Palette,
        "content renderer" to Icons.Outlined.Code,
        "default filter" to Icons.Outlined.FilterList,
        "e-ink look" to Icons.AutoMirrored.Outlined.ChromeReaderMode,
        "export as opml" to Icons.Outlined.FileUpload,
        "import from opml" to Icons.Outlined.FileDownload, // Lede: down for import, up for export
        "import from json" to Icons.Outlined.FileDownload,
        "export as json" to Icons.Outlined.FileUpload,
        "feed favicons" to Icons.Outlined.RssFeed,
        "feed names" to Icons.AutoMirrored.Outlined.Label,
        "find missing pictures" to Icons.Outlined.ImageSearch,
        "fine-tune" to Icons.Outlined.Tune,
        "floating buttons" to Icons.Outlined.AddCircleOutline,
        "glass effect" to Icons.Outlined.BlurOn,
        "glass looks and fine-tuning" to Icons.Outlined.AutoAwesomeMosaic,
        "glass on the article page" to Icons.Outlined.BlurLinear,
        "grey out articles" to Icons.Outlined.InvertColors,
        "group similar stories" to Icons.Outlined.Workspaces,
        "haptic feedback" to Icons.Outlined.Vibration,
        "hidden settings" to Icons.Outlined.VisibilityOff,
        "advanced settings" to Icons.Outlined.Tune,
        "hide discover" to Icons.Outlined.Explore,
        "hide front page" to Icons.Outlined.Newspaper,
        "hide empty groups" to Icons.Outlined.FolderOff,
        "hide these settings" to Icons.Outlined.VisibilityOff,
        "horizontal padding" to Icons.Outlined.Padding,
        "images" to Icons.Outlined.Image,
        "keep archived articles" to Icons.Outlined.Inventory2,
        "keep the latest" to Icons.Outlined.History,
        "language" to Icons.Outlined.Language,
        "last updated" to Icons.Outlined.Update,
        "lists" to Icons.Outlined.ViewAgenda,
        "mark as read button" to Icons.Outlined.DoneAll,
        "mark as read on scroll" to Icons.Outlined.Checklist,
        "mark episodes and videos as read after" to Icons.Outlined.TaskAlt,
        "maximize" to Icons.Outlined.OpenInFull,
        "name" to Icons.Outlined.Badge,
        "only on wi-fi" to Icons.Outlined.Wifi,
        "only when charging" to Icons.Outlined.BatteryChargingFull,
        "open discover" to Icons.Outlined.Explore,
        "open front page from feeds" to Icons.Outlined.Newspaper,
        "opening animation" to Icons.Outlined.SlowMotionVideo,
        "picture on the left" to Icons.Outlined.VerticalSplit,
        "pinch to resize the list" to Icons.Outlined.Pinch,
        "play youtube in lede" to Icons.Outlined.SmartDisplay,
        "pull down at the top" to Icons.Outlined.SwipeDown,
        "pull from bottom" to Icons.Outlined.SwipeUp,
        "pull on the article" to Icons.Outlined.SwipeVertical,
        "pull up at the end" to Icons.Outlined.SwipeUp,
        "read aloud voice" to Icons.Outlined.RecordVoiceOver,
        "reading fonts" to Icons.Outlined.FontDownload,
        "reading page" to Icons.AutoMirrored.Outlined.MenuBook,
        "refraction" to Icons.Outlined.Lens,
        "reopen the last article" to Icons.Outlined.History,
        "reset undone articles" to Icons.AutoMirrored.Outlined.Undo,
        "restore from backup" to Icons.Outlined.Restore,
        "restore settings" to Icons.Outlined.SettingsBackupRestore,
        "rounded corners" to Icons.Outlined.RoundedCorner,
        "saved ai summaries" to Icons.Outlined.Summarize,
        "saved words" to Icons.Outlined.Bookmarks,
        "shared content" to Icons.Outlined.Share,
        "shorten titles" to Icons.AutoMirrored.Outlined.ShortText,
        "show logo instead of title" to Icons.Outlined.BrandingWatermark,
        "sliding tabs" to Icons.Outlined.Tab,
        "sort unread articles" to Icons.AutoMirrored.Outlined.Sort,
        "speech engine" to Icons.Outlined.SettingsVoice,
        "star the picks" to Icons.Outlined.StarBorder,
        "starred downloads" to Icons.Outlined.DownloadForOffline,
        "startup page" to Icons.Outlined.Home,
        "stay readable" to Icons.Outlined.Visibility,
        "sticky publication date header" to Icons.Outlined.PushPin,
        "stop reading after" to Icons.Outlined.Bedtime,
        "style" to Icons.Outlined.Style,
        "summary language" to Icons.Outlined.Translate,
        "swipe between articles" to Icons.Outlined.Swipe,
        "swipe left" to Icons.Outlined.SwipeLeft,
        "swipe right" to Icons.Outlined.SwipeRight,
        "sync" to Icons.Outlined.Sync,
        "sync once on start" to Icons.Outlined.RestartAlt,
        "text" to Icons.Outlined.TextFields,
        "tidy newsletters" to Icons.Outlined.MarkEmailRead,
        "title" to Icons.Outlined.Title,
        "tonal elevation" to Icons.Outlined.Layers,
        "colour tint" to Icons.Outlined.Layers, // Lede (20 Dec): Tonal elevation's new name
        "upper case" to Icons.Outlined.TextFormat,
        "use system theme" to Icons.Outlined.BrightnessAuto,
        "videos" to Icons.Outlined.PlayCircle,
        "videos as cards" to Icons.Outlined.VideoLibrary,
        "voice" to Icons.Outlined.RecordVoiceOver,
        "what's new in lede" to Icons.Outlined.NewReleases,
        "when auto-advance's time is up" to Icons.Outlined.Timer,
        "where the ai summary shows" to Icons.Outlined.Summarize,
        "feedly" to Icons.Outlined.RssFeed,
        "inoreader" to Icons.Outlined.RssFeed,
        "local" to Icons.Outlined.PhoneAndroid,
    )
}

private val ICON_WORDS: List<Pair<List<String>, ImageVector>> by lazy {
    listOf(
        listOf("dark", "theme", "amoled") to Icons.Outlined.DarkMode,
        listOf("colour", "color", "palette", "accent") to Icons.Outlined.Palette,
        listOf("font", "typeface", "text size", "text") to Icons.Outlined.TextFields,
        listOf("reading", "article") to Icons.AutoMirrored.Outlined.MenuBook,
        listOf("image", "picture", "photo", "thumbnail") to Icons.Outlined.Image,
        listOf("video", "youtube") to Icons.Outlined.PlayCircle,
        listOf("podcast", "audio", "listen", "aloud", "speech", "voice") to Icons.Outlined.Headphones,
        listOf("notif", "alert") to Icons.Outlined.Notifications,
        listOf("sync", "refresh", "update", "fetch") to Icons.Outlined.Sync,
        listOf("backup", "restore", "export", "import", "opml") to Icons.Outlined.Backup,
        listOf("offline", "download", "storage", "cache", "clear") to Icons.Outlined.CloudDownload,
        listOf("account", "login", "sign") to Icons.Outlined.AccountCircle,
        listOf("language", "locale") to Icons.Outlined.Language,
        listOf("gesture", "swipe", "tap", "haptic", "vibrat", "interaction") to Icons.Outlined.TouchApp,
        listOf("filter", "mute", "word", "block") to Icons.Outlined.FilterAlt,
        listOf("ai", "gist", "summar", "gemma", "model") to Icons.Outlined.AutoAwesome,
        listOf("triage", "auto-advance", "advance") to Icons.Outlined.Style,
        listOf("bar", "bottom", "navigation") to Icons.Outlined.ViewDay,
        listOf("list", "layout", "view", "density", "card") to Icons.Outlined.ViewAgenda,
        listOf("glass", "blur", "frost", "refraction", "outline") to Icons.Outlined.BlurOn,
        listOf("contrast", "saturation", "brightness") to Icons.Outlined.Contrast,
        listOf("share", "newsletter", "mail") to Icons.Outlined.Share,
        listOf("search") to Icons.Outlined.Search,
        listOf("privacy", "security", "password", "lock") to Icons.Outlined.Lock,
        listOf("log", "debug", "trouble", "stutter", "perf") to Icons.Outlined.BugReport,
        listOf("star", "saved", "later", "bookmark") to Icons.Outlined.StarBorder,
        listOf("time", "sleep", "delay", "schedule", "hour") to Icons.Outlined.Schedule,
        listOf("tip", "support", "donat", "about", "licen", "help") to Icons.Outlined.Info,
    )
}

fun settingIconFor(title: String): ImageVector {
    val t = title.lowercase().replace('’', '\'').trim()
    EXACT_ICONS[t]?.let { return it }
    // Lede: whole words only, so "ai" no longer matches inside "detail" or "available".
    val words = Regex("[a-z0-9-]+").findAll(t).map { it.value }.toList()
    return ICON_WORDS.firstOrNull { (keys, _) -> keys.any { k -> words.any { w -> w.startsWith(k) } } }?.second ?: Icons.Outlined.Tune
}

/** The icon in its tile, in the current design style. */
@Composable
fun SettingIconTile(icon: ImageVector, description: String?, modifier: Modifier = Modifier) {
    val classic = BriefStyle.design == DesignStyle.Classic
    val glass = glassActive()
    when {
        classic -> Icon(icon, description, modifier.size(24.dp), tint = MaterialTheme.colorScheme.primary)
        else -> Box(
            modifier
                .size(40.dp)
                .clip(if (glass) RoundedCornerShape(50) else RoundedCornerShape(14.dp))
                .background(
                    if (glass) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                    else MaterialTheme.colorScheme.secondaryContainer
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon, description, Modifier.size(22.dp),
                tint = if (glass) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}
