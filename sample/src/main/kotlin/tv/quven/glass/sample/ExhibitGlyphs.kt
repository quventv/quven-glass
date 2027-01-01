package tv.quven.glass.sample

import androidx.compose.material.icons.materialIcon
import androidx.compose.material.icons.materialPath
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** A note, as the system's `music.note` symbol draws it. */
internal val MusicNote: ImageVector = materialIcon(name = "Filled.MusicNote") {
    materialPath {
        moveTo(12f, 3f)
        verticalLineToRelative(10.55f)
        curveToRelative(-0.59f, -0.34f, -1.27f, -0.55f, -2f, -0.55f)
        curveToRelative(-2.21f, 0f, -4f, 1.79f, -4f, 4f)
        reflectiveCurveToRelative(1.79f, 4f, 4f, 4f)
        reflectiveCurveToRelative(4f, -1.79f, 4f, -4f)
        verticalLineTo(7f)
        horizontalLineToRelative(4f)
        verticalLineTo(3f)
        horizontalLineToRelative(-6f)
        close()
    }
}

/** Two arrows forward, as the system's `forward.fill` symbol draws them. */
internal val FastForward: ImageVector = materialIcon(name = "Filled.FastForward") {
    materialPath {
        moveTo(4f, 18f)
        lineToRelative(8.5f, -6f)
        lineTo(4f, 6f)
        verticalLineToRelative(12f)
        close()
        moveTo(13f, 6f)
        verticalLineToRelative(12f)
        lineToRelative(8.5f, -6f)
        lineTo(13f, 6f)
        close()
    }
}

/** Three dots in a row, as the system's `ellipsis` symbol draws them. */
internal val MoreHorizontal: ImageVector = materialIcon(name = "Filled.MoreHoriz") {
    for (x in listOf(6f, 12f, 18f)) {
        materialPath {
            moveTo(x, 10f)
            curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f)
            reflectiveCurveToRelative(0.9f, 2f, 2f, 2f)
            reflectiveCurveToRelative(2f, -0.9f, 2f, -2f)
            reflectiveCurveToRelative(-0.9f, -2f, -2f, -2f)
            close()
        }
    }
    this
}

/** An arrow pointing down inside a ring, as the system's `arrow.down.circle` symbol draws it. */
internal val ArrowDownCircle: ImageVector = ImageVector.Builder("ArrowDownCircle", 24.dp, 24.dp, 24f, 24f).apply {
    ring()
    path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.7f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
        moveTo(12f, 7.4f)
        verticalLineTo(16.2f)
        moveTo(8.4f, 12.8f)
        lineTo(12f, 16.4f)
        lineTo(15.6f, 12.8f)
    }
}.build()

/** Three dots inside a ring, as the system's `ellipsis.circle` symbol draws them. */
internal val EllipsisCircle: ImageVector = ImageVector.Builder("EllipsisCircle", 24.dp, 24.dp, 24f, 24f).apply {
    ring()
    for (x in listOf(7.6f, 12f, 16.4f)) dot(x, 12f)
}.build()

/** Adds the ring of the system's `.circle` symbols about the icon's centre. */
private fun ImageVector.Builder.ring() {
    path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.7f) {
        moveTo(12f, 2.9f)
        arcTo(9.1f, 9.1f, 0f, isMoreThanHalf = true, isPositiveArc = true, 11.99f, 2.9f)
        close()
    }
}

/**
 * Adds a dot 2.5 wide centred on ([x], [y]).
 *
 * @param x The dot's centre across.
 * @param y The dot's centre down.
 */
private fun ImageVector.Builder.dot(x: Float, y: Float) {
    path(fill = SolidColor(Color.Black)) {
        moveTo(x - 1.25f, y)
        arcTo(1.25f, 1.25f, 0f, isMoreThanHalf = true, isPositiveArc = true, x + 1.25f, y)
        arcTo(1.25f, 1.25f, 0f, isMoreThanHalf = true, isPositiveArc = true, x - 1.25f, y)
        close()
    }
}

/** A filled bookmark, as the system's `bookmark.fill` symbol draws it. */
internal val BookmarkFill: ImageVector = ImageVector.Builder("BookmarkFill", 24.dp, 24.dp, 24f, 24f).apply {
    path(fill = SolidColor(Color.Black)) {
        moveTo(7f, 3f)
        horizontalLineTo(17f)
        quadTo(18.5f, 3f, 18.5f, 4.5f)
        verticalLineTo(21f)
        lineTo(12f, 16.6f)
        lineTo(5.5f, 21f)
        verticalLineTo(4.5f)
        quadTo(5.5f, 3f, 7f, 3f)
        close()
    }
}.build()

/** Three books standing side by side, the last leaning, as the system's `books.vertical.fill` symbol draws them. */
internal val BooksVertical: ImageVector = ImageVector.Builder("BooksVertical", 24.dp, 24.dp, 24f, 24f).apply {
    path(fill = SolidColor(Color.Black)) {
        moveTo(3f, 4f); horizontalLineTo(7f); verticalLineTo(20f); horizontalLineTo(3f); close()
        moveTo(8.5f, 6f); horizontalLineTo(12.5f); verticalLineTo(20f); horizontalLineTo(8.5f); close()
        moveTo(14.2f, 5.6f); lineTo(17.9f, 4.6f); lineTo(21.6f, 18.4f); lineTo(17.9f, 19.4f); close()
    }
}.build()

/** A filled frame with a play mark over the outline of a second behind it, as the system's
 * `play.rectangle.on.rectangle.fill` symbol draws them. */
internal val PlayStack: ImageVector = ImageVector.Builder("PlayStack", 24.dp, 24.dp, 24f, 24f).apply {
    path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
        moveTo(7f, 4f); horizontalLineTo(19f); quadTo(21f, 4f, 21f, 6f); verticalLineTo(14f)
    }
    path(fill = SolidColor(Color.Black), pathFillType = PathFillType.EvenOdd) {
        moveTo(5f, 7.5f); horizontalLineTo(16f); quadTo(18f, 7.5f, 18f, 9.5f); verticalLineTo(18f); quadTo(18f, 20f, 16f, 20f)
        horizontalLineTo(5f); quadTo(3f, 20f, 3f, 18f); verticalLineTo(9.5f); quadTo(3f, 7.5f, 5f, 7.5f); close()
        moveTo(8.8f, 10.6f); lineTo(13.6f, 13.75f); lineTo(8.8f, 16.9f); close()
    }
}.build()

/** Two frames with arrows turning between them, as the system's `rectangle.2.swap` symbol draws them. */
internal val SwapFrames: ImageVector = ImageVector.Builder("SwapFrames", 24.dp, 24.dp, 24f, 24f).apply {
    path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
        moveTo(3.5f, 4f); horizontalLineTo(11f); verticalLineTo(10f); horizontalLineTo(3.5f); close()
        moveTo(13f, 14f); horizontalLineTo(20.5f); verticalLineTo(20f); horizontalLineTo(13f); close()
        moveTo(14.5f, 4.5f); quadTo(19.5f, 4.5f, 19.5f, 10f); moveTo(17.5f, 8.5f); lineTo(19.5f, 10.5f); lineTo(21.5f, 8.5f)
        moveTo(9.5f, 19.5f); quadTo(4.5f, 19.5f, 4.5f, 14f); moveTo(6.5f, 15.5f); lineTo(4.5f, 13.5f); lineTo(2.5f, 15.5f)
    }
}.build()

/** A crescent moon with small letters beside it, as the system's `moon.zzz` symbol draws it. */
internal val MoonZzz: ImageVector = ImageVector.Builder("MoonZzz", 24.dp, 24.dp, 24f, 24f).apply {
    path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.7f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
        moveTo(11.5f, 6.5f)
        arcTo(8f, 8f, 0f, isMoreThanHalf = true, isPositiveArc = false, x1 = 19.5f, y1 = 16f)
        arcTo(6.6f, 6.6f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 11.5f, y1 = 6.5f)
        close()
        moveTo(15f, 3f)
        horizontalLineTo(18f)
        lineTo(15f, 6.4f)
        horizontalLineTo(18f)
        moveTo(19.4f, 7.6f)
        horizontalLineTo(21.6f)
        lineTo(19.4f, 10.2f)
        horizontalLineTo(21.6f)
    }
}.build()

/** A triangle pointing forward, as the system's `play.fill` symbol draws it. */
internal val PlayFill: ImageVector = ImageVector.Builder("PlayFill", 24.dp, 24.dp, 24f, 24f, autoMirror = true).apply {
    path(fill = SolidColor(Color.Black), stroke = SolidColor(Color.Black), strokeLineWidth = 1.6f, strokeLineJoin = StrokeJoin.Round) {
        moveTo(6.6f, 4.4f)
        lineTo(19.2f, 12f)
        lineTo(6.6f, 19.6f)
        close()
    }
}.build()

/** A letter i in a ring, as the system's `info.circle` symbol draws it. */
internal val InfoCircle: ImageVector = ImageVector.Builder("InfoCircle", 24.dp, 24.dp, 24f, 24f).apply {
    ring()
    path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round) {
        moveTo(12f, 10.8f)
        verticalLineTo(16.8f)
    }
    dot(12f, 7.6f)
}.build()

/** A ribbon notched at its foot, as the system's `bookmark` symbol draws it. */
internal val Bookmark: ImageVector = ImageVector.Builder("Bookmark", 24.dp, 24.dp, 24f, 24f).apply {
    path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.6f, strokeLineJoin = StrokeJoin.Round) {
        moveTo(7.6f, 3f)
        horizontalLineTo(16.4f)
        quadTo(18f, 3f, 18f, 4.6f)
        verticalLineTo(21f)
        lineTo(12f, 16.6f)
        lineTo(6f, 21f)
        verticalLineTo(4.6f)
        quadTo(6f, 3f, 7.6f, 3f)
        close()
    }
}.build()

/** A bin with its lid and ribs, as the system's `trash` symbol draws it. */
internal val Trash: ImageVector = ImageVector.Builder("Trash", 24.dp, 24.dp, 24f, 24f).apply {
    path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
        moveTo(3.8f, 6f)
        horizontalLineTo(20.2f)
        moveTo(9f, 6f)
        verticalLineTo(4.4f)
        quadTo(9f, 3f, 10.4f, 3f)
        horizontalLineTo(13.6f)
        quadTo(15f, 3f, 15f, 4.4f)
        verticalLineTo(6f)
        moveTo(5.6f, 6f)
        lineTo(6.6f, 19.4f)
        quadTo(6.8f, 21f, 8.4f, 21f)
        horizontalLineTo(15.6f)
        quadTo(17.2f, 21f, 17.4f, 19.4f)
        lineTo(18.4f, 6f)
        moveTo(10f, 9.6f)
        verticalLineTo(17.4f)
        moveTo(14f, 9.6f)
        verticalLineTo(17.4f)
    }
}.build()

/** A chevron pointing back, as the system's `chevron.left` symbol draws it. */
internal val ChevronBack: ImageVector = ImageVector.Builder("ChevronBack", 24.dp, 24.dp, 24f, 24f, autoMirror = true).apply {
    path(stroke = SolidColor(Color.Black), strokeLineWidth = 2.4f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
        moveTo(15.5f, 3.2f)
        lineTo(7f, 12f)
        lineTo(15.5f, 20.8f)
    }
}.build()

/** A tray with an arrow rising out of it, as the system's `square.and.arrow.up` symbol draws it. */
internal val ShareUp: ImageVector = ImageVector.Builder("ShareUp", 24.dp, 24.dp, 24f, 24f).apply {
    path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
        moveTo(12f, 2.8f)
        verticalLineTo(14.5f)
        moveTo(8.2f, 6.6f)
        lineTo(12f, 2.8f)
        lineTo(15.8f, 6.6f)
        moveTo(8.6f, 9.8f)
        horizontalLineTo(7f)
        quadTo(5.2f, 9.8f, 5.2f, 11.6f)
        verticalLineTo(19.4f)
        quadTo(5.2f, 21.2f, 7f, 21.2f)
        horizontalLineTo(17f)
        quadTo(18.8f, 21.2f, 18.8f, 19.4f)
        verticalLineTo(11.6f)
        quadTo(18.8f, 9.8f, 17f, 9.8f)
        horizontalLineTo(15.4f)
    }
}.build()

/** Two crossing arrows, as the system's `shuffle` symbol draws them. */
internal val Shuffle: ImageVector = materialIcon(name = "Filled.Shuffle") {
    materialPath {
        moveTo(10.59f, 9.17f)
        lineTo(5.41f, 4f)
        lineTo(4f, 5.41f)
        lineToRelative(5.17f, 5.17f)
        lineToRelative(1.42f, -1.41f)
        close()
        moveTo(14.5f, 4f)
        lineToRelative(2.04f, 2.04f)
        lineTo(4f, 18.59f)
        lineTo(5.41f, 20f)
        lineTo(17.96f, 7.46f)
        lineTo(20f, 9.5f)
        verticalLineTo(4f)
        horizontalLineToRelative(-5.5f)
        close()
        moveTo(14.83f, 13.41f)
        lineToRelative(-1.41f, 1.41f)
        lineToRelative(3.13f, 3.13f)
        lineTo(14.5f, 20f)
        horizontalLineTo(20f)
        verticalLineToRelative(-5.5f)
        lineToRelative(-2.04f, 2.04f)
        lineToRelative(-3.13f, -3.13f)
        close()
    }
}

/** A window with a column at its start, as the system's `sidebar.left` symbol draws it. */
internal val SidebarSymbol: ImageVector = ImageVector.Builder("SidebarLeft", 24.dp, 24.dp, 24f, 24f).apply {
    addPath(
        PathParser().parsePathString("M5 4.5h14a2.5 2.5 0 0 1 2.5 2.5v10a2.5 2.5 0 0 1 -2.5 2.5h-14a2.5 2.5 0 0 1 -2.5 -2.5v-10a2.5 2.5 0 0 1 2.5 -2.5z M9.5 4.5v15").toNodes(),
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 1.8f,
    )
    // The three short rows the system's symbol draws in its left pane.
    addPath(
        PathParser().parsePathString("M5 8h2.2 M5 10.5h2.2 M5 13h2.2").toNodes(),
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 1.5f,
        strokeLineCap = StrokeCap.Round,
    )
}.build()

/** A downward arrow, as the system's `arrow.down` symbol draws it. */
internal val ArrowDownward: ImageVector = materialIcon(name = "Filled.ArrowDownward") {
    materialPath {
        moveTo(20f, 12f)
        lineToRelative(-1.41f, -1.41f)
        lineTo(13f, 16.17f)
        verticalLineTo(4f)
        horizontalLineToRelative(-2f)
        verticalLineToRelative(12.17f)
        lineToRelative(-5.58f, -5.59f)
        lineTo(4f, 12f)
        lineToRelative(8f, 8f)
        lineToRelative(8f, -8f)
        close()
    }
}
