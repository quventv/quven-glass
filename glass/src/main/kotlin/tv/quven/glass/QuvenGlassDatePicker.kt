package tv.quven.glass

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle as DayNameStyle
import java.time.temporal.WeekFields
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Draws Apple's graphical date picker: a month of days under its name, the arrows that move between months, and the
 * chosen day in a white circle.
 *
 * @param selected The chosen day.
 * @param onSelect Invoked with the day pressed.
 * @param previousMonthLabel The name of the press to the month before, for accessibility.
 * @param nextMonthLabel The name of the press to the month after.
 * @param modifier Modifier applied to the picker.
 * @param today The day marked as today.
 * @param range The days that can be chosen.
 * @param locale The language and week of the names; the device's own by default.
 * @param accent The colour of the arrows and of today.
 * @param textStyle The style of the words, merged over the system's.
 */
@Composable
public fun QuvenGlassDatePicker(
    selected: LocalDate,
    onSelect: (LocalDate) -> Unit,
    previousMonthLabel: String,
    nextMonthLabel: String,
    modifier: Modifier = Modifier,
    today: LocalDate = remember { LocalDate.now() },
    range: ClosedRange<LocalDate> = LocalDate.of(1900, 1, 1)..LocalDate.of(2100, 12, 31),
    locale: Locale = LocalConfiguration.current.locales[0],
    accent: Color = SliderActiveColor,
    textStyle: TextStyle = TextStyle.Default,
) {
    var shown by rememberSaveable(selected) { mutableStateOf(YearMonth.from(selected).toString()) }
    var choosingMonth by rememberSaveable { mutableStateOf(false) }
    val month = YearMonth.parse(shown)
    val first = WeekFields.of(locale).firstDayOfWeek
    val words = CalendarText.merge(textStyle)
    BoxWithConstraints(modifier.widthIn(max = CalendarMaxWidth).padding(top = CalendarTop, bottom = CalendarFoot)) {
        val look = remember(accent, words, locale) { DayLook(accent, words, locale) }
        // A day stands in a square cell as wide as a seventh of the calendar, so it shrinks with the room it is given.
        val cell = (maxWidth - CalendarSide * 2) / DaysOfWeek
        Column {
            Row(Modifier.fillMaxWidth().padding(start = HeadInset, end = HeadEnd).height(HeadHeight), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.clickable(role = Role.Button) { choosingMonth = !choosingMonth }.padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GlassWords(monthTitle(month, locale), style = words.copy(fontWeight = FontWeight.SemiBold))
                    Spacer(Modifier.width(7.6.dp))
                    GlassChevron(ChevronLook.Body, accent, turn = { if (choosingMonth) 1f else 0f })
                }
                Spacer(Modifier.weight(1f))
                Arrow(previousMonthLabel, accent, forward = false, enabled = month > YearMonth.from(range.start)) { shown = month.minusMonths(1).toString() }
                Spacer(Modifier.width(ArrowGap))
                Arrow(nextMonthLabel, accent, forward = true, enabled = month < YearMonth.from(range.endInclusive)) { shown = month.plusMonths(1).toString() }
            }
            if (choosingMonth) {
                MonthWheels(month, range, locale, words, Modifier.fillMaxWidth()) { shown = it.toString() }
                return@Column
            }
            Row(Modifier.fillMaxWidth().padding(top = WeekdayDrop).offset(x = WeekdaysShift)) {
                repeat(DaysOfWeek) { index ->
                    val day = first.plus(index.toLong())
                    Box(Modifier.weight(1f).height(WeekdayHeight), contentAlignment = Alignment.Center) {
                        CentredWords(day.getDisplayName(DayNameStyle.SHORT, locale).uppercase(locale), words.merge(WeekdayText))
                    }
                }
            }
            monthCells(month, first).chunked(DaysOfWeek).forEach { week ->
                Row(Modifier.fillMaxWidth().padding(end = CalendarSide * 2).offset(x = DaysShift)) {
                    week.forEach { day ->
                        Box(Modifier.weight(1f).height(cell), contentAlignment = Alignment.Center) {
                            if (day != null) Day(day, DayStanding(chosen = day == selected, today = day == today, offered = day in range), look) { onSelect(day) }
                        }
                    }
                }
            }
        }
    }
}

// The wheels of the month and the year, which the calendar's title turns to, as Apple's picker does.
@Composable
private fun MonthWheels(month: YearMonth, range: ClosedRange<LocalDate>, locale: Locale, words: TextStyle, modifier: Modifier, onMonth: (YearMonth) -> Unit) {
    val years = remember(range) { (range.start.year..range.endInclusive.year).toList() }
    val months = remember { (1..12).toList() }
    Row(modifier) {
        QuvenGlassWheelPicker(
            options = months,
            selected = month.monthValue,
            onSelect = { onMonth(month.withMonth(it)) },
            modifier = Modifier.weight(1f),
            label = { Month.of(it).getDisplayName(DayNameStyle.FULL_STANDALONE, locale).replaceFirstChar { initial -> initial.titlecase(locale) } },
            textStyle = words.copy(fontSize = DayText),
        )
        QuvenGlassWheelPicker(
            options = years,
            selected = month.year,
            onSelect = { onMonth(month.withYear(it)) },
            modifier = Modifier.weight(1f),
            textStyle = words.copy(fontSize = DayText),
        )
    }
}

/**
 * How a day stands in the calendar.
 *
 * @property chosen Whether it is the day chosen.
 * @property today Whether it is today.
 * @property offered Whether it can be chosen.
 */
private class DayStanding(val chosen: Boolean, val today: Boolean, val offered: Boolean)

/**
 * What a calendar's days are drawn with.
 *
 * @property accent The colour of today.
 * @property words The typeface and colour of the numbers.
 * @property locale The language the days are read out in.
 */
private class DayLook(val accent: Color, val words: TextStyle, val locale: Locale) {

    /** Returns the colour of the circle under a day. */
    fun fillOf(day: DayStanding): Color = when {
        day.chosen -> Color.White
        day.today -> accent.copy(alpha = TodayShare)
        else -> Color.Transparent
    }

    /** Returns the colour of a day's number. */
    fun inkOf(day: DayStanding): Color = when {
        day.chosen -> Color.Black
        !day.offered -> words.color.copy(alpha = DisabledShare)
        day.today -> accent
        else -> words.color
    }
}

/** Draws a day's number at the middle of its cell, on its circle; the whole cell takes the press. */
@Composable
private fun Day(date: LocalDate, standing: DayStanding, look: DayLook, onClick: () -> Unit) {
    val spoken = remember(date, look) { date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(look.locale)) }
    Box(
        Modifier
            .fillMaxSize()
            .drawBehind { drawDayCircle(look.fillOf(standing)) }
            .clickable(interactionSource = null, indication = null, enabled = standing.offered, role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = spoken
                selected = standing.chosen
                if (!standing.offered) disabled()
            },
        contentAlignment = Alignment.Center,
    ) {
        val weight = if (standing.chosen) FontWeight.SemiBold else FontWeight.Normal
        CentredWords(date.dayOfMonth.toString(), look.words.copy(color = look.inkOf(standing), fontSize = DayText, fontWeight = weight))
    }
}

// The circle keeps to whole pixels, where the number at its middle need not.
private fun DrawScope.drawDayCircle(color: Color) {
    val across = minOf(size.minDimension - DayGap.toPx(), DaySize.toPx())
    val corner = Offset(((size.width - across) / 2f).roundToInt().toFloat(), ((size.height - across) / 2f).roundToInt().toFloat())
    drawOval(color, corner, Size(across, across))
}

@Composable
private fun Arrow(label: String, color: Color, forward: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(ArrowTouch).clip(RectangleShape).clickable(enabled = enabled, role = Role.Button, onClick = onClick).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        GlassChevron(ChevronLook.Arrow, color.copy(alpha = if (enabled) color.alpha else DisabledShare), forward = forward)
    }
}

/**
 * Returns the month's name and year as a calendar heads them, its first letter capital.
 *
 * @param month The month.
 * @param locale The language.
 * @return The title.
 */
internal fun monthTitle(month: YearMonth, locale: Locale): String =
    "${month.month.getDisplayName(DayNameStyle.FULL_STANDALONE, locale)} ${month.year}".replaceFirstChar { it.titlecase(locale) }

/**
 * Returns the cells of a month's grid, weeks starting on [firstDay]: `null` before its first day and after its last, so
 * the list is a whole number of weeks.
 *
 * @param month The month.
 * @param firstDay The day each week starts on.
 * @return The cells.
 */
internal fun monthCells(month: YearMonth, firstDay: java.time.DayOfWeek): List<LocalDate?> {
    val lead = (month.atDay(1).dayOfWeek.value - firstDay.value + DaysOfWeek) % DaysOfWeek
    val days = List(lead) { null } + (1..month.lengthOfMonth()).map(month::atDay)
    return days + List((DaysOfWeek - days.size % DaysOfWeek) % DaysOfWeek) { null }
}

private const val DaysOfWeek = 7
private const val TodayShare = 0.12f
private const val DisabledShare = 0.3f
private val CalendarMaxWidth = 340.dp
private val CalendarSide = 1.dp
private val CalendarTop = 12.7.dp
private val CalendarFoot = 8.dp
private val HeadInset = 11.67.dp
private val HeadEnd = 1.03.dp
private val HeadHeight = 44.dp
private val WeekdayDrop = 11.73.dp
private val WeekdayHeight = 18.dp

/** The room beside the days' names, which are laid out a little wider than the days under them. */
// The names and the numbers stand this far past the middle of their columns.
private val WeekdaysShift = 0.33.dp
private val DaysShift = 0.33.dp
private val DaySize = 44.dp
private val DayGap = 3.dp
private val ArrowTouch = DpSize(27.dp, 36.dp)
private val ArrowGap = 18.6.dp
private val DayText = 20.sp
private val CalendarText = TextStyle(color = Color.White, fontSize = 17.sp)
private val WeekdayText = TextStyle(color = Color(0xFF8C8C93), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
