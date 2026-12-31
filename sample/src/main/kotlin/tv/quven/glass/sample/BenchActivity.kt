package tv.quven.glass.sample

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.MotionEvent
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import java.io.File
import kotlin.math.cos
import kotlin.math.roundToInt
import tv.quven.glass.LocalQuvenGlassAlertHost
import tv.quven.glass.LocalQuvenGlassBackdrop
import tv.quven.glass.LocalQuvenGlassMenuHost
import tv.quven.glass.LocalQuvenGlassSheetHost
import tv.quven.glass.ProvideQuvenGlassTextToolbar
import tv.quven.glass.QuvenGlassAlertHost
import tv.quven.glass.QuvenGlassBackdrop
import tv.quven.glass.QuvenGlassMenuHost
import tv.quven.glass.QuvenGlassSheetHost
import tv.quven.glass.quvenGlassSource
import tv.quven.glass.rememberQuvenGlassAlertHostState
import tv.quven.glass.rememberQuvenGlassBackdrop
import tv.quven.glass.rememberQuvenGlassMenuHostState
import tv.quven.glass.rememberQuvenGlassSheetHostState

/**
 * The bench: the library's controls laid out on a phone's canvas at fixed places over a picture, as the iOS reference's
 * bench lays out the system's over the same picture, so the two are compared pixel by pixel and frame by frame.
 *
 * The canvas is an iPhone Air's, 420 by 912, given to the device by `wm size` and `wm density`; the bars are hidden and the
 * room they would take is that iPhone's. `scene` names the scene, `backdrop` the picture, pushed to `/data/local/tmp/quven-bench/`, `offset`
 * how far it is scrolled, `sweep` how fast it scrolls and `script` the finger's moves, as `milliseconds action x y`
 * separated by `;`, such as `900 down 60 120;1020 up 60 120`. Each move is told in the log under `QuvenBench` once it is made, after the name `run`
 * gives this start, so a picture is taken after it, however slowly the bench started and whatever an earlier start has told.
 */
class BenchActivity : ComponentActivity() {

    private var pressed by mutableStateOf(false)
    private var isDrawn = false
    private val hands = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.attributes = window.attributes.apply { layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS }
        }
        val scene = intent.getStringExtra("scene") ?: "glass"
        val name = intent.getStringExtra("backdrop") ?: "hard"
        val picture = pattern(name, resources.configuration) ?: File("/data/local/tmp/quven-bench/backdrop_$name.png")
            .takeIf(File::exists)?.let { BitmapFactory.decodeFile(it.path).asImageBitmap() }
        val offset = intent.getFloatExtra("offset", 0f)
        val sweep = intent.getFloatExtra("sweep", 0f)
        val rise = intent.getFloatExtra("rise", 0f)
        val root = AppleCanvas(this)
        val page = ComposeView(this)
        page.setContent {
            Bench(scene, picture, offset + rise, sweep, rise) { pressed }
            LaunchedEffect(Unit) {
                repeat(DrawnFrames) { withFrameNanos {} }
                isDrawn = true
                begin()
            }
        }
        root.addView(page)
        setContentView(root)
    }

    // The bars leave once the window is the viewer's, or the system brings them back.
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus) return
        WindowCompat.getInsetsController(window, window.decorView).hide(WindowInsetsCompat.Type.systemBars())
        begin()
    }

    // Begins the script once, when the scene is drawn and the window takes a finger: one that came sooner would be lost.
    private fun begin() {
        if (!isDrawn || !hasWindowFocus()) return
        intent.getStringExtra("script")?.let { perform(it, run = intent.getStringExtra("run").orEmpty()) }
        intent.removeExtra("script")
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        pressed = event.actionMasked != MotionEvent.ACTION_UP && event.actionMasked != MotionEvent.ACTION_CANCEL
        return super.dispatchTouchEvent(event)
    }

    // Performs the script from a moment on, a straight move between two points in steps of a frame.
    private fun perform(script: String, run: String) {
        val density = resources.displayMetrics.density
        val start = SystemClock.uptimeMillis() + SettleMillis
        var downAt = 0L
        var last: Triple<Long, Float, Float>? = null
        fun post(at: Long, action: Int, x: Float, y: Float) {
            val down = downAt
            hands.postAtTime({
                // Timed as it was meant, not as it came: moves held up behind a slow frame would read as one quick throw.
                val event = MotionEvent.obtain(down, at, action, x * density, y * density, 0)
                dispatchTouchEvent(event)
                event.recycle()
            }, at)
        }
        script.split(';').map(String::trim).filter(String::isNotEmpty).forEach { step ->
            val (time, action, x, y) = step.split(' ')
            val at = start + time.toLong()
            when (action) {
                "down" -> {
                    downAt = at
                    post(at, MotionEvent.ACTION_DOWN, x.toFloat(), y.toFloat())
                }
                "move" -> {
                    val (from, startX, startY) = checkNotNull(last) { "A move follows a finger that is down." }
                    val steps = ((at - from) / FrameMillis).toInt().coerceAtLeast(1)
                    for (index in 1..steps) {
                        val share = index / steps.toFloat()
                        post(from + (at - from) * index / steps, MotionEvent.ACTION_MOVE, startX + (x.toFloat() - startX) * share, startY + (y.toFloat() - startY) * share)
                    }
                }
                "up" -> post(at, MotionEvent.ACTION_UP, x.toFloat(), y.toFloat())
                else -> error("$action is no move of a finger.")
            }
            hands.postAtTime({ Log.i(Told, "$run $step") }, at)
            last = Triple(at, x.toFloat(), y.toFloat())
        }
    }

    private companion object {
        const val Told = "QuvenBench"
        const val DrawnFrames = 10
        const val SettleMillis = 1500L
        const val FrameMillis = 8L
    }
}

/**
 * Draws a picture the optics are read from: `flat_RRGGBB` for the tone, and `wave_x_24_90`, a grey sine across `x` or down
 * `y` with a period in points and a phase in degrees, for the blur and the fold, `line_y_110_24`, a white line three points wide every period from
 * an offset on, `step_x_120`, white up to there and black past it, or `step_x_120_C84040_405BC8`, one colour
 * and then another, for how far light and colour reach. It covers the whole window, so a tablet's bar stands over it as a phone's does.
 *
 * @param name The picture's name.
 * @param window The window it lies in.
 * @return The picture, or `null` for the name of no pattern.
 */
private fun pattern(name: String, window: Configuration): ImageBitmap? {
    val fields = name.split('_')
    val width = 3 * window.screenWidthDp.coerceAtLeast(420)
    val height = 3 * window.screenHeightDp.coerceAtLeast(912)
    val pixels = when (fields[0]) {
        "flat" -> IntArray(width * height) { 0xFF000000.toInt() or fields[1].toInt(16) }
        "wave" -> {
            val across = fields[1] == "x"
            val line = IntArray(if (across) width else height) { index ->
                val grey = (127.5 + 89.25 * cos(2 * Math.PI * ((index + 0.5) / 3) / fields[2].toDouble() + Math.toRadians(fields[3].toDouble()))).roundToInt()
                0xFF000000.toInt() or (grey shl 16) or (grey shl 8) or grey
            }
            IntArray(width * height) { line[if (across) it % width else it / width] }
        }
        "line" -> {
            val across = fields[1] == "x"
            val (period, from) = fields.drop(2).map(String::toInt)
            IntArray(width * height) { if (((if (across) it % width else it / width) / 3 - from + period) % period < 3) -1 else 0xFF000000.toInt() }
        }
        "step" -> {
            val across = fields[1] == "x"
            val edge = fields[2].toInt()
            val (before, after) = (fields.drop(3).ifEmpty { listOf("FFFFFF", "000000") }).map { 0xFF000000.toInt() or it.toInt(16) }
            IntArray(width * height) { if ((if (across) it % width else it / width) / 3 < edge) before else after }
        }
        else -> return null
    }
    return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888).asImageBitmap()
}

/**
 * The room the system takes from the window of the device a scene is read on.
 *
 * @property top What it takes at the top, in dp.
 * @property foot What it takes at the foot, in dp.
 * @property sides What the camera takes at either side, in dp.
 */
private enum class AppleBars(val top: Int, val foot: Int, val sides: Int = 0) {
    /** An iPhone Air, upright. */
    Phone(68, 34),

    /** An iPhone Air on its side. */
    PhoneOnItsSide(0, 21, sides = 68),

    /** An iPad on its side, with its status bar hidden. */
    Tablet(0, 26);

    companion object {
        fun of(screen: Configuration): AppleBars = when {
            screen.smallestScreenWidthDp >= TabletWidth -> Tablet
            screen.orientation == Configuration.ORIENTATION_LANDSCAPE -> PhoneOnItsSide
            else -> Phone
        }
    }
}

/** Hands its content the insets of the Apple device it is read against, whatever bars its own has. */
private class AppleCanvas(context: Context) : FrameLayout(context) {
    override fun dispatchApplyWindowInsets(insets: WindowInsets): WindowInsets {
        val density = resources.displayMetrics.density
        val bars = AppleBars.of(resources.configuration)
        val sides = (bars.sides * density).roundToInt()
        val top = Insets.of(0, (bars.top * density).roundToInt(), 0, 0)
        val foot = Insets.of(0, 0, 0, (bars.foot * density).roundToInt())
        val apple = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.statusBars(), top)
            .setInsets(WindowInsetsCompat.Type.navigationBars(), foot)
            .setInsets(WindowInsetsCompat.Type.displayCutout(), Insets.of(sides, 0, sides, 0))
            .setVisible(WindowInsetsCompat.Type.statusBars(), true)
            .setVisible(WindowInsetsCompat.Type.navigationBars(), true)
            .build()
        return super.dispatchApplyWindowInsets(apple.toWindowInsets() ?: insets)
    }
}

@Composable
private fun Bench(scene: String, picture: ImageBitmap?, from: Float, sweep: Float, rise: Float, pressed: () -> Boolean) {
    var offset by remember { mutableFloatStateOf(from) }
    if (sweep > 0f) {
        LaunchedEffect(Unit) {
            val start = withFrameNanos { it } + 1_500_000_000L
            while (offset < PictureHeight - 912f) {
                withFrameNanos { now -> offset = from + (((now - start).coerceAtLeast(0L) / 1e9f) * sweep).roundToInt() }
            }
        }
    }
    val page = rememberQuvenGlassBackdrop()
    val screen = rememberQuvenGlassBackdrop()
    val alerts = rememberQuvenGlassAlertHostState()
    val sheets = rememberQuvenGlassSheetHostState()
    val menus = rememberQuvenGlassMenuHostState()
    ProvideQuvenGlassTextToolbar(backdrop = screen, textStyle = BenchText) {
        Box(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize().quvenGlassSource(screen)) {
                BenchBackdrop(page, picture) { offset }
                CompositionLocalProvider(
                    LocalQuvenGlassBackdrop provides page,
                    LocalQuvenGlassAlertHost provides alerts,
                    LocalQuvenGlassSheetHost provides sheets,
                    LocalQuvenGlassMenuHost provides menus,
                    LocalBenchPicture provides picture,
                ) { Box(Modifier.fillMaxSize().offset(y = -rise.dp)) { BenchScene(scene) } }
            }
            QuvenGlassMenuHost(menus, metrics = windowMenuMetrics(), backdrop = screen, textStyle = BenchText)
            QuvenGlassSheetHost(sheets, backdrop = screen)
            QuvenGlassAlertHost(alerts, backdrop = screen, textStyle = BenchText)
            Marker(pressed) { offset }
        }
    }
}

/** Draws the picture scrolled by [offset], at its own pixels, as what the scene's glass stands over. */
@Composable
private fun BenchBackdrop(backdrop: QuvenGlassBackdrop, picture: ImageBitmap?, offset: () -> Float) {
    Box(
        Modifier.fillMaxSize().quvenGlassSource(backdrop).drawBehind {
            drawRect(Color.Black)
            // At three pixels a point, as an iPhone shows it, whatever the canvas's density.
            if (picture != null) translate(top = -(offset() * density).roundToInt().toFloat()) { scale(density / PicturePixels, pivot = Offset.Zero) { drawImage(picture) } }
        },
    )
}

// The strip a video is read by: white first while a finger is down, then the offset in points, the lowest bit first.
@Composable
private fun Marker(pressed: () -> Boolean, offset: () -> Float) {
    Canvas(Modifier.fillMaxSize()) {
        val side = 8.dp.toPx()
        val value = offset().roundToInt()
        repeat(12) { cell ->
            val on = if (cell == 0) pressed() else (value shr (cell - 1)) and 1 == 1
            drawRect(if (on) Color.White else Color.Black, Offset(60.dp.toPx() + cell * side, 0f), Size(side, side))
        }
    }
}

private const val PictureHeight = 1600f

// From this width of its shorter side on, Android calls a device a tablet.
private const val TabletWidth = 600
