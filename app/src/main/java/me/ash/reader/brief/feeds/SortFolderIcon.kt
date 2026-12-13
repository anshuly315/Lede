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
    strokedIcon(
        "SortFolder",
        "M13 18H5a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v1.5" +
            "M16 20.5v-8M13.8 14.7l2.2-2.2 2.2 2.2M20.5 12.5v8M18.3 18.3l2.2 2.2 2.2-2.2",
    )
}

/**
 * Lede (phone check, 10 Dec): the expand-all button's folders, drawn in the Sort icon's stroke so the three read
 * as one folder (Material's filled FolderOpen looked almost the same as its Folder at this size).
 * Closed: the Sort icon's folder, whole. Open: the same back, with the front flap tipped forward.
 */
val FolderClosedIcon: ImageVector by lazy {
    strokedIcon("FolderClosed", "M5 18h14a2 2 0 0 0 2-2V9a2 2 0 0 0-2-2h-8l-2-2H5a2 2 0 0 0-2 2v9a2 2 0 0 0 2 2z")
}

val FolderOpenIcon: ImageVector by lazy {
    strokedIcon(
        "FolderOpen",
        "M3 16V7a2 2 0 0 1 2-2h4l2 2h6a2 2 0 0 1 2 2v1" +
            "M3 16l2.5-5.3A1.2 1.2 0 0 1 6.6 10h14a1 1 0 0 1 .95 1.3l-1.8 5.3A2 2 0 0 1 17.9 18H5a2 2 0 0 1-2-2z",
    )
}

/**
 * Lede (owner, 13 Dec): the same two folders for a folder row's small icon (drawn about 12 to 20 dp), where the
 * 1.8 stroke reads too faint: a slightly heavier 2.2 stroke, same shapes.
 */
val FolderClosedIconSmall: ImageVector by lazy {
    strokedIcon("FolderClosedSmall", "M5 18h14a2 2 0 0 0 2-2V9a2 2 0 0 0-2-2h-8l-2-2H5a2 2 0 0 0-2 2v9a2 2 0 0 0 2 2z", 2.2f)
}

val FolderOpenIconSmall: ImageVector by lazy {
    strokedIcon(
        "FolderOpenSmall",
        "M3 16V7a2 2 0 0 1 2-2h4l2 2h6a2 2 0 0 1 2 2v1" +
            "M3 16l2.5-5.3A1.2 1.2 0 0 1 6.6 10h14a1 1 0 0 1 .95 1.3l-1.8 5.3A2 2 0 0 1 17.9 18H5a2 2 0 0 1-2-2z",
        2.2f,
    )
}

private fun strokedIcon(name: String, d: String, width: Float = 1.8f): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).addPath(
        pathData = PathParser().parsePathString(d).toNodes(),
        stroke = SolidColor(Color.Black),
        strokeLineWidth = width,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
    ).build()
