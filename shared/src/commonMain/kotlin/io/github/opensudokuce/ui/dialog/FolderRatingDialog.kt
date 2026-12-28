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

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensudokuce.game.FolderRatingDetails
import io.github.opensudokuce.game.nextstep.StrategyIds
import io.github.opensudokuce.ui.common.AlertDialog
import io.github.opensudokuce.ui.common.DialogButton
import io.github.opensudokuce.ui.common.DialogButtons
import io.github.opensudokuce.ui.common.IconLabel
import io.github.opensudokuce.ui.common.rememberLocalizedSolverStringResolver
import io.github.opensudokuce.ui.common.verticalScrollWithIndicator
import io.github.opensudokuce.ui.control.SudokuIcons
import io.github.opensudokuce.ui.theme.LocalSudokuColors
import opensudoku.shared.generated.resources.Res
import opensudoku.shared.generated.resources.cancel
import opensudoku.shared.generated.resources.folder_avg_rating
import opensudoku.shared.generated.resources.folder_max_rating
import opensudoku.shared.generated.resources.folder_no_rated_puzzles
import opensudoku.shared.generated.resources.folder_rating_details_title
import opensudoku.shared.generated.resources.folder_rating_summary
import opensudoku.shared.generated.resources.folder_strategies_used
import opensudoku.shared.generated.resources.folder_strategies_used_hint
import opensudoku.shared.generated.resources.folder_strategy_count
import opensudoku.shared.generated.resources.ok
import opensudoku.shared.generated.resources.rate_puzzles
import opensudoku.shared.generated.resources.rating_puzzles_progress
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** How many puzzles of a folder have been rated since the user asked for it. */
data class FolderRatingProgress(val done: Int, val total: Int)

/** The difficulty ratings of a folder and the strategies its puzzles need. Puzzles without a rating can be rated here. */
@Composable
fun FolderRatingDialog(
    /** Null until it is read from the database. */
    ratingDetails: FolderRatingDetails?,
    /** Set while the puzzles are being rated. */
    progress: FolderRatingProgress?,
    onStrategySelected: (StrategyIds) -> Unit,
    onRate: (count: Int) -> Unit,
    onCancelRating: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalSudokuColors.current

    AlertDialog(
        onDismissRequest = { if (progress == null) onDismiss() },
        containerColor = colors.background,
        title = {
            IconLabel(
                SudokuIcons.Difficulty, stringResource(Res.string.folder_rating_details_title), color = colors.uiText, fontSize = 20.sp, fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth().heightIn(max = 440.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when {
                    progress != null -> RatingProgress(progress)
                    ratingDetails == null -> CircularProgressIndicator(color = colors.activeModeBackground, modifier = Modifier.align(Alignment.CenterHorizontally))
                    ratingDetails.ratedPuzzles == 0 -> Text(stringResource(Res.string.folder_no_rated_puzzles), fontSize = 14.sp, color = colors.uiText)
                    else -> {
                        RatingSummary(ratingDetails)
                        StrategyList(ratingDetails, Modifier.weight(1f, fill = false)) {
                            onStrategySelected(it)
                            onDismiss()
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (progress != null) {
                DialogButtons(listOf(DialogButton(stringResource(Res.string.cancel), onClick = onCancelRating)))
            } else {
                val pending = ratingDetails?.pendingPuzzles ?: 0
                DialogButtons(
                    listOfNotNull(
                        if (pending == 0) null else DialogButton(pluralStringResource(Res.plurals.rate_puzzles, pending, pending)) { onRate(pending) },
                        DialogButton(stringResource(Res.string.ok), isPrimary = true, onClick = onDismiss)
                    )
                )
            }
        }
    )
}

@Composable
private fun RatingProgress(progress: FolderRatingProgress) {
    val colors = LocalSudokuColors.current
    val fraction = if (progress.total == 0) 0f else (progress.done.toFloat() / progress.total).coerceIn(0f, 1f)
    LinearProgressIndicator(
        progress = { fraction },
        modifier = Modifier.fillMaxWidth().height(8.dp),
        color = colors.activeModeBackground,
        trackColor = colors.keypadButtonBackground
    )
    Text(
        text = stringResource(Res.string.rating_puzzles_progress, progress.done, progress.total, (fraction * 100).toInt()),
        fontSize = 14.sp,
        color = colors.uiText
    )
}

@Composable
private fun RatingSummary(details: FolderRatingDetails) {
    val colors = LocalSudokuColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(colors.activeModeBackground.copy(alpha = 0.1f))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = stringResource(Res.string.folder_rating_summary, details.ratedPuzzles, details.totalPuzzles),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.uiText
        )
        Text(stringResource(Res.string.folder_avg_rating, details.avgRatingValue), fontSize = 13.sp, color = colors.uiText)
        Text(stringResource(Res.string.folder_max_rating, details.maxRatingValue), fontSize = 13.sp, color = colors.uiText)
    }
}

@Composable
private fun StrategyList(details: FolderRatingDetails, modifier: Modifier, onStrategySelected: (StrategyIds) -> Unit) {
    val colors = LocalSudokuColors.current
    val stringResolver = rememberLocalizedSolverStringResolver()
    val strategies = remember(details) {
        details.strategyCounts.entries.sortedWith(compareByDescending<Map.Entry<StrategyIds, Int>> { it.value }.thenBy { it.key })
    }
    Column {
        Text(stringResource(Res.string.folder_strategies_used), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = colors.uiText)
        Text(stringResource(Res.string.folder_strategies_used_hint), fontSize = 13.sp, color = colors.uiTextSecondary)
    }
    Column(modifier = modifier.fillMaxWidth().verticalScrollWithIndicator()) {
        strategies.forEach { (strategy, count) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { onStrategySelected(strategy) }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(strategy.getStrategyName(stringResolver), fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.uiText)
                    Text(strategy.getStrategyLevel().getStrategyLevelName(stringResolver), fontSize = 11.sp, color = colors.uiTextSecondary)
                }
                Text(
                    text = stringResource(Res.string.folder_strategy_count, count, count * 100L / details.ratedPuzzles),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.uiText
                )
            }
        }
    }
}
