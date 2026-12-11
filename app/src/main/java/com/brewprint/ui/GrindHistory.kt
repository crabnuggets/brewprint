@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.brewprint.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.brewprint.data.*
import java.time.Instant
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.roundToInt

/** A brew drawn in a grind history, at its days off roast that day. */
internal class GrindPoint(val brew: BrewRecord, val day: Int) {
    val nextTime: Boolean get() = brew.journal.nextTime.isNotBlank()
}

/** One bag's brews on one grinder, oldest first, named by its roast date. */
internal class GrindBag(val label: String, val points: List<GrindPoint>)

/**
 * One grinder's grind history for one beans: its recorded settings, brew by brew, with nothing worked out from them.
 * [bold] is drawn in full ink with its dots joined: the current bag, or after "Bought again", before the new bag's
 * first brew on this grinder, the last bag alone. [lighter] is the bag before the current one, as lighter dots.
 */
internal class GrindHistory(
    val grinderId: String,
    /** The grinder's name now; a grinder deleted since keeps the name its latest brew saved. */
    val name: String,
    val bold: GrindBag,
    val lighter: GrindBag?,
    /** The setting of the latest brew with the current bag; null when that bag has none on this grinder yet. */
    val now: Int?,
    /** The setting of the last brew with the newest earlier bag on this grinder. */
    val lastBag: Int?,
    /** The most recent "Next time" reminder from a brew on this grinder. */
    val nextTime: String?,
    /** Brews on this grinder left out for lack of a roast date. */
    val undated: Int,
)

/** A grinder needs this many brews with a roast date before its grind history shows. */
internal const val GRIND_HISTORY_MINIMUM = 3

/**
 * The grind history of each grinder [beans] were brewed on with at least [GRIND_HISTORY_MINIMUM] dated brews, the
 * grinder used most recently first. Settings are never mixed across grinders: each is ticks from its own reference.
 * Grinders are matched by id, so a renamed or archived grinder keeps its history.
 */
internal fun grindHistories(beans: Beans, brews: List<BrewRecord>, grinders: List<Grinder>, zone: ZoneId = ZoneId.systemDefault()): List<GrindHistory> {
    val order = beans.batchesNewestFirst.map { it.id }
    val currentBag = order.firstOrNull()
    return brews.filter { it.beans.id == beans.id }.groupBy { it.grinder.id }.mapNotNull { (grinderId, mine) ->
        val dated = mine.mapNotNull { brew -> daysOffRoast(brew.roastDate, Instant.ofEpochMilli(brew.startedAt).atZone(zone).toLocalDate())?.let { GrindPoint(brew, it) } }
        if (dated.size < GRIND_HISTORY_MINIMUM) return@mapNotNull null
        // Bags newest first: in the order they were bought, then, for a batch deleted since, by their latest brew.
        val bags = dated.groupBy { it.brew.batchId ?: "roasted ${it.brew.roastDate}" }.values.map { points -> points.sortedBy { it.brew.startedAt } }
            .sortedWith(compareBy<List<GrindPoint>> { bag -> order.indexOf(bag[0].brew.batchId).let { if (it < 0) Int.MAX_VALUE else it } }.thenByDescending { it.last().brew.startedAt })
        val current = bags[0][0].brew.batchId == currentBag
        fun bag(points: List<GrindPoint>) = GrindBag(roastedLabel(points.last().brew.roastDate!!), points)
        val latest = mine.maxBy { it.startedAt }
        GrindHistory(
            grinderId = grinderId,
            name = grinders.find { it.id == grinderId }?.name ?: latest.grinder.name,
            bold = bag(bags[0]),
            lighter = if (current) bags.getOrNull(1)?.let(::bag) else null,
            now = if (current) bags[0].last().brew.setting else null,
            lastBag = (if (current) bags.getOrNull(1) else bags[0])?.last()?.brew?.setting,
            nextTime = mine.sortedByDescending { it.startedAt }.firstOrNull { it.journal.nextTime.isNotBlank() }?.journal?.nextTime,
            undated = mine.count { it.roastDate == null },
        ) to latest.startedAt
    }.sortedByDescending { it.second }.map { it.first }
}

/** "Comandante · now 24 ticks · last bag ended at 25 ticks"; without the name where the segmented control says it. */
internal fun grindSummary(history: GrindHistory, named: Boolean): String {
    val facts = listOfNotNull(history.now?.let { "now $it ticks" }, history.lastBag?.let { "last bag ended at $it ticks" })
    return if (named) (listOf(history.name) + facts).joinToString(" · ") else facts.joinToString(" · ").replaceFirstChar { it.uppercase() }
}

/** The chart's one stop: "Grind by days off roast, Comandante. Roasted 24 Nov, 6 brews, 26 to 24 ticks. …" */
internal fun grindDescription(history: GrindHistory): String = (listOf("Grind by days off roast, ${history.name}.") + listOfNotNull(history.bold, history.lighter).map { bag ->
    val first = bag.points.first().brew.setting
    val last = bag.points.last().brew.setting
    "${bag.label}, ${if (bag.points.size == 1) "1 brew" else "${bag.points.size} brews"}, " + (if (bag.points.size == 1) "$first ticks." else "$first to $last ticks.")
}).joinToString(" ")

/** A brew's own stop in the chart: "10 days off roast, Roasted 24 Nov, 25 ticks, Next time". */
internal fun grindPointDescription(point: GrindPoint, bag: GrindBag): String =
    listOfNotNull(if (point.day == 1) "1 day off roast" else "${point.day} days off roast", bag.label, "${point.brew.setting} ticks", "Next time".takeIf { point.nextTime }).joinToString(", ")

/** What the grind history shows: the grinder picked, and the brew selected in its chart, for one beans. */
class GrindPick(val beansId: String, val grinderId: String?, val brewId: String?)

/**
 * "Grind" on a beans' page, under "Brews": where each grinder's setting landed, bag by bag. Hidden until a grinder has
 * [GRIND_HISTORY_MINIMUM] brews with these beans that have a roast date. [pick] keeps the grinder and brew chosen, so
 * Back from a brew record returns to them. [text] gives the selected brew's row, as in "Brews".
 */
@Composable
internal fun GrindSection(beans: Beans, brews: List<BrewRecord>, grinders: List<Grinder>, claudeNotes: Set<String>, text: (BrewRecord) -> RowText, pick: GrindPick?, onPick: (GrindPick) -> Unit, onOpen: (String) -> Unit) {
    val histories = remember(beans, brews, grinders) { grindHistories(beans, brews, grinders) }
    if (histories.isEmpty()) return
    val mine = pick?.takeIf { it.beansId == beans.id }
    val history = histories.find { it.grinderId == mine?.grinderId } ?: histories.first()
    val selected = mine?.brewId?.let { id -> listOfNotNull(history.bold, history.lighter).flatMap { it.points }.find { it.brew.id == id } }
    val colors = MaterialTheme.colorScheme
    SectionTitle("Grind")
    // One grinder is always shown: its segment can't be cleared.
    if (histories.size > 1) Choice("Grinder", histories.map { it.name }, history.name, clearable = false) { name ->
        histories.find { it.name == name }?.takeIf { it.grinderId != history.grinderId }?.let { onPick(GrindPick(beans.id, it.grinderId, null)) }
    }
    Panel {
        val named = histories.size == 1
        Text(buildAnnotatedString {
            val summary = grindSummary(history, named)
            if (named) withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(history.name) }
            append(if (named) summary.removePrefix(history.name) else summary)
        }, Modifier.semantics { contentDescription = grindSummary(history, named).replace(" · ", ", ") }, style = MaterialTheme.typography.bodyLarge)
        history.nextTime?.let { NextTimeLine(it) }
        CellRule()
        GrindLegend(history)
        GrindChart(history, selected?.brew?.id) { onPick(GrindPick(beans.id, history.grinderId, it)) }
        if (history.undated > 0) Text(if (history.undated == 1) "1 brew without a roast date isn't shown." else "${history.undated} brews without a roast date aren't shown.",
            color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        if (selected != null) {
            CellRule()
            val brew = selected.brew
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClickLabel = "Open brew") { onOpen(brew.id) }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                BrewRowLines(brew, text(brew), brewDay(brew.startedAt, withTime = false), brew.id in claudeNotes, Modifier.weight(1f))
                Icon(Icons.Outlined.ChevronRight, null, Modifier.size(18.dp), tint = colors.onSurfaceVariant)
            }
        }
    }
}

/** What the chart's marks mean: each bag drawn, and the ring of a "Next time" reminder. Decorative, as the chart says it all. */
@Composable
private fun GrindLegend(history: GrindHistory) {
    val colors = MaterialTheme.colorScheme
    val ring = targetColor()
    @Composable fun item(label: String, draw: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit) = Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(Modifier.size(16.dp)) { draw() }
        Text(label, color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
    }
    FlowRow(Modifier.clearAndSetSemantics { }, horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        item(history.bold.label) {
            drawLine(colors.onSurface, Offset(0f, center.y), Offset(size.width, center.y), 2.dp.toPx())
            drawCircle(colors.onSurface, 3.5.dp.toPx())
        }
        history.lighter?.let { item(it.label) { drawCircle(colors.outline, 3.5.dp.toPx()) } }
        if (listOfNotNull(history.bold, history.lighter).any { bag -> bag.points.any { it.nextTime } }) item("Next time") { drawCircle(ring, 6.5.dp.toPx(), style = Stroke(1.5.dp.toPx())) }
    }
}

/**
 * Grind setting in ticks up the side, days off roast along the bottom; each bag starts at its own day 0, so bags overlap.
 * A tap selects the brew nearest it. Screen readers hear the chart as one stop, then each brew as its own.
 */
@Composable
private fun GrindChart(history: GrindHistory, selectedId: String?, onSelect: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val ring = targetColor()
    val halo = colors.soft
    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelMedium.copy(color = colors.onSurfaceVariant)
    val density = LocalDensity.current
    // The older bag first, so the current one draws over it.
    val bags = listOfNotNull(history.lighter, history.bold)
    val points = bags.flatMap { bag -> bag.points.map { it to bag } }
    val low = points.minOf { it.first.brew.setting } - 1
    val top = points.maxOf { it.first.brew.setting } + 1
    val lastDay = maxOf(15, (points.maxOf { it.first.day } + 4) / 5 * 5)
    BoxWithConstraints(Modifier.fillMaxWidth().height(128.dp).semantics { contentDescription = grindDescription(history) }) {
        val width = constraints.maxWidth.toFloat()
        val height = constraints.maxHeight.toFloat()
        val px = { dp: Float -> dp * density.density }
        val lineHeight = measurer.measure("0", labelStyle).size.height.toFloat()
        val axis = height - lineHeight - px(4f)
        val plotTop = lineHeight / 2f
        // Gridlines every 2 ticks, or wider when their labels would touch; the top one names the unit where it fits.
        val step = listOf(2, 5, 10, 20, 50, 100).firstOrNull { (axis - px(8f) - plotTop) / ((top - low + it - 1) / it) >= lineHeight + px(2f) } ?: 100
        val high = low + (top - low + step - 1) / step * step
        // With large text on a narrow screen the unit would take the plot's room, so the summary alone names it.
        val unit = measurer.measure("$high ticks", labelStyle).size.width <= width / 4
        val tickLabels = (high downTo low + 1 step step).map { it to measurer.measure(if (it == high && unit) "$it ticks" else "$it", labelStyle) }
        val right = width - (tickLabels.maxOf { it.second.size.width } + px(8f))
        val left = px(6f)
        val x = { day: Int -> left + (right - left) * day / lastDay }
        val y = { ticks: Int -> axis - px(8f) - (axis - px(8f) - plotTop) * (ticks - low) / (high - low) }
        // Days every 5 from "Day 0"; with no room, only the first and last.
        val dayLabels = (0..lastDay step 5).map { it to measurer.measure(if (it == 0) "Day 0" else "$it", labelStyle) }
        val crowded = dayLabels.zipWithNext().any { (a, b) -> (if (a.first == 0) x(0) + a.second.size.width else x(a.first) + a.second.size.width / 2f) + px(8f) > x(b.first) - b.second.size.width / 2f }
        val shownDays = if (crowded) listOf(dayLabels.first(), dayLabels.last()) else dayLabels
        Canvas(Modifier.fillMaxSize().clearAndSetSemantics { }.pointerInput(history, width, height) {
            detectTapGestures { tap ->
                // Of two brews on one spot, the current bag's, drawn on top, is the one tapped.
                points.asReversed().minWithOrNull(compareBy<Pair<GrindPoint, GrindBag>> { abs(x(it.first.day) - tap.x).roundToInt() }.thenBy { abs(y(it.first.brew.setting) - tap.y) })?.let { onSelect(it.first.brew.id) }
            }
        }) {
            tickLabels.forEach { (ticks, label) ->
                drawLine(colors.outlineVariant, Offset(0f, y(ticks)), Offset(right + 4.dp.toPx(), y(ticks)), 1.dp.toPx())
                drawText(label, topLeft = Offset(width - label.size.width, y(ticks) - label.size.height / 2f))
            }
            drawLine(colors.outline, Offset(0f, axis), Offset(right + 4.dp.toPx(), axis), 1.dp.toPx())
            shownDays.forEach { (day, label) ->
                drawText(label, topLeft = Offset(if (day == 0) 0f else (x(day) - label.size.width / 2f).coerceAtMost(width - label.size.width), height - label.size.height))
            }
            points.find { it.first.brew.id == selectedId }?.first?.let { point ->
                val at = Offset(x(point.day), y(point.brew.setting))
                if (at.y + 12.dp.toPx() < axis) drawLine(colors.outline, Offset(at.x, at.y + 12.dp.toPx()), Offset(at.x, axis), 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 3.dp.toPx())))
                drawCircle(halo, 13.dp.toPx(), at)
            }
            bags.forEach { bag ->
                val bold = bag === history.bold
                if (bold && bag.points.size > 1) drawPath(Path().apply {
                    bag.points.forEachIndexed { index, point -> if (index == 0) moveTo(x(point.day), y(point.brew.setting)) else lineTo(x(point.day), y(point.brew.setting)) }
                }, colors.onSurface, style = Stroke(2.dp.toPx()))
                bag.points.forEach { point ->
                    val at = Offset(x(point.day), y(point.brew.setting))
                    drawCircle(if (bold) colors.onSurface else colors.outline, (if (bold) 4f else 3.5f).dp.toPx(), at)
                    if (point.nextTime) drawCircle(ring, 7.5.dp.toPx(), at, style = Stroke(1.5.dp.toPx()))
                }
            }
        }
        // Each brew is its own stop, over its dot; a tap there reaches the chart beneath.
        points.forEach { (point, bag) ->
            val stop = with(density) { 24.dp.toPx() }
            Box(Modifier.offset { IntOffset((x(point.day) - stop / 2f).roundToInt(), 0) }.size(24.dp, with(density) { axis.toDp() }).clearAndSetSemantics {
                contentDescription = grindPointDescription(point, bag)
                selected = point.brew.id == selectedId
                onClick("Select brew") { onSelect(point.brew.id); true }
            })
        }
    }
}
