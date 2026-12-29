/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2026 by Open Sudoku authors.
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package io.github.opensudokuce.ui.common

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.opensudokuce.ui.theme.LocalSudokuColors
import io.github.opensudokuce.ui.tv.remoteReadable
import io.github.opensudokuce.ui.tv.remoteScroll
import kotlin.math.abs

/**
 * Draws a thin scroll bar while the content is taller than the space it has, so it is clear that there is more to scroll.
 * Put it before `verticalScroll` with the same [state]. The bar is just outside the right edge, or [isInside] it for content
 * that reaches the edge of the window.
 */
fun Modifier.verticalScrollIndicator(state: ScrollState, color: Color, isInside: Boolean = false): Modifier = drawWithContent {
    drawContent()
    val hidden = state.maxValue
    if (hidden <= 0 || hidden == Int.MAX_VALUE) return@drawWithContent
    val viewport = size.height
    val thumbHeight = (viewport * viewport / (viewport + hidden)).coerceAtLeast(24.dp.toPx())
    val thumbTop = (viewport - thumbHeight) * state.value / hidden
    drawScrollBar(color, thumbTop, thumbHeight, isInside)
}

/** The same scroll bar for a lazy list; its length follows the share of items in view. */
fun Modifier.verticalScrollIndicator(state: LazyListState, color: Color, isInside: Boolean = false): Modifier = drawWithContent {
    drawContent()
    val (thumbTop, thumbHeight) = state.scrollThumb(size.height, 24.dp.toPx()) ?: return@drawWithContent
    drawScrollBar(color, thumbTop, thumbHeight, isInside)
}

/**
 * The scroll bar of a long lazy list, inside its right edge: it can be dragged to move quickly through the list. While held it is wider
 * and has the [activeColor]. A tap on it still reaches the row below it, and so does a swipe that starts beside it.
 */
@Composable
fun Modifier.draggableScrollIndicator(state: LazyListState, color: Color, activeColor: Color): Modifier {
    // The bar follows the finger, not the rows, because these can have different heights.
    var draggedTop by remember(state) { mutableStateOf<Float?>(null) }
    return pointerInput(state) {
        val minHeight = DRAGGABLE_THUMB_HEIGHT.toPx()
        awaitEachGesture {
            // The initial pass comes before the rows and the list get the event.
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val (top, height) = state.scrollThumb(size.height.toFloat(), minHeight) ?: return@awaitEachGesture
            val isOnBar = down.position.x >= size.width - DRAGGABLE_THUMB_TOUCH_WIDTH.toPx() && down.position.y in top..top + height
            if (!isOnBar) return@awaitEachGesture
            try {
                while (true) {
                    val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                    val moved = change.position - down.position
                    if (draggedTop == null && abs(moved.x) > viewConfiguration.touchSlop && abs(moved.x) > abs(moved.y)) break
                    if (draggedTop != null || abs(moved.y) >= viewConfiguration.touchSlop) {
                        val newTop = (top + moved.y).coerceIn(0f, size.height - height)
                        // The released finger is consumed too, so that it does not click a row.
                        change.consume()
                        if (newTop != draggedTop) {
                            draggedTop = newTop
                            state.jumpTo(newTop / (size.height - height))
                        }
                    }
                    if (!change.pressed) break
                }
            } finally {
                draggedTop = null
            }
        }
    }.drawWithContent {
        drawContent()
        val (top, height) = state.scrollThumb(size.height, DRAGGABLE_THUMB_HEIGHT.toPx()) ?: return@drawWithContent
        val held = draggedTop
        if (held == null) drawScrollBar(color, top, height, isInside = true) else drawScrollBar(activeColor, held, height, isInside = true, width = 6.dp)
    }
}

private val DRAGGABLE_THUMB_HEIGHT = 48.dp
private val DRAGGABLE_THUMB_TOUCH_WIDTH = 24.dp

/** Shows the rows at [progress], from 0 at the start of the list to 1 at its end. */
private fun LazyListState.jumpTo(progress: Float) {
    val visible = layoutInfo.visibleItemsInfo
    if (visible.isEmpty()) return
    val total = layoutInfo.totalItemsCount
    if (progress >= 1f) return requestScrollToItem(total - 1)
    val (start, end) = itemsInView() ?: return
    val target = progress * (total - (end - start))
    val index = target.toInt().coerceIn(0, total - 1)
    requestScrollToItem(index, ((target - index) * visible.sumOf { it.size } / visible.size).toInt())
}

/** Top and height of the bar, or null when the whole list is in view. */
private fun LazyListState.scrollThumb(viewport: Float, minHeight: Float): Pair<Float, Float>? {
    if (!canScrollForward && !canScrollBackward) return null
    val (start, end) = itemsInView() ?: return null
    return resolveScrollThumb(start, end, layoutInfo.totalItemsCount, viewport, minHeight)
}

/** Start and end of the view, counted in items. Items partly in view count in part, so the bar moves smoothly also when they have different heights. */
private fun LazyListState.itemsInView(): Pair<Float, Float>? {
    val info = layoutInfo
    val first = info.visibleItemsInfo.firstOrNull() ?: return null
    val last = info.visibleItemsInfo.last()
    return first.index + shareAbove(info.viewportStartOffset, first.offset, first.size) to
        last.index + shareAbove(info.viewportEndOffset, last.offset, last.size)
}

/** The part of an item that lies above [edge]. */
private fun shareAbove(edge: Int, itemOffset: Int, itemSize: Int): Float =
    if (itemSize <= 0) 0f else ((edge - itemOffset).toFloat() / itemSize).coerceIn(0f, 1f)

/** Top and height of the bar when the items from [start] to [end] (with fractions) out of [total] are in view. */
internal fun resolveScrollThumb(start: Float, end: Float, total: Int, viewport: Float, minHeight: Float): Pair<Float, Float> {
    val visible = (end - start).coerceIn(0f, total.toFloat())
    val height = (viewport * visible / total).coerceAtLeast(minHeight).coerceAtMost(viewport)
    val hidden = total - visible
    val progress = if (hidden > 0f) (start / hidden).coerceIn(0f, 1f) else 0f
    return (viewport - height) * progress to height
}

private fun DrawScope.drawScrollBar(color: Color, top: Float, height: Float, isInside: Boolean, width: Dp = 3.dp) {
    val barWidth = width.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(if (isInside) size.width - barWidth - 3.dp.toPx() else size.width + 6.dp.toPx(), top),
        size = Size(barWidth, height),
        cornerRadius = CornerRadius(barWidth / 2)
    )
}

/** Fades the edges of a horizontally scrolled row into [background] where more of it is hidden. Put it before `horizontalScroll`. */
fun Modifier.horizontalScrollFade(state: ScrollState, background: Color): Modifier = drawWithContent {
    drawContent()
    if (state.maxValue <= 0 || state.maxValue == Int.MAX_VALUE) return@drawWithContent
    val isRtl = layoutDirection == LayoutDirection.Rtl
    val width = 32.dp.toPx()
    val clear = background.copy(alpha = 0f)
    if (if (isRtl) state.canScrollForward else state.canScrollBackward) {
        drawRect(Brush.horizontalGradient(listOf(background, clear), startX = 0f, endX = width), size = Size(width, size.height))
    }
    if (if (isRtl) state.canScrollBackward else state.canScrollForward) {
        val left = size.width - width
        drawRect(
            Brush.horizontalGradient(listOf(clear, background), startX = left, endX = size.width),
            topLeft = Offset(left, 0f),
            size = Size(width, size.height)
        )
    }
}

/** Vertical scrolling with the scroll bar, for dialog content that may not fit. [isTextOnly] when there is no button or field in it. */
@Composable
fun Modifier.verticalScrollWithIndicator(state: ScrollState = rememberScrollState(), isTextOnly: Boolean = false): Modifier =
    verticalScrollIndicator(state, LocalSudokuColors.current.uiTextSecondary)
        .remoteScroll(state)
        .then(if (isTextOnly) Modifier.remoteReadable() else Modifier)
        .verticalScroll(state)
