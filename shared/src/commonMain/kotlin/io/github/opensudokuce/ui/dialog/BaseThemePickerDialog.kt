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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import io.github.opensudokuce.ui.common.BasicAlertDialog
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
import io.github.opensudokuce.ui.theme.BuiltInDarkThemes
import io.github.opensudokuce.ui.theme.BuiltInLightThemes
import io.github.opensudokuce.ui.theme.LocalSudokuColors
import io.github.opensudokuce.ui.theme.ThemeDefinition
import opensudoku.shared.generated.resources.Res
import org.jetbrains.compose.resources.stringResource
import opensudoku.shared.generated.resources.cancel
import opensudoku.shared.generated.resources.provides_fallback_colors_and_overall_styling_for_unspecified_elements
import opensudoku.shared.generated.resources.select_primary_base_theme
import io.github.opensudokuce.ui.common.localizedThemeName
import androidx.compose.foundation.lazy.rememberLazyListState
import io.github.opensudokuce.ui.common.verticalScrollIndicator
import io.github.opensudokuce.ui.tv.LocalIsTv
import io.github.opensudokuce.ui.tv.remoteInitialFocus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BaseThemePickerDialog(
    isDark: Boolean,
    currentBaseThemeCode: String,
    onThemeSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalSudokuColors.current
    val themes: List<ThemeDefinition> = if (isDark) BuiltInDarkThemes else BuiltInLightThemes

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
                text = stringResource(Res.string.select_primary_base_theme),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = colors.uiText
            )

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(Res.string.provides_fallback_colors_and_overall_styling_for_unspecified_elements),
                fontSize = 13.sp,
                color = colors.uiTextSecondary
            )

            Spacer(modifier = Modifier.height(14.dp))

            val selectedIndex = themes.indexOfFirst { it.code.equals(currentBaseThemeCode, ignoreCase = true) }.coerceAtLeast(0)
            val listState = rememberLazyListState(if (LocalIsTv.current) selectedIndex else 0)
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .verticalScrollIndicator(listState, colors.uiTextSecondary)
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(themes, key = { it.code }) { theme ->
                    val isSelected = currentBaseThemeCode.equals(theme.code, ignoreCase = true)

                    Row(
                        modifier = (if (isSelected) Modifier.remoteInitialFocus() else Modifier)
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
                            Text(
                                text = localizedThemeName(theme.code, theme.name),
                                fontSize = 14.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = colors.uiText,
                                modifier = Modifier.padding(start = 6.dp)
                            )
                        }

                        ThemeSwatchChip(colors = theme.colors)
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
