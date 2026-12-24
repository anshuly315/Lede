package me.ash.reader.ui.component.base

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.Icons // Brief You
import me.ash.reader.brief.ui.TonalCircleButton // Brief You
import android.view.HapticFeedbackConstants
import android.view.SoundEffectConstants
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import me.ash.reader.brief.reading.LocalOverPicture
import me.ash.reader.brief.ui.LedeHaptics
import me.ash.reader.brief.ui.LongPressHint

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedbackIconButton(
    modifier: Modifier = Modifier,
    imageVector: ImageVector,
    contentDescription: String?,
    tint: Color = LocalContentColor.current,
    enabled: Boolean = true,
    showBadge: Boolean = false,
    isHaptic: Boolean? = true,
    isSound: Boolean? = true,
    onClick: () -> Unit = {},
) {
    val view = LocalView.current

    // Brief You: every back arrow (Settings and its pages, AI model, Reading stats, Filters) is the
    // same tonal circle as the article list's back button.
    if (imageVector == Icons.AutoMirrored.Outlined.ArrowBack) { // Brief You
        TonalCircleButton( // Brief You
            icon = imageVector, // Brief You
            description = contentDescription.orEmpty(), // Brief You
        ) { // Brief You
            if (isHaptic == true) LedeHaptics.tap() // Brief You
            if (isSound == true) view.playSoundEffect(SoundEffectConstants.CLICK) // Brief You
            onClick() // Brief You
        } // Brief You
        return // Brief You
    } // Brief You

    LongPressHint(contentDescription) { // Lede: hold for the button's name
    BadgedBox(
        badge = {
            if (showBadge) {
                Badge(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape),
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                )
            }
        }
    ) {
        // Lede (owner, 21 Dec): over the article's picture (Classic) each button sits on a small squared patch of the
        // page colour, so it reads on any photo without a fade washing over the picture.
        val overPicture = LocalOverPicture.current
        IconButton(
            modifier = if (overPicture) Modifier.padding(horizontal = 3.dp).size(40.dp)
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f), RoundedCornerShape(4.dp)) else Modifier,
            enabled = enabled,
            onClick = {
                if (isHaptic == true) LedeHaptics.tap() // Brief You (Lede): its own haptics
                if (isSound == true) view.playSoundEffect(SoundEffectConstants.CLICK)
                onClick()
            },
        ) {
            Icon(
                modifier = modifier,
                imageVector = imageVector,
                contentDescription = contentDescription,
                tint = tint,
            )
        }
    }
    } // Lede: LongPressHint
}
