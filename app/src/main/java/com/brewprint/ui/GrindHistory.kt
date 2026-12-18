@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.brewprint.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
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
 * One recipe's brews in a grind history: its recorded settings on one grinder, with nothing worked out from them.
 * The first of [bags] is drawn in full ink with its dots joined: the current bag, or while that has no dated brew with
 * the recipe, the newest earlier one alone. The second, the bag before the current one, is drawn as lighter dots.
 */
internal class GrindRecipe(
    val recipeId: String,
    /** The recipe's name now; a recipe deleted since keeps the name its latest brew saved. */
    val name: String,
    val latest: BrewRecord,
    /** True when the latest brew was with a bag before the current one. */
    val onLastBag: Boolean,
    /** With the latest brew on the current bag, the setting of the last brew with the newest earlier bag. */
    val lastBag: Int?,
    /** Empty when the bags to draw hold too few brews for a chart. */
    val bags: List<GrindBag>,
    /** Brews left out of the chart for lack of a roast date. */
    val undated: Int,
)

/** One grinder's grind history for one beans, recipe by recipe, the recipe brewed most recently first. */
internal class GrindHistory(
    val grinderId: String,
    /** The grinder's name now; a grinder deleted since keeps the name its latest brew saved. */
    val name: String,
    val recipes: List<GrindRecipe>,
)

/** A grinder needs this many brews with the beans before its grind history shows. */
internal const val GRIND_HISTORY_MINIMUM = 3

/** A recipe's chart needs this many brews to draw. */
internal const val GRIND_CHART_MINIMUM = 2

/** The recipes shown before "See all". */
internal const val GRIND_RECIPES_SHOWN = 3

/**
 * The grind history of each grinder [beans] were brewed on at least [GRIND_HISTORY_MINIMUM] times, the grinder used
 * most recently first. Settings are never mixed across grinders, as each is ticks from its own reference, nor across
 * recipes, as each wants its own grind. Both are matched by id, so renaming or archiving one keeps its history.
 */
internal fun grindHistories(beans: Beans, brews: List<BrewRecord>, grinders: List<Grinder>, recipes: List<Recipe>, zone: ZoneId = ZoneId.systemDefault()): List<GrindHistory> {
    val order = beans.batchesNewestFirst.map { it.id }
    return brews.filter { it.beans.id == beans.id }.sortedByDescending { it.startedAt }.groupBy { it.grinder.id }.filterValues { it.size >= GRIND_HISTORY_MINIMUM }.map { (grinderId, mine) ->
        GrindHistory(grinderId, grinders.find { it.id == grinderId }?.name ?: mine.first().grinder.name,
            mine.groupBy { it.recipe.id }.map { (recipeId, brewed) -> grindRecipe(recipeId, recipes.find { it.id == recipeId }?.name ?: brewed.first().recipe.name, brewed, order, zone) })
    }
}

/** [brewed] are the recipe's brews on one grinder, newest first; [order] the beans' batches, newest first. */
private fun grindRecipe(recipeId: String, name: String, brewed: List<BrewRecord>, order: List<String>, zone: ZoneId): GrindRecipe {
    // Bags newest first: in the order they were bought, then, for a batch deleted since, by their latest brew.
    val bags = brewed.filter { it.batchId != null || it.roastDate != null }.groupBy { it.batchId ?: "roasted ${it.roastDate}" }.values
        .sortedBy { bag -> order.indexOf(bag[0].batchId).let { if (it < 0) Int.MAX_VALUE else it } }
    fun current(brew: BrewRecord) = brew.batchId != null && brew.batchId == order.firstOrNull()
    val latest = brewed.first()
    val drawn = bags.mapNotNull { bag ->
        val points = bag.asReversed().mapNotNull { brew -> daysOffRoast(brew.roastDate, Instant.ofEpochMilli(brew.startedAt).atZone(zone).toLocalDate())?.let { GrindPoint(brew, it) } }
        points.lastOrNull()?.let { GrindBag(roastedLabel(it.brew.roastDate!!), points) }
    }.let { dated -> dated.take(if (dated.isNotEmpty() && current(dated[0].points[0].brew)) 2 else 1) }
    return GrindRecipe(recipeId, name, latest,
        onLastBag = !current(latest) && bags.any { latest in it },
        lastBag = if (current(latest)) bags.getOrNull(1)?.first()?.setting else null,
        bags = drawn.takeIf { it.sumOf { bag -> bag.points.size } >= GRIND_CHART_MINIMUM }.orEmpty(),
        undated = brewed.count { it.roastDate == null })
}

/** Under a recipe's name: "Today · last bag 25 ticks", or "20 Nov · last bag" while the current bag has no brew with it. */
internal fun grindFacts(recipe: GrindRecipe): String =
    listOfNotNull(brewDay(recipe.latest.startedAt, withTime = false), if (recipe.onLastBag) "last bag" else recipe.lastBag?.let { "last bag $it ticks" }).joinToString(" · ")

/** The chart's one stop: "Grind by days off roast, Three-pulse filter. Roasted 24 Nov, 6 brews, 26 to 24 ticks. …" */
internal fun grindDescription(recipe: GrindRecipe): String = (listOf("Grind by days off roast, ${recipe.name}.") + recipe.bags.map { bag ->
    val first = bag.points.first().brew.setting
    val last = bag.points.last().brew.setting
    "${bag.label}, ${if (bag.points.size == 1) "1 brew" else "${bag.points.size} brews"}, " + (if (bag.points.size == 1) "$first ticks." else "$first to $last ticks.")
}).joinToString(" ")

/** A brew's own stop in the chart: "10 days off roast, Roasted 24 Nov, 25 ticks, Next time". */
internal fun grindPointDescription(point: GrindPoint, bag: GrindBag): String =
    listOfNotNull(if (point.day == 1) "1 day off roast" else "${point.day} days off roast", bag.label, "${point.brew.setting} ticks", "Next time".takeIf { point.nextTime }).joinToString(", ")

/**
 * What a beans' grind history shows once anything in it is tapped: the grinder, the recipe whose chart is open (null
 * with every row closed), the brew selected in that chart, and whether every recipe is listed.
 */
class GrindPick(val beansId: String, val grinderId: String, val recipeId: String?, val brewId: String? = null, val all: Boolean = false)

/**
 * "Grind" on a beans' page, under "Brews": where each recipe's setting landed on one grinder. Hidden until a grinder
 * has [GRIND_HISTORY_MINIMUM] brews with these beans. A recipe's row opens its chart, one at a time, starting with the
 * first that has one; a recipe without a chart opens its latest brew. [pick] keeps what was chosen, so Back from a
 * brew record returns to it.
 */
@Composable
internal fun GrindSection(beans: Beans, brews: List<BrewRecord>, grinders: List<Grinder>, recipes: List<Recipe>, claudeNotes: Set<String>, pick: GrindPick?, onPick: (GrindPick) -> Unit, onOpen: (String) -> Unit) {
    val histories = remember(beans, brews, grinders, recipes) { grindHistories(beans, brews, grinders, recipes) }
    if (histories.isEmpty()) return
    fun first(history: GrindHistory) = GrindPick(beans.id, history.grinderId, history.recipes.take(GRIND_RECIPES_SHOWN).find { it.bags.isNotEmpty() }?.recipeId)
    val history = histories.find { pick?.beansId == beans.id && it.grinderId == pick.grinderId } ?: histories.first()
    val shown = pick?.takeIf { it.beansId == beans.id && it.grinderId == history.grinderId } ?: first(history)
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionTitle("Grind", Modifier.alignByBaseline())
        if (histories.size == 1) Text(history.name, Modifier.weight(1f).alignByBaseline(), color = colors.onSurfaceVariant, textAlign = TextAlign.End, style = MaterialTheme.typography.bodyMedium)
    }
    // One grinder is always shown: its segment can't be cleared.
    if (histories.size > 1) Choice("Grinder", histories.map { it.name }, history.name, clearable = false) { name ->
        histories.find { it.name == name }?.takeIf { it.grinderId != history.grinderId }?.let { onPick(first(it)) }
    }
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, border = BorderStroke(1.dp, colors.outlineVariant), color = colors.surface) {
        Column(Modifier.animateContentSize(tween(300))) {
            (if (shown.all) history.recipes else history.recipes.take(GRIND_RECIPES_SHOWN)).forEachIndexed { index, recipe ->
                key(recipe.recipeId) {
                    val open = recipe.bags.isNotEmpty() && recipe.recipeId == shown.recipeId
                    if (index > 0) HorizontalDivider(Modifier.padding(horizontal = 18.dp), color = colors.outlineVariant)
                    GrindRow(recipe, open) {
                        if (recipe.bags.isEmpty()) onOpen(recipe.latest.id)
                        else onPick(GrindPick(beans.id, history.grinderId, recipe.recipeId.takeUnless { open }, all = shown.all))
                    }
                    if (open) GrindDetail(recipe, shown.brewId, claudeNotes, { onPick(GrindPick(beans.id, history.grinderId, recipe.recipeId, it, shown.all)) }, onOpen)
                }
            }
            if (history.recipes.size > GRIND_RECIPES_SHOWN) SoftTextButton(onClick = {
                // A chart open on a recipe that "Show fewer" hides closes with it.
                val kept = if (shown.all) history.recipes.take(GRIND_RECIPES_SHOWN).any { it.recipeId == shown.recipeId } else true
                onPick(GrindPick(beans.id, history.grinderId, shown.recipeId.takeIf { kept }, shown.brewId.takeIf { kept }, !shown.all))
            }, modifier = Modifier.padding(start = 18.dp, top = 4.dp, end = 18.dp, bottom = 14.dp)) {
                Text(if (shown.all) "Show fewer" else "See all ${history.recipes.size} recipes")
                Spacer(Modifier.width(4.dp))
                Icon(if (shown.all) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, null, Modifier.size(18.dp))
            }
        }
    }
}

/** A recipe's row: its latest setting, the day, where the last bag ended, and that latest brew's "Next time". */
@Composable
private fun GrindRow(recipe: GrindRecipe, open: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val charted = recipe.bags.isNotEmpty()
    val facts = grindFacts(recipe)
    val nextTime = recipe.latest.journal.nextTime.takeIf { it.isNotBlank() }
    Column(Modifier.fillMaxWidth().clickable(onClickLabel = if (!charted) "Open brew" else if (open) "Hide chart" else "Show chart", role = Role.Button, onClick = onClick)
        .clearAndSetSemantics {
            contentDescription = "${recipe.name}, ${recipe.latest.setting} ticks, ${facts.replace(" · ", ", ")}" + (nextTime?.let { ". Next time: $it" } ?: "")
            if (charted) stateDescription = if (open) "Expanded" else "Collapsed"
        }.padding(start = 18.dp, top = 14.dp, end = 18.dp, bottom = if (open) 10.dp else 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(recipe.name, style = MaterialTheme.typography.titleMedium)
                Text(facts, color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            }
            Row {
                Text("${recipe.latest.setting}", Modifier.alignByBaseline(), style = MaterialTheme.typography.titleLarge)
                Text(" ticks", Modifier.alignByBaseline(), color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
            Icon(if (!charted) Icons.Outlined.ChevronRight else if (open) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, null, Modifier.size(18.dp), tint = colors.onSurfaceVariant)
        }
        nextTime?.let { NextTimeLine(it, maxLines = if (open) Int.MAX_VALUE else 1, stackWhenNarrow = true) }
    }
}

/** Under an open recipe's row: its chart, and the row of the brew selected in it, which opens that brew's record. */
@Composable
private fun GrindDetail(recipe: GrindRecipe, brewId: String?, claudeNotes: Set<String>, onSelect: (String) -> Unit, onOpen: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.padding(start = 18.dp, end = 18.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GrindLegend(recipe)
        GrindChart(recipe, brewId, onSelect)
        if (recipe.undated > 0) Text(if (recipe.undated == 1) "1 brew without a roast date isn't shown." else "${recipe.undated} brews without a roast date aren't shown.",
            color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        recipe.bags.flatMap { it.points }.find { it.brew.id == brewId }?.brew?.let { brew ->
            CellRule()
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClickLabel = "Open brew") { onOpen(brew.id) }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                // The recipe and the grinder are said above, so the day leads.
                BrewRowLines(brew, RowText(brewDay(brew.startedAt, withTime = false), beansRowText(brew).facts), null, brew.id in claudeNotes, Modifier.weight(1f))
                Icon(Icons.Outlined.ChevronRight, null, Modifier.size(18.dp), tint = colors.onSurfaceVariant)
            }
        }
    }
}

/** What the chart's marks mean: each bag drawn, and the ring of a "Next time" reminder. Decorative, as the chart says it all. */
@Composable
private fun GrindLegend(recipe: GrindRecipe) {
    val colors = MaterialTheme.colorScheme
    val ring = targetColor()
    @Composable fun item(label: String, draw: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit) = Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(Modifier.size(16.dp)) { draw() }
        Text(label, color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
    }
    FlowRow(Modifier.clearAndSetSemantics { }, horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        item(recipe.bags[0].label) {
            drawLine(colors.onSurface, Offset(0f, center.y), Offset(size.width, center.y), 2.dp.toPx())
            drawCircle(colors.onSurface, 3.5.dp.toPx())
        }
        recipe.bags.getOrNull(1)?.let { item(it.label) { drawCircle(colors.outline, 3.5.dp.toPx()) } }
        if (recipe.bags.any { bag -> bag.points.any { it.nextTime } }) item("Next time") { drawCircle(ring, 6.5.dp.toPx(), style = Stroke(1.5.dp.toPx())) }
    }
}

/**
 * Grind setting in ticks up the side, days off roast along the bottom; each bag starts at its own day 0, so bags overlap.
 * A tap selects the brew nearest it. Screen readers hear the chart as one stop, then each brew as its own.
 */
@Composable
private fun GrindChart(recipe: GrindRecipe, selectedId: String?, onSelect: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val ring = targetColor()
    val halo = colors.soft
    val measurer = rememberTextMeasurer()
    // The tap handler below outlives a recomposition, so it reads the newest callback.
    val select by rememberUpdatedState(onSelect)
    val labelStyle = MaterialTheme.typography.labelMedium.copy(color = colors.onSurfaceVariant)
    val density = LocalDensity.current
    // The older bag first, so the current one draws over it.
    val bags = recipe.bags.asReversed()
    val points = bags.flatMap { bag -> bag.points.map { it to bag } }
    val low = points.minOf { it.first.brew.setting } - 1
    val top = points.maxOf { it.first.brew.setting } + 1
    val lastDay = maxOf(15, (points.maxOf { it.first.day } + 4) / 5 * 5)
    BoxWithConstraints(Modifier.fillMaxWidth().height(128.dp).semantics { contentDescription = grindDescription(recipe) }) {
        val width = constraints.maxWidth.toFloat()
        val height = constraints.maxHeight.toFloat()
        val px = { dp: Float -> dp * density.density }
        val lineHeight = measurer.measure("0", labelStyle).size.height.toFloat()
        val axis = height - lineHeight - px(4f)
        val plotTop = lineHeight / 2f
        // Gridlines every 2 ticks, or wider when their labels would touch; the top one names the unit where it fits.
        val step = listOf(2, 5, 10, 20, 50, 100).firstOrNull { (axis - px(8f) - plotTop) / ((top - low + it - 1) / it) >= lineHeight + px(2f) } ?: 100
        val high = low + (top - low + step - 1) / step * step
        // With large text on a narrow screen the unit would take the plot's room, so the row above alone names it.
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
        Canvas(Modifier.fillMaxSize().clearAndSetSemantics { }.pointerInput(recipe, width, height) {
            detectTapGestures { tap ->
                // Of two brews on one spot, the current bag's, drawn on top, is the one tapped.
                points.asReversed().minWithOrNull(compareBy<Pair<GrindPoint, GrindBag>> { abs(x(it.first.day) - tap.x).roundToInt() }.thenBy { abs(y(it.first.brew.setting) - tap.y) })?.let { select(it.first.brew.id) }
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
                val bold = bag === recipe.bags[0]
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
