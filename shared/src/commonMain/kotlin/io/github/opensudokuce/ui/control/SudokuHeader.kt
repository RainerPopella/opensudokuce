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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.stringResource
import opensudoku.shared.generated.resources.Res
import opensudoku.shared.generated.resources.solver_used
import opensudoku.shared.generated.resources.mistakes_counter
import opensudoku.shared.generated.resources.hints_counter
import opensudoku.shared.generated.resources.paused_status
import opensudoku.shared.generated.resources.redo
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

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f, fill = false)
                .padding(end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (onNavigateBack != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onNavigateBack() }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "←",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.keypadButtonContent
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Text(
                    text = displayTitle,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.uiText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (showMistakes) {
                    val count = mistakesCount ?: 0
                    val hints = hintsCount ?: 0
                    // on narrow screens and in longer languages the second counter goes to its own line
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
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
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (isSolverUsed) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.keypadButtonBackground)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "⚡ " + stringResource(Res.string.solver_used),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.keypadButtonContent
                    )
                }
            } else if (showTime) {
                Box(
                    modifier = Modifier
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

                    Text(
                        text = if (isPaused) "⏸ " + stringResource(Res.string.paused_status) else "⏱ $timeText",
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
                    Text(
                        text = if (isPaused) "▶" else "⏸",
                        fontSize = 13.sp,
                        color = colors.keypadButtonContent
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
                    Text(
                        text = "⚙️",
                        fontSize = 16.sp
                    )
                }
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
