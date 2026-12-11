package com.brewprint.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.brewprint.data.*
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * "Compare" on a scale brew's record. [brew] is the brew drawn beside it, or null while none is; [onCompare] draws the
 * first one offered, [onChange] opens "Compare with" and [onStop] takes the comparison away. Nothing here is saved.
 */
internal class Comparison(val brew: BrewRecord?, val onCompare: () -> Unit, val onChange: () -> Unit, val onStop: () -> Unit)

/** The scale brews [brew] can be compared with: the others made with its recipe, any beans, newest first. */
internal fun comparable(brew: BrewRecord, brews: List<BrewRecord>): List<BrewRecord> =
    brews.filter { it.id != brew.id && it.recipe.id == brew.recipe.id && it.scale?.curve?.any { reading -> reading != null } == true }.sortedByDescending { it.startedAt }

/** The brew "Compare" draws first: the latest made before [brew], else the earliest after it. [candidates] are newest first. */
internal fun firstComparison(brew: BrewRecord, candidates: List<BrewRecord>): BrewRecord? =
    candidates.firstOrNull { it.startedAt < brew.startedAt } ?: candidates.lastOrNull()

/**
 * Whether [other] was brewed to a different plan from [recipe]: another number of pulses, any pour or wait time, or the
 * ratio to one decimal, as the "Ratio" marker reads it. A weighed dose rescales the grams, so they don't count.
 */
internal fun differentPlan(recipe: Recipe, other: Recipe): Boolean =
    recipe.pulses.size != other.pulses.size ||
        recipe.pulses.zip(other.pulses).any { (mine, theirs) -> mine.pourSeconds != theirs.pourSeconds || mine.waitSeconds != theirs.waitSeconds } ||
        formatRatio(recipe.computedRatio) != formatRatio(other.computedRatio)

/** The compared brew's curve: dashed, 4 dp on and 3 off. */
internal fun DrawScope.comparedDash(): PathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))

/** "4 Dec 2026" and "15:10": the comparison always names the day, never "Today". */
private fun comparedDay(brew: BrewRecord): String = Instant.ofEpochMilli(brew.startedAt).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("d MMM uuuu"))
private fun comparedTime(brew: BrewRecord): String = Instant.ofEpochMilli(brew.startedAt).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm"))

/** "4 minutes 10 seconds". */
private fun spokenLength(seconds: Int): String {
    val minutes = seconds / 60
    val rest = seconds % 60
    return listOfNotNull(minutes.takeIf { it > 0 }?.let { if (it == 1) "1 minute" else "$it minutes" }, rest.takeIf { it > 0 || minutes == 0 }?.let { if (it == 1) "1 second" else "$it seconds" }).joinToString(" ")
}

/** What the chart's description adds for the compared brew. */
internal fun comparedSummary(other: BrewRecord, recipe: Recipe): String {
    val water = other.scale?.water?.let { "ended at ${tenths(it)} grams" }
    val time = other.timing?.totalSeconds?.let { "took ${spokenLength(it)}" }
    val facts = listOfNotNull(water, time).joinToString(" and ")
    return "Compared with the ${comparedDay(other)} brew" + (if (facts.isNotEmpty()) ", which $facts." else ".") +
        if (differentPlan(recipe, other.recipe)) " Compared brew used a different plan." else ""
}

/** "Compare" under the chart, or the brew compared with "Change" and "Stop comparing", and a line when its plan differs. */
@Composable
internal fun CompareControls(recipe: Recipe, comparison: Comparison) {
    val colors = MaterialTheme.colorScheme
    val other = comparison.brew
    if (other == null) {
        SoftTextButton(onClick = comparison.onCompare, modifier = Modifier.semantics { contentDescription = "Compare with another brew" }) {
            CompareIcon()
            Spacer(Modifier.width(8.dp))
            Text("Compare")
        }
        return
    }
    val water = other.scale?.water
    val total = other.timing?.totalSeconds
    val facts = listOfNotNull(other.beans.name, water?.let { "${tenths(it)} g" }, total?.let(::formatDuration)).joinToString(" · ")
    val spoken = "Compared with the ${comparedDay(other)} brew at ${comparedTime(other)}, " +
        listOfNotNull(other.beans.name, water?.let { "water ${tenths(it)} grams" }, total?.let(::spokenLength)).joinToString(", ")
    val named: @Composable (Modifier) -> Unit = { modifier ->
        Column(modifier.clearAndSetSemantics { contentDescription = spoken }, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Compared with", color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            Text("${comparedDay(other)}, ${comparedTime(other)}", style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold))
            Text(facts, color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
    }
    val buttons: @Composable () -> Unit = {
        SoftTextButton(onClick = comparison.onChange, modifier = Modifier.semantics { contentDescription = "Change comparison" }) { Text("Change") }
        IconAction(Icons.Outlined.Close, "Stop comparing", Modifier.minimumInteractiveComponentSize(), onClick = comparison.onStop)
    }
    // Large text: the buttons go on their own row under the words, which keep the card's width.
    if (LocalDensity.current.fontScale >= 1.3f) Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        named(Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) { buttons() }
    } else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        named(Modifier.weight(1f))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) { buttons() }
    }
    if (differentPlan(recipe, other.recipe)) Text("Compared brew used a different plan.", color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
}

/** Two curves, one dashed: the icon on "Compare". */
@Composable
private fun CompareIcon() {
    val ink = LocalContentColor.current
    Canvas(Modifier.size(18.dp)) {
        val unit = size.width / 24f
        fun path(vararg points: Pair<Float, Float>) = Path().apply { points.forEachIndexed { index, (x, y) -> if (index == 0) moveTo(x * unit, y * unit) else lineTo(x * unit, y * unit) } }
        val stroke = 2.dp.toPx()
        drawPath(path(3f to 19f, 8f to 12f, 12f to 15f, 17f to 7f, 21f to 10f), ink, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(path(3f to 17f, 8f to 13f, 12f to 15f, 17f to 10f, 21f to 11f), ink, style = Stroke(stroke, cap = StrokeCap.Butt, join = StrokeJoin.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.5f * unit, 2.5f * unit))))
    }
}

/**
 * "Compare with": the other scale brews made with [brew]'s recipe ([candidates], newest first), by day. Choosing one
 * returns to the record with it drawn; the one drawn now ([selectedId]) has a check. Rows only choose: no swipes, no chevrons.
 */
@Composable
internal fun ComparePicker(brew: BrewRecord, recipeName: String, candidates: List<BrewRecord>, selectedId: String?, onBack: () -> Unit, onChoose: (String) -> Unit) {
    BackHandler(LocalScreenActive.current) { onBack() }
    val colors = MaterialTheme.colorScheme
    Page("Compare with", onBack) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(recipeName, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
            Text("Other scale brews with this recipe", color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
        if (candidates.isEmpty()) Text("No other scale brews.", color = colors.onSurfaceVariant)
        val zone = ZoneId.systemDefault()
        candidates.groupBy { Instant.ofEpochMilli(it.startedAt).atZone(zone).toLocalDate() }.forEach { (day, records) ->
            Text(when (day) { LocalDate.now() -> "Today"; LocalDate.now().minusDays(1) -> "Yesterday"; else -> day.format(DateTimeFormatter.ofPattern("d MMM uuuu")) }, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
            Surface(shape = MaterialTheme.shapes.medium, border = BorderStroke(1.dp, colors.outlineVariant), color = colors.surface) {
                Column {
                    records.forEachIndexed { index, other ->
                        if (index > 0) HorizontalDivider(Modifier.padding(horizontal = 18.dp), color = colors.outlineVariant)
                        CompareRow(other, other.id == selectedId, differentPlan(brew.recipe, other.recipe)) { onChoose(other.id) }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompareRow(brew: BrewRecord, selected: Boolean, different: Boolean, onChoose: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().selectable(selected, role = Role.Button, onClick = onChoose).padding(18.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(comparedTime(brew), Modifier.padding(top = 2.dp), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(brew.beans.name, style = MaterialTheme.typography.titleMedium)
            Text(listOfNotNull("${brew.setting} ticks", "Different plan".takeIf { different }).joinToString(" · "), color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            // Only what was written: a row here chooses, so it offers no notes to add.
            if (brew.journal.impression.isNotBlank()) Text(brew.journal.impression, maxLines = 2, overflow = TextOverflow.Ellipsis, style = LocalLook.current.hand(MaterialTheme.typography.bodyMedium))
        }
        if (selected) Icon(Icons.Outlined.Check, null, Modifier.size(22.dp).align(Alignment.CenterVertically), tint = colors.onSurface)
    }
}
