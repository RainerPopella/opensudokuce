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

package io.github.opensudokuce.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensudokuce.ui.common.fittingScale
import io.github.opensudokuce.ui.common.scaled
import io.github.opensudokuce.ui.common.smallestTextScale
import io.github.opensudokuce.ui.theme.LocalSudokuColors
import io.github.opensudokuce.ui.theme.getContrastingContentColor

internal const val OPTION_LABEL_TAG = "option_label"

private val BUTTON_GAP = 8.dp
private val BUTTON_TEXT_INSET = 4.dp

/**
 * How small the labels may get with the ordinary or a smaller font of the system, as a part of their size with the ordinary one.
 * It lets [fittingScale] make three steps, to 85% (about 10 sp).
 */
private const val MIN_LABEL_SCALE = 0.84f

private fun smallestLabelScale(fontScale: Float) = if (fontScale > 1f) smallestTextScale(fontScale) else minOf(1f, MIN_LABEL_SCALE / fontScale)

/** Chinese has no spaces between words, so its texts may continue in the next line after any character. */
private fun isChinese(text: String) = text.any { it in '\u4E00'..'\u9FFF' }

/**
 * Buttons of equal size in a row, of which one is selected. When a word would be broken in them, all labels get smaller, and if that is not
 * enough, the buttons are placed one below another.
 */
@Composable
internal fun <T> OptionButtons(
    options: List<Pair<T, String>>,
    selected: T,
    isOptionEnabled: (T) -> Boolean = { true },
    onSelect: (T) -> Unit
) {
    val labelStyle = LocalTextStyle.current.merge(fontSize = 12.sp, lineHeight = 14.sp, textAlign = TextAlign.Center)
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val labels = options.map { it.second }
        val (isRow, scale) = remember(labels, labelStyle, density, constraints.maxWidth, textMeasurer) {
            val smallest = smallestLabelScale(density.fontScale)
            // Measured in bold, the widest, so that a new selection never changes the layout.
            fun scaleFor(buttonWidth: Float): Float? {
                val textWidth = (buttonWidth - with(density) { BUTTON_TEXT_INSET.toPx() } * 2).toInt()
                val boldStyle = labelStyle.copy(fontWeight = FontWeight.Bold)
                val scales = labels.map {
                    if (density.fontScale <= 1f && isChinese(it)) 1f
                    else textMeasurer.fittingScale(it, boldStyle, textWidth, density, smallest = smallest)
                }
                return if (null in scales) null else scales.filterNotNull().minOrNull() ?: 1f
            }
            val gaps = with(density) { BUTTON_GAP.toPx() } * (labels.size - 1)
            val rowScale = scaleFor((constraints.maxWidth - gaps) / labels.size)
            (rowScale != null) to (rowScale ?: scaleFor(constraints.maxWidth.toFloat()) ?: smallest)
        }

        val button = @Composable { value: T, label: String, modifier: Modifier ->
            val colors = LocalSudokuColors.current
            val isSelected = selected == value
            val isEnabled = isOptionEnabled(value)
            val selectedBackground = colors.activeModeBackground
            Box(
                modifier = modifier
                    .heightIn(min = 52.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .alpha(if (isEnabled) 1f else 0.4f)
                    .background(if (isSelected) selectedBackground else colors.background)
                    .border(1.dp, if (isSelected) selectedBackground else colors.gridLine, RoundedCornerShape(8.dp))
                    .then(if (isEnabled) Modifier.clickable { onSelect(value) } else Modifier)
                    .padding(vertical = 8.dp, horizontal = BUTTON_TEXT_INSET),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    modifier = Modifier.fillMaxWidth().testTag(OPTION_LABEL_TAG),
                    style = labelStyle.scaled(scale),
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) getContrastingContentColor(selectedBackground) else colors.keypadButtonContent
                )
            }
        }

        if (isRow) {
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(BUTTON_GAP)
            ) {
                for ((value, label) in options) button(value, label, Modifier.weight(1f).fillMaxHeight())
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(BUTTON_GAP)) {
                for ((value, label) in options) button(value, label, Modifier.fillMaxWidth())
            }
        }
    }
}
