package tv.quven.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Draws a sidebar of glass over the content at the start of its parent, as Apple's split views draw theirs on an iPad: glass that slides in
 * from the start edge while [shown] and out to it otherwise. The content under it stays where it is, seen blurred through the glass; lay the
 * content beside the sidebar instead with [QuvenGlassSplitView].
 *
 * @param shown Whether the sidebar stands in view.
 * @param modifier Modifier applied to the sidebar.
 * @param width The sidebar's width.
 * @param style The material.
 * @param backdrop The backdrop the glass stands over, or `null` to draw the static material.
 * @param reduceMotion Whether motion is reduced: the sidebar then fades in and out where it stands.
 * @param insets The window insets the sidebar keeps clear of, such as the status bar, before its own inset.
 * @param form How the sidebar stands.
 * @param content The sidebar's content, such as its title and its entries.
 */
@Composable
public fun QuvenGlassSidebar(
    shown: Boolean,
    modifier: Modifier = Modifier,
    width: Dp = SidebarWidth,
    style: QuvenGlassStyle = QuvenGlassStyle.Standard,
    backdrop: QuvenGlassBackdrop? = LocalQuvenGlassBackdrop.current,
    reduceMotion: Boolean = false,
    insets: WindowInsets = NoInsets,
    form: QuvenGlassSidebarForm = QuvenGlassSidebarForm.Floating,
    content: @Composable BoxScope.() -> Unit,
) {
    val presence = rememberSidebarPresence(shown, reduceMotion)
    SidebarPane(presence, shown, modifier, width, SidebarLook(style, backdrop, reduceMotion, form), insets, content)
}

/** The scope of a split view's detail. */
@Stable
public interface QuvenGlassSplitScope : BoxScope {
    /** Gets how much of the detail's start the sidebar covers, which follows it as it slides: nothing where the detail stands beside it. */
    public val sidebarCover: Dp
}

private class SplitScope(box: BoxScope, private val density: Density, private val cover: () -> Int) : QuvenGlassSplitScope, BoxScope by box {
    override val sidebarCover: Dp get() = with(density) { cover().toDp() }
}

/**
 * Draws a sidebar of glass beside its detail, as Apple's split view lays them out on an iPad: a [QuvenGlassSidebarForm.Floating] sidebar
 * stands inset from the parent's edges with the detail beside it, a [QuvenGlassSidebarForm.Docked] one flush with them over a detail that
 * fills the parent. Hiding the sidebar slides it out past the start edge while the detail widens, on the same
 * spring; showing it again does the reverse. The sidebar's glass reads what lies under it in the split view, the parent's
 * [ground] where the detail does not reach.
 *
 * @param sidebarShown Whether the sidebar stands in view.
 * @param modifier Modifier applied to the split view.
 * @param sidebarWidth The sidebar's width.
 * @param ground The colour under the sidebar, which its glass shows.
 * @param style The sidebar's material.
 * @param reduceMotion Whether motion is reduced: the sidebar then fades where it stands and the detail moves at once.
 * @param sidebarInsets The window insets the sidebar keeps clear of, such as the status bar, before its own inset; the
 * detail stays edge to edge and starts past the sidebar's start inset too.
 * @param form How the sidebar and the detail stand.
 * @param sidebar The sidebar's content, such as its title and its entries.
 * @param detail The detail's content.
 */
@Composable
public fun QuvenGlassSplitView(
    sidebarShown: Boolean,
    modifier: Modifier = Modifier,
    sidebarWidth: Dp = SidebarWidth,
    ground: Color = Color.Black,
    style: QuvenGlassStyle = QuvenGlassStyle.Standard,
    reduceMotion: Boolean = false,
    sidebarInsets: WindowInsets = NoInsets,
    form: QuvenGlassSidebarForm = QuvenGlassSidebarForm.Floating,
    sidebar: @Composable BoxScope.() -> Unit,
    detail: @Composable QuvenGlassSplitScope.() -> Unit,
) {
    val presence = rememberSidebarPresence(sidebarShown, reduceMotion)
    val split = rememberQuvenGlassBackdrop()
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    // How much of the parent the sidebar takes at this moment of its slide.
    val covered = {
        val extent = with(density) { (form.inset + sidebarWidth).roundToPx() } + sidebarInsets.startOf(density, direction)
        detailStart(if (reduceMotion) (if (sidebarShown) 1f else 0f) else presence.value, extent)
    }
    Box(modifier) {
        Box(Modifier.fillMaxSize().quvenGlassSource(split).background(ground)) {
            Box(
                Modifier
                    .fillMaxSize()
                    .layout { measurable, constraints ->
                        val start = form.detailStart(covered())
                        val width = (constraints.maxWidth - start).coerceAtLeast(0)
                        val placeable = measurable.measure(Constraints.fixed(width, constraints.maxHeight))
                        layout(constraints.maxWidth, constraints.maxHeight) { placeable.placeRelative(start, 0) }
                    },
            ) { SplitScope(this, density) { covered() - form.detailStart(covered()) }.detail() }
        }
        CompositionLocalProvider(LocalQuvenGlassBackdrop provides split) {
            SidebarPane(presence, sidebarShown, Modifier, sidebarWidth, SidebarLook(style, split, reduceMotion, form), sidebarInsets, sidebar)
        }
    }
}

/**
 * Remembers how far a sidebar has come in, from 0 hidden to 1 in place, moving towards [shown].
 *
 * @param shown Whether the sidebar stands in view.
 * @param reduceMotion Whether motion is reduced.
 * @return The presence.
 */
@Composable
private fun rememberSidebarPresence(shown: Boolean, reduceMotion: Boolean): Animatable<Float, AnimationVector1D> {
    val presence = remember { Animatable(if (shown) 1f else 0f) }
    LaunchedEffect(shown, reduceMotion) {
        presence.animateTo(if (shown) 1f else 0f, if (reduceMotion) tween(ReducedMotionFadeMillis) else SidebarSpring)
    }
    return presence
}

/**
 * What a sidebar is drawn with.
 *
 * @property style The material.
 * @property backdrop The backdrop the glass stands over, or `null` to draw the static material.
 * @property reduceMotion Whether motion is reduced.
 * @property form How it stands.
 */
private class SidebarLook(val style: QuvenGlassStyle, val backdrop: QuvenGlassBackdrop?, val reduceMotion: Boolean, val form: QuvenGlassSidebarForm)

/**
 * Draws the sidebar's glass [presence] of the way in.
 *
 * @param presence How far the sidebar has come in.
 * @param shown Whether the sidebar stands in view.
 * @param modifier Modifier applied to the sidebar.
 * @param width The sidebar's width.
 * @param look What it is drawn with.
 * @param insets The window insets the sidebar keeps clear of.
 * @param content The sidebar's content.
 */
@Composable
private fun SidebarPane(
    presence: Animatable<Float, AnimationVector1D>,
    shown: Boolean,
    modifier: Modifier,
    width: Dp,
    look: SidebarLook,
    insets: WindowInsets,
    content: @Composable BoxScope.() -> Unit,
) {
    if (presence.value <= 0f && !shown) return
    val direction = LocalLayoutDirection.current
    val form = look.form
    Box(
        modifier
            .then(if (form.coversInsets) Modifier else Modifier.windowInsetsPadding(insets))
            .padding(form.inset)
            .width(width + if (form.coversInsets) with(LocalDensity.current) { insets.startOf(this, direction).toDp() } else 0.dp)
            .fillMaxHeight()
            // The glass reads what lies under where it stands, so it travels by its layout, which mirrors for the
            // layout direction, not by its layer.
            .offset {
                val travel = (width + form.inset).roundToPx() + insets.startOf(this, direction)
                IntOffset(if (look.reduceMotion) 0 else -sidebarAway(presence.value, travel), 0)
            }
            .graphicsLayer { alpha = if (look.reduceMotion) presence.value else 1f }
            .liquidGlass(look.backdrop, remember(look.style, form) { form.materialOf(look.style) }, form.shape, reduceMotion = look.reduceMotion)
            // What stands on the glass keeps clear of the insets it goes on under.
            .then(if (form.coversInsets) Modifier.windowInsetsPadding(insets) else Modifier),
        content = content,
    )
}

/**
 * Returns how far a sidebar [presence] of the way in stands from its place, travelling its own width and its inset so
 * it leaves from beyond the edge.
 *
 * @param presence How far the sidebar has come in, from 0 to 1.
 * @param travel The sidebar's width, its inset and the start inset it keeps clear of, in pixels.
 * @return The distance towards the start edge, in pixels.
 */
internal fun sidebarAway(presence: Float, travel: Int): Int = (travel * (1f - presence)).roundToInt()

/**
 * Returns where a split view's detail starts when its sidebar is [presence] of the way in: at the sidebar's end edge,
 * which stands [extent] from the start edge in place.
 *
 * @param presence How far the sidebar has come in, from 0 to 1.
 * @param extent The sidebar's start inset, its own inset and its width, in pixels.
 * @return The detail's start, in pixels.
 */
internal fun detailStart(presence: Float, extent: Int): Int = (extent * presence.coerceIn(0f, 1f)).roundToInt()

/**
 * Returns the inset at the start edge for [direction], the left one left to right and the right one right to left.
 *
 * @param density The density the inset is read in.
 * @param direction The layout direction.
 * @return The inset, in pixels.
 */
private fun WindowInsets.startOf(density: Density, direction: LayoutDirection): Int =
    if (direction == LayoutDirection.Ltr) getLeft(density, direction) else getRight(density, direction)

// Measured on the system's split view sidebar on an iPad.
private val SidebarWidth = 320.dp
private val SidebarSpring = spring<Float>(dampingRatio = 1f, stiffness = 480f)
private val NoInsets = WindowInsets(0, 0, 0, 0)
