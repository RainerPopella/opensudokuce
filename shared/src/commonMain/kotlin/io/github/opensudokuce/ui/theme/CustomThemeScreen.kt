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

package io.github.opensudokuce.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.opensudokuce.ui.common.EmojiSizedIcon
import io.github.opensudokuce.ui.common.IconLabel
import io.github.opensudokuce.ui.common.verticalScrollIndicator
import io.github.opensudokuce.ui.common.listSidePadding
import io.github.opensudokuce.ui.common.LocalWindowSizing
import io.github.opensudokuce.ui.common.AlertDialog
import io.github.opensudokuce.ui.common.DropdownMenu
import io.github.opensudokuce.ui.common.DropdownMenuItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.game.io.ImportFile
import io.github.opensudokuce.platform.rememberDocumentPicker
import io.github.opensudokuce.gui.settings.DoubleMarksMode
import io.github.opensudokuce.gui.settings.SameValueHighlightMode
import io.github.opensudokuce.gui.settings.WrongValueHighlightMode
import io.github.opensudokuce.settings.GameSettingsRepository
import io.github.opensudokuce.settings.LocalGameSettingsRepository
import io.github.opensudokuce.ui.board.SudokuBoardCanvas
import io.github.opensudokuce.ui.common.OpenSudokuTopBar
import io.github.opensudokuce.ui.common.localizedThemeName
import io.github.opensudokuce.ui.control.KeypadColorsPreview
import io.github.opensudokuce.ui.control.SudokuIcons
import io.github.opensudokuce.ui.dialog.BaseThemePickerDialog
import io.github.opensudokuce.ui.dialog.CellBackgroundColorsDialog
import io.github.opensudokuce.ui.dialog.ColorPickerDialog
import io.github.opensudokuce.ui.dialog.ThemePickerDialog
import io.github.opensudokuce.ui.dialog.ThemeSwatchChip
import io.github.opensudokuce.ui.tv.remoteInitialFocus
import opensudoku.shared.generated.resources.Res
import opensudoku.shared.generated.resources.fix_automatically
import opensudoku.shared.generated.resources.low_contrast_title
import opensudoku.shared.generated.resources.more_options
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import opensudoku.shared.generated.resources.alternating_boxes_shading
import opensudoku.shared.generated.resources.apply_custom_colors_to_alternating_3x3_boxes
import opensudoku.shared.generated.resources.base_theme_primary_color
import opensudoku.shared.generated.resources.borders
import opensudoku.shared.generated.resources.box_border_3x3
import opensudoku.shared.generated.resources.cancel
import opensudoku.shared.generated.resources.cell_background
import opensudoku.shared.generated.resources.cell_background_colors
import opensudoku.shared.generated.resources.cell_border_2
import opensudoku.shared.generated.resources.cell_coloring
import opensudoku.shared.generated.resources.cell_value_text
import opensudoku.shared.generated.resources.choose_base_color_for_theme
import opensudoku.shared.generated.resources.clue_background
import opensudoku.shared.generated.resources.clue_value_text
import opensudoku.shared.generated.resources.copy_from_existing_theme
import opensudoku.shared.generated.resources.create_from_single_color
import opensudoku.shared.generated.resources.customize_colors_for_cell_coloring_digits_19
import opensudoku.shared.generated.resources.editable_cells_2
import opensudoku.shared.generated.resources.error_cell_background
import opensudoku.shared.generated.resources.error_value_text
import opensudoku.shared.generated.resources.errors_rule_conflicts
import opensudoku.shared.generated.resources.even_box_background
import opensudoku.shared.generated.resources.even_box_clue_background
import opensudoku.shared.generated.resources.even_box_clue_text
import opensudoku.shared.generated.resources.even_box_pencil_marks_text
import opensudoku.shared.generated.resources.even_box_value_text
import opensudoku.shared.generated.resources.even_odd_box_shading
import opensudoku.shared.generated.resources.given_clue_digits
import opensudoku.shared.generated.resources.highlighted_background
import opensudoku.shared.generated.resources.highlighted_pencil_marks_text
import opensudoku.shared.generated.resources.highlighted_value_text
import opensudoku.shared.generated.resources.keypad
import opensudoku.shared.generated.resources.keypad_background
import opensudoku.shared.generated.resources.keypad_text
import opensudoku.shared.generated.resources.matching_number_highlights
import opensudoku.shared.generated.resources.pencil_marks_background_2
import opensudoku.shared.generated.resources.pencil_marks_text_2
import opensudoku.shared.generated.resources.secondary_pencil_marks_text
import opensudoku.shared.generated.resources.primary_base_theme
import opensudoku.shared.generated.resources.primary_base_theme_summary
import opensudoku.shared.generated.resources.export_theme
import opensudoku.shared.generated.resources.import_theme_from_file
import opensudoku.shared.generated.resources.paste_theme
import opensudoku.shared.generated.resources.reset
import opensudoku.shared.generated.resources.reset_all_custom_colors_to_the_base_theme_default_colors
import opensudoku.shared.generated.resources.reset_custom_theme
import opensudoku.shared.generated.resources.reset_to_default_colors
import opensudoku.shared.generated.resources.selected_cell_frame
import opensudoku.shared.generated.resources.selected_keys
import opensudoku.shared.generated.resources.selection_border_color
import opensudoku.shared.generated.resources.touched_background
import opensudoku.shared.generated.resources.touched_pencil_marks_text
import opensudoku.shared.generated.resources.touched_row_column_block
import opensudoku.shared.generated.resources.touched_value_text
import opensudoku.shared.generated.resources.dark_theme_colors_title
import opensudoku.shared.generated.resources.light_theme_colors_title
import opensudoku.shared.generated.resources.editable_cell_value_text

internal const val KEYPAD_PREVIEW_TAG = "keypad_preview"

private const val PREVIEW_BOARD_DATA =
    "version: 4\n" +
    "9|32|0|0|0|42|10|1|3|0|0|1|0|2|2|1|7|0|0|0|5|32|0|1|0|40|8|1|8|0|0|0|1|0|0|1|" +
    "5|32|0|0|0|42|10|1|8|0|0|1|0|6|2|1|1|0|0|0|0|36|32|1|0|40|8|1|7|0|0|0|9|0|0|1|" +
    "0|32|0|1|7|32|0|1|1|0|0|1|9|0|0|0|4|0|0|1|8|32|32|1|3|32|0|1|2|0|0|1|5|0|0|0|" +
    "9|128|0|1|1|0|0|0|5|0|0|1|6|128|0|1|2|128|0|0|9|0|0|1|0|192|128|1|3|0|0|1|0|192|128|1|" +
    "0|160|160|1|0|32|32|1|7|0|0|1|0|133|128|1|5|128|0|1|0|5|0|1|2|0|0|1|9|0|0|0|4|128|0|0|" +
    "2|128|128|1|3|0|0|1|9|0|0|1|7|128|0|1|0|128|128|1|4|0|0|0|1|0|0|1|5|0|0|0|6|128|0|0|" +
    "0|64|0|1|8|0|0|0|4|0|0|1|5|0|0|1|6|0|0|0|2|64|0|0|9|64|0|0|1|0|0|1|3|64|0|1|" +
    "0|65|1|1|9|0|0|1|2|0|0|0|4|129|0|0|3|128|128|1|0|65|64|1|5|192|0|1|6|0|0|1|0|192|128|1|" +
    "3|65|1|1|5|0|0|0|6|0|0|0|0|129|128|1|9|128|0|1|0|65|64|1|0|192|128|1|4|0|0|1|2|192|0|1|"

private data class ColorPreferenceItem(
    val title: StringResource,
    val suffix: String,
    val allowAlpha: Boolean = false
)

private data class ColorCategory(
    val title: String,
    val items: List<ColorPreferenceItem>
)

/** A started puzzle that shows every color of a theme. */
internal fun createThemePreviewBoard(): SudokuBoard {
    val (b, _) = SudokuBoard.deserialize(PREVIEW_BOARD_DATA, false)
    var colorIdx = 1
    for (r in 3..5) {
        for (c in 6..8) {
            val cell = b.getCell(r, c)
            cell.color = colorIdx++
            cell.value = 0
            cell.isEditable = true
        }
    }
    for (row in b.cells) {
        for (cell in row) cell.secondaryMarks = cell.primaryMarks
    }
    b.validateAllCells()
    return b
}

/** [onImportThemeFile] gets null when the picked file could not be read. */
@Composable
fun CustomThemeScreen(
    isDark: Boolean,
    settingsRepository: GameSettingsRepository?,
    onNavigateBack: () -> Unit,
    onSettingsChanged: () -> Unit,
    onExportTheme: (name: String?) -> Unit,
    onImportThemeFile: (ImportFile?) -> Unit,
    onImportThemeText: (String) -> Unit,
    modifier: Modifier = Modifier,
    settingsVersion: Int = 0
) {
    var themeUpdateVersion by remember { mutableIntStateOf(0) }

    // Dialog state
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showCopyThemeDialog by remember { mutableStateOf(false) }
    var showCreateFromColorDialog by remember { mutableStateOf(false) }
    var showResetConfirmDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    val clipboardManager = LocalClipboardManager.current
    val documentPicker = rememberDocumentPicker()
    var showBaseThemeDialog by remember { mutableStateOf(false) }
    var showCellColorsDialog by remember { mutableStateOf(false) }

    // Color picker target
    var activeColorItem by remember { mutableStateOf<ColorPreferenceItem?>(null) }

    // Live preview board state
    val previewBoard = remember { createThemePreviewBoard() }

    var selectedRow by remember { mutableIntStateOf(2) }
    var selectedCol by remember { mutableIntStateOf(1) }
    var touchedRow by remember { mutableIntStateOf(1) }
    var touchedCol by remember { mutableIntStateOf(3) }
    var highlightedValue by remember { mutableIntStateOf(3) }

    val currentScheme = remember(themeUpdateVersion, settingsVersion, isDark, settingsRepository) {
        settingsRepository?.getCustomColorScheme(isDark) ?: if (isDark) AmoledSudokuColors else LightSudokuColors
    }

    val lowContrastChecks = remember(themeUpdateVersion, settingsVersion, isDark, settingsRepository) {
        settingsRepository?.getLowContrastChecks(isDark).orEmpty()
    }
    // Hard to read colors the user is being asked about, after picking one of them
    var reportedContrastChecks by remember { mutableStateOf(emptyList<ContrastCheck>()) }
    val fixLowContrast = { checks: List<ContrastCheck> ->
        settingsRepository?.fixLowContrast(isDark, checks)
        themeUpdateVersion++
        onSettingsChanged()
    }

    SystemBarsBackground(currentScheme.background)

    val currentBaseThemeCode = settingsRepository?.getCustomBaseTheme(isDark) ?: (if (isDark) "amoled" else "opensudoku")
    val isEvenBoxEnabled = settingsRepository?.isEvenBoxColoringEnabled(isDark) ?: false

    val screenTitle = stringResource(
        if (isDark) Res.string.dark_theme_colors_title else Res.string.light_theme_colors_title
    )

    CompositionLocalProvider(
        LocalSudokuColors provides currentScheme,
        LocalGameSettingsRepository provides settingsRepository
    ) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = currentScheme.background,
            topBar = {
                OpenSudokuTopBar(
                    title = screenTitle,
                    onNavigateBack = onNavigateBack,
                    actions = {
                        Box {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showOverflowMenu = true }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                EmojiSizedIcon(SudokuIcons.More, stringResource(Res.string.more_options), currentScheme.uiText, 20.sp)
                            }
                            DropdownMenu(
                                expanded = showOverflowMenu,
                                onDismissRequest = { showOverflowMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(Res.string.copy_from_existing_theme)) },
                                    onClick = {
                                        showOverflowMenu = false
                                        showCopyThemeDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(Res.string.create_from_single_color)) },
                                    onClick = {
                                        showOverflowMenu = false
                                        showCreateFromColorDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(Res.string.export_theme)) },
                                    onClick = {
                                        showOverflowMenu = false
                                        showExportDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(Res.string.import_theme_from_file)) },
                                    onClick = {
                                        showOverflowMenu = false
                                        documentPicker.pickDocument(onFilePicked = onImportThemeFile)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(Res.string.paste_theme)) },
                                    onClick = {
                                        showOverflowMenu = false
                                        onImportThemeText(clipboardManager.getText()?.text.orEmpty())
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(Res.string.reset_to_default_colors)) },
                                    onClick = {
                                        showOverflowMenu = false
                                        showResetConfirmDialog = true
                                    }
                                )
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
                val screenMaxWidth = maxWidth
                val screenMaxHeight = maxHeight
                val isLandscape = screenMaxWidth > screenMaxHeight

                if (isLandscape) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Left: Interactive Board Preview (50% width)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.Center
                        ) {
                            SudokuBoardCanvas(
                                board = previewBoard,
                                boardVersion = themeUpdateVersion + settingsVersion,
                                selectedRow = selectedRow,
                                selectedCol = selectedCol,
                                touchedRow = touchedRow,
                                touchedCol = touchedCol,
                                highlightedValue = highlightedValue,
                                sameValueHighlightMode = SameValueHighlightMode.NUMBERS_AND_MARK_VALUES,
                                highlightWrongValues = WrongValueHighlightMode.DIRECT,
                                highlightInvalidPencilMarks = true,
                                isEvenBoxColoringEnabled = isEvenBoxEnabled,
                                isBackgroundColorEnabled = true,
                                doubleMarksMode = DoubleMarksMode.WITH_CORNER,
                                onCellClicked = { r, c ->
                                    selectedRow = r
                                    selectedCol = c
                                    touchedRow = r
                                    touchedCol = c
                                    val cell = previewBoard.getCell(r, c)
                                    highlightedValue = cell.value
                                },
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .aspectRatio(1f)
                            )
                        }

                        // Right: Scrollable Settings (50% width)
                        val listState = rememberLazyListState()
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .verticalScrollIndicator(listState, LocalSudokuColors.current.uiTextSecondary)
                                .remoteInitialFocus(),
                            contentPadding = PaddingValues(bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            renderColorCategoryItems(
                                isDark = isDark,
                                isEvenBoxEnabled = isEvenBoxEnabled,
                                currentBaseThemeCode = currentBaseThemeCode,
                                currentScheme = currentScheme,
                                settingsRepository = settingsRepository,
                                onOpenBaseThemePicker = { showBaseThemeDialog = true },
                                onToggleEvenBox = { enabled ->
                                    settingsRepository?.setEvenBoxColoringEnabled(isDark, enabled)
                                    themeUpdateVersion++
                                    onSettingsChanged()
                                },
                                onOpenCellColors = { showCellColorsDialog = true },
                                onColorItemClicked = { item -> activeColorItem = item },
                                lowContrastChecks = lowContrastChecks,
                                onFixLowContrast = { fixLowContrast(lowContrastChecks) }
                            )
                        }
                    }
                } else {
                    // Portrait: Top Board Preview, Bottom Scrollable Settings
                    Column(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Top: Board Preview
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val boardSize = if (LocalWindowSizing.current.isLarge) {
                                minOf(screenMaxWidth - 32.dp, screenMaxHeight * 0.45f)
                            } else {
                                minOf(screenMaxWidth - 32.dp, 280.dp)
                            }
                            SudokuBoardCanvas(
                                board = previewBoard,
                                boardVersion = themeUpdateVersion + settingsVersion,
                                selectedRow = selectedRow,
                                selectedCol = selectedCol,
                                touchedRow = touchedRow,
                                touchedCol = touchedCol,
                                highlightedValue = highlightedValue,
                                sameValueHighlightMode = SameValueHighlightMode.NUMBERS_AND_MARK_VALUES,
                                highlightWrongValues = WrongValueHighlightMode.DIRECT,
                                highlightInvalidPencilMarks = true,
                                isEvenBoxColoringEnabled = isEvenBoxEnabled,
                                isBackgroundColorEnabled = true,
                                doubleMarksMode = DoubleMarksMode.WITH_CORNER,
                                onCellClicked = { r, c ->
                                    selectedRow = r
                                    selectedCol = c
                                    touchedRow = r
                                    touchedCol = c
                                    val cell = previewBoard.getCell(r, c)
                                    highlightedValue = cell.value
                                },
                                modifier = Modifier
                                    .size(boardSize)
                                    .aspectRatio(1f)
                            )
                        }

                        // Bottom: Scrollable Categories
                        val listState = rememberLazyListState()
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScrollIndicator(listState, LocalSudokuColors.current.uiTextSecondary)
                                .remoteInitialFocus(),
                            contentPadding = PaddingValues(
                                start = LocalWindowSizing.current.listSidePadding() - 16.dp,
                                end = LocalWindowSizing.current.listSidePadding() - 16.dp,
                                bottom = 24.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            renderColorCategoryItems(
                                isDark = isDark,
                                isEvenBoxEnabled = isEvenBoxEnabled,
                                currentBaseThemeCode = currentBaseThemeCode,
                                currentScheme = currentScheme,
                                settingsRepository = settingsRepository,
                                onOpenBaseThemePicker = { showBaseThemeDialog = true },
                                onToggleEvenBox = { enabled ->
                                    settingsRepository?.setEvenBoxColoringEnabled(isDark, enabled)
                                    themeUpdateVersion++
                                    onSettingsChanged()
                                },
                                onOpenCellColors = { showCellColorsDialog = true },
                                onColorItemClicked = { item -> activeColorItem = item },
                                lowContrastChecks = lowContrastChecks,
                                onFixLowContrast = { fixLowContrast(lowContrastChecks) }
                            )
                        }
                    }
                }
            }
        }
    }

    // Dialog: Color Picker for a specific setting
    activeColorItem?.let { item ->
        val fallbackColor = getFallbackColorForSuffix(item.suffix, currentScheme)
        val initialColor = settingsRepository?.getCustomColor(isDark, item.suffix, fallbackColor) ?: fallbackColor

        ColorPickerDialog(
            title = stringResource(item.title),
            initialColor = initialColor,
            allowAlpha = item.allowAlpha,
            onColorSelected = { selectedColor ->
                settingsRepository?.setCustomColor(isDark, item.suffix, selectedColor)
                reportedContrastChecks = settingsRepository?.getLowContrastChecks(isDark).orEmpty()
                    .filter { it.dependsOn(item.suffix) }
                themeUpdateVersion++
                onSettingsChanged()
                activeColorItem = null
            },
            onDismiss = { activeColorItem = null }
        )
    }

    if (reportedContrastChecks.isNotEmpty()) {
        LowContrastDialog(
            checks = reportedContrastChecks,
            onFix = {
                settingsRepository?.markLowContrastNoticeSeen(isDark)
                fixLowContrast(reportedContrastChecks)
                reportedContrastChecks = emptyList()
            },
            onKeep = {
                settingsRepository?.markLowContrastNoticeSeen(isDark)
                reportedContrastChecks = emptyList()
            }
        )
    }

    // Dialog: Base Theme Picker
    if (showBaseThemeDialog) {
        BaseThemePickerDialog(
            isDark = isDark,
            currentBaseThemeCode = currentBaseThemeCode,
            onThemeSelected = { newBaseCode ->
                settingsRepository?.setCustomBaseTheme(isDark, newBaseCode)
                themeUpdateVersion++
                onSettingsChanged()
            },
            onDismiss = { showBaseThemeDialog = false }
        )
    }

    // Dialog: Cell Coloring (Digits 1..9)
    if (showCellColorsDialog) {
        CellBackgroundColorsDialog(
            isDark = isDark,
            settingsRepository = settingsRepository,
            onColorsChanged = {
                themeUpdateVersion++
                onSettingsChanged()
            },
            onDismiss = { showCellColorsDialog = false }
        )
    }

    // Dialog: Copy from existing theme
    if (showCopyThemeDialog) {
        ThemePickerDialog(
            isDark = isDark,
            currentThemeCode = currentBaseThemeCode,
            onThemeSelected = { selectedCode ->
                settingsRepository?.copyCustomThemeFrom(isDark, selectedCode)
                themeUpdateVersion++
                onSettingsChanged()
                showCopyThemeDialog = false
            },
            onDismiss = { showCopyThemeDialog = false },
            themes = if (isDark) BuiltInDarkThemes else BuiltInLightThemes
        )
    }

    // Dialog: Create from single color
    if (showCreateFromColorDialog) {
        ColorPickerDialog(
            title = stringResource(Res.string.choose_base_color_for_theme),
            initialColor = currentScheme.cellSelectedBorder,
            allowAlpha = false,
            onColorSelected = { baseColor ->
                settingsRepository?.generateCustomThemeFromColor(isDark, baseColor)
                themeUpdateVersion++
                onSettingsChanged()
                showCreateFromColorDialog = false
            },
            onDismiss = { showCreateFromColorDialog = false }
        )
    }

    if (showExportDialog) {
        ExportThemeDialog(
            onExport = { name ->
                showExportDialog = false
                onExportTheme(name)
            },
            onDismiss = { showExportDialog = false }
        )
    }

    // Dialog: Reset Confirmation
    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            title = { Text(stringResource(Res.string.reset_custom_theme)) },
            text = { Text(stringResource(Res.string.reset_all_custom_colors_to_the_base_theme_default_colors)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        settingsRepository?.resetCustomTheme(isDark)
                        themeUpdateVersion++
                        onSettingsChanged()
                        showResetConfirmDialog = false
                    }
                ) {
                    Text(stringResource(Res.string.reset), color = Color(0xFFE53935), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirmDialog = false }) {
                    Text(stringResource(Res.string.cancel))
                }
            }
        )
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.renderColorCategoryItems(
    isDark: Boolean,
    isEvenBoxEnabled: Boolean,
    currentBaseThemeCode: String,
    currentScheme: SudokuColorScheme,
    settingsRepository: GameSettingsRepository?,
    onOpenBaseThemePicker: () -> Unit,
    onToggleEvenBox: (Boolean) -> Unit,
    onOpenCellColors: () -> Unit,
    onColorItemClicked: (ColorPreferenceItem) -> Unit,
    lowContrastChecks: List<ContrastCheck>,
    onFixLowContrast: () -> Unit
) {
    if (lowContrastChecks.isNotEmpty()) {
        item {
            CategoryCard(title = stringResource(Res.string.low_contrast_title), icon = SudokuIcons.Warning) {
                Text(
                    text = lowContrastMessage(lowContrastChecks),
                    fontSize = 13.sp,
                    color = currentScheme.uiText,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                )
                TextButton(onClick = onFixLowContrast) {
                    Text(
                        text = stringResource(Res.string.fix_automatically),
                        color = currentScheme.activeModeBackground,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    // 1. Primary Base Theme
    item {
        CategoryCard(title = stringResource(Res.string.base_theme_primary_color)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenBaseThemePicker)
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(Res.string.primary_base_theme),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = currentScheme.uiText
                    )
                    Text(
                        text = localizedThemeName(currentBaseThemeCode, currentBaseThemeCode.replaceFirstChar { it.uppercase() }),
                        fontSize = 13.sp,
                        color = currentScheme.uiTextSecondary
                    )
                }
                ThemeSwatchChip(colors = resolveSudokuColors(darkTheme = currentScheme.isDark, themeVariant = currentBaseThemeCode))
            }
            Text(
                text = stringResource(Res.string.primary_base_theme_summary),
                fontSize = 13.sp,
                color = currentScheme.uiTextSecondary,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }
    }

    // 2. Borders
    item {
        CategoryCard(title = stringResource(Res.string.borders)) {
            ColorSettingRow(
                title = stringResource(Res.string.cell_border_2),
                color = settingsRepository?.getCustomColor(isDark, "Line", currentScheme.gridLine) ?: currentScheme.gridLine,
                onClick = { onColorItemClicked(ColorPreferenceItem(Res.string.cell_border_2, "Line", allowAlpha = true)) }
            )
            ColorSettingRow(
                title = stringResource(Res.string.box_border_3x3),
                color = settingsRepository?.getCustomColor(isDark, "SectorLine", currentScheme.sectorLine) ?: currentScheme.sectorLine,
                onClick = { onColorItemClicked(ColorPreferenceItem(Res.string.box_border_3x3, "SectorLine", allowAlpha = true)) }
            )
        }
    }

    // 3. Editable Cells
    item {
        CategoryCard(title = stringResource(Res.string.editable_cells_2)) {
            ColorSettingRow(
                title = stringResource(Res.string.cell_value_text),
                color = settingsRepository?.getCustomColor(isDark, "ValueText", currentScheme.textValue) ?: currentScheme.textValue,
                onClick = { onColorItemClicked(ColorPreferenceItem(Res.string.editable_cell_value_text, "ValueText")) }
            )
            ColorSettingRow(
                title = stringResource(Res.string.pencil_marks_text_2),
                color = settingsRepository?.getCustomColor(isDark, "MarksText", currentScheme.textMark) ?: currentScheme.textMark,
                onClick = { onColorItemClicked(ColorPreferenceItem(Res.string.pencil_marks_text_2, "MarksText")) }
            )
            ColorSettingRow(
                title = stringResource(Res.string.secondary_pencil_marks_text),
                color = settingsRepository?.getCustomColor(isDark, "SecondaryMarksText", currentScheme.textSecondaryMark) ?: currentScheme.textSecondaryMark,
                onClick = { onColorItemClicked(ColorPreferenceItem(Res.string.secondary_pencil_marks_text, "SecondaryMarksText")) }
            )
            ColorSettingRow(
                title = stringResource(Res.string.cell_background),
                color = settingsRepository?.getCustomColor(isDark, "Background", currentScheme.cellBackground) ?: currentScheme.cellBackground,
                onClick = { onColorItemClicked(ColorPreferenceItem(Res.string.cell_background, "Background")) }
            )
        }
    }

    // 4. Given Clue Digits
    item {
        CategoryCard(title = stringResource(Res.string.given_clue_digits)) {
            ColorSettingRow(
                title = stringResource(Res.string.clue_value_text),
                color = settingsRepository?.getCustomColor(isDark, "GivenValueText", currentScheme.textGivenValue) ?: currentScheme.textGivenValue,
                onClick = { onColorItemClicked(ColorPreferenceItem(Res.string.clue_value_text, "GivenValueText")) }
            )
            ColorSettingRow(
                title = stringResource(Res.string.clue_background),
                color = settingsRepository?.getCustomColor(isDark, "GivenValueBackground", currentScheme.cellGivenBackground) ?: currentScheme.cellGivenBackground,
                onClick = { onColorItemClicked(ColorPreferenceItem(Res.string.clue_background, "GivenValueBackground")) }
            )
        }
    }

    // 5. Touched Cells
    item {
        CategoryCard(title = stringResource(Res.string.touched_row_column_block)) {
            ColorSettingRow(
                title = stringResource(Res.string.touched_value_text),
                color = settingsRepository?.getCustomColor(isDark, "TouchedText", currentScheme.textTouched) ?: currentScheme.textTouched,
                onClick = { onColorItemClicked(ColorPreferenceItem(Res.string.touched_value_text, "TouchedText")) }
            )
            ColorSettingRow(
                title = stringResource(Res.string.touched_pencil_marks_text),
                color = settingsRepository?.getCustomColor(isDark, "TouchedMarksText", currentScheme.textMarkTouched) ?: currentScheme.textMarkTouched,
                onClick = { onColorItemClicked(ColorPreferenceItem(Res.string.touched_pencil_marks_text, "TouchedMarksText")) }
            )
            ColorSettingRow(
                title = stringResource(Res.string.touched_background),
                color = settingsRepository?.getCustomColor(isDark, "TouchedBackground", currentScheme.cellTouchedBackground) ?: currentScheme.cellTouchedBackground,
                onClick = { onColorItemClicked(ColorPreferenceItem(Res.string.touched_background, "TouchedBackground", allowAlpha = true)) }
            )
        }
    }

    // 6. Selected Cell
    item {
        CategoryCard(title = stringResource(Res.string.selected_cell_frame)) {
            ColorSettingRow(
                title = stringResource(Res.string.selection_border_color),
                color = settingsRepository?.getCustomColor(isDark, "SelectedBackground", currentScheme.cellSelectedBorder) ?: currentScheme.cellSelectedBorder,
                onClick = { onColorItemClicked(ColorPreferenceItem(Res.string.selection_border_color, "SelectedBackground")) }
            )
        }
    }

    // 7. Highlighted Matching Numbers
    item {
        CategoryCard(title = stringResource(Res.string.matching_number_highlights)) {
            ColorSettingRow(
                title = stringResource(Res.string.highlighted_value_text),
                color = settingsRepository?.getCustomColor(isDark, "HighlightedText", currentScheme.textHighlighted) ?: currentScheme.textHighlighted,
                onClick = { onColorItemClicked(ColorPreferenceItem(Res.string.highlighted_value_text, "HighlightedText")) }
            )
            ColorSettingRow(
                title = stringResource(Res.string.highlighted_background),
                color = settingsRepository?.getCustomColor(isDark, "HighlightedBackground", currentScheme.cellHighlightedBackground) ?: currentScheme.cellHighlightedBackground,
                onClick = { onColorItemClicked(ColorPreferenceItem(Res.string.highlighted_background, "HighlightedBackground")) }
            )
            ColorSettingRow(
                title = stringResource(Res.string.highlighted_pencil_marks_text),
                color = settingsRepository?.getCustomColor(isDark, "HighlightedMarksText", currentScheme.textMarkHighlighted) ?: currentScheme.textMarkHighlighted,
                onClick = { onColorItemClicked(ColorPreferenceItem(Res.string.highlighted_pencil_marks_text, "HighlightedMarksText")) }
            )
            ColorSettingRow(
                title = stringResource(Res.string.pencil_marks_background_2),
                color = settingsRepository?.getCustomColor(isDark, "HighlightedMarksBackground", currentScheme.pencilMarksBackground) ?: currentScheme.pencilMarksBackground,
                onClick = { onColorItemClicked(ColorPreferenceItem(Res.string.pencil_marks_background_2, "HighlightedMarksBackground", allowAlpha = true)) }
            )
        }
    }

    // 8. Errors & Invalid Cells
    item {
        CategoryCard(title = stringResource(Res.string.errors_rule_conflicts)) {
            ColorSettingRow(
                title = stringResource(Res.string.error_value_text),
                color = settingsRepository?.getCustomColor(isDark, "TextError", currentScheme.textInvalid) ?: currentScheme.textInvalid,
                onClick = { onColorItemClicked(ColorPreferenceItem(Res.string.error_value_text, "TextError")) }
            )
            ColorSettingRow(
                title = stringResource(Res.string.error_cell_background),
                color = settingsRepository?.getCustomColor(isDark, "BackgroundError", currentScheme.cellInvalidBackground) ?: currentScheme.cellInvalidBackground,
                onClick = { onColorItemClicked(ColorPreferenceItem(Res.string.error_cell_background, "BackgroundError")) }
            )
        }
    }

    // 9. Even/Odd Box Shading
    item {
        CategoryCard(title = stringResource(Res.string.even_odd_box_shading)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onToggleEvenBox(!isEvenBoxEnabled) }
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(Res.string.alternating_boxes_shading),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = currentScheme.uiText
                    )
                    Text(
                        text = stringResource(Res.string.apply_custom_colors_to_alternating_3x3_boxes),
                        fontSize = 13.sp,
                        color = currentScheme.uiTextSecondary
                    )
                }
                Switch(
                    checked = isEvenBoxEnabled,
                    onCheckedChange = null,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = currentScheme.activeModeBackground,
                        checkedTrackColor = currentScheme.activeModeBackground.copy(alpha = 0.5f)
                    )
                )
            }

            if (isEvenBoxEnabled) {
                ColorSettingRow(
                    title = stringResource(Res.string.even_box_value_text),
                    color = settingsRepository?.getCustomColor(isDark, "EvenText", currentScheme.textEvenBoxValue) ?: currentScheme.textEvenBoxValue,
                    onClick = { onColorItemClicked(ColorPreferenceItem(Res.string.even_box_value_text, "EvenText")) }
                )
                ColorSettingRow(
                    title = stringResource(Res.string.even_box_pencil_marks_text),
                    color = settingsRepository?.getCustomColor(isDark, "EvenMarksText", currentScheme.textEvenBoxMark) ?: currentScheme.textEvenBoxMark,
                    onClick = { onColorItemClicked(ColorPreferenceItem(Res.string.even_box_pencil_marks_text, "EvenMarksText")) }
                )
                ColorSettingRow(
                    title = stringResource(Res.string.even_box_background),
                    color = settingsRepository?.getCustomColor(isDark, "EvenBackground", currentScheme.cellEvenBoxBackground) ?: currentScheme.cellEvenBoxBackground,
                    onClick = { onColorItemClicked(ColorPreferenceItem(Res.string.even_box_background, "EvenBackground")) }
                )
                ColorSettingRow(
                    title = stringResource(Res.string.even_box_clue_text),
                    color = settingsRepository?.getCustomColor(isDark, "EvenGivenValueText", currentScheme.textEvenBoxGivenValue) ?: currentScheme.textEvenBoxGivenValue,
                    onClick = { onColorItemClicked(ColorPreferenceItem(Res.string.even_box_clue_text, "EvenGivenValueText")) }
                )
                ColorSettingRow(
                    title = stringResource(Res.string.even_box_clue_background),
                    color = settingsRepository?.getCustomColor(isDark, "EvenGivenValueBackground", currentScheme.cellEvenBoxGivenBackground) ?: currentScheme.cellEvenBoxGivenBackground,
                    onClick = { onColorItemClicked(ColorPreferenceItem(Res.string.even_box_clue_background, "EvenGivenValueBackground")) }
                )
            }
        }
    }

    // 10. Keypad
    item {
        CategoryCard(title = stringResource(Res.string.keypad)) {
            KeypadColorsPreview(modifier = Modifier.align(Alignment.CenterHorizontally).padding(vertical = 4.dp).testTag(KEYPAD_PREVIEW_TAG))
            ColorSettingRow(
                title = stringResource(Res.string.keypad_text),
                color = currentScheme.keypadText,
                onClick = { onColorItemClicked(ColorPreferenceItem(Res.string.keypad_text, "KeypadText")) }
            )
            ColorSettingRow(
                title = stringResource(Res.string.keypad_background),
                color = currentScheme.keypadBackground,
                onClick = { onColorItemClicked(ColorPreferenceItem(Res.string.keypad_background, "KeypadBackground")) }
            )
            ColorSettingRow(
                title = stringResource(Res.string.selected_keys),
                color = currentScheme.selectedKey,
                onClick = { onColorItemClicked(ColorPreferenceItem(Res.string.selected_keys, "KeypadSelected")) }
            )
        }
    }

    // 11. Cell Coloring Mode
    item {
        CategoryCard(title = stringResource(Res.string.cell_coloring)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenCellColors)
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(Res.string.cell_background_colors),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = currentScheme.uiText
                    )
                    Text(
                        text = stringResource(Res.string.customize_colors_for_cell_coloring_digits_19),
                        fontSize = 13.sp,
                        color = currentScheme.uiTextSecondary
                    )
                }
                Text(
                    text = "›",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = currentScheme.uiTextSecondary
                )
            }
        }
    }
}

@Composable
private fun CategoryCard(
    title: String,
    icon: ImageVector? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalSudokuColors.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.keypadButtonBackground)
            .padding(12.dp)
    ) {
        val titleModifier = Modifier.padding(bottom = 6.dp)
        if (icon != null) {
            IconLabel(icon, title, titleModifier, colors.activeModeBackground, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        } else {
            Text(text = title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colors.activeModeBackground, modifier = titleModifier)
        }
        content()
    }
}

@Composable
private fun ColorSettingRow(
    title: String,
    color: Color,
    onClick: () -> Unit
) {
    val colors = LocalSudokuColors.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = colors.uiText,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(color)
                .border(1.5.dp, colors.gridLine, CircleShape)
        )
    }
}

private fun getFallbackColorForSuffix(suffix: String, fallback: SudokuColorScheme): Color {
    return when (suffix) {
        "Line" -> fallback.gridLine
        "SectorLine" -> fallback.sectorLine
        "ValueText" -> fallback.textValue
        "MarksText" -> fallback.textMark
        "SecondaryMarksText" -> fallback.textSecondaryMark
        "Background" -> fallback.cellBackground
        "GivenValueText" -> fallback.textGivenValue
        "GivenValueBackground" -> fallback.cellGivenBackground
        "TouchedText" -> fallback.textTouched
        "TouchedMarksText" -> fallback.textMarkTouched
        "TouchedBackground" -> fallback.cellTouchedBackground
        "SelectedBackground" -> fallback.cellSelectedBorder
        "HighlightedText" -> fallback.textHighlighted
        "HighlightedBackground" -> fallback.cellHighlightedBackground
        "HighlightedMarksText" -> fallback.textMarkHighlighted
        "HighlightedMarksBackground" -> fallback.pencilMarksBackground
        "TextError" -> fallback.textInvalid
        "BackgroundError" -> fallback.cellInvalidBackground
        "EvenText" -> fallback.textEvenBoxValue
        "EvenMarksText" -> fallback.textEvenBoxMark
        "EvenBackground" -> fallback.cellEvenBoxBackground
        "EvenGivenValueText" -> fallback.textEvenBoxGivenValue
        "EvenGivenValueBackground" -> fallback.cellEvenBoxGivenBackground
        "KeypadBackground" -> fallback.keypadBackground
        "KeypadText" -> fallback.keypadText
        "KeypadSelected" -> fallback.selectedKey
        else -> Color.Gray
    }
}
