/**
 * Copyright (C) 2021 Kyant0
 *
 * @link https://github.com/Kyant0/MusicYou
 * @author Kyant0
 * @modifier Ashinch
 */

package me.ash.reader.ui.component.base

import android.view.SoundEffectConstants
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.CompositionLocalProvider
import me.ash.reader.brief.ui.BannerCookie
import me.ash.reader.brief.ui.LocalPressFeel

@Composable
fun Banner(
    modifier: Modifier = Modifier,
    title: String,
    desc: String? = null,
    backgroundColor: Color = me.ash.reader.brief.ui.bannerContainer(), // Brief You: tinted, not glaring, in dark mode
    icon: ImageVector? = null,
    action: (@Composable () -> Unit)? = null,
    onClick: () -> Unit = {},
) {
    Banner(
        modifier = modifier,
        title = title,
        desc = desc,
        backgroundColor = backgroundColor,
        contentColor = MaterialTheme.colorScheme.contentColorFor(backgroundColor),
        icon = icon?.let {
            {
                // Brief You: on the Filters tiles' cookie, turning while the banner is held
                BannerCookie(icon, MaterialTheme.colorScheme.contentColorFor(backgroundColor))
                Spacer(modifier = Modifier.width(16.dp))
            }
        },
        action = action,
        onClick = onClick
    )
}


@Composable
fun Banner(
    modifier: Modifier = Modifier,
    title: String,
    desc: String? = null,
    backgroundColor: Color = me.ash.reader.brief.ui.bannerContainer(), // Brief You: tinted, not glaring, in dark mode
    contentColor: Color = MaterialTheme.colorScheme.contentColorFor(backgroundColor),
    icon: (@Composable () -> Unit)? = null,
    action: (@Composable () -> Unit)? = null,
    /** Lede (owner, 14 Dec): artwork drawn behind the card's content, filling it (the Feeds page's top card). */
    art: (@Composable () -> Unit)? = null,
    /** Lede (owner, 14 Dec): a quiet second line under [desc] (shown after a hold on it). */
    extra: String? = null,
    /** Lede (owner, 14 Dec): a long hold on [desc]. */
    onDescHold: (() -> Unit)? = null,
    onClick: () -> Unit = {},
) {
    val view = LocalView.current
    // Brief You: the tiles' press (squeeze, tighter corners, spring back), gentler for a wide card.
    val press = me.ash.reader.brief.ui.rememberPressFeel(rest = 32.dp, held = 18.dp, bumps = 9, squeezeTo = 0.98f)

    Surface(
        modifier = with(press) { modifier // Brief You: squeezes when pressed
            .padding(horizontal = 16.dp)
            .squeeze() // Brief You
            .fillMaxWidth() }, // Brief You
        color = me.ash.reader.brief.ui.lookCardFill(backgroundColor).first, // Lede: frosted with glass, paper with a hairline in E-ink
        border = me.ash.reader.brief.ui.lookCardFill(backgroundColor).second,
        shape = RoundedCornerShape(press.corner), // Brief You: was 32 dp, now tightens when pressed
        contentColor = contentColor,
        interactionSource = press.interaction, // Brief You
        onClick = {
            view.playSoundEffect(SoundEffectConstants.CLICK)
            onClick()
        }
    ) {
        CompositionLocalProvider(LocalPressFeel provides press) { // Brief You: for the cookie and arrow
        Box { // Lede (14 Dec): the art, when there is some, behind the row
        if (art != null) Box(Modifier.matchParentSize()) { art() }
        Row(
            modifier = Modifier
                .heightIn(min = 88.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            icon?.invoke()
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = title,
                    maxLines = if (desc == null) 2 else 1,
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                    overflow = TextOverflow.Ellipsis,
                )
                desc?.let {
                    Text(
                        modifier = if (onDescHold != null) Modifier.pointerInput(Unit) { detectTapGestures(onLongPress = { onDescHold() }, onTap = { onClick() }) } else Modifier, // Lede (14 Dec): hold for the second line; a tap still opens
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = contentColor.copy(alpha = .7f),
                        maxLines = 3, // Lede: full descriptions
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (extra != null) Text(
                        text = extra,
                        style = MaterialTheme.typography.bodySmall,
                        color = contentColor.copy(alpha = .7f),
                        maxLines = 4, // Lede (owner, 21 Dec): the held line in full (was cut at one line)
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            action?.let {
                Box(Modifier.padding(start = 16.dp)) {
                    it()
                }
            }
        }
        } // Lede (14 Dec)
        } // Brief You
    }
}