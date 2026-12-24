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

package io.github.opensudokuce.ui.control

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.offset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensudokuce.ui.common.IconLabel
import opensudoku.shared.generated.resources.navigate_back
import opensudoku.shared.generated.resources.pause
import opensudoku.shared.generated.resources.resume
import org.jetbrains.compose.resources.stringResource
import io.github.opensudokuce.ui.common.EmojiSizedIcon
import opensudoku.shared.generated.resources.Res
import opensudoku.shared.generated.resources.solver_used
import opensudoku.shared.generated.resources.mistakes_counter
import opensudoku.shared.generated.resources.hints_counter
import opensudoku.shared.generated.resources.paused_status
import opensudoku.shared.generated.resources.redo
import opensudoku.shared.generated.resources.settings
import opensudoku.shared.generated.resources.undo
import opensudoku.shared.generated.resources.sudoku_title
import io.github.opensudokuce.ui.theme.LocalSudokuColors

@Composable
fun SudokuHeader(
    title: String? = null,
    elapsedSeconds: Long = 0L,
    mistakesCount: Int? = null,
    hintsCount: Int? = null,
    isPaused: Boolean = false,
    isSolverUsed: Boolean = false,
    showTime: Boolean = true,
    showMistakes: Boolean = true,
    canUndo: Boolean = false,
    onUndoClicked: (() -> Unit)? = null,
    canRedo: Boolean = false,
    onRedoClicked: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    onNavigateBack: (() -> Unit)? = null,
    onSettingsClicked: (() -> Unit)? = null,
    actions: @Composable (() -> Unit)? = null,
    onPauseToggleClicked: () -> Unit = {}
) {
    val colors = LocalSudokuColors.current
    val displayTitle = title ?: stringResource(Res.string.sudoku_title)

    HeaderLayout(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp)
    ) {
        if (onNavigateBack != null) {
            Box(
                modifier = Modifier
                    .layoutId(HeaderPart.BACK)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onNavigateBack() }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                EmojiSizedIcon(SudokuIcons.Back, stringResource(Res.string.navigate_back), colors.keypadButtonContent, 18.sp)
            }
        }

        Text(
            text = displayTitle,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = colors.uiText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.layoutId(HeaderPart.TITLE)
        )
        if (showMistakes) {
            val count = mistakesCount ?: 0
            val hints = hintsCount ?: 0
            Row(
                modifier = Modifier.layoutId(HeaderPart.MISTAKES),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(Res.string.mistakes_counter, count),
                    fontSize = 11.sp,
                    color = if (count > 0) colors.textInvalid else colors.uiTextSecondary,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
                Text(
                    text = "•",
                    fontSize = 11.sp,
                    color = colors.uiTextSecondary.copy(alpha = 0.7f)
                )
            }
            Text(
                text = stringResource(Res.string.hints_counter, hints),
                fontSize = 11.sp,
                color = colors.uiTextSecondary,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                modifier = Modifier.layoutId(HeaderPart.HINTS)
            )
        }

        Row(
            modifier = Modifier.layoutId(HeaderPart.CONTROLS),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // a long text in the first control must not push the buttons after it off the screen
            if (isSolverUsed) {
                Box(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.keypadButtonBackground)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    IconLabel(
                        icon = SudokuIcons.Bolt,
                        text = stringResource(Res.string.solver_used),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.keypadButtonContent
                    )
                }
            } else if (showTime) {
                Box(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.keypadButtonBackground)
                        .clickable { onPauseToggleClicked() }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val minutes = elapsedSeconds / 60
                    val seconds = elapsedSeconds % 60
                    val timeText = if (minutes >= 60) {
                        val hours = minutes / 60
                        val remMinutes = minutes % 60
                        "${hours}:${remMinutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
                    } else {
                        "${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
                    }

                    IconLabel(
                        icon = if (isPaused) SudokuIcons.Pause else SudokuIcons.Timer,
                        text = if (isPaused) stringResource(Res.string.paused_status) else timeText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.keypadButtonContent
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.keypadButtonBackground)
                        .clickable { onPauseToggleClicked() }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EmojiSizedIcon(
                        icon = if (isPaused) SudokuIcons.Play else SudokuIcons.Pause,
                        contentDescription = stringResource(if (isPaused) Res.string.resume else Res.string.pause),
                        tint = colors.keypadButtonContent,
                        fontSize = 13.sp
                    )
                }
            }

            if (onUndoClicked != null) {
                HistoryButton(SudokuIcons.Undo, stringResource(Res.string.undo), canUndo, onUndoClicked)
            }
            if (onRedoClicked != null) {
                HistoryButton(SudokuIcons.Redo, stringResource(Res.string.redo), canRedo, onRedoClicked)
            }

            actions?.invoke()

            if (actions == null && onSettingsClicked != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSettingsClicked() }
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EmojiSizedIcon(SudokuIcons.Settings, stringResource(Res.string.settings), colors.keypadButtonContent, 16.sp)
                }
            }
        }
    }
}

private enum class HeaderPart { BACK, TITLE, MISTAKES, HINTS, CONTROLS }

/**
 * The title and the counters at the start, the controls at the end. The title gets only the space that the controls leave.
 * The counters are below the title, in one line or in two. When one of them is wider than the space beside the controls, both go below
 * the controls, where they can use the whole width.
 */
@Composable
private fun HeaderLayout(modifier: Modifier, content: @Composable () -> Unit) {
    Layout(content, modifier) { measurables, constraints ->
        fun part(part: HeaderPart) = measurables.find { it.layoutId == part }
        val gap = 6.dp.roundToPx()
        val whole = constraints.copy(minWidth = 0, minHeight = 0)

        val back = part(HeaderPart.BACK)?.measure(whole)
        val start = if (back == null) 0 else back.width + gap
        val afterBack = whole.offset(horizontal = -start)
        val controls = part(HeaderPart.CONTROLS)!!.measure(afterBack)
        val besideControls = afterBack.offset(horizontal = -controls.width - 12.dp.roundToPx())
        val title = part(HeaderPart.TITLE)!!.measure(besideControls)

        val counters = listOfNotNull(part(HeaderPart.MISTAKES), part(HeaderPart.HINTS))
        val areBeside = counters.all { it.maxIntrinsicWidth(Constraints.Infinity) <= besideControls.maxWidth }
        val counterSpace = if (areBeside) besideControls else afterBack
        val counterLines = counters.map { it.measure(counterSpace) }
        val inOneLine = counterLines.sumOf { it.width } + gap <= counterSpace.maxWidth
        val countersHeight = if (inOneLine) counterLines.maxOfOrNull { it.height } ?: 0 else counterLines.sumOf { it.height }

        val titleHeight = title.height + if (areBeside) countersHeight else 0
        val rowHeight = maxOf(titleHeight, controls.height, back?.height ?: 0)
        val titleTop = (rowHeight - titleHeight) / 2
        val width = if (constraints.hasBoundedWidth) constraints.maxWidth else start + title.width + controls.width
        layout(width, constraints.constrainHeight(rowHeight + if (areBeside) 0 else countersHeight)) {
            back?.placeRelative(0, (rowHeight - back.height) / 2)
            title.placeRelative(start, titleTop)
            controls.placeRelative(width - controls.width, (rowHeight - controls.height) / 2)
            var x = start
            var y = if (areBeside) titleTop + title.height else rowHeight
            for (counter in counterLines) {
                counter.placeRelative(x, y)
                if (inOneLine) x += counter.width + gap else y += counter.height
            }
        }
    }
}

@Composable
private fun HistoryButton(icon: ImageVector, description: String, isEnabled: Boolean, onClick: () -> Unit) {
    val colors = LocalSudokuColors.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (isEnabled) colors.keypadButtonBackground else colors.keypadButtonBackground.copy(alpha = 0.4f))
            .clickable(enabled = isEnabled) { onClick() }
            .padding(horizontal = 8.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (isEnabled) colors.keypadButtonContent else colors.keypadButtonContent.copy(alpha = 0.3f),
            modifier = Modifier.size(18.dp)
        )
    }
}
