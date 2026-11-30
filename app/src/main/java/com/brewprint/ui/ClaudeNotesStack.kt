package com.brewprint.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.brewprint.data.AppState
import com.brewprint.data.BrewRecord
import com.brewprint.data.Journal
import kotlin.math.abs
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/** Claude's tasting notes waiting on brews that still exist, newest brew first. */
internal fun AppState.claudeNotes(): List<Pair<BrewRecord, Journal>> =
    journalDrafts.mapNotNull { draft -> brews.find { it.id == draft.brewId }?.let { it to draft.journal } }.sortedByDescending { it.first.startedAt }

/**
 * Claude's tasting notes for several brews, as a stack of cards, newest brew on top. Dragging the top card right saves
 * Claude's notes as they are, and left discards them, each with Undo; "Save" and "Discard" beneath do the same, and
 * tapping the card opens the review. Screen readers also get saving and discarding as actions on the card.
 */
@Composable
internal fun ClaudeNotesStack(notes: List<Pair<BrewRecord, Journal>>, onReview: (String) -> Unit, onSave: (String) -> Unit, onDiscard: (String) -> Unit, onClose: () -> Unit) {
    BackHandler(LocalScreenActive.current, onClose)
    val (brew, journal) = notes.first()
    // "Save" and "Discard" send the top card off the same way a swipe does: true saves.
    val flings = remember { MutableSharedFlow<Boolean>(extraBufferCapacity = 1) }
    // Each card starts at its top, with the header in view.
    Page("Notes from Claude", onClose, scrollKey = brew.id, footer = {
        ActionRow {
            SoftTextButton(onClick = { flings.tryEmit(false) }, modifier = Modifier.heightIn(min = 56.dp), danger = true) { Icon(Icons.Outlined.Delete, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Discard") }
            SoftButton(onClick = { flings.tryEmit(true) }, modifier = Modifier.heightIn(min = 56.dp)) { Icon(Icons.Outlined.Check, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Save") }
        }
    }) {
        Text(if (notes.size == 1) "1 brew to review" else "${notes.size} brews to review", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        val claude = claudeColors()
        val shape = RoundedCornerShape(if (LocalLook.current.blueprint) 6.dp else 28.dp)
        // The cards behind lie a little askew, each a deeper clay: one for each further brew, up to two.
        val behind = (notes.size - 1).coerceAtMost(2)
        Box(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 14.dp)) {
            for (depth in behind downTo 1) Box(
                Modifier.matchParentSize().graphicsLayer {
                    rotationZ = if (depth == 1) 2.5f else -3.5f
                    translationY = (depth * 5).dp.toPx()
                }.clip(shape).background(lerp(claude.fill, claude.mark, depth * .16f)),
            )
            // Each brew gets its own card, so the next one starts at rest.
            key(brew.id) {
                SwipeCard(flings, { onSave(brew.id) }, { onDiscard(brew.id) }) {
                    NotesStackCard(brew, journal, shape, { onReview(brew.id) }, { flings.tryEmit(true) }, { flings.tryEmit(false) })
                }
            }
        }
    }
}

/**
 * The top card follows the finger, leaning as it goes. Past 40% of its width, with a haptic, letting go sends it off:
 * right saves and left discards. "Save" or "Discard" shows on the card as it nears that point. It acts once it has left.
 */
@Composable
private fun SwipeCard(flings: MutableSharedFlow<Boolean>, onSave: () -> Unit, onDiscard: () -> Unit, content: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val view = androidx.compose.ui.platform.LocalView.current
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(0f) }
    // A card coming to the top grows into place.
    val enter = remember { Animatable(.94f) }
    var width by remember { mutableStateOf(1) }
    val armed by remember { derivedStateOf { abs(offset.value) > width * .4f } }
    LaunchedEffect(Unit) { enter.animateTo(1f, tween(260)) }
    LaunchedEffect(Unit) { snapshotFlow { armed }.drop(1).collect { view.thresholdHaptic(it) } }
    // Once the card is on its way out nothing else moves it or acts on it.
    var flinging by remember { mutableStateOf(false) }
    fun fling(save: Boolean) {
        if (flinging) return
        flinging = true
        scope.launch {
            offset.animateTo(width * if (save) 1.4f else -1.4f, tween(220))
            if (save) onSave() else onDiscard()
        }
    }
    LaunchedEffect(Unit) { flings.collect { fling(it) } }
    Box(
        Modifier.fillMaxWidth().onSizeChanged { width = it.width.coerceAtLeast(1) }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = { if (armed) fling(offset.value > 0) else if (!flinging) scope.launch { offset.animateTo(0f, tween(250)) } },
                    onDragCancel = { if (!flinging) scope.launch { offset.animateTo(0f, tween(250)) } },
                ) { change, drag -> change.consume(); if (!flinging) scope.launch { offset.snapTo(offset.value + drag) } }
            }
            .inert(flinging)
            .graphicsLayer {
                translationX = offset.value
                rotationZ = offset.value / width * 8f
                scaleX = enter.value; scaleY = enter.value
            },
    ) {
        content()
        // What letting go will do, in the corner the card is leaving from.
        val saving = offset.value > 0
        Text(
            if (saving) "Save" else "Discard",
            Modifier.align(if (saving) Alignment.TopStart else Alignment.TopEnd).padding(18.dp)
                .graphicsLayer { alpha = (abs(offset.value) / (width * .4f)).coerceIn(0f, 1f) }
                .background(if (saving) colors.primary else colors.error, RoundedCornerShape(10.dp)).padding(horizontal = 12.dp, vertical = 6.dp).clearAndSetSemantics { },
            color = if (saving) colors.onPrimary else colors.onError, style = MaterialTheme.typography.labelLarge,
        )
    }
}

/** The top card: the brew as its title, Claude's impression, then each guided choice by name, and "Review notes". */
@Composable
private fun NotesStackCard(brew: BrewRecord, journal: Journal, shape: RoundedCornerShape, onReview: () -> Unit, onSave: () -> Unit, onDiscard: () -> Unit) {
    val claude = claudeColors()
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().shadow(10.dp, shape, ambientColor = claude.ink, spotColor = claude.ink).clip(shape).background(claude.fill)
            .border(BorderStroke(1.dp, claude.line.copy(alpha = .3f)), shape)
            .clickable(onClickLabel = "Review tasting notes from Claude", onClick = onReview)
            .semantics { customActions = listOf(CustomAccessibilityAction("Save Claude's notes") { onSave(); true }, CustomAccessibilityAction("Discard Claude's notes") { onDiscard(); true }) }
            .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            ClaudeNotesHeading(unsaved = false)
            Text(brew.beans.name, Modifier.padding(top = 6.dp), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text("${dateTime(brew.startedAt)} · ${brew.recipe.name}", color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (journal.impression.isNotBlank()) Text(journal.impression, maxLines = 5, overflow = TextOverflow.Ellipsis, style = LocalLook.current.hand(MaterialTheme.typography.titleLarge), fontWeight = FontWeight.Normal)
        val facts = listOf(
            "Flavor" to journal.flavorTags.joinToString(", "), "Mouthfeel" to journal.mouthfeelTags.joinToString(", "),
            "Body" to journal.body.orEmpty(), "Sweetness" to journal.sweetness.orEmpty(), "Acidity" to journal.acidity.orEmpty(),
            "Bitterness" to journal.bitterness.orEmpty(), "Finish" to journal.finishLength.orEmpty(),
        ).filter { it.second.isNotBlank() }
        if (facts.isNotEmpty()) {
            HorizontalDivider(color = claude.line.copy(alpha = .3f))
            // Two columns; a last one alone keeps its half.
            facts.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    pair.forEach { (label, value) ->
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(label, color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                            Text(value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        if (journal.nextTime.isNotBlank()) {
            HorizontalDivider(color = claude.line.copy(alpha = .3f))
            NextTimeLine(journal.nextTime, maxLines = 2)
        }
        ReviewNotesButton(onReview, Modifier.padding(top = 2.dp))
    }
}
