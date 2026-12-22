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

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * How the UI adapts to the window. All sizes in the app are multiplied by [scale], so [width] is already divided by it.
 * Windows that are not large (phones) have the scale 1. [isNearlySquare] windows have little space below or beside the board.
 */
internal data class WindowSizing(
    val width: Dp = 0.dp,
    val isLarge: Boolean = false,
    val scale: Float = 1f,
    val isNearlySquare: Boolean = false
)

/** Shorter side from which a window counts as large, and the one at which [MAX_SCALE] is reached. */
private val LARGE_WINDOW_SIDE = 600.dp
private val FULL_SCALE_SIDE = 1000.dp
private const val MAX_SCALE = 1.25f

/** Longest side of a nearly square window, as a part of the shorter one. A 4:3 tablet is above it. */
private const val MAX_SQUARE_RATIO = 1.25f

/** Widest column of cards and text that is still comfortable to read. */
internal val READABLE_WIDTH = 600.dp

private val SCREEN_PADDING = 16.dp

internal fun resolveWindowSizing(windowWidth: Dp, windowHeight: Dp): WindowSizing {
    val shorterSide = minOf(windowWidth, windowHeight)
    val progress = ((shorterSide - LARGE_WINDOW_SIDE) / (FULL_SCALE_SIDE - LARGE_WINDOW_SIDE)).coerceIn(0f, 1f)
    val scale = 1f + (MAX_SCALE - 1f) * progress
    return WindowSizing(
        width = windowWidth / scale,
        isLarge = shorterSide >= LARGE_WINDOW_SIDE,
        scale = scale,
        isNearlySquare = maxOf(windowWidth, windowHeight) <= shorterSide * MAX_SQUARE_RATIO
    )
}

/** Space on each side of a scrolled list, which keeps its items in a centered column in large windows. */
internal fun WindowSizing.listSidePadding(): Dp =
    if (isLarge) maxOf(SCREEN_PADDING, (width - READABLE_WIDTH) / 2f) else SCREEN_PADDING

internal val LocalWindowSizing = compositionLocalOf { WindowSizing() }

/** Density with the scale of the window applied. Null outside [ProvideWindowSizing]. */
private val LocalScaledDensity = compositionLocalOf<Density?> { null }

/** Measures the window and enlarges everything in [content] accordingly. */
@Composable
internal fun ProvideWindowSizing(content: @Composable () -> Unit) {
    val density = LocalDensity.current
    val size = LocalWindowInfo.current.containerSize
    val sizing = remember(size, density) { with(density) { resolveWindowSizing(size.width.toDp(), size.height.toDp()) } }
    val scaledDensity = remember(sizing.scale, density) {
        if (sizing.scale == 1f) density else Density(density.density * sizing.scale, density.fontScale)
    }
    CompositionLocalProvider(
        LocalWindowSizing provides sizing,
        LocalScaledDensity provides scaledDensity,
        LocalDensity provides scaledDensity,
        content = content
    )
}

/**
 * Applies the scale of the window to the content of a dialog or menu. It has a window of its own, which on some platforms starts with the
 * original density and on others with the enlarged one.
 */
@Composable
internal fun ScaledContent(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalDensity provides (LocalScaledDensity.current ?: LocalDensity.current), content = content)
}

/** Padding of a scrolled list of cards. */
@Composable
internal fun listContentPadding(): PaddingValues =
    PaddingValues(horizontal = LocalWindowSizing.current.listSidePadding(), vertical = SCREEN_PADDING)
