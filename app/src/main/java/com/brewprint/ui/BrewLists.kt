@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.brewprint.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
 * The brews a list shows: those made with a recipe ("recipe"), with beans ("beans"), or with one batch of beans
 * ("batch", with [batchId]). A brew keeps the ids of what it was made with, so nothing more is stored.
 */
class BrewsOf(val kind: String, val id: String, val batchId: String? = null) {
    /** "recipe:<id>", "beans:<id>" or "batch:<beans id>:<batch id>", for saved state. */
    val key: String get() = listOfNotNull(kind, id, batchId).joinToString(":")

    fun matches(brew: BrewRecord): Boolean = when (kind) {
        "recipe" -> brew.recipe.id == id
        "batch" -> brew.beans.id == id && brew.batchId == batchId
        else -> brew.beans.id == id
    }

    companion object {
        fun parse(key: String): BrewsOf = key.split(":", limit = 3).let { BrewsOf(it[0], it.getOrElse(1) { "" }, it.getOrNull(2)) }
    }
}

/**
 * A brew's row on its recipe's page. It leads with the beans, which the page doesn't say. The ratio shows only when
 * the ratio planned for that brew, to one decimal, differs from the recipe's now ([now]); an edited recipe keeps its brews.
 */
internal fun recipeRowText(brew: BrewRecord, now: Recipe?): RowText {
    val ratio = formatRatio(brew.recipe.computedRatio).takeIf { now != null && it != formatRatio(now.computedRatio) }
    val ticks = "${brew.setting} ticks"
    return RowText(brew.beans.name, listOfNotNull(ticks, ratio?.let { "Ratio 1:$it" }).joinToString(" · "), listOfNotNull(ticks, ratio?.let { "Brew ratio 1 to $it" }).joinToString(", "))
}

/**
 * A brew's row on its beans' page, or a batch's: the recipe, the grind setting, and the days off roast that day. When
 * the beans were brewed on more than one grinder ([grinderNamed]), the setting names its grinder: "Comandante 24 ticks".
 */
internal fun beansRowText(brew: BrewRecord, grinderNamed: Boolean = false): RowText =
    RowText(brew.recipe.name, listOfNotNull((if (grinderNamed) "${brew.grinder.name} " else "") + "${brew.setting} ticks", offRoast(brew.roastDate, brew.startedAt)).joinToString(" · "))

/** Whether the brews with [beansId] were made on more than one grinder, so their rows name it. */
internal fun severalGrinders(brews: List<BrewRecord>, beansId: String): Boolean =
    brews.filter { it.beans.id == beansId }.distinctBy { it.grinder.id }.size > 1

/**
 * The newest saved brew of [beansId] with [recipeId], whatever its batch or grinder, or with another recipe when there is
 * none; null for beans not brewed yet. Claude's notes and unsaved edits aren't on it.
 */
internal fun lastBrewOf(brews: List<BrewRecord>, beansId: String?, recipeId: String?): BrewRecord? =
    brews.filter { it.beans.id == beansId }.let { mine -> mine.filter { it.recipe.id == recipeId }.ifEmpty { mine } }.maxByOrNull { it.startedAt }

/** "Today", "Yesterday" or "4 Dec", with the year when it isn't this one, and the time when [withTime]. */
internal fun brewDay(startedAt: Long, withTime: Boolean, today: LocalDate = LocalDate.now()): String {
    val at = Instant.ofEpochMilli(startedAt).atZone(ZoneId.systemDefault())
    val day = when (at.toLocalDate()) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> at.format(DateTimeFormatter.ofPattern(if (at.year == today.year) "d MMM" else "d MMM uuuu"))
    }
    return if (withTime) "$day, ${at.format(DateTimeFormatter.ofPattern("HH:mm"))}" else day
}

/** A row's line of facts; screen readers hear [RowText.spoken] where it says them in other words. */
@Composable
internal fun BrewFacts(text: RowText, lead: String? = null) {
    val shown = listOfNotNull(lead, text.facts).joinToString(" · ")
    val spoken = listOfNotNull(lead, text.spoken).joinToString(", ")
    Text(shown, (if (text.spoken != text.facts) Modifier.semantics { contentDescription = spoken } else Modifier), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/**
 * "Brews" on a recipe's or beans' page: the three most recent, each opening its brew record, and "See all" when
 * there are more. Hidden with no brews. Rows here only open; the full list and History swipe.
 */
@Composable
internal fun BrewsSection(brews: List<BrewRecord>, claudeNotes: Set<String>, text: (BrewRecord) -> RowText, onOpen: (String) -> Unit, onSeeAll: () -> Unit) {
    if (brews.isEmpty()) return
    val colors = MaterialTheme.colorScheme
    val recent = brews.sortedByDescending { it.startedAt }.take(3)
    val zone = ZoneId.systemDefault()
    val days = recent.groupingBy { Instant.ofEpochMilli(it.startedAt).atZone(zone).toLocalDate() }.eachCount()
    // With large text the button wraps under the heading.
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        SectionTitle("Brews", Modifier.align(Alignment.CenterVertically))
        if (brews.size > recent.size) SoftTextButton(onClick = onSeeAll, modifier = Modifier.align(Alignment.CenterVertically).semantics { contentDescription = "See all ${brews.size} brews" }) {
            Text("See all ${brews.size}")
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Outlined.ChevronRight, null, Modifier.size(18.dp))
        }
    }
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, border = BorderStroke(1.dp, colors.outlineVariant), color = colors.surface) {
        Column {
            recent.forEachIndexed { index, brew ->
                if (index > 0) HorizontalDivider(Modifier.padding(horizontal = 18.dp), color = colors.outlineVariant)
                Row(Modifier.fillMaxWidth().clickable(onClickLabel = "Open brew") { onOpen(brew.id) }.padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    // Two of the rows on one day are told apart by their time.
                    BrewRowLines(brew, text(brew), brewDay(brew.startedAt, withTime = (days[Instant.ofEpochMilli(brew.startedAt).atZone(zone).toLocalDate()] ?: 0) > 1), brew.id in claudeNotes, Modifier.weight(1f))
                    Icon(Icons.Outlined.ChevronRight, null, Modifier.size(18.dp), tint = colors.onSurfaceVariant)
                }
            }
        }
    }
}

/** A brew row's lines in "Brews" and under the grind history: its title, its facts after [lead], and its notes. */
@Composable
internal fun BrewRowLines(brew: BrewRecord, row: RowText, lead: String?, claudeNote: Boolean, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(row.title, style = MaterialTheme.typography.titleMedium)
        BrewFacts(row, lead)
        // Only what was written is cut short. A brew with no notes has no line: adding them is the record's job.
        if (claudeNote) ClaudeNotesTag()
        else if (brew.journal.impression.isNotBlank()) Text(brew.journal.impression, maxLines = 1, overflow = TextOverflow.Ellipsis, style = LocalLook.current.hand(MaterialTheme.typography.bodyMedium))
        else if (!brew.journal.isEmpty) Text("View tasting notes", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * Every brew with a recipe, with beans, or with one batch of them, above that item's page in the Library. Rows are
 * History's, swipes included, with the words that fit the item: the beans on a recipe's list, the recipe on beans'.
 */
@Composable
internal fun BrewsScreen(of: BrewsOf, state: AppState, brews: List<BrewRecord>, claudeNotes: Set<String>, canRepeat: Boolean, onBack: () -> Unit, onRecord: (String) -> Unit, onRepeat: (String) -> Unit, onDelete: (String) -> Unit) {
    BackHandler(LocalScreenActive.current) { onBack() }
    val recipe = state.recipes.find { it.id == of.id }.takeIf { of.kind == "recipe" }
    val beans = state.beans.find { it.id == of.id }.takeIf { of.kind != "recipe" }
    val batch = beans?.batches?.find { it.id == of.batchId }
    val mine = brews.filter(of::matches)
    // An item deleted since keeps the name its brews saved.
    val name = recipe?.name ?: beans?.name ?: state.brews.firstOrNull(of::matches)?.let { if (of.kind == "recipe") it.recipe.name else it.beans.name }.orEmpty()
    val count = if (mine.size == 1) "1 brew" else "${mine.size} brews"
    Page("Brews", onBack) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(name, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
            Text(listOfNotNull(batch?.let(::batchName), count).joinToString(" · "), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
        // The last brew deleted leaves the list open while its Undo is offered.
        if (mine.isEmpty()) Text("No brews left.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        val grinderNamed = of.kind != "recipe" && severalGrinders(brews, of.id)
        BrewDays(mine, claudeNotes, canRepeat, { if (of.kind == "recipe") recipeRowText(it, recipe) else beansRowText(it, grinderNamed) }, onRecord, onRepeat, onDelete)
    }
}
