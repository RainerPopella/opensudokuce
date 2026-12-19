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

package io.github.opensudokuce.ui.puzzle

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import opensudoku.shared.generated.resources.Res
import opensudoku.shared.generated.resources.board_thumbnail
import opensudoku.shared.generated.resources.difficulty_rating_item
import opensudoku.shared.generated.resources.last_played
import opensudoku.shared.generated.resources.mistakes_and_hints_item
import opensudoku.shared.generated.resources.ok
import opensudoku.shared.generated.resources.playing_time
import opensudoku.shared.generated.resources.puzzle_note_item
import opensudoku.shared.generated.resources.puzzle_value_suid
import opensudoku.shared.generated.resources.show_on_the_list
import opensudoku.shared.generated.resources.status
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import io.github.opensudokuce.game.Cell
import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.game.suid.SuidGenerator3F
import io.github.opensudokuce.gui.settings.PuzzleListItem
import io.github.opensudokuce.settings.LocalGameSettingsRepository
import io.github.opensudokuce.ui.board.formatSudokuDigit
import io.github.opensudokuce.ui.board.resolveCellColors
import io.github.opensudokuce.ui.theme.LocalSudokuColors
import io.github.opensudokuce.ui.common.verticalScrollWithIndicator

private val PuzzleListItem.label: StringResource
    get() = when (this) {
        PuzzleListItem.THUMBNAIL -> Res.string.board_thumbnail
        PuzzleListItem.STATUS -> Res.string.status
        PuzzleListItem.PLAYING_TIME -> Res.string.playing_time
        PuzzleListItem.LAST_PLAYED -> Res.string.last_played
        PuzzleListItem.DIFFICULTY -> Res.string.difficulty_rating_item
        PuzzleListItem.MISTAKES_AND_HINTS -> Res.string.mistakes_and_hints_item
        PuzzleListItem.NOTE -> Res.string.puzzle_note_item
        PuzzleListItem.SUID -> Res.string.puzzle_value_suid
    }

/** Lets the user choose which details the puzzle list rows show. Changes apply at once. */
@Composable
internal fun PuzzleListItemsDialog(
    visibleItems: Set<PuzzleListItem>,
    onItemVisibilityChanged: (PuzzleListItem, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.show_on_the_list)) },
        text = {
            Column(modifier = Modifier.verticalScrollWithIndicator()) {
                for (item in PuzzleListItem.entries) {
                    val isVisible = item in visibleItems
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onItemVisibilityChanged(item, !isVisible) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = isVisible, onCheckedChange = null)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(text = stringResource(item.label), fontSize = 15.sp)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.ok))
            }
        }
    )
}

/** Reads the cells without creating [SudokuGame.board], which would stay in memory for every row scrolled past. */
private fun loadCells(game: SudokuGame): Array<Array<Cell>> {
    val clues = game.rawOriginalValues ?: return game.board.cells
    val data = game.rawCellsData?.takeIf { it.isNotEmpty() } ?: clues
    return try {
        SudokuBoard.deserialize(data, false).first.cells
    } catch (_: Exception) {
        SudokuBoard.fromString(clues, false).cells
    }
}

/** A small picture of the board with its clues and entered values. Pencil marks would be too small to read. */
@Composable
internal fun PuzzleThumbnail(game: SudokuGame, modifier: Modifier = Modifier) {
    val colors = LocalSudokuColors.current
    val textMeasurer = rememberTextMeasurer(cacheSize = 40)
    val symbols = LocalGameSettingsRepository.current?.selectedFont.orEmpty()
    val cells = remember(game) { loadCells(game) }

    Canvas(modifier = modifier) {
        val cellSize = size.width / 9f
        for (row in 0..8) {
            for (col in 0..8) {
                val cell = cells[row][col]
                val cellColors = resolveCellColors(
                    colors = colors,
                    isEvenBox = colors.isEvenBoxShaded && (row / 3 + col / 3) % 2 == 1,
                    isGiven = !cell.isEditable
                )
                val topLeft = Offset(col * cellSize, row * cellSize)
                drawRect(color = cellColors.background, topLeft = topLeft, size = Size(cellSize, cellSize))
                if (cell.value != 0) {
                    val digit = textMeasurer.measure(
                        text = formatSudokuDigit(cell.value, symbols),
                        style = TextStyle(fontSize = (cellSize * 0.8f).toSp(), color = cellColors.valueText)
                    )
                    drawText(
                        textLayoutResult = digit,
                        topLeft = topLeft + Offset((cellSize - digit.size.width) / 2f, (cellSize - digit.size.height) / 2f)
                    )
                }
            }
        }
        for (i in 0..9) {
            val isBoxBorder = i % 3 == 0
            val color = if (isBoxBorder) colors.sectorLine else colors.gridLine
            val lineWidth = if (isBoxBorder) 1.dp.toPx() else 0.5.dp.toPx()
            val position = i * cellSize
            drawLine(color, Offset(position, 0f), Offset(position, size.height), lineWidth)
            drawLine(color, Offset(0f, position), Offset(size.width, position), lineWidth)
        }
    }
}

/** Shows the puzzle's SUID. One that is not stored yet is calculated in the background, once the row stays on screen. */
@Composable
internal fun PuzzleSuidText(game: SudokuGame, onSuidCalculated: (String) -> Unit) {
    val colors = LocalSudokuColors.current
    val suid by produceState(initialValue = game.suid.orEmpty(), game) {
        val clues = game.rawOriginalValues
        if (value.isNotEmpty() || clues.isNullOrEmpty()) return@produceState
        delay(300L)
        // A board of its own: the one in the game is used by the screen at the same time.
        value = withContext(Dispatchers.Default) {
            SuidGenerator3F().encode(SudokuBoard.fromString(clues, false))
        }
        if (value.isNotEmpty()) {
            game.suid = value
            onSuidCalculated(value)
        }
    }
    if (suid.isEmpty()) return
    Spacer(modifier = Modifier.height(2.dp))
    Text(
        text = "SUID: $suid",
        fontSize = 11.sp,
        color = colors.keypadButtonContent.copy(alpha = 0.6f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}
