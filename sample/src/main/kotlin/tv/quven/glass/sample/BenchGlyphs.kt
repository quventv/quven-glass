package tv.quven.glass.sample

import android.content.Context
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.size

@Composable
internal fun BenchGlyph(name: String, size: Dp, colour: Color) {
    androidx.compose.foundation.Image(benchGlyph(name), null, Modifier.size(size), colorFilter = ColorFilter.tint(colour))
}

/** Returns the glyph named in the file both benches read. */
@Composable
internal fun benchGlyph(name: String): Painter {
    val context = LocalContext.current
    return rememberVectorPainter(remember(name) { readGlyph(context, name) })
}

/** Returns a glyph with the room about it a toolbar's 26 dp ask for, so it stands as large as the system draws it there. */
@Composable
internal fun barGlyph(name: String): Painter {
    val context = LocalContext.current
    return rememberVectorPainter(remember(name) { readGlyph(context, name) })
}

private fun readGlyph(context: Context, name: String, room: Float = 0f): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f + 2 * room, 24f + 2 * room).apply {
        addGroup(translationX = room, translationY = room)
        context.assets.open("glyphs.txt").bufferedReader().useLines { lines ->
            lines.filter { it.startsWith("$name|") }.forEach { line ->
                val (_, width, path) = line.split('|')
                val nodes = PathParser().parsePathString(path).toNodes()
                val stroke = width.toFloat()
                if (stroke == 0f) addPath(nodes, fill = SolidColor(Color.Black))
                else addPath(nodes, stroke = SolidColor(Color.Black), strokeLineWidth = stroke, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            }
        }
        clearGroup()
    }.build()
