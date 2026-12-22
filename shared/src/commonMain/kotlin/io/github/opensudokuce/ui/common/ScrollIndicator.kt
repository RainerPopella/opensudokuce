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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.opensudokuce.ui.theme.LocalSudokuColors
import io.github.opensudokuce.ui.tv.remoteReadable
import io.github.opensudokuce.ui.tv.remoteScroll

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

/**
 * The same scroll bar for a lazy list; its length follows the share of items in view. [totalItems] is the number of items
 * when not all of them are loaded yet.
 */
fun Modifier.verticalScrollIndicator(
    state: LazyListState,
    color: Color,
    isInside: Boolean = false,
    totalItems: Int = 0
): Modifier = drawWithContent {
    drawContent()
    if (!state.canScrollForward && !state.canScrollBackward) return@drawWithContent
    val info = state.layoutInfo
    val first = info.visibleItemsInfo.firstOrNull() ?: return@drawWithContent
    val last = info.visibleItemsInfo.last()
    // Items partly in view count in part, so the bar moves smoothly also when they have different heights.
    val start = first.index + shareAbove(info.viewportStartOffset, first.offset, first.size)
    val end = last.index + shareAbove(info.viewportEndOffset, last.offset, last.size)
    val (thumbTop, thumbHeight) = resolveScrollThumb(
        start = start,
        end = end,
        total = maxOf(totalItems, info.totalItemsCount),
        viewport = size.height,
        minHeight = 24.dp.toPx()
    )
    drawScrollBar(color, thumbTop, thumbHeight, isInside)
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

private fun DrawScope.drawScrollBar(color: Color, top: Float, height: Float, isInside: Boolean) {
    val width = 3.dp.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(if (isInside) size.width - width - 3.dp.toPx() else size.width + 6.dp.toPx(), top),
        size = Size(width, height),
        cornerRadius = CornerRadius(width / 2)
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
