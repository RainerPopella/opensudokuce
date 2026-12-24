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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import io.github.opensudokuce.ui.common.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensudokuce.ui.common.IconLabel
import io.github.opensudokuce.ui.control.SudokuIcons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.game.nextstep.StrategyIds
import io.github.opensudokuce.game.nextstep.StrategyLevelIds
import io.github.opensudokuce.game.rating.PuzzleRating
import io.github.opensudokuce.game.rating.RatingResultState
import io.github.opensudokuce.ui.theme.LocalSudokuColors
import io.github.opensudokuce.ui.tv.remoteReadable
import io.github.opensudokuce.ui.tv.remoteScroll
import opensudoku.shared.generated.resources.Res
import org.jetbrains.compose.resources.stringResource
import io.github.opensudokuce.ui.common.rememberLocalizedSolverStringResolver
import opensudoku.shared.generated.resources.analyzing_solving_strategies
import opensudoku.shared.generated.resources.close
import opensudoku.shared.generated.resources.difficulty_level
import opensudoku.shared.generated.resources.ok
import opensudoku.shared.generated.resources.puzzle_difficulty_rating
import opensudoku.shared.generated.resources.rating_score
import opensudoku.shared.generated.resources.unable_to_rate_puzzle
import opensudoku.shared.generated.resources.no_valid_solution_resolved
import opensudoku.shared.generated.resources.strategies_required_steps
import androidx.compose.foundation.lazy.rememberLazyListState
import io.github.opensudokuce.ui.common.verticalScrollIndicator

@Composable
fun PuzzleRatingDialog(
    game: SudokuGame,
    onDismiss: () -> Unit,
    onApplyRating: ((level: Int, value: Int, strategies: Map<StrategyIds, Int>) -> Unit)? = null
) {
    val colors = LocalSudokuColors.current
    val stringResolver = rememberLocalizedSolverStringResolver()
    var isCalculating by remember { mutableStateOf(true) }
    var ratingResultState by remember { mutableStateOf(RatingResultState.NONE) }
    var ratingLevel by remember { mutableStateOf(StrategyLevelIds.BASIC) }
    var ratingValue by remember { mutableStateOf(0) }
    var strategyMap by remember { mutableStateOf<Map<StrategyIds, Int>>(emptyMap()) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(game, stringResolver) {
        withContext(Dispatchers.Default) {
            val (boardCopy, _) = SudokuBoard.deserialize(game.board.originalValues, false)
            val testGame = SudokuGame(boardCopy)
            val rating = PuzzleRating(testGame, stringResolver)
            val state = rating.startRatingOriginal()

            ratingResultState = state
            if (state == RatingResultState.RATING_FINISHED || state == RatingResultState.RATING_INCOMPLETE) {
                ratingLevel = rating.getRatingLevelEnum()
                ratingValue = rating.getRatingValue()
                strategyMap = rating.getStrategyUsedMap()
            } else if (state == RatingResultState.PROBLEM_FOUND) {
                errorMessage = rating.getProblemText()
            }
            isCalculating = false
        }
    }

    val levelColor = when (ratingLevel) {
        StrategyLevelIds.BASIC -> Color(0xFF2E7D32)
        StrategyLevelIds.INTERMEDIATE -> Color(0xFF1976D2)
        StrategyLevelIds.ADVANCED -> Color(0xFFE65100)
        StrategyLevelIds.MASTER -> Color(0xFF6A1B9A)
        else -> colors.activeModeBackground
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            IconLabel(SudokuIcons.Difficulty, stringResource(Res.string.puzzle_difficulty_rating), fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (isCalculating) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(
                            color = colors.activeModeBackground,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = stringResource(Res.string.analyzing_solving_strategies),
                            fontSize = 13.sp,
                            color = colors.keypadButtonContent.copy(alpha = 0.8f)
                        )
                    }
                } else if (ratingResultState == RatingResultState.PROBLEM_FOUND) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        IconLabel(
                            icon = SudokuIcons.Warning,
                            text = stringResource(Res.string.unable_to_rate_puzzle),
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFD32F2F)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = errorMessage ?: stringResource(Res.string.no_valid_solution_resolved),
                            fontSize = 13.sp,
                            color = colors.keypadButtonContent.copy(alpha = 0.8f)
                        )
                    }
                } else {
                    // Rating Overview Card
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(levelColor.copy(alpha = 0.12f))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = stringResource(Res.string.difficulty_level),
                                fontSize = 11.sp,
                                color = colors.keypadButtonContent.copy(alpha = 0.7f)
                            )
                            Text(
                                text = ratingLevel.getStrategyLevelName(stringResolver),
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = levelColor
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = stringResource(Res.string.rating_score),
                                fontSize = 11.sp,
                                color = colors.keypadButtonContent.copy(alpha = 0.7f)
                            )
                            Text(
                                text = "$ratingValue",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.uiText
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = stringResource(Res.string.strategies_required_steps, strategyMap.values.sum()),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.keypadButtonContent.copy(alpha = 0.8f),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    val listState = rememberLazyListState()
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .verticalScrollIndicator(listState, colors.uiTextSecondary)
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .heightIn(max = 220.dp)
                            .remoteScroll(listState)
                            .remoteReadable(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(strategyMap.entries.toList()) { (strategyId, count) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(colors.keypadButtonBackground.copy(alpha = 0.4f))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strategyId.getStrategyName(stringResolver),
                                    fontSize = 13.sp,
                                    color = colors.uiText,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(colors.activeModeBackground.copy(alpha = 0.15f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "${count}×",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.activeModeBackground
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (!isCalculating && onApplyRating != null && ratingResultState == RatingResultState.RATING_FINISHED) {
                Button(
                    onClick = {
                        onApplyRating(ratingLevel.getStrategyLevelId(), ratingValue, strategyMap)
                        onDismiss()
                    }
                ) {
                    Text(stringResource(Res.string.ok), fontWeight = FontWeight.Bold)
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(Res.string.close), fontWeight = FontWeight.Bold)
                }
            }
        }
    )
}
