package com.brewprint.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.brewprint.data.Journal

/**
 * Claude's colour marks only Claude's tasting notes waiting to be saved: a pale clay fill, a dashed clay line, and clay
 * for the spark and heading. It never fills a button, so it stays apart from the red of deleting and discarding. The
 * blueprint draws the same box in graphite, since its red pencil already means something else.
 */
@Immutable
internal class ClaudeColors(val fill: Color, val line: Color, val ink: Color, val mark: Color, val onMark: Color)

@Composable
internal fun claudeColors(): ClaudeColors {
    val look = LocalLook.current
    val colors = MaterialTheme.colorScheme
    return when {
        look.blueprint -> ClaudeColors(colors.surfaceContainer, colors.outline, colors.onSurface, colors.primary, colors.onPrimary)
        // The heading is 6.9:1 on the dark fill, and 5.9:1 on the light one.
        look.dark -> ClaudeColors(Color(0xFF2A1E19), Color(0xFFC76E50), Color(0xFFE8957A), Color(0xFFD97757), Color(0xFF1A0E09))
        else -> ClaudeColors(Color(0xFFFBF1EC), Color(0xFFD97757), Color(0xFF9A4428), Color(0xFFD97757), Color(0xFF1A0E09))
    }
}

/** The tinted box with a dashed line that holds something Claude drafted and the user hasn't saved. */
@Composable
internal fun Modifier.claudeBox(corner: Dp = 16.dp): Modifier {
    val claude = claudeColors()
    // The blueprint's cards have tighter corners, like cut card.
    val radius = if (LocalLook.current.blueprint) minOf(corner, 6.dp) else corner
    return clip(RoundedCornerShape(radius)).background(claude.fill).drawBehind {
        val width = 1.5.dp.toPx()
        val dash = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))
        drawRoundRect(claude.line, Offset(width / 2, width / 2), Size(size.width - width, size.height - width), CornerRadius(radius.toPx() - width / 2), Stroke(width, pathEffect = dash))
    }
}

/** The action that opens Claude's notes for review. It always carries the spark; screen readers hear its full name. */
@Composable
internal fun ReviewNotesButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    PrimaryButton(onClick, modifier.fillMaxWidth().heightIn(min = 52.dp)) {
        Icon(Icons.Outlined.AutoAwesome, null, Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("Review notes", Modifier.clearAndSetSemantics { contentDescription = "Review tasting notes from Claude" })
    }
}

/** The box's heading: the spark and "Tasting notes from Claude", with "Not saved" on the right where it fits, else beneath. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ClaudeNotesHeading(unsaved: Boolean = true) {
    val claude = claudeColors()
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Outlined.AutoAwesome, null, Modifier.size(16.dp), tint = claude.ink)
            Text("Tasting notes from Claude", Modifier.semantics { heading() }, color = claude.ink, style = MaterialTheme.typography.labelLarge)
        }
        if (unsaved) Text("Not saved", Modifier.align(Alignment.CenterVertically), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
    }
}

/**
 * Claude's tasting notes for a brew, waiting to be saved, with "Review notes" inside the box so the action sits with
 * the draft it opens. [full] shows more of the impression and the "Next time" reminder, as on the brew record.
 */
@Composable
internal fun ClaudeNotesBox(journal: Journal, onReview: () -> Unit, full: Boolean = false) {
    Column(Modifier.fillMaxWidth().claudeBox().padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ClaudeNotesHeading()
        if (journal.impression.isNotBlank()) Text(journal.impression, maxLines = if (full) 4 else 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyLarge)
        choiceSummary(journal).takeIf { it.isNotBlank() }?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis) }
        if (full && journal.nextTime.isNotBlank()) NextTimeLine(journal.nextTime)
        ReviewNotesButton(onReview, Modifier.padding(top = 4.dp))
    }
}

/** History's mark for a brew with Claude's notes waiting, in place of the notes excerpt. */
@Composable
internal fun ClaudeNotesTag() {
    val claude = claudeColors()
    Row(Modifier.claudeBox(10.dp).padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(Icons.Outlined.AutoAwesome, null, Modifier.size(14.dp), tint = claude.ink)
        Text("Notes from Claude to review", color = claude.ink, style = MaterialTheme.typography.labelMedium)
    }
}

/** The guided choices Claude picked, in one line: "Light body · Fruity · Silky · Long finish". */
internal fun choiceSummary(journal: Journal): String = (
    listOfNotNull(journal.body?.let { "$it body" }) + journal.flavorTags + journal.mouthfeelTags + listOfNotNull(
        journal.sweetness?.let { "$it sweetness" }, journal.acidity?.let { "$it acidity" }, journal.bitterness?.let { "$it bitterness" },
        journal.finishLength?.let { "$it finish" },
    )
).joinToString(" · ")
