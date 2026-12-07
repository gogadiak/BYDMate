package com.bydmate.app.ui.home.graphite

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp

/**
 * The track bar's seek (owner, 2026-12-07: «не даёт перемещать ползунок»). A tap jumps there; a drag
 * moves the knob under the finger ([drag] holds the fraction while it lasts) and seeks once on release.
 * The touch area reaches [extra] above and below the thin bar, so a finger in the car finds it; the
 * card's layout keeps the bar's own height.
 */
@Composable
internal fun Modifier.seekGestures(
    durationMs: Long?,
    drag: MutableState<Float?>,
    extra: Dp,
    onSeek: (Long) -> Unit,
): Modifier {
    val dur by rememberUpdatedState(durationMs)
    val seek by rememberUpdatedState(onSeek)
    return this
        .layout { measurable, constraints ->
            val add = extra.roundToPx() * 2
            val maxH = if (constraints.hasBoundedHeight) constraints.maxHeight + add else Constraints.Infinity
            val placeable = measurable.measure(constraints.copy(minHeight = constraints.minHeight + add, maxHeight = maxH))
            val ownHeight = (placeable.height - add).coerceAtLeast(0)
            layout(placeable.width, ownHeight) { placeable.place(0, -add / 2) }
        }
        .pointerInput(Unit) {
            detectTapGestures { pos ->
                val d = dur ?: return@detectTapGestures
                if (d > 0 && size.width > 0) seek(seekTarget(pos.x / size.width, d))
            }
        }
        .pointerInput(Unit) {
            detectHorizontalDragGestures(
                onDragStart = { pos -> if ((dur ?: 0L) > 0 && size.width > 0) drag.value = (pos.x / size.width).coerceIn(0f, 1f) },
                onDragEnd = {
                    val f = drag.value
                    val d = dur
                    drag.value = null
                    if (f != null && d != null && d > 0) seek(seekTarget(f, d))
                },
                onDragCancel = { drag.value = null },
            ) { change, _ ->
                if (drag.value != null && size.width > 0) {
                    change.consume()
                    drag.value = (change.position.x / size.width).coerceIn(0f, 1f)
                }
            }
        }
}

/** The position at [fraction] of a [durationMs] track, never past its last second (a seek there would end it). */
internal fun seekTarget(fraction: Float, durationMs: Long): Long {
    val f = fraction.coerceIn(0f, 1f)
    return (f * durationMs).toLong().coerceIn(0L, (durationMs - END_GUARD_MS).coerceAtLeast(0L))
}

private const val END_GUARD_MS = 1_000L
