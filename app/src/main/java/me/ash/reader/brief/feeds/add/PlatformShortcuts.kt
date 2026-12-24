package me.ash.reader.brief.feeds.add

import me.ash.reader.brief.motion.bubbleReveal
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BusinessCenter
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Podcasts
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.RssFeed
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.outlined.Whatshot
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.key
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.sp

import me.ash.reader.brief.ui.Corner
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.AssistChip
import me.ash.reader.brief.ui.Button // Brief You
import me.ash.reader.brief.ui.BriefDropdownMenu // Brief You
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import me.ash.reader.brief.ui.OutlinedButton // Brief You
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import me.ash.reader.R
import me.ash.reader.domain.model.group.Group
import me.ash.reader.ui.component.base.TextFieldDialog
import me.ash.reader.ui.ext.collectAsStateValue
import me.ash.reader.ui.page.home.feeds.subscribe.SubscribeState
import me.ash.reader.ui.page.home.feeds.subscribe.SubscribeViewModel
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.platform.SoftwareKeyboardController

// Lede (owner, 24 Dec, pick 19): moved here, unchanged, from AddFeedPage.kt, which had grown to 1414 lines.

/** Lede: the platforms you can follow, as a row of chips; a tap starts the link for you. */
@Composable
private fun PlatformShortcuts(onPick: (prefix: String, hint: String) -> Unit) {
    val items =
        listOf(
            Triple("Blogs", "https://", "Type or paste the blog's address; Lede finds its feed."),
            Triple("Podcasts", "https://podcasts.apple.com/", "Paste the show's Apple Podcasts link, or the podcast's own feed address."),
            Triple("YouTube", "@", "Type the channel's @handle, or paste a channel, video or playlist link."),
            Triple("Reddit", "r/", "Type the subreddit's name after r/ (or u/ for a person)."),
            Triple("Substack", "https://", "Paste the newsletter's link, such as name.substack.com."),
            Triple("Medium", "https://medium.com/@", "Type the writer's name after @, or paste a publication link."),
            Triple("Mastodon", "@", "Type the full handle, such as @name@mastodon.social."),
            Triple("Bluesky", "https://bsky.app/profile/", "Type the handle after profile/, such as name.bsky.social."),
        )
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items.forEach { (name, prefix, hint) ->
            AssistChip(onClick = { onPick(prefix, hint) }, label = { Text(name) })
        }
    }
}

/** Lede: the addresses being followed right now (their Follow shows a spinner). */
internal val LocalFollowing = androidx.compose.runtime.compositionLocalOf { emptySet<String>() }

/** Lede (12 Dec): the Add feeds Dialog's own focus and keyboard, so Add and Done can put the keyboard away. */
internal class DialogInput {
    var focus: FocusManager? = null
    var keyboard: SoftwareKeyboardController? = null

    fun letGo() {
        keyboard?.hide()
        focus?.clearFocus(force = true)
    }
}


/** Lede (owner, 19 Dec, plan step 3): above "New feeds go to" while results are ticked. */
@Composable
internal fun SelectBar(count: Int, onAdd: () -> Unit, onFolder: () -> Unit) {
    Surface(
        shape = AddLook.r(16), color = MaterialTheme.colorScheme.surfaceContainerHighest, shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("$count selected", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            androidx.compose.material3.OutlinedButton(onClick = onFolder, shape = me.ash.reader.brief.ui.ledeButtonShape()) { Text(androidx.compose.ui.res.stringResource(me.ash.reader.R.string.lede_t_make_a_folder)) }
            Spacer(Modifier.width(8.dp))
            androidx.compose.material3.Button(onClick = onAdd, shape = me.ash.reader.brief.ui.ledeButtonShape()) { Text("Add $count") }
        }
    }
}
