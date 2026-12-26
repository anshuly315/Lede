package me.ash.reader.brief.foryou

import kotlinx.coroutines.flow.lastOrNull
import me.ash.reader.brief.motion.slowDrift
import me.ash.reader.brief.motion.tiltWithPhone
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.outlined.ExpandMore
import me.ash.reader.brief.motion.holdCapture // Lede (Batch E)
import androidx.compose.ui.draw.clipToBounds // Lede (Batch E)
import androidx.compose.foundation.gestures.detectHorizontalDragGestures // Lede (Batch E)

import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.combinedClickable
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Xml
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.material.icons.outlined.Info
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import kotlinx.coroutines.flow.first
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.ash.reader.R
import me.ash.reader.brief.ui.BriefDropdownMenu
import me.ash.reader.brief.ui.BriefLoading
import me.ash.reader.brief.ui.Corner
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.mutableFloatStateOf
import me.ash.reader.brief.ui.TextButton
import me.ash.reader.ui.component.base.DisplayText
import me.ash.reader.ui.component.base.FeedbackIconButton
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.theme.palette.onLight
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Locale
import me.ash.reader.brief.ui.openOrSay
import androidx.compose.foundation.ExperimentalFoundationApi
import me.ash.reader.brief.feeds.FeedAccent
import me.ash.reader.brief.list.PictureLarge
import me.ash.reader.brief.ui.style.BriefStyle
import me.ash.reader.infrastructure.preference.LocalAmoledDarkTheme
import me.ash.reader.infrastructure.preference.LocalDarkTheme
import me.ash.reader.ui.component.base.RYAsyncImage

// Lede (owner, 24 Dec, pick 19): moved here, unchanged, from ForYou.kt, which had grown to 1458 lines.

/** Lede: opens [link] in the browser. */
internal fun uriHandlerOpen(context: Context, link: String) {
    context.openOrSay { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

/** Lede: Discover's Pictures size: the story's picture with its title under it; hold to see the picture large. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun DiscoverPictureTile(item: ForYouItem, image: String?, modifier: Modifier, onOpen: () -> Unit) {
    var large by remember { mutableStateOf(false) }
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(onClick = onOpen, onLongClick = { if (image != null) large = true })
            .padding(4.dp),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh), contentAlignment = Alignment.Center) {
            if (image != null) RYAsyncImage(modifier = Modifier.fillMaxSize(), data = image, contentScale = ContentScale.Crop)
            else Text(item.source.take(1).uppercase(), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(item.title, style = MaterialTheme.typography.labelLarge, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 2.dp))
    }
    if (large && image != null) PictureLarge(image) { large = false }
}


/**
 * Lede (Batch E, after SolCube's picture-derived colours): Discover drawn in a Material scheme made from
 * the picture of the day's main colour, like the reading page does with an article's picture. Follows
 * Colour & style → picture colours, and never in E-ink.
 */
@Composable
internal fun DiscoverPictureTheme(picture: ForYouFetcher.Picture?, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val on = BriefStyle.pictureColors && !BriefStyle.paper
    val url = picture?.url?.takeIf { on }
    var seed by remember(url) { mutableStateOf(url?.let { FeedAccent.knownPictureColor(it).second }) }
    LaunchedEffect(url) { if (url != null && seed == null) seed = FeedAccent.pictureColor(context, url) }
    val isDark = LocalDarkTheme.current.isDarkTheme()
    val isAmoled = isDark && LocalAmoledDarkTheme.current.value
    val s = seed
    val scheme = remember(s, isDark, isAmoled) { s?.let { me.ash.reader.brief.ui.pictureColorScheme(Color(it), isDark, isAmoled) } }
    if (scheme == null) content() else MaterialTheme(colorScheme = scheme, content = content)
}


/**
 * Lede (owner, 8 Dec): Trending's "Sites to follow": from NewsBlur's catalogue, the sites most of its
 * readers follow (Popular), or well-liked smaller ones (Hidden gems). NewsBlur's own live trending is
 * worked out on its server from its readers, so Lede uses the catalogue's reader counts instead.
 */
