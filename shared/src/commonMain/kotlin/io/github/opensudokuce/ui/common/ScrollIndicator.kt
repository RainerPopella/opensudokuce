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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.opensudokuce.ui.theme.LocalSudokuColors
import io.github.opensudokuce.ui.tv.remoteReadable
import io.github.opensudokuce.ui.tv.remoteScroll

/**
 * Draws a thin scroll bar just outside the right edge while the content is taller than the space it has,
 * so it is clear that there is more to scroll. Put it before `verticalScroll` with the same [state].
 */
fun Modifier.verticalScrollIndicator(state: ScrollState, color: Color): Modifier = drawWithContent {
    drawContent()
    val hidden = state.maxValue
    if (hidden <= 0 || hidden == Int.MAX_VALUE) return@drawWithContent
    val viewport = size.height
    val thumbHeight = (viewport * viewport / (viewport + hidden)).coerceAtLeast(24.dp.toPx())
    val thumbTop = (viewport - thumbHeight) * state.value / hidden
    val width = 3.dp.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(size.width + 6.dp.toPx(), thumbTop),
        size = Size(width, thumbHeight),
        cornerRadius = CornerRadius(width / 2)
    )
}

/** The same scroll bar for a lazy list; its length follows the share of items in view. */
fun Modifier.verticalScrollIndicator(state: LazyListState, color: Color): Modifier = drawWithContent {
    drawContent()
    if (!state.canScrollForward && !state.canScrollBackward) return@drawWithContent
    val info = state.layoutInfo
    val total = info.totalItemsCount
    val visible = info.visibleItemsInfo.size
    if (total == 0 || visible == 0) return@drawWithContent
    val viewport = size.height
    val thumbHeight = (viewport * visible / total).coerceAtLeast(24.dp.toPx())
    val progress = if (state.canScrollForward) state.firstVisibleItemIndex.toFloat() / (total - visible).coerceAtLeast(1) else 1f
    val thumbTop = (viewport - thumbHeight) * progress.coerceIn(0f, 1f)
    val width = 3.dp.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(size.width + 6.dp.toPx(), thumbTop),
        size = Size(width, thumbHeight),
        cornerRadius = CornerRadius(width / 2)
    )
}

/** Vertical scrolling with the scroll bar, for dialog content that may not fit. [isTextOnly] when there is no button or field in it. */
@Composable
fun Modifier.verticalScrollWithIndicator(state: ScrollState = rememberScrollState(), isTextOnly: Boolean = false): Modifier =
    verticalScrollIndicator(state, LocalSudokuColors.current.uiTextSecondary)
        .remoteScroll(state)
        .then(if (isTextOnly) Modifier.remoteReadable() else Modifier)
        .verticalScroll(state)
