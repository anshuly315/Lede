package me.ash.reader.ui.page.home.flow

import android.view.HapticFeedbackConstants
import android.view.SoundEffectConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import me.ash.reader.R
import me.ash.reader.domain.model.general.MarkAsReadConditions
import me.ash.reader.ui.component.base.AnimatedPopup
import me.ash.reader.ui.component.base.RYExtensibleVisibility
import me.ash.reader.ui.theme.palette.alwaysLight
import me.ash.reader.brief.ui.LedeHaptics

@Composable
fun MarkAsReadBar(
    onItemClick: (MarkAsReadConditions) -> Unit = {},
) {
    Row(
        modifier = Modifier
            .padding(horizontal = 24.dp)
            .padding(vertical = 12.dp)
            .fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MarkAsReadBarItem(
            modifier = Modifier.width(56.dp),
            text = stringResource(R.string.seven_days),
            spoken = stringResource(R.string.lede_t_mark_older_than_7_days),
        ) {
            onItemClick(MarkAsReadConditions.SevenDays)
        }
        MarkAsReadBarItem(
            modifier = Modifier.width(56.dp),
            text = stringResource(R.string.three_days),
            spoken = stringResource(R.string.lede_t_mark_older_than_3_days),
        ) {
            onItemClick(MarkAsReadConditions.ThreeDays)
        }
        MarkAsReadBarItem(
            modifier = Modifier.width(56.dp),
            text = stringResource(R.string.one_day),
            spoken = stringResource(R.string.lede_t_mark_older_than_1_day),
        ) {
            onItemClick(MarkAsReadConditions.OneDay)
        }
        MarkAsReadBarItem(
            modifier = Modifier.weight(1f),
            text = stringResource(R.string.mark_all_as_read),
            isPrimary = true,
        ) {
            onItemClick(MarkAsReadConditions.All)
        }
    }
}

@Composable
fun MarkAsReadBarItem(
    modifier: Modifier = Modifier,
    text: String,
    isPrimary: Boolean = false,
    /** Lede (25 Dec, TalkBack): what it does, in words: "7d" alone says little. */
    spoken: String? = null,
    onClick: () -> Unit = {},
) {
    val view = LocalView.current

    Surface(
        modifier = modifier
            .height(56.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable {
                LedeHaptics.tap() // Brief You (Lede): its own haptics
                view.playSoundEffect(SoundEffectConstants.CLICK)
                onClick()
            }
            .then(if (spoken != null) Modifier.semantics { contentDescription = spoken } else Modifier),
        tonalElevation = 2.dp,
        shape = RoundedCornerShape(16.dp),
        color = if (isPrimary) {
            MaterialTheme.colorScheme.primaryContainer alwaysLight true
        } else {
            MaterialTheme.colorScheme.surface
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 5.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                modifier = if (spoken != null) Modifier.clearAndSetSemantics {} else Modifier,
                style = MaterialTheme.typography.titleSmall.copy(
                    textAlign = TextAlign.Center,
                ),
                color = if (isPrimary) {
                    MaterialTheme.colorScheme.onSurface alwaysLight true
                } else {
                    MaterialTheme.colorScheme.secondary
                },
            )
        }
    }
    if (!isPrimary) {
        Spacer(modifier = Modifier.width(8.dp))
    }
}
