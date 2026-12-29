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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensudokuce.game.FolderRatingDetails
import io.github.opensudokuce.game.nextstep.StrategyIds
import io.github.opensudokuce.game.nextstep.StrategyLevelIds
import io.github.opensudokuce.ui.common.AlertDialog
import io.github.opensudokuce.ui.common.DialogButton
import io.github.opensudokuce.ui.common.DialogButtons
import io.github.opensudokuce.ui.common.IconLabel
import io.github.opensudokuce.ui.common.rememberLocalizedSolverStringResolver
import io.github.opensudokuce.ui.common.verticalScrollWithIndicator
import io.github.opensudokuce.ui.control.SudokuIcons
import io.github.opensudokuce.ui.theme.LocalSudokuColors
import io.github.opensudokuce.ui.tv.remoteTextField
import opensudoku.shared.generated.resources.Res
import opensudoku.shared.generated.resources.cancel
import opensudoku.shared.generated.resources.filter_by_difficulty
import opensudoku.shared.generated.resources.filter_by_strategy
import opensudoku.shared.generated.resources.filter_difficulty_all
import opensudoku.shared.generated.resources.filter_strategy_all
import opensudoku.shared.generated.resources.folder_rating_details_title
import opensudoku.shared.generated.resources.search_strategy_hint
import opensudoku.shared.generated.resources.strategy_filter_unrated
import org.jetbrains.compose.resources.stringResource

/** Chooses the strategy that the shown puzzles must need. */
@Composable
fun StrategyFilterDialog(
    selectedStrategy: StrategyIds?,
    /** Null until it is read from the database. */
    ratingDetails: FolderRatingDetails?,
    onStrategySelected: (StrategyIds?) -> Unit,
    onShowRatings: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalSudokuColors.current
    val stringResolver = rememberLocalizedSolverStringResolver()
    var searchQuery by remember { mutableStateOf("") }

    // The IDs are not in the order of the levels.
    val strategiesByLevel = remember(searchQuery, stringResolver) {
        StrategyIds.entries
            .filter { it.isStrategy() && it.getStrategyName(stringResolver).contains(searchQuery.trim(), ignoreCase = true) }
            .groupBy { it.getStrategyLevel() }
            .entries.sortedBy { it.key }
    }

    fun select(strategy: StrategyIds?) {
        onStrategySelected(strategy)
        onDismiss()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.background,
        title = {
            IconLabel(SudokuIcons.Filters, stringResource(Res.string.filter_by_strategy), color = colors.uiText, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 440.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                UnratedNotice(ratingDetails)
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(Res.string.search_strategy_hint), maxLines = 1) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().remoteTextField()
                )
                Column(modifier = Modifier.fillMaxWidth().weight(1f, fill = false).verticalScrollWithIndicator()) {
                    FilterRow(stringResource(Res.string.filter_strategy_all), selectedStrategy == null) { select(null) }
                    strategiesByLevel.forEach { (level, strategies) ->
                        Text(
                            text = level.getStrategyLevelName(stringResolver),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.uiText,
                            modifier = Modifier
                                .padding(top = 6.dp, bottom = 2.dp)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(colors.activeModeBackground.copy(alpha = 0.12f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                        strategies.forEach { strategy ->
                            FilterRow(strategy.getStrategyName(stringResolver), selectedStrategy == strategy) { select(strategy) }
                        }
                    }
                }
            }
        },
        confirmButton = { FilterDialogButtons(onShowRatings, onDismiss) }
    )
}

/** Chooses the difficulty level that the shown puzzles must have. */
@Composable
fun LevelFilterDialog(
    selectedLevel: StrategyLevelIds?,
    /** Null until it is read from the database. */
    ratingDetails: FolderRatingDetails?,
    onLevelSelected: (StrategyLevelIds?) -> Unit,
    onShowRatings: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalSudokuColors.current
    val stringResolver = rememberLocalizedSolverStringResolver()

    fun select(level: StrategyLevelIds?) {
        onLevelSelected(level)
        onDismiss()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.background,
        title = {
            IconLabel(SudokuIcons.Difficulty, stringResource(Res.string.filter_by_difficulty), color = colors.uiText, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                UnratedNotice(ratingDetails)
                Column(modifier = Modifier.fillMaxWidth().weight(1f, fill = false).verticalScrollWithIndicator()) {
                    FilterRow(stringResource(Res.string.filter_difficulty_all), selectedLevel == null, ratingDetails?.totalPuzzles) { select(null) }
                    StrategyLevelIds.entries.filter { it != StrategyLevelIds.NONE }.forEach { level ->
                        val count = ratingDetails?.let { it.levelCounts[level] ?: 0 }
                        FilterRow(level.getStrategyLevelName(stringResolver), selectedLevel == level, count) { select(level) }
                    }
                }
            }
        },
        confirmButton = { FilterDialogButtons(onShowRatings, onDismiss) }
    )
}

/** Tells that puzzles without a rating cannot be found, if there are any that can be rated. */
@Composable
private fun UnratedNotice(ratingDetails: FolderRatingDetails?) {
    if (ratingDetails == null || ratingDetails.pendingPuzzles == 0) return
    Text(
        text = stringResource(Res.string.strategy_filter_unrated, ratingDetails.ratedPuzzles, ratingDetails.totalPuzzles),
        fontSize = 13.sp,
        color = LocalSudokuColors.current.uiTextSecondary
    )
}

@Composable
private fun FilterDialogButtons(onShowRatings: () -> Unit, onDismiss: () -> Unit) = DialogButtons(
    listOf(
        DialogButton(stringResource(Res.string.folder_rating_details_title), onClick = onShowRatings),
        DialogButton(stringResource(Res.string.cancel), onClick = onDismiss)
    )
)

/** One choice of a filter. [count] is the number of puzzles that it finds. */
@Composable
private fun FilterRow(name: String, isSelected: Boolean, count: Int? = null, onClick: () -> Unit) {
    val colors = LocalSudokuColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 40.dp)
            .padding(vertical = 4.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        RadioButton(
            selected = isSelected,
            onClick = null,
            colors = RadioButtonDefaults.colors(selectedColor = colors.activeModeBackground, unselectedColor = colors.uiTextSecondary)
        )
        Text(
            text = name,
            fontSize = 14.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            color = colors.uiText,
            modifier = Modifier.weight(1f)
        )
        if (count != null) Text(text = count.toString(), fontSize = 13.sp, color = colors.uiTextSecondary)
    }
}
