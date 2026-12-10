package me.ash.reader.brief.feeds

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * Lede (owner, 10 Dec): the Sort icon the Feeds folder button turns into when held.
 * A folder that opens at its bottom-right corner, with an up and a down arrow in that corner.
 * Stroke 1.8, round caps and joins; Icon's tint colours it.
 */
val SortFolderIcon: ImageVector by lazy {
    ImageVector.Builder("SortFolder", 24.dp, 24.dp, 24f, 24f).addPath(
        pathData = PathParser().parsePathString(
            "M13 18H5a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v1.5" +
                "M16 20.5v-8M13.8 14.7l2.2-2.2 2.2 2.2M20.5 12.5v8M18.3 18.3l2.2 2.2 2.2-2.2",
        ).toNodes(),
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 1.8f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
    ).build()
}
