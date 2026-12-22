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

package io.github.opensudokuce.ui.title

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.unit.Dp
import io.github.opensudokuce.ui.common.LocalWindowSizing
import io.github.opensudokuce.ui.common.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import io.github.opensudokuce.ui.common.OpenSudokuTopBar
import io.github.opensudokuce.ui.theme.LocalSudokuColors
import io.github.opensudokuce.ui.theme.getContrastingContentColor
import io.github.opensudokuce.ui.tv.RemoteRow
import io.github.opensudokuce.ui.tv.rememberRemoteRow
import io.github.opensudokuce.ui.tv.remoteInitialFocus
import io.github.opensudokuce.ui.tv.remoteRow
import io.github.opensudokuce.ui.tv.remoteRowButton
import opensudoku.shared.generated.resources.Res
import opensudoku.shared.generated.resources.about
import opensudoku.shared.generated.resources.app_name
import opensudoku.shared.generated.resources.app_name_short
import opensudoku.shared.generated.resources.browse_puzzles
import opensudoku.shared.generated.resources.browse_puzzles_subtitle
import opensudoku.shared.generated.resources.clean_open_source_sudoku
import opensudoku.shared.generated.resources.community_edition
import opensudoku.shared.generated.resources.hint_strategies_menue_item
import opensudoku.shared.generated.resources.main_banner
import opensudoku.shared.generated.resources.play_random_puzzle
import opensudoku.shared.generated.resources.play_random_puzzle_subtitle
import opensudoku.shared.generated.resources.resume_puzzle
import opensudoku.shared.generated.resources.resume_puzzle_subtitle
import opensudoku.shared.generated.resources.save_logs
import opensudoku.shared.generated.resources.whats_new
import opensudoku.shared.generated.resources.xmas_challenge
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun TitleScreen(
    onContinueClicked: () -> Unit,
    onRandomClicked: () -> Unit,
    onRandomFilterClicked: (() -> Unit)? = null,
    onFoldersClicked: () -> Unit,
    onSettingsClicked: () -> Unit,
    onAboutClicked: () -> Unit,
    onWhatsNewClicked: () -> Unit = {},
    onSaveLogsClicked: () -> Unit = {},
    onHintStrategiesClicked: () -> Unit = {},
    /** Opens the December challenge. Null outside December and once it is solved, when its button is hidden. */
    onChallengeClicked: (() -> Unit)? = null,
    hasResumePuzzle: Boolean = false,
    resumePuzzleTitle: String? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalSudokuColors.current
    var showOptionsMenu by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.background,
        topBar = {
            OpenSudokuTopBar(
                title = stringResource(Res.string.app_name_short),
                actions = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.keypadButtonBackground)
                                .clickable { onSettingsClicked() }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "⚙️",
                                fontSize = 18.sp
                            )
                        }

                        Box {
                            Box(
                                modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.keypadButtonBackground)
                                .clickable { showOptionsMenu = true }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "⋮",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.keypadButtonContent
                            )
                        }

                        DropdownMenu(
                            expanded = showOptionsMenu,
                            onDismissRequest = { showOptionsMenu = false },
                            maxHeight = 280.dp
                        ) {
                            DropdownMenuItem(
                                text = { Text("ℹ️  " + stringResource(Res.string.about)) },
                                onClick = {
                                    showOptionsMenu = false
                                    onAboutClicked()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("📰  " + stringResource(Res.string.whats_new)) },
                                onClick = {
                                    showOptionsMenu = false
                                    onWhatsNewClicked()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("💡  " + stringResource(Res.string.hint_strategies_menue_item)) },
                                onClick = {
                                    showOptionsMenu = false
                                    onHintStrategiesClicked()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("💾  " + stringResource(Res.string.save_logs)) },
                                onClick = {
                                    showOptionsMenu = false
                                    onSaveLogsClicked()
                                }
                            )
                        }
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            val isLandscape = maxWidth > maxHeight
            val isCompact = isLandscape && maxHeight < 480.dp
            val logoSize = when {
                isCompact -> 115.dp
                LocalWindowSizing.current.isLarge -> 220.dp
                else -> 165.dp
            }

            LaunchedEffect(isLandscape) {
                showOptionsMenu = false
            }

            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Left: Brand Logo & Title
                    Box(
                        modifier = Modifier
                            .weight(0.9f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxHeight()
                                .widthIn(max = 360.dp)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            TitleBrandSection(isCompact = isCompact, logoSize = logoSize)
                        }
                    }

                    // Right: Action Buttons
                    Box(
                        modifier = Modifier
                            .weight(1.1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxHeight()
                                .widthIn(max = 440.dp)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            TitleActionButtonsSection(
                                hasResumePuzzle = hasResumePuzzle,
                                resumePuzzleTitle = resumePuzzleTitle,
                                onContinueClicked = onContinueClicked,
                                onRandomClicked = onRandomClicked,
                                onRandomFilterClicked = onRandomFilterClicked,
                                onFoldersClicked = onFoldersClicked,
                                onWhatsNewClicked = onWhatsNewClicked,
                                onAboutClicked = onAboutClicked,
                                onChallengeClicked = onChallengeClicked,
                                isCompact = isCompact,
                                modifier = Modifier.remoteInitialFocus()
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    TitleBrandSection(isCompact = false, logoSize = logoSize)

                    Spacer(modifier = Modifier.height(36.dp))

                    TitleActionButtonsSection(
                        hasResumePuzzle = hasResumePuzzle,
                        resumePuzzleTitle = resumePuzzleTitle,
                        onContinueClicked = onContinueClicked,
                        onRandomClicked = onRandomClicked,
                        onRandomFilterClicked = onRandomFilterClicked,
                        onFoldersClicked = onFoldersClicked,
                        onWhatsNewClicked = onWhatsNewClicked,
                        onAboutClicked = onAboutClicked,
                        onChallengeClicked = onChallengeClicked,
                        isCompact = false,
                        modifier = if (LocalWindowSizing.current.isLarge) Modifier.widthIn(max = 460.dp) else Modifier
                    )
                }
            }
        }
    }
}

@Composable
private fun TitleBrandSection(
    isCompact: Boolean,
    logoSize: Dp,
    modifier: Modifier = Modifier
) {
    val colors = LocalSudokuColors.current

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Brand Logo / Hero Image
        Image(
            painter = painterResource(Res.drawable.main_banner),
            contentDescription = null,
            modifier = Modifier.size(logoSize)
        )

        Spacer(modifier = Modifier.height(if (isCompact) 8.dp else 16.dp))

        Text(
            text = stringResource(Res.string.app_name),
            fontSize = if (isCompact) 24.sp else 30.sp,
            fontWeight = FontWeight.Bold,
            color = colors.uiText
        )

        Text(
            text = stringResource(Res.string.community_edition),
            fontSize = if (isCompact) 14.sp else 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.uiText
        )

        Spacer(modifier = Modifier.height(if (isCompact) 2.dp else 0.dp))

        Text(
            text = stringResource(Res.string.clean_open_source_sudoku),
            fontSize = if (isCompact) 12.sp else 14.sp,
            color = colors.uiTextSecondary
        )
    }
}

@Composable
private fun TitleActionButtonsSection(
    hasResumePuzzle: Boolean,
    resumePuzzleTitle: String?,
    onContinueClicked: () -> Unit,
    onRandomClicked: () -> Unit,
    onRandomFilterClicked: (() -> Unit)?,
    onFoldersClicked: () -> Unit,
    onWhatsNewClicked: () -> Unit,
    onAboutClicked: () -> Unit,
    onChallengeClicked: (() -> Unit)?,
    isCompact: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalSudokuColors.current
    val buttonSpacing = if (isCompact) 8.dp else 14.dp
    val randomRow = rememberRemoteRow()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(buttonSpacing)
    ) {
        if (hasResumePuzzle) {
            TitleActionButton(
                title = "▶  " + stringResource(Res.string.resume_puzzle),
                subtitle = resumePuzzleTitle ?: stringResource(Res.string.resume_puzzle_subtitle),
                isPrimary = true,
                onClick = onContinueClicked,
                isCompact = isCompact
            )
        }

        TitleActionButton(
            title = "🎲  " + stringResource(Res.string.play_random_puzzle),
            subtitle = stringResource(Res.string.play_random_puzzle_subtitle),
            isPrimary = !hasResumePuzzle,
            onClick = onRandomClicked,
            remoteRow = randomRow,
            trailingIcon = onRandomFilterClicked?.let { onClickFilter ->
                {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .remoteRowButton(randomRow)
                            .clickable { onClickFilter() }
                            .padding(if (isCompact) 6.dp else 8.dp)
                    ) {
                        Text(text = "⚙️", fontSize = if (isCompact) 16.sp else 18.sp)
                    }
                }
            },
            isCompact = isCompact
        )

        if (onChallengeClicked != null) {
            TitleActionButton(
                title = stringResource(Res.string.xmas_challenge),
                subtitle = null,
                isPrimary = false,
                onClick = onChallengeClicked,
                isCompact = isCompact
            )
        }

        TitleActionButton(
            title = "📂  " + stringResource(Res.string.browse_puzzles),
            subtitle = stringResource(Res.string.browse_puzzles_subtitle),
            isPrimary = false,
            onClick = onFoldersClicked,
            isCompact = isCompact
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(if (isCompact) 10.dp else 12.dp))
                    .background(colors.keypadButtonBackground)
                    .clickable { onWhatsNewClicked() }
                    .padding(vertical = if (isCompact) 8.dp else 12.dp, horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(text = "📰", fontSize = if (isCompact) 14.sp else 15.sp)
                    Text(
                        text = stringResource(Res.string.whats_new),
                        fontSize = if (isCompact) 12.sp else 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.keypadButtonContent
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(if (isCompact) 10.dp else 12.dp))
                    .background(colors.keypadButtonBackground)
                    .clickable { onAboutClicked() }
                    .padding(vertical = if (isCompact) 8.dp else 12.dp, horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(text = "ℹ️", fontSize = if (isCompact) 14.sp else 15.sp)
                    Text(
                        text = stringResource(Res.string.about),
                        fontSize = if (isCompact) 12.sp else 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.keypadButtonContent
                    )
                }
            }
        }
    }
}

@Composable
private fun TitleActionButton(
    title: String,
    subtitle: String?,
    isPrimary: Boolean,
    onClick: () -> Unit,
    remoteRow: RemoteRow? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    isCompact: Boolean = false
) {
    val colors = LocalSudokuColors.current
    val primaryContentColor = getContrastingContentColor(colors.activeModeBackground)

    val bg = if (isPrimary) {
        colors.activeModeBackground
    } else {
        colors.keypadButtonBackground
    }

    val textCol = if (isPrimary) {
        primaryContentColor
    } else {
        colors.keypadButtonContent
    }

    val subTextCol = if (isPrimary) {
        primaryContentColor.copy(alpha = 0.8f)
    } else {
        colors.keypadButtonContent.copy(alpha = 0.65f)
    }

    val verticalPadding = if (isCompact) 10.dp else 16.dp
    val horizontalPadding = if (isCompact) 16.dp else 20.dp
    val titleFontSize = if (isCompact) 15.sp else 17.sp
    val subtitleFontSize = if (isCompact) 11.sp else 12.sp

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(if (isCompact) 12.dp else 14.dp))
            .background(bg)
            .then(if (remoteRow != null) Modifier.remoteRow(remoteRow) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = horizontalPadding, vertical = verticalPadding)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = titleFontSize,
                    fontWeight = FontWeight.Bold,
                    color = textCol
                )
                if (subtitle != null) {
                    Spacer(modifier = Modifier.height(if (isCompact) 1.dp else 2.dp))
                    Text(
                        text = subtitle,
                        fontSize = subtitleFontSize,
                        color = subTextCol
                    )
                }
            }
            if (trailingIcon != null) {
                trailingIcon()
            }
        }
    }
}
