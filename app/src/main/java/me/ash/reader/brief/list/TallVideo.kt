package me.ash.reader.brief.list

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.size.Precision
import coil3.size.Scale
import me.ash.reader.ui.component.base.RYAsyncImage

/**
 * Lede (owner, 9 Dec): "portrait video cards still look like landscape". An upright video (a YouTube
 * Short) in a list: the picture stands upright (9:16) in the middle of a 4:3 card, over a blurred,
 * darkened copy of itself, with the play mark and a SHORT label, instead of a wide crop of its middle.
 * The thumbnail is cropped to 9:16 from its middle, where a Short's upright frame sits.
 */
@Composable
fun TallVideoPicture(data: Any, corner: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxWidth().aspectRatio(4f / 3f).clip(RoundedCornerShape(corner)).background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        // Behind: the same picture, blurred and darkened (no blur before Android 12, just darker).
        RYAsyncImage(
            modifier = Modifier.matchParentSize().blur(28.dp),
            data = data,
            scale = Scale.FILL,
            precision = Precision.INEXACT,
            contentScale = ContentScale.Crop,
        )
        Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.45f)))
        // In front: the upright frame.
        RYAsyncImage(
            modifier = Modifier.fillMaxHeight().aspectRatio(9f / 16f).clip(RoundedCornerShape(corner)),
            data = data,
            scale = Scale.FILL,
            precision = Precision.INEXACT,
            contentScale = ContentScale.Crop,
        )
        me.ash.reader.brief.webview.VideoPlayMark()
        Text(
            "SHORT",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp),
            color = Color.White,
            modifier = Modifier.align(Alignment.TopStart).padding(10.dp)
                .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(50))
                .padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}
