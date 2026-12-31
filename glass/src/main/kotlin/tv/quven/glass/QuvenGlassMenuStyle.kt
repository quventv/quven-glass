package tv.quven.glass

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Describes how a glass menu lays out its rows, as Apple lays out its system menus. A menu holding a choice gains a
 * column for its check before every row, which moves the other rows by [choiceShift].
 *
 * @property width The least width of a menu; a longer row widens it up to [maxWidth].
 * @property maxWidth The greatest width of a menu, past which a row's name runs on to a second line.
 * @property cornerRadius The radius of the open menu's corners.
 * @property verticalInset The room above the menu's first entry and below its last.
 * @property rowHeight The height of a row.
 * @property titleAbove The room above the middle of a section's title.
 * @property titleBelow The room between the middle of a section's title and the row under it.
 * @property sideInset The distance from the menu's sides to a section's title, a divider's ends and a name.
 * @property iconCentre The distance from the menu's start to the middle of a row's glyph.
 * @property iconSize The size of a row's glyph.
 * @property labelStart The distance from the menu's start to a row's name in a menu with glyphs.
 * @property plainLabelStart The distance from the menu's start to a row's name in a menu with neither glyphs nor
 * choices.
 * @property checkCentre The distance from the menu's start to the middle of a chosen row's check.
 * @property checkSize The width of a chosen row's check.
 * @property choiceLabelStart The distance from the menu's start to the name of a choice.
 * @property choiceShift The room the column of checks takes before every other row of a menu holding a choice.
 * @property dividerSpace The room above and below a divider.
 * @property labelSize The size of a row's name.
 * @property titleSize The size of a section's title.
 * @property highlightInset The room between the menu's sides and a held row's highlight, a capsule as tall as the row less
 * [highlightSliver] above and below.
 * @property previewLift How much larger a context menu lifts its control, as a share of its own size.
 * @property choiceWidening How much wider than [width] a menu holding a choice is.
 * @property trailingCentre The distance from the menu's end to the middle of a row's trailing glyph, such as the chevron of a submenu.
 * @property paletteHeight The height of a row of actions side by side, each a glyph over its name.
 * @property paletteIconCentre The distance from such a row's top to the middle of its glyphs.
 * @property paletteLabelCentre The distance from such a row's top to the middle of its names.
 * @property dividerHeight The height of a divider.
 * @property dividerBelowHead The room below the divider under a submenu's head.
 * @property highlightSliver The room between a row's top and foot and its highlight.
 * @property paletteInset The room between the menu's sides and a row of actions side by side.
 * @property submenuForm How the menu an entry opens stands to this one.
 * @property submenuWidening How much wider than [width] a menu holding such an entry is.
 * @property windowInset The least room between a menu and the window's sides.
 * @property paletteLabelSize The size of the names in a row of actions side by side.
 */
@Immutable
public data class QuvenGlassMenuMetrics(
    val width: Dp,
    val maxWidth: Dp,
    val cornerRadius: Dp,
    val verticalInset: Dp,
    val rowHeight: Dp,
    val titleAbove: Dp,
    val titleBelow: Dp,
    val sideInset: Dp,
    val iconCentre: Dp,
    val iconSize: Dp,
    val labelStart: Dp,
    val plainLabelStart: Dp,
    val checkCentre: Dp,
    val checkSize: Dp,
    val choiceLabelStart: Dp,
    val choiceShift: Dp,
    val dividerSpace: Dp,
    val labelSize: TextUnit,
    val titleSize: TextUnit,
    val highlightInset: Dp,
    val previewLift: Float = PreviewLift,
    val choiceWidening: Dp = 0.dp,
    val trailingCentre: Dp = sideInset + iconSize / 2,
    val paletteHeight: Dp = 53.5.dp,
    val paletteIconCentre: Dp = 18.dp,
    val paletteLabelCentre: Dp = 38.dp,
    val dividerHeight: Dp = 1.dp,
    val dividerBelowHead: Dp = dividerSpace,
    val highlightSliver: Dp = 1.5.dp,
    val paletteInset: Dp = highlightInset,
    val submenuForm: QuvenGlassSubmenuForm = QuvenGlassSubmenuForm.OverRow,
    val submenuWidening: Dp = 0.dp,
    val windowInset: Dp = 8.dp,
    val paletteLabelSize: TextUnit = 12.sp,
) {
    /** Gets the distance from a menu's top to the middle of its first row. */
    internal val firstRowCentre: Dp
        get() = verticalInset + rowHeight / 2

    public companion object {
        /** Gets the layout of a menu on a tablet, as iPadOS lays out its system menus. */
        public val Tablet: QuvenGlassMenuMetrics = QuvenGlassMenuMetrics(
            width = 224.dp,
            maxWidth = 320.dp,
            cornerRadius = 25.dp,
            verticalInset = 8.dp,
            rowHeight = 38.dp,
            titleAbove = 14.5.dp,
            titleBelow = 13.5.dp,
            sideInset = 20.dp,
            iconCentre = 32.5.dp,
            iconSize = 22.dp,
            labelStart = 55.dp,
            plainLabelStart = 21.5.dp,
            checkCentre = 21.dp,
            checkSize = 9.dp,
            choiceLabelStart = 32.dp,
            choiceShift = 12.dp,
            dividerSpace = 8.dp,
            labelSize = 15.sp,
            titleSize = 12.sp,
            highlightInset = 8.dp,
            trailingCentre = 23.8.dp,
            highlightSliver = 0.25.dp,
            paletteInset = 5.dp,
            paletteHeight = 52.dp,
            paletteIconCentre = 16.75.dp,
            paletteLabelCentre = 37.dp,
            submenuForm = QuvenGlassSubmenuForm.Beside,
            submenuWidening = 10.5.dp,
            paletteLabelSize = 11.sp,
        )

        /** Gets the layout of a menu on a phone, as iOS lays out its system menus. */
        public val Phone: QuvenGlassMenuMetrics = QuvenGlassMenuMetrics(
            width = 250.dp,
            maxWidth = 250.dp,
            cornerRadius = 33.dp,
            verticalInset = 10.dp,
            rowHeight = 42.dp,
            titleAbove = 12.dp,
            titleBelow = 19.dp,
            sideInset = 26.dp,
            iconCentre = 40.dp,
            iconSize = 22.dp,
            labelStart = 64.dp,
            plainLabelStart = 27.5.dp,
            checkCentre = 28.dp,
            checkSize = 10.dp,
            choiceLabelStart = 42.85.dp,
            choiceShift = 15.dp,
            dividerSpace = 10.dp,
            dividerBelowHead = 9.dp,
            labelSize = 17.sp,
            titleSize = 13.sp,
            highlightInset = 10.dp,
            highlightSliver = 0.dp,
            paletteInset = 14.dp,
            trailingCentre = 30.7.dp,
            paletteHeight = 77.dp,
            paletteIconCentre = 28.3.dp,
            paletteLabelCentre = 52.6.dp,
            windowInset = 27.dp,
        )

        // Measured on the system's context menus: an iPhone and an iPad with iOS 27 lift the card alike.
        private const val PreviewLift = 1.133f
    }
}

/**
 * Describes the colours of a glass menu on the thick glass it opens into.
 *
 * @property label The colour of a row's name and glyph.
 * @property title The colour of a section's title.
 * @property divider The colour of the line between sections.
 * @property destructive The colour of a row whose action cannot be undone.
 * @property disabled The colour of a row that cannot be chosen now.
 * @property highlight The light a held row's highlight adds to what the glass shows.
 * @property pressWash The colour laid over the whole menu while a row is pressed, none by default: its glass lights about the finger.
 * @property glyph The colour of the rows' glyphs, as an application's accent colours those of a system menu, or [Color.Unspecified] for
 * that of their names; a destructive or disabled row's keeps its name's.
 */
@Immutable
public data class QuvenGlassMenuColors(
    val label: Color = Color.White,
    val title: Color = Color(0x8CFFFFFF),
    val divider: Color = Color(0x14FFFFFF),
    val destructive: Color = Color(0xFFFF6B6E),
    val disabled: Color = Color(0x4DEBEBF5),
    val highlight: Color = Color(0x29FFFFFF),
    val pressWash: Color = Color.Transparent,
    val glyph: Color = Color.Unspecified,
) {
    public companion object {
        /** Gets the colours of Apple's system menus on dark glass. */
        public val Standard: QuvenGlassMenuColors = QuvenGlassMenuColors()
    }
}
