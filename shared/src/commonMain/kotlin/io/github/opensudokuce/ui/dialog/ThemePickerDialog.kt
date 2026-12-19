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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensudokuce.settings.GameSettingsRepository
import io.github.opensudokuce.ui.theme.BuiltInDarkThemes
import io.github.opensudokuce.ui.theme.BuiltInLightThemes
import io.github.opensudokuce.ui.theme.LocalSudokuColors
import io.github.opensudokuce.ui.theme.SudokuColorScheme
import io.github.opensudokuce.ui.theme.ThemeDefinition
import io.github.opensudokuce.ui.theme.getAvailableThemes
import opensudoku.shared.generated.resources.Res
import opensudoku.shared.generated.resources.select_dark_theme
import opensudoku.shared.generated.resources.select_light_theme
import io.github.opensudokuce.ui.common.localizedThemeName
import org.jetbrains.compose.resources.stringResource
import opensudoku.shared.generated.resources.cancel
import opensudoku.shared.generated.resources.edit
import androidx.compose.foundation.lazy.rememberLazyListState
import io.github.opensudokuce.ui.common.verticalScrollIndicator

@Composable
fun ThemeSwatchChip(
    colors: SudokuColorScheme,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .border(1.dp, colors.sectorLine, RoundedCornerShape(6.dp))
            .background(colors.background)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Given Clue Cell
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(colors.cellGivenBackground),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "5",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textGivenValue
            )
        }

        // Highlighted / Value Cell
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(colors.cellHighlightedBackground),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "8",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.textHighlighted
            )
        }

        // Selected Cell with Accent Border
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(colors.cellBackground)
                .border(2.dp, colors.cellSelectedBorder, RoundedCornerShape(3.dp)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(colors.cellSelectedBorder)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemePickerDialog(
    isDark: Boolean,
    currentThemeCode: String,
    onThemeSelected: (String) -> Unit,
    onDismiss: () -> Unit,
    settingsRepository: GameSettingsRepository? = null,
    onEditCustomTheme: (() -> Unit)? = null
) {
    val colors = LocalSudokuColors.current
    val themes: List<ThemeDefinition> = getAvailableThemes(isDark, settingsRepository)
    val title = stringResource(if (isDark) Res.string.select_dark_theme else Res.string.select_light_theme)

    BasicAlertDialog(
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.surface)
                .padding(20.dp)
        ) {
            Text(
                text = title,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = colors.uiText
            )

            Spacer(modifier = Modifier.height(14.dp))

            val listState = rememberLazyListState()
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .verticalScrollIndicator(listState, colors.uiTextSecondary)
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(themes, key = { it.code }) { theme ->
                    val isCustom = theme.code == "custom_light" || theme.code == "custom_dark"
                    val isCustomSelected = isCustom && (
                        currentThemeCode.equals("custom_light", ignoreCase = true) ||
                        currentThemeCode.equals("custom_dark", ignoreCase = true) ||
                        currentThemeCode.equals("custom", ignoreCase = true)
                    )
                    val isSelected = isCustomSelected ||
                        currentThemeCode.equals(theme.code, ignoreCase = true) ||
                        (theme.code == "paper_light" && currentThemeCode.equals("paper", ignoreCase = true)) ||
                        (theme.code == "paper_dark" && currentThemeCode.equals("paper", ignoreCase = true)) ||
                        (theme.code == "high_contrast_light" && currentThemeCode.equals("high_contrast", ignoreCase = true)) ||
                        (theme.code == "high_contrast_dark" && currentThemeCode.equals("high_contrast", ignoreCase = true)) ||
                        (theme.code == "opensudoku" && currentThemeCode.equals("classic", ignoreCase = true))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) colors.cellTouchedBackground else colors.surface)
                            .clickable {
                                onThemeSelected(theme.code)
                                onDismiss()
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = null,
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = colors.activeModeBackground,
                                    unselectedColor = colors.gridLine
                                )
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = localizedThemeName(theme.code, theme.name),
                                fontSize = 14.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = colors.uiText
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (isCustom && onEditCustomTheme != null) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(colors.surface)
                                        .border(1.dp, colors.activeModeBackground, RoundedCornerShape(6.dp))
                                        .clickable {
                                            onThemeSelected(theme.code)
                                            onDismiss()
                                            onEditCustomTheme()
                                        }
                                        .padding(horizontal = 6.dp, vertical = 3.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "✎ " + stringResource(Res.string.edit),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.activeModeBackground
                                    )
                                }
                            }
                            ThemeSwatchChip(colors = theme.colors)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text(
                        text = stringResource(Res.string.cancel),
                        color = colors.activeModeBackground,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
