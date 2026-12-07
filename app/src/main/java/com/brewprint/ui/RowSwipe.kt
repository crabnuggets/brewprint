package com.brewprint.ui

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import kotlin.math.abs

/** How far a row must be swiped, as a share of its width, for letting go to delete it, in History and the Library alike. */
internal const val DELETE_REACH = .65f

/** The scroll of the [Page] a row sits on, so a touch that stops the page coasting doesn't also swipe the row. */
internal val LocalPageScroll = staticCompositionLocalOf<ScrollableState?> { null }

/**
 * A row's sideways swipe. A drag becomes a swipe only when it starts at least twice as far across as up or down; a steeper one is
 * left to the page's scroll. A touch landing while [pageScroll] still moves only stops the page. Only where the finger lifts counts,
 * not how fast it moved: [onEnd] runs on lifting it, [onCancel] when the system takes the gesture. Put it on a container that stays still,
 * not on the part that slides, or each move is measured against a row that has already moved.
 * The callbacks are kept for as long as [pageScroll] is, so they should read changing values through `rememberUpdatedState`.
 */
internal fun Modifier.rowSwipe(pageScroll: ScrollableState?, onStart: () -> Unit, onDrag: (Float) -> Unit, onEnd: () -> Unit, onCancel: () -> Unit): Modifier =
    pointerInput(pageScroll) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (pageScroll?.isScrollInProgress == true) return@awaitEachGesture
            var travel = Offset.Zero
            while (true) {
                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: return@awaitEachGesture
                if (!change.pressed || change.isConsumed) return@awaitEachGesture
                travel += change.positionChange()
                if (travel.getDistance() > viewConfiguration.touchSlop) {
                    if (abs(travel.x) < abs(travel.y) * 2) return@awaitEachGesture
                    change.consume()
                    break
                }
            }
            // The row starts where the finger already is, so the travel that made this a swipe isn't lost.
            onStart()
            onDrag(travel.x)
            if (horizontalDrag(down.id) { onDrag(it.positionChange().x); it.consume() }) onEnd() else onCancel()
        }
    }
