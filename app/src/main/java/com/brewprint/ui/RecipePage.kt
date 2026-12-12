@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.brewprint.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brewprint.data.*

/** One of a recipe's three leading figures. [strong] sets its [sub] line in the main colour, for the ice. */
private class Figure(val label: String, val value: String, val unit: String, val sub: String?, val strong: Boolean, val spoken: String)

private fun figures(recipe: Recipe): List<Figure> {
    val iced = recipe.drinkStyle == DrinkStyle.ICED
    val ice = recipe.iceGrams?.takeIf { iced && it > 0 }?.let(::formatAmount)
    val dose = formatAmount(recipe.dose)
    val water = formatAmount(recipe.totalWater)
    val ratio = formatRatio(recipe.computedRatio)
    val overall = recipe.overallRatio?.let(::formatRatio)
    return listOf(
        Figure("Coffee", dose, "g", null, false, "Coffee dose, $dose grams"),
        // An iced recipe without an ice amount still says it is iced.
        Figure("Water", water, "g", if (ice != null) "+ $ice g ice" else if (iced) "+ ice" else null, true,
            "Total brew water, $water grams" + (if (ice != null) ", plus $ice grams of ice" else if (iced) ", plus ice" else "")),
        Figure("Ratio", "1:$ratio", "", overall?.let { "1:$it with ice" }, false, "Brew ratio 1 to $ratio" + (overall?.let { ", 1 to $it with ice" } ?: "")),
    )
}

@Composable
private fun FigureCell(figure: Figure) {
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    Column(Modifier.clearAndSetSemantics { contentDescription = figure.spoken }) {
        Text(figure.label, color = colors.onSurfaceVariant, style = type.bodyMedium, maxLines = 1, softWrap = false)
        Row {
            Text(figure.value, Modifier.alignByBaseline(), style = type.headlineLarge.tabular(), maxLines = 1, softWrap = false)
            if (figure.unit.isNotEmpty()) Text(figure.unit, Modifier.alignByBaseline().padding(start = with(LocalDensity.current) { 4.sp.toDp() }), color = colors.onSurfaceVariant,
                style = type.titleMedium.copy(fontWeight = FontWeight.Medium, letterSpacing = 0.sp), maxLines = 1, softWrap = false)
        }
        if (figure.sub != null) Text(figure.sub, color = if (figure.strong) colors.onSurface else colors.onSurfaceVariant,
            style = if (figure.strong) type.bodyLarge.copy(fontWeight = FontWeight.SemiBold) else type.bodyMedium.copy(lineHeight = 24.sp))
    }
}

/**
 * Coffee, water and ratio as large figures. They sit three across only when each figure and the line under it fits
 * on one line with room between: measured, so long values and large text decide it rather than the screen's width.
 * Otherwise coffee and water share a row with the ratio under them, and failing that the three stack. The type never
 * shrinks. Columns are equal and grow to fit their figure. The blueprint rules the cells; Monochrome rules only rows.
 */
@Composable
private fun Figures(figures: List<Figure>) {
    val blueprint = LocalLook.current.blueprint
    Layout(content = {
        figures.forEach { FigureCell(it) }
        repeat(2) { CellRule(Modifier) }
    }) { measurables, constraints ->
        val cells = measurables.take(3)
        val rules = measurables.drop(3)
        val width = constraints.maxWidth
        val edge = 18.dp.roundToPx()
        val gap = 12.dp.roundToPx()
        val top = 16.dp.roundToPx()
        val bottom = 14.dp.roundToPx()
        val line = 1.dp.roundToPx()
        val inset = if (blueprint) 0 else edge
        val natural = cells.map { it.maxIntrinsicWidth(Constraints.Infinity) }
        // Each column is as wide as its figure and padding at least; the room left over evens the columns out.
        fun columns(needs: List<Int>): List<Int>? {
            if (needs.sum() > width) return null
            val widths = IntArray(needs.size)
            var open = needs.indices.toList()
            var room = width
            while (open.isNotEmpty()) {
                val share = room / open.size
                val over = open.filter { needs[it] > share }
                if (over.isEmpty()) { open.forEach { widths[it] = share }; break }
                over.forEach { widths[it] = needs[it]; room -= needs[it] }
                open = open - over.toSet()
            }
            return widths.toList()
        }
        fun hidden() = Constraints.fixed(0, 0)
        val three = columns(listOf(edge + natural[0] + gap, gap + natural[1] + gap, gap + natural[2] + edge))
        val two = columns(listOf(edge + natural[0] + gap, gap + natural[1] + edge))
        when {
            three != null -> {
                val placed = cells.mapIndexed { index, cell -> cell.measure(Constraints(maxWidth = natural[index])) }
                val height = top + placed.maxOf { it.height } + bottom
                val lines = rules.map { it.measure(if (blueprint) Constraints.fixed(line, height) else hidden()) }
                layout(width, height) {
                    var x = 0
                    placed.forEachIndexed { index, cell ->
                        cell.place(x + if (index == 0) edge else gap, top)
                        x += three[index]
                        if (index < 2) lines[index].place(x, 0)
                    }
                }
            }
            two != null -> {
                val placed = cells.mapIndexed { index, cell -> cell.measure(Constraints(maxWidth = if (index < 2) natural[index] else width - edge * 2)) }
                val first = top + maxOf(placed[0].height, placed[1].height) + bottom
                val height = first + line + bottom + placed[2].height + bottom
                val upright = rules[0].measure(if (blueprint) Constraints.fixed(line, first) else hidden())
                val across = rules[1].measure(Constraints.fixed(width - inset * 2, line))
                layout(width, height) {
                    placed[0].place(edge, top)
                    upright.place(two[0], 0)
                    placed[1].place(two[0] + gap, top)
                    across.place(inset, first)
                    placed[2].place(edge, first + line + bottom)
                }
            }
            else -> {
                // Stacked, a line under a figure may wrap.
                val placed = cells.map { it.measure(Constraints(maxWidth = (width - edge * 2).coerceAtLeast(0))) }
                val lines = rules.map { it.measure(Constraints.fixed(width - inset * 2, line)) }
                layout(width, placed.sumOf { it.height + bottom * 2 } + line * 2) {
                    var y = 0
                    placed.forEachIndexed { index, cell ->
                        if (index > 0) { lines[index - 1].place(inset, y); y += line }
                        cell.place(edge, y + bottom)
                        y += cell.height + bottom * 2
                    }
                }
            }
        }
    }
}

/**
 * A detail's label with its value at the row's end. A value that does not fit beside the label goes under it from
 * the start: semibold on one line, regular once it runs to more, so a sentence reads as text.
 */
@Composable
private fun DetailRow(cell: Cell) {
    val colors = MaterialTheme.colorScheme
    val value = buildAnnotatedString {
        append(cell.value)
        if (cell.unit.isNotEmpty()) withStyle(SpanStyle(color = colors.onSurfaceVariant, fontWeight = FontWeight.Medium)) { append(" " + cell.unit) }
    }
    val strong = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
    Layout(modifier = Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = cell.spoken.trim() }.padding(horizontal = 18.dp, vertical = 11.dp), content = {
        Text(cell.label, color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium, maxLines = 1, softWrap = false)
        Text(value, style = strong)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }) { (label, semibold, regular), constraints ->
        val width = constraints.maxWidth
        val name = label.measure(Constraints(maxWidth = width))
        val wanted = semibold.maxIntrinsicWidth(Constraints.Infinity)
        if (name.width + 16.dp.roundToPx() + wanted <= width) {
            val text = semibold.measure(Constraints(maxWidth = wanted))
            val baseline = maxOf(name[FirstBaseline], text[FirstBaseline])
            layout(width, maxOf(baseline - name[FirstBaseline] + name.height, baseline - text[FirstBaseline] + text.height)) {
                name.place(0, baseline - name[FirstBaseline])
                text.place(width - text.width, baseline - text[FirstBaseline])
            }
        } else {
            val text = (if (wanted <= width) semibold else regular).measure(Constraints(maxWidth = width))
            val space = 2.dp.roundToPx()
            layout(width, name.height + space + text.height) { name.place(0, 0); text.place(0, name.height + space) }
        }
    }
}

/**
 * The top of a recipe's page: its coffee, water and ratio as figures, then the details it gives, in one card.
 * The blueprint draws it as a title block, with a double rule before the details.
 */
@Composable
internal fun RecipeSummary(recipe: Recipe) {
    val blueprint = LocalLook.current.blueprint
    val details = recipeDetailCells(recipe).filter { it.label != "Style" }
    val framed = if (blueprint) Modifier.fillMaxWidth().ruled() else Modifier.fillMaxWidth()
        .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), MaterialTheme.shapes.medium)
        .background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.medium)
        .clip(MaterialTheme.shapes.medium)
        .padding(bottom = if (details.isEmpty()) 0.dp else 4.dp)
    Column(framed) {
        Figures(figures(recipe))
        details.forEachIndexed { index, cell ->
            if (blueprint && index == 0) DoubleRule() else CellRule(Modifier.padding(horizontal = if (blueprint) 0.dp else 18.dp))
            DetailRow(cell)
        }
    }
}

/** "Add 60 g over 15 s, then wait 15 s". A line breaks after "over" or between the two phrases, never between an amount and its unit. */
private fun pourSentence(pulse: Pulse, wait: Int?): String {
    fun joined(text: String) = text.replace(' ', '\u00A0')
    return joined("Add ${formatAmount(pulse.water)} g over") + " " + joined("${pulse.pourSeconds} s") + (wait?.let { ", " + joined("then wait $it s") } ?: "")
}

/**
 * A recipe's pours in one card, a row each: when it starts, its name, and the scale reading to pour to, with what
 * to add and for how long beneath, then its note. With little room the start and the reading share the first line
 * and the name takes the next.
 */
@Composable
internal fun RecipePours(recipe: Recipe) {
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val schedule = recipe.schedule()
    val quiet = SpanStyle(color = colors.onSurfaceVariant, fontSize = 14.sp, fontWeight = FontWeight.Normal)
    val startStyle = type.bodyMedium.copy(lineHeight = 24.sp).tabular()
    // The start column is as wide as the latest start, so every name lines up.
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val startWidth = remember(schedule, startStyle, density) { with(density) { schedule.maxOfOrNull { measurer.measure(formatDuration(it.startSeconds), startStyle, softWrap = false).size.width }?.toDp() ?: 0.dp } }
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, border = BorderStroke(1.dp, colors.outlineVariant), color = colors.surface) {
        BoxWithConstraints {
            // The screen's width, this card's plus the page's 24 dp margins, for its text size.
            val narrow = (maxWidth + 48.dp) / density.fontScale < 300.dp
            Column {
                schedule.forEachIndexed { index, scheduled ->
                    val name = scheduled.pulse.label.ifBlank { "Pulse ${index + 1}" }
                    val total = formatAmount(scheduled.cumulativeWater)
                    val wait = scheduled.pulse.waitSeconds.takeIf { index < schedule.lastIndex && it > 0 }
                    val note = scheduled.pulse.notes.takeIf { it.isNotBlank() }
                    val spoken = "$name, ${spokenStart(scheduled.startSeconds)}, pour to $total grams total. Add ${formatAmount(scheduled.pulse.water)} grams over ${scheduled.pulse.pourSeconds} seconds" +
                        (wait?.let { ", then wait $it seconds" } ?: "") + "." + (note?.let { " $it." } ?: "")
                    val start: @Composable (Modifier) -> Unit = { Text(formatDuration(scheduled.startSeconds), it.widthIn(min = startWidth), color = colors.onSurfaceVariant, style = startStyle, maxLines = 1, softWrap = false) }
                    val title: @Composable (Modifier) -> Unit = { Text(name, it, style = type.bodyLarge.copy(fontWeight = FontWeight.SemiBold)) }
                    val target: @Composable (Modifier) -> Unit = {
                        Text(buildAnnotatedString {
                            withStyle(quiet) { append("to ") }
                            append(total)
                            withStyle(quiet.copy(fontWeight = FontWeight.Medium)) { append(" g") }
                        }, it, style = type.titleMedium.copy(lineHeight = 24.sp).tabular(), maxLines = 1, softWrap = false)
                    }
                    val rest: @Composable () -> Unit = {
                        Text(pourSentence(scheduled.pulse, wait), color = colors.onSurfaceVariant, style = type.bodyMedium)
                        if (note != null) StepNote(note, Modifier.padding(top = 3.dp))
                    }
                    if (index > 0) CellRule(Modifier.padding(horizontal = 18.dp))
                    val row = Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = spoken }.padding(horizontal = 18.dp, vertical = 14.dp)
                    if (narrow) Column(row, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { start(Modifier.alignByBaseline()); target(Modifier.alignByBaseline()) }
                        title(Modifier)
                        rest()
                    } else Row(row, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        start(Modifier.alignByBaseline())
                        Column(Modifier.weight(1f).alignByBaseline(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { title(Modifier.weight(1f).alignByBaseline()); target(Modifier.alignByBaseline()) }
                            rest()
                        }
                    }
                }
            }
        }
    }
    val end = schedule.lastOrNull()?.let { it.startSeconds + it.pulse.pourSeconds } ?: 0
    Text("Scheduled pours end at ${formatDuration(end)}. Allow for drawdown.", Modifier.clearAndSetSemantics { contentDescription = "Scheduled pours end ${spokenStart(end).removePrefix("starts ")}. Allow for drawdown." },
        color = colors.onSurfaceVariant, style = type.bodyMedium)
}

/** "Source" with the button that opens it at the row's end; the button goes under the label when it does not fit. */
@Composable
internal fun RecipeSource(url: String) {
    if (!webAddress(url)) return
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Source", Modifier.align(Alignment.CenterVertically).padding(end = 12.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
        SourceLink(url, Modifier.align(Alignment.CenterVertically))
    }
}
