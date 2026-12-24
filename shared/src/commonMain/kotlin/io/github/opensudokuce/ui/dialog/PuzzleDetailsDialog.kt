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

package io.github.opensudokuce.ui.dialog

import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import io.github.opensudokuce.ui.common.EmojiSizedIcon
import io.github.opensudokuce.ui.common.IconLabel
import io.github.opensudokuce.ui.common.puzzleTitle
import io.github.opensudokuce.ui.control.SudokuIcons
import opensudoku.shared.generated.resources.edit_title
import opensudoku.shared.generated.resources.sort_puzzle_number
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import io.github.opensudokuce.ui.common.verticalScrollIndicator
import io.github.opensudokuce.ui.common.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.game.formatDateTime
import io.github.opensudokuce.game.nextstep.StrategyLevelIds
import io.github.opensudokuce.game.suid.SuidGenerator3F
import io.github.opensudokuce.ui.theme.LocalSudokuColors
import io.github.opensudokuce.ui.common.rememberLocalizedSolverStringResolver
import opensudoku.shared.generated.resources.Res
import org.jetbrains.compose.resources.stringResource
import opensudoku.shared.generated.resources.cells_completed
import opensudoku.shared.generated.resources.checkpoint
import opensudoku.shared.generated.resources.date_created
import opensudoku.shared.generated.resources.difficulty_rating
import opensudoku.shared.generated.resources.folder
import opensudoku.shared.generated.resources.givens_clues
import opensudoku.shared.generated.resources.hints_used
import opensudoku.shared.generated.resources.last_played
import opensudoku.shared.generated.resources.mistakes
import opensudoku.shared.generated.resources.note
import opensudoku.shared.generated.resources.ok
import opensudoku.shared.generated.resources.playing_time
import opensudoku.shared.generated.resources.status
import opensudoku.shared.generated.resources.puzzle_not_started
import opensudoku.shared.generated.resources.puzzle_solved_status_solver
import opensudoku.shared.generated.resources.puzzle_solved_status
import opensudoku.shared.generated.resources.puzzle_in_progress_solver
import opensudoku.shared.generated.resources.puzzle_paused_status
import opensudoku.shared.generated.resources.puzzle_in_progress_status
import opensudoku.shared.generated.resources.unfiled
import opensudoku.shared.generated.resources.not_available
import opensudoku.shared.generated.resources.never
import opensudoku.shared.generated.resources.solver_used
import opensudoku.shared.generated.resources.active_status
import opensudoku.shared.generated.resources.rating_level_value
import opensudoku.shared.generated.resources.rating_updates_when_opened
import opensudoku.shared.generated.resources.copied
import opensudoku.shared.generated.resources.add_note
import opensudoku.shared.generated.resources.edit
import opensudoku.shared.generated.resources.completed_progress_value
import io.github.opensudokuce.game.nextstep.StrategyIds
import io.github.opensudokuce.game.definition.PuzzleAttribution
import io.github.opensudokuce.ui.tv.remoteScroll
import opensudoku.shared.generated.resources.puzzle_authors
import opensudoku.shared.generated.resources.puzzle_source
import opensudoku.shared.generated.resources.puzzle_licence
import opensudoku.shared.generated.resources.difficulty_rating_details

@Composable
fun PuzzleDetailsDialog(
    game: SudokuGame,
    folderName: String = "",
    elapsedSeconds: Long = game.playingDuration / 1000L,
    isActivelyPlaying: Boolean = false,
    isPaused: Boolean = false,
    hasCheckpoint: Boolean = false,
    onDismiss: () -> Unit,
    onEditTitle: (() -> Unit)? = null,
    onEditNote: (() -> Unit)? = null,
    onRate: (() -> Unit)? = null
) {
    val colors = LocalSudokuColors.current
    val clipboardManager = LocalClipboardManager.current

    val totalSeconds = elapsedSeconds
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    val formattedTime = "${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
    // Only a puzzle that can be played has a 9×9 board to count on.
    val givens = if (game.isPlayable) game.givensCount else {
        val emptyCell = if ('.' in game.originalValues) '.' else '0'
        game.originalValues.count { it != emptyCell }
    }
    val completed = if (game.isPlayable) game.inputtedCellsCount else 0
    val totalToFill = 81 - givens
    val progressPercent = if (totalToFill > 0) {
        ((completed * 100) / totalToFill).coerceIn(0, 100)
    } else 0

    val isSolved = game.isPlayable && game.board.isSolved || game.state == SudokuGame.GAME_STATE_COMPLETED
    val usedSolver = game.usedSolver()

    val status = when {
        isSolved && usedSolver -> stringResource(Res.string.puzzle_solved_status_solver)
        isSolved -> stringResource(Res.string.puzzle_solved_status)
        usedSolver -> stringResource(Res.string.puzzle_in_progress_solver)
        isActivelyPlaying && isPaused -> stringResource(Res.string.puzzle_paused_status)
        isActivelyPlaying || game.state == SudokuGame.GAME_STATE_PLAYING || completed > 0 || game.playingDuration > 0 ->
            stringResource(Res.string.puzzle_in_progress_status)
        else -> stringResource(Res.string.puzzle_not_started)
    }

    val suid = remember(game.id, game.suid) {
        if (!game.isPlayable) null else game.suid?.takeIf { it.isNotBlank() } ?: run {
            val encoded = SuidGenerator3F().encode(game.board)
            if (encoded.isNotEmpty()) {
                game.suid = encoded
                encoded
            } else null
        }
    }
    val attribution = remember(game.id, game.definitionData) { PuzzleAttribution.of(game.definitionData) }
    var suidCopied by remember { mutableStateOf(false) }

    LaunchedEffect(suidCopied) {
        if (suidCopied) {
            delay(1500L)
            suidCopied = false
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconLabel(
                    icon = SudokuIcons.Info,
                    text = puzzleTitle(game),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (onEditTitle != null) {
                    val editTitleLabel = stringResource(Res.string.edit_title)
                    IconButton(
                        onClick = onEditTitle,
                        modifier = Modifier.semantics { contentDescription = editTitleLabel }
                    ) {
                        EmojiSizedIcon(SudokuIcons.Pencil, null, LocalContentColor.current, 16.sp)
                    }
                }
            }
        },
        text = {
            val detailsScroll = rememberScrollState()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .verticalScrollIndicator(detailsScroll, colors.uiTextSecondary)
                    .remoteScroll(detailsScroll)
                    .verticalScroll(detailsScroll),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (game.id > 0 && !game.title.isNullOrBlank()) {
                    InfoRow(label = stringResource(Res.string.sort_puzzle_number), value = "${game.id}")
                }
                attribution.authors?.let { InfoRow(label = stringResource(Res.string.puzzle_authors), value = it) }
                attribution.source?.let { InfoRow(label = stringResource(Res.string.puzzle_source), value = it) }
                attribution.license?.let { InfoRow(label = stringResource(Res.string.puzzle_licence), value = it) }
                InfoRow(
                    label = stringResource(Res.string.folder),
                    value = if (folderName.isBlank()) stringResource(Res.string.unfiled) else folderName
                )
                InfoRow(label = stringResource(Res.string.status), value = status)
                InfoRow(
                    label = stringResource(Res.string.date_created),
                    value = if (game.created > 0L) formatDateTime(game.created) else stringResource(Res.string.not_available)
                )
                InfoRow(
                    label = stringResource(Res.string.last_played),
                    value = if (game.lastPlayed > 0L) formatDateTime(game.lastPlayed) else stringResource(Res.string.never)
                )
                InfoRow(
                    label = stringResource(Res.string.playing_time),
                    value = if (usedSolver) stringResource(Res.string.solver_used) else formattedTime
                )
                InfoRow(label = stringResource(Res.string.givens_clues), value = "$givens")
                InfoRow(
                    label = stringResource(Res.string.cells_completed),
                    value = stringResource(Res.string.completed_progress_value, completed, progressPercent)
                )
                InfoRow(label = stringResource(Res.string.mistakes), value = "${game.mistakeCounter ?: 0}")
                InfoRow(label = stringResource(Res.string.hints_used), value = "${game.hintUsage ?: 0}")
                if (hasCheckpoint) {
                    InfoRow(label = stringResource(Res.string.checkpoint), value = stringResource(Res.string.active_status))
                }
                InfoRow(
                    label = "SUID",
                    value = if (suidCopied) "✓ " + stringResource(Res.string.copied) else (suid ?: stringResource(Res.string.not_available)),
                    onClick = if (!suid.isNullOrBlank()) {
                        {
                            clipboardManager.setText(AnnotatedString("SUID:$suid"))
                            suidCopied = true
                        }
                    } else null
                )
                if (onEditNote != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    EditRow(
                        label = stringResource(Res.string.note),
                        icon = if (game.userNote.isNotBlank()) SudokuIcons.Pencil else SudokuIcons.Add,
                        action = stringResource(if (game.userNote.isNotBlank()) Res.string.edit else Res.string.add_note),
                        onClick = onEditNote
                    )
                    if (game.userNote.isNotBlank()) {
                        Text(
                            game.userNote,
                            fontSize = 13.sp,
                            color = colors.keypadButtonContent.copy(alpha = 0.8f)
                        )
                    }
                }
                val isRatingMissing = game.ratingLevel < 1
                if (isRatingMissing) {
                    InfoRow(label = stringResource(Res.string.difficulty_rating), value = stringResource(Res.string.not_available))
                } else {
                    val stringResolver = rememberLocalizedSolverStringResolver()
                    val levelName = StrategyLevelIds.getStrategyLevel(game.ratingLevel).getStrategyLevelName(stringResolver)
                    val isRatingOutdated = game.ratingVersion < StrategyIds.RATING_VERSION
                    InfoRow(
                        label = stringResource(Res.string.difficulty_rating),
                        value = stringResource(Res.string.rating_level_value, levelName, game.ratingValue),
                        valueIcon = SudokuIcons.Prohibited.takeIf { isRatingOutdated }
                    )
                    if (isRatingOutdated && onRate == null) {
                        Text(
                            text = stringResource(Res.string.rating_updates_when_opened),
                            fontSize = 12.sp,
                            color = colors.keypadButtonContent.copy(alpha = 0.7f)
                        )
                    }
                    if (game.ratingStrategies.isNotEmpty()) {
                        InfoRowSingleColumn(
                            value = game.ratingStrategies.entries.joinToString("\n") { (strategy, count) ->
                                "$count * ${strategy.getStrategyName(stringResolver)}"
                            }
                        )
                    }
                }
                if (onRate != null && game.isPlayable && (isRatingMissing || game.ratingVersion < StrategyIds.RATING_VERSION)) {
                    Text(
                        text = stringResource(Res.string.difficulty_rating_details),
                        fontSize = 12.sp,
                        color = colors.activeModeBackground,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .clickable(onClick = onRate)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.ok), color = colors.activeModeBackground)
            }
        }
    )
}

@Composable
private fun InfoRow(
    label: String,
    value: String,
    /** Shown after the [value]. */
    valueIcon: ImageVector? = null,
    onClick: (() -> Unit)? = null
) {
    val colors = LocalSudokuColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .clickable(onClick = onClick)
                } else Modifier
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = colors.keypadButtonContent.copy(alpha = 0.7f)
        )
        Row(modifier = Modifier.weight(1f, fill = false).padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = value,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f, fill = false),
                color = if (onClick != null) colors.activeModeBackground else colors.keypadButtonContent
            )
            if (valueIcon != null) {
                EmojiSizedIcon(valueIcon, null, colors.keypadButtonContent, 13.sp, Modifier.padding(start = 6.dp))
            }
        }
    }
}

/** A label with a button for changing what is shown elsewhere in the dialog. */
@Composable
private fun EditRow(label: String, icon: ImageVector, action: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        IconLabel(
            icon = icon,
            text = action,
            fontSize = 12.sp,
            color = LocalSudokuColors.current.activeModeBackground,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun InfoRowSingleColumn(value: String) {
    val colors = LocalSudokuColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = colors.keypadButtonContent
        )
    }
}
