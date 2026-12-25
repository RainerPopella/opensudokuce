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

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensudokuce.ui.control.SudokuIcons
import io.github.opensudokuce.ui.theme.LocalSudokuColors
import opensudoku.shared.generated.resources.Res
import opensudoku.shared.generated.resources.navigate_back
import opensudoku.shared.generated.resources.settings
import org.jetbrains.compose.resources.stringResource
import kotlin.math.ceil

private const val MAX_TITLE_LINES = 2

/** How small the title may get, as a part of its size with the font of the system. It is never smaller than with the ordinary font. */
private const val MIN_TITLE_SCALE = 0.7f
private const val TITLE_SCALE_STEP = 0.05f

@Composable
fun OpenSudokuTopBar(
    title: String,
    modifier: Modifier = Modifier,
    onNavigateBack: (() -> Unit)? = null,
    onSettingsClicked: (() -> Unit)? = null,
    actions: @Composable (() -> Unit)? = null
) {
    val colors = LocalSudokuColors.current

    TopBarLayout(
        title = title,
        titleStyle = LocalTextStyle.current.merge(fontSize = 20.sp, fontWeight = FontWeight.Bold, color = colors.uiText, lineHeight = 22.sp),
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .heightIn(min = 56.dp)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        backButton = onNavigateBack?.let {
            {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onNavigateBack() }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EmojiSizedIcon(SudokuIcons.Back, stringResource(Res.string.navigate_back), colors.keypadButtonContent, 20.sp)
                }
            }
        }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (onSettingsClicked != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSettingsClicked() }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EmojiSizedIcon(SudokuIcons.Settings, stringResource(Res.string.settings), colors.keypadButtonContent, 18.sp)
                }
            }

            actions?.invoke()
        }
    }
}

/**
 * The title between the back button and the actions, which always have the space they need. With a large system font the title gets
 * smaller when a word would be broken or cut off there, and if that is not enough, it moves to its own line below the buttons.
 */
@Composable
private fun TopBarLayout(
    title: String,
    titleStyle: TextStyle,
    modifier: Modifier = Modifier,
    backButton: @Composable (() -> Unit)?,
    actions: @Composable () -> Unit
) {
    val textMeasurer = rememberTextMeasurer()
    SubcomposeLayout(modifier) { constraints ->
        val width = constraints.maxWidth
        val gap = 8.dp.roundToPx()
        val back = backButton?.let { subcompose("back", it).single().measure(Constraints()) }
        val titleStart = if (back != null) back.width + gap else 0
        val buttons = subcompose("actions", actions).single().measure(Constraints(maxWidth = (width - titleStart).coerceAtLeast(0)))
        val spaceBetween = (width - titleStart - gap - buttons.width).coerceAtLeast(0)
        val lineInset = 10.dp.roundToPx()
        val spaceBelow = (width - 2 * lineInset).coerceAtLeast(0)

        val scaleBetween = if (fontScale <= 1f || title.isBlank()) 1f else textMeasurer.fittingScale(title, titleStyle, spaceBetween, this)
        val isBelow = scaleBetween == null
        val scale = scaleBetween ?: textMeasurer.fittingScale(title, titleStyle, spaceBelow, this) ?: smallestTitleScale(fontScale)
        val text = subcompose("title") {
            Text(text = title, style = titleStyle.scaled(scale), maxLines = MAX_TITLE_LINES, overflow = TextOverflow.Ellipsis)
        }.single().measure(Constraints(maxWidth = if (isBelow) spaceBelow else spaceBetween))

        val firstLine = maxOf(back?.height ?: 0, buttons.height, if (isBelow) 0 else text.height)
        val contentHeight = firstLine + if (isBelow) text.height else 0
        val height = maxOf(contentHeight, constraints.minHeight)
        layout(width, height) {
            val top = (height - contentHeight) / 2
            fun centered(itemHeight: Int) = top + (firstLine - itemHeight) / 2
            back?.placeRelative(0, centered(back.height))
            if (isBelow) text.placeRelative(lineInset, top + firstLine) else text.placeRelative(titleStart, centered(text.height))
            buttons.placeRelative(width - buttons.width, centered(buttons.height))
        }
    }
}

private fun TextStyle.scaled(scale: Float) = if (scale == 1f) this else copy(fontSize = fontSize * scale, lineHeight = lineHeight * scale)

private fun smallestTitleScale(fontScale: Float) = maxOf(MIN_TITLE_SCALE, 1f / fontScale)

/** The largest scale with which [title] fits in [width] without broken words, or null if there is none. */
private fun TextMeasurer.fittingScale(title: String, style: TextStyle, width: Int, density: Density): Float? {
    val smallest = smallestTitleScale(density.fontScale)
    return generateSequence(1f) { it - TITLE_SCALE_STEP }.takeWhile { it >= smallest }.firstOrNull { scale ->
        val layout = measure(title, style.scaled(scale), constraints = Constraints(maxWidth = width), density = density)
        layout.lineCount <= MAX_TITLE_LINES && ceil(layout.multiParagraph.minIntrinsicWidth) <= width
    }
}
