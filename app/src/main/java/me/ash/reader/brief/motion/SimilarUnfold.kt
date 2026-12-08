package me.ash.reader.brief.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import me.ash.reader.brief.ui.style.LedeMotion
import me.ash.reader.domain.model.article.ArticleWithFeed
import kotlin.math.roundToInt

/** Lede (8 Dec motion batch): a lead story's similar stories, as Advanced settings → Motion says. */
@Composable
fun SimilarStories(stories: List<Pair<ArticleWithFeed, Int>>, onClick: (ArticleWithFeed, Int) -> Unit) {
    if (MotionExtras.similar == SimilarStyle.Unfold) SimilarUnfold(stories, onClick)
    else me.ash.reader.brief.list.SimilarStrip(stories, onClick)
}

/** Which lead stories have their similar stories open (kept while the list scrolls). */
private val openLeads = mutableStateMapOf<String, Boolean>()

/** Fold times, after Ramotion's folding-cell (MIT): the first fold 0.33 s, the others 0.26 s each. */
private const val FIRST_FOLD = 330
private const val NEXT_FOLD = 260

/**
 * Lede (8 Dec motion batch): the similar stories folded under their lead story like paper, after
 * Ramotion's folding-cell (MIT). "N similar stories" opens them: each one swings down from the
 * edge of the one above (a turn about its top edge from -90° to 0°, darker while it turns), one
 * after another, and folds back up in the opposite order.
 */
@Composable
fun SimilarUnfold(stories: List<Pair<ArticleWithFeed, Int>>, onClick: (ArticleWithFeed, Int) -> Unit) {
    val leadKey = stories.first().first.article.id
    val open = openLeads[leadKey] == true
    val chevron by animateFloatAsState(if (open) 180f else 0f, tween(FIRST_FOLD, easing = FastOutSlowInEasing), label = "unfoldChevron")
    Column(Modifier.fillMaxWidth().padding(start = 24.dp, end = 16.dp, bottom = 8.dp)) {
        Row(
            Modifier.clip(RoundedCornerShape(50)).clickable { openLeads[leadKey] = !open }.padding(vertical = 6.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                "${stories.size} similar ${if (stories.size == 1) "story" else "stories"}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Icon(Icons.Outlined.ExpandMore, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp).graphicsLayer { rotationZ = chevron })
        }
        stories.forEachIndexed { i, (a, index) ->
            // 0 = folded away, 1 = open; each fold waits for the ones above it (below it when closing).
            val fold = remember(leadKey, i) { Animatable(if (open) 1f else 0f) }
            LaunchedEffect(open) {
                val n = stories.size
                val wait = if (open) (if (i == 0) 0 else FIRST_FOLD + (i - 1) * NEXT_FOLD) else (n - 1 - i) * NEXT_FOLD
                kotlinx.coroutines.delay((wait * LedeMotion.factor).toLong())
                fold.animateTo(if (open) 1f else 0f, tween(if (i == 0) FIRST_FOLD else NEXT_FOLD, easing = FastOutSlowInEasing))
            }
            if (fold.value > 0f) {
                Surface(
                    shape = RoundedCornerShape(me.ash.reader.brief.ui.Corner.Small),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        // The row takes room as it swings down, so the list below moves with the paper.
                        .layout { m, c ->
                            val p = m.measure(c)
                            val h = (p.height * fold.value).roundToInt()
                            layout(p.width, h) { p.place(0, 0) }
                        }
                        .padding(top = 4.dp)
                        .graphicsLayer {
                            transformOrigin = TransformOrigin(0.5f, 0f)
                            rotationX = (1f - fold.value) * -90f
                            cameraDistance = 12f * density
                            alpha = 0.35f + 0.65f * fold.value
                        }
                        .alpha(if (a.article.isUnread) 1f else 0.55f)
                        .clickable { onClick(a, index) },
                ) {
                    Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(a.feed.name, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(a.article.title, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}
