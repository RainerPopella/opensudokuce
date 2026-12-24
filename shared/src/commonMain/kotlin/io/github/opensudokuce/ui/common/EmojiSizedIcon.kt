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

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.min

/** Any emoji does: all of them have the same width. */
private const val SAMPLE_EMOJI = "📰"

/** The gap between the emoji and the text of a menu item. */
private const val EMOJI_GAP = "  "

/** The space an emoji takes in [style] and how far from its start the text of a menu item begins. */
private class EmojiMetrics(val size: DpSize, val textStart: Dp)

@Composable
private fun rememberEmojiMetrics(style: TextStyle): EmojiMetrics {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    return remember(measurer, density, style) {
        val measured = measurer.measure("$SAMPLE_EMOJI${EMOJI_GAP}x", style.copy(textDirection = TextDirection.Ltr), softWrap = false)
        with(density) {
            EmojiMetrics(
                size = DpSize(measured.getHorizontalPosition(SAMPLE_EMOJI.length, true).toDp(), measured.size.height.toDp()),
                textStart = measured.getHorizontalPosition(SAMPLE_EMOJI.length + EMOJI_GAP.length, true).toDp()
            )
        }
    }
}

/** A drawn icon that takes as much space as an emoji of the same [fontSize], so it lines up with emoji and grows with the system font. */
@Composable
internal fun EmojiSizedIcon(
    icon: ImageVector,
    contentDescription: String?,
    tint: Color,
    fontSize: TextUnit = TextUnit.Unspecified
) {
    val size = rememberEmojiMetrics(LocalTextStyle.current.merge(fontSize = fontSize)).size
    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(min(size.width, size.height))
        )
    }
}

/** The content of a menu item with a drawn icon. Its text starts where it does in items that begin with an emoji and two spaces. */
@Composable
internal fun MenuItemLabel(icon: ImageVector, text: String) {
    val textStart = rememberEmojiMetrics(LocalTextStyle.current).textStart
    Row {
        Box(Modifier.width(textStart)) { EmojiSizedIcon(icon, contentDescription = null, tint = LocalContentColor.current) }
        Text(text)
    }
}
