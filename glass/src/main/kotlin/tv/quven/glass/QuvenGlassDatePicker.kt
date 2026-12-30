package tv.quven.glass

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.min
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
        // A day stands in a square cell as wide as a seventh of the calendar, so it shrinks with the room it is given.
        val cell = (maxWidth - CalendarSide * 2) / DaysOfWeek
        Column {
            Row(Modifier.fillMaxWidth().padding(start = HeadInset, end = HeadEnd).height(HeadHeight), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.clickable(role = Role.Button) { choosingMonth = !choosingMonth }.padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(monthTitle(month, locale), style = words.copy(fontWeight = FontWeight.SemiBold))
                    Spacer(Modifier.width(2.6.dp))
                    Chevron(accent, down = choosingMonth)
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
            Row(Modifier.fillMaxWidth().padding(start = CalendarSide, end = CalendarSide, top = WeekdayDrop)) {
                repeat(DaysOfWeek) { index ->
                    val day = first.plus(index.toLong())
                    Box(Modifier.weight(1f).height(WeekdayHeight), contentAlignment = Alignment.Center) {
                        BasicText(day.getDisplayName(DayNameStyle.SHORT, locale).uppercase(locale), style = words.merge(WeekdayText))
                    }
                }
            }
            monthCells(month, first).chunked(DaysOfWeek).forEach { week ->
                Row(Modifier.fillMaxWidth().padding(end = CalendarSide * 2)) {
                    week.forEach { day ->
                        Box(Modifier.weight(1f).height(cell), contentAlignment = Alignment.Center) {
                            if (day != null) Day(day, day == selected, day == today, day in range, accent, words, locale, min(cell - 3.dp, DaySize)) { onSelect(day) }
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

@Composable
private fun Chevron(color: Color, down: Boolean) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Canvas(Modifier.size(ChevronSize).rotate(if (down) 90f else if (rtl) 180f else 0f)) {
        val path = Path().apply {
            moveTo(size.width * 0.3f, size.height * 0.15f)
            lineTo(size.width * 0.75f, size.height / 2f)
            lineTo(size.width * 0.3f, size.height * 0.85f)
        }
        drawPath(path, color, style = Stroke(ChevronStroke.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun Day(day: LocalDate, chosen: Boolean, today: Boolean, enabled: Boolean, accent: Color, words: TextStyle, locale: Locale, diameter: Dp, onClick: () -> Unit) {
    val spoken = remember(day, locale) { day.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale)) }
    val fill = when {
        chosen -> Color.White
        today -> accent.copy(alpha = TodayShare)
        else -> Color.Transparent
    }
    val ink = when {
        chosen -> Color.Black
        !enabled -> words.color.copy(alpha = DisabledShare)
        today -> accent
        else -> words.color
    }
    Box(
        Modifier
            .size(diameter)
            .clip(CircleShape)
            .background(fill)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = spoken
                selected = chosen
                if (!enabled) disabled()
            },
        contentAlignment = Alignment.Center,
    ) {
        BasicText(day.dayOfMonth.toString(), style = words.copy(color = ink, fontSize = DayText, fontWeight = if (chosen) FontWeight.SemiBold else FontWeight.Normal))
    }
}

@Composable
private fun Arrow(label: String, color: Color, forward: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Box(
        Modifier.size(ArrowTouch).clip(RectangleShape).clickable(enabled = enabled, role = Role.Button, onClick = onClick).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(ArrowWidth, ArrowHeight)) {
            val points = forward != rtl
            val path = Path().apply {
                moveTo(if (points) 0f else size.width, 0f)
                lineTo(if (points) size.width else 0f, size.height / 2f)
                lineTo(if (points) 0f else size.width, size.height)
            }
            drawPath(path, color.copy(alpha = if (enabled) color.alpha else DisabledShare), style = Stroke(ArrowStroke.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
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
private const val TodayShare = 0.16f
private const val DisabledShare = 0.3f
private val CalendarMaxWidth = 340.dp
private val CalendarSide = 1.dp
private val CalendarTop = 12.7.dp
private val CalendarFoot = 8.dp
private val HeadInset = 11.67.dp
private val HeadEnd = 1.33.dp
private val HeadHeight = 44.dp
private val WeekdayDrop = 11.73.dp
private val WeekdayHeight = 18.dp
private val DaySize = 44.dp
private val ArrowTouch = DpSize(27.dp, 36.dp)
private val ArrowGap = 18.6.dp
private val ArrowWidth = 8.dp
private val ArrowHeight = 15.dp
private val ArrowStroke = 2.8.dp
private val ChevronSize = 14.dp
private val ChevronStroke = 2.2.dp
private val DayText = 20.sp
private val CalendarText = TextStyle(color = Color.White, fontSize = 17.sp)
private val WeekdayText = TextStyle(color = Color(0xFF8C8C93), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
