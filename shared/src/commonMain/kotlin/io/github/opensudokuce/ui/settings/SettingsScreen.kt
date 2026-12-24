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

package io.github.opensudokuce.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.lazy.rememberLazyListState
import io.github.opensudokuce.ui.common.IconLabel
import io.github.opensudokuce.ui.common.localizedThemeName
import io.github.opensudokuce.ui.common.verticalScrollIndicator
import io.github.opensudokuce.ui.common.listContentPadding
import io.github.opensudokuce.game.nextstep.HintLevels
import io.github.opensudokuce.gui.settings.DigitCountMode
import io.github.opensudokuce.gui.settings.DoubleMarksMode
import io.github.opensudokuce.gui.settings.ImportStrategy
import io.github.opensudokuce.gui.settings.InputMethodMode
import io.github.opensudokuce.gui.settings.SameValueHighlightMode
import io.github.opensudokuce.gui.settings.TapSafetyZone
import io.github.opensudokuce.gui.settings.TapSafetyZoneMode
import io.github.opensudokuce.gui.settings.MistakeDelay
import io.github.opensudokuce.gui.settings.TouchHighlight
import io.github.opensudokuce.gui.settings.WrongValueHighlightMode
import io.github.opensudokuce.settings.GameSettingsRepository
import io.github.opensudokuce.settings.THEME_AMOLED
import io.github.opensudokuce.settings.THEME_OPENSUDOKU
import io.github.opensudokuce.settings.UI_MODE_DARK
import io.github.opensudokuce.settings.UI_MODE_LIGHT
import io.github.opensudokuce.settings.UI_MODE_SYSTEM
import io.github.opensudokuce.ui.common.OpenSudokuTopBar
import io.github.opensudokuce.ui.common.localizedImportStrategySummary
import io.github.opensudokuce.ui.control.SudokuIcons
import io.github.opensudokuce.ui.dialog.ThemePickerDialog
import io.github.opensudokuce.ui.dialog.ThemeSwatchChip
import io.github.opensudokuce.ui.theme.BuiltInDarkThemes
import io.github.opensudokuce.ui.theme.BuiltInLightThemes
import io.github.opensudokuce.ui.theme.LocalSudokuColors
import io.github.opensudokuce.ui.theme.SudokuColorScheme
import io.github.opensudokuce.ui.theme.getAvailableThemes
import io.github.opensudokuce.ui.theme.getContrastingContentColor
import io.github.opensudokuce.ui.tv.rememberRemoteRow
import io.github.opensudokuce.ui.tv.remoteInitialFocus
import io.github.opensudokuce.ui.tv.remoteRow
import io.github.opensudokuce.ui.tv.remoteRowButton
import opensudoku.shared.generated.resources.Res
import org.jetbrains.compose.resources.stringResource
import opensudoku.shared.generated.resources.abc
import opensudoku.shared.generated.resources.appearance_themes
import opensudoku.shared.generated.resources.auto_remove_pencil_marks
import opensudoku.shared.generated.resources.reject_clashing_digits
import opensudoku.shared.generated.resources.reject_clashing_digits_summary
import opensudoku.shared.generated.resources.tap_safety_zone
import opensudoku.shared.generated.resources.tap_safety_zone_large
import opensudoku.shared.generated.resources.tap_safety_zone_off
import opensudoku.shared.generated.resources.tap_safety_zone_off_summary
import opensudoku.shared.generated.resources.tap_safety_zone_dead
import opensudoku.shared.generated.resources.tap_safety_zone_dead_summary
import opensudoku.shared.generated.resources.tap_safety_zone_large_summary
import opensudoku.shared.generated.resources.tap_safety_zone_mode
import opensudoku.shared.generated.resources.tap_safety_zone_small_summary
import opensudoku.shared.generated.resources.tap_safety_zone_smart
import opensudoku.shared.generated.resources.tap_safety_zone_smart_summary
import opensudoku.shared.generated.resources.tap_safety_zone_small
import opensudoku.shared.generated.resources.tap_safety_zone_summary
import opensudoku.shared.generated.resources.board_symbols_2
import opensudoku.shared.generated.resources.cell_background_coloring
import opensudoku.shared.generated.resources.cell_first
import opensudoku.shared.generated.resources.cell_first_select_on_cell_tap
import opensudoku.shared.generated.resources.choose_how_matching_pencil_marks_are_highlighted
import opensudoku.shared.generated.resources.count_and_display_number_of_incorrect_inputs
import opensudoku.shared.generated.resources.dark_theme_palette
import opensudoku.shared.generated.resources.default_hint_detail
import opensudoku.shared.generated.resources.default_import_strategy
import opensudoku.shared.generated.resources.default_input_method
import opensudoku.shared.generated.resources.digit_first
import opensudoku.shared.generated.resources.digit_first_insert_on_tap
import opensudoku.shared.generated.resources.dim_numbers_on_keypad_once_all_9_are_placed
import opensudoku.shared.generated.resources.display
import opensudoku.shared.generated.resources.edit
import opensudoku.shared.generated.resources.enable_9_color_pastel_palette_for_cell_marking_and_advanced_solving_techniques
import opensudoku.shared.generated.resources.enable_hints
import opensudoku.shared.generated.resources.erase_pencil_marks_in_row_column_and_block_when_digit_is_placed
import opensudoku.shared.generated.resources.experimental_features
import opensudoku.shared.generated.resources.experimental_features_summary
import opensudoku.shared.generated.resources.gameplay_highlighting
import opensudoku.shared.generated.resources.haptic_feedback
import opensudoku.shared.generated.resources.highlight_completed_numbers
import opensudoku.shared.generated.resources.highlight_conflicting_pencil_marks_in_row_column_or_block
import opensudoku.shared.generated.resources.highlight_incorrect_values
import opensudoku.shared.generated.resources.highlight_wrong_values_conflicts
import opensudoku.shared.generated.resources.highlight_wrong_values_conflicts_summary
import opensudoku.shared.generated.resources.highlight_wrong_values_mistakes_summary
import opensudoku.shared.generated.resources.highlight_wrong_values_summary
import opensudoku.shared.generated.resources.mistakes
import opensudoku.shared.generated.resources.secondary_pencil_marks_summary
import opensudoku.shared.generated.resources.highlight_wrong_values_off_summary
import opensudoku.shared.generated.resources.mistake_delay_seconds
import opensudoku.shared.generated.resources.mistake_delay_summary
import opensudoku.shared.generated.resources.keep_touched_highlight
import opensudoku.shared.generated.resources.touched_highlight_row_column
import opensudoku.shared.generated.resources.touched_highlight_row_column_box
import opensudoku.shared.generated.resources.touched_highlight_summary
import opensudoku.shared.generated.resources.same_value_highlighting
import opensudoku.shared.generated.resources.board_value_selected_highlighting_summary
import opensudoku.shared.generated.resources.highlight_touched_cell_2
import opensudoku.shared.generated.resources.hints_assistance
import opensudoku.shared.generated.resources.import_export
import opensudoku.shared.generated.resources.import_strategy_clean_name
import opensudoku.shared.generated.resources.input_method
import opensudoku.shared.generated.resources.keep_screen_awake
import opensudoku.shared.generated.resources.keypad_highlighting_summary
import opensudoku.shared.generated.resources.light_theme_palette
import opensudoku.shared.generated.resources.no_duplicates
import opensudoku.shared.generated.resources.none_0_dp
import opensudoku.shared.generated.resources.open_puzzle_folders_directly_on_application_launch
import opensudoku.shared.generated.resources.play_audio_feedback_for_mistakes_completed_digits_and_puzzle_completion
import opensudoku.shared.generated.resources.popup_2
import opensudoku.shared.generated.resources.popup_pop_up_on_cell_tap
import opensudoku.shared.generated.resources.prevent_screen_timeout_while_playing_a_puzzle
import opensudoku.shared.generated.resources.scan_puzzle_with_camera
import opensudoku.shared.generated.resources.screen_border_inset
import opensudoku.shared.generated.resources.secondary_marks_corners_first
import opensudoku.shared.generated.resources.secondary_marks_off
import opensudoku.shared.generated.resources.secondary_marks_positional
import opensudoku.shared.generated.resources.secondary_marks_positional_summary
import opensudoku.shared.generated.resources.secondary_marks_corners_first_summary
import opensudoku.shared.generated.resources.secondary_pencil_marks
import opensudoku.shared.generated.resources.secondary_pencil_marks_disabled
import opensudoku.shared.generated.resources.select_cell_first_then_choose_digit_from_keypad
import opensudoku.shared.generated.resources.select_digit_first_then_tap_cells_to_fill
import opensudoku.shared.generated.resources.select_symbol_set_used_to_represent_digits_1_through_9
import opensudoku.shared.generated.resources.settings
import opensudoku.shared.generated.resources.show_counts_of_remaining_digits_below_keypad
import opensudoku.shared.generated.resources.show_number_totals_summary
import opensudoku.shared.generated.resources.digit_count_placed
import opensudoku.shared.generated.resources.digit_count_remaining
import opensudoku.shared.generated.resources.show_hint_recommendations_and_solving_guidance_during_gameplay
import opensudoku.shared.generated.resources.show_hints
import opensudoku.shared.generated.resources.show_hints_summary
import opensudoku.shared.generated.resources.show_mistake_counter_2
import opensudoku.shared.generated.resources.show_number_totals
import opensudoku.shared.generated.resources.show_time
import opensudoku.shared.generated.resources.skip_title_screen
import opensudoku.shared.generated.resources.sound
import opensudoku.shared.generated.resources.sound_haptics
import opensudoku.shared.generated.resources.standard_8_dp
import opensudoku.shared.generated.resources.sync
import opensudoku.shared.generated.resources.system
import opensudoku.shared.generated.resources.tactile_feedback_on_button_presses_and_puzzle_completion
import opensudoku.shared.generated.resources.tap_a_cell_to_open_radial_pop_up_dial
import opensudoku.shared.generated.resources.text_1_nudge
import opensudoku.shared.generated.resources.text_2_values
import opensudoku.shared.generated.resources.text_3_cells
import opensudoku.shared.generated.resources.text_4_full
import opensudoku.shared.generated.resources.theme_default
import opensudoku.shared.generated.resources.theme_light
import opensudoku.shared.generated.resources.theme_mode
import opensudoku.shared.generated.resources.track_and_show_elapsed_time_during_gameplay
import opensudoku.shared.generated.resources.values_and_pencil_marks
import opensudoku.shared.generated.resources.highlight_cells_containing_selected_cell_value
import opensudoku.shared.generated.resources.highlight_cells_and_marks_matching_selected_cell_value
import opensudoku.shared.generated.resources.values_only_2
import opensudoku.shared.generated.resources.whole_cells_2
import opensudoku.shared.generated.resources.wide_16_dp

@Composable
fun SettingsScreen(
    settingsRepository: GameSettingsRepository?,
    onNavigateBack: () -> Unit,
    onSettingsChanged: () -> Unit = {},
    onNavigateToCustomTheme: ((isDark: Boolean) -> Unit)? = null,
    isScanPuzzleAvailable: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = LocalSudokuColors.current

    var uiMode by remember {
        mutableStateOf(settingsRepository?.uiMode ?: UI_MODE_SYSTEM)
    }
    var lightTheme by remember {
        mutableStateOf(settingsRepository?.theme ?: THEME_OPENSUDOKU)
    }
    var darkTheme by remember {
        mutableStateOf(settingsRepository?.darkTheme ?: THEME_AMOLED)
    }

    var showLightThemePicker by remember { mutableStateOf(false) }
    var showDarkThemePicker by remember { mutableStateOf(false) }

    val currentLightThemeDef = getAvailableThemes(false, settingsRepository).firstOrNull { it.code == lightTheme } ?: BuiltInLightThemes.first()

    val currentDarkThemeDef = getAvailableThemes(true, settingsRepository).firstOrNull { it.code == darkTheme } ?: BuiltInDarkThemes.first()

    var activeInputMethod by remember {
        mutableStateOf(settingsRepository?.activeInputMethod ?: InputMethodMode.CONTROL_PANEL)
    }
    var isControlPanelEnabled by remember {
        mutableStateOf(settingsRepository?.isControlPanelEnabled ?: true)
    }
    var isInsertOnTapEnabled by remember {
        mutableStateOf(settingsRepository?.isInsertOnTapEnabled ?: true)
    }
    var isPopupEnabled by remember {
        mutableStateOf(settingsRepository?.isPopupEnabled ?: true)
    }

    var showTime by remember {
        mutableStateOf(settingsRepository?.isShowTime ?: true)
    }
    var showMistakes by remember {
        mutableStateOf(settingsRepository?.isShowMistakeCounter ?: true)
    }
    var digitCountMode by remember {
        mutableStateOf(settingsRepository?.digitCountMode ?: DigitCountMode.OFF)
    }
    var mistakeDelay by remember {
        mutableStateOf(settingsRepository?.mistakeDelay ?: MistakeDelay.OFF)
    }
    var touchHighlight by remember {
        mutableStateOf(settingsRepository?.touchHighlight ?: TouchHighlight.ROW_COLUMN)
    }
    var isTouchHighlightKept by remember {
        mutableStateOf(settingsRepository?.isTouchHighlightKept ?: false)
    }
    var boardValueHighlightingEnabled by remember {
        mutableStateOf(settingsRepository?.isHighlightSimilar ?: true)
    }
    var highlightStyle by remember {
        mutableStateOf(settingsRepository?.sameValueHighlightStyle ?: SameValueHighlightMode.NUMBERS_AND_MARK_VALUES)
    }
    var keypadHighlightingEnabled by remember {
        mutableStateOf(settingsRepository?.isKeypadHighlightingEnabled ?: true)
    }
    var lastPencilMarkStyle by remember {
        mutableStateOf(
            if (highlightStyle == SameValueHighlightMode.NUMBERS_AND_MARK_CELLS) {
                SameValueHighlightMode.NUMBERS_AND_MARK_CELLS
            } else {
                SameValueHighlightMode.NUMBERS_AND_MARK_VALUES
            }
        )
    }
    var doubleMarksMode by remember {
        mutableStateOf(settingsRepository?.doubleMarksMode ?: DoubleMarksMode.SINGLE)
    }
    var selectedFont by remember {
        mutableStateOf(settingsRepository?.selectedFont ?: "123456789")
    }
    var validatePencilMarks by remember {
        mutableStateOf(settingsRepository?.isValidatePencilMarks ?: false)
    }
    var showHints by remember {
        mutableStateOf(settingsRepository?.isShowHints ?: true)
    }
    var showTutorial by remember {
        mutableStateOf(settingsRepository?.isShowTutorial ?: true)
    }
    var highlightCompleted by remember {
        mutableStateOf(settingsRepository?.isHighlightCompletedValues ?: true)
    }
    var highlightWrong by remember {
        mutableStateOf(settingsRepository?.highlightWrongValues ?: WrongValueHighlightMode.INDIRECT)
    }
    var removeMarksOnInput by remember {
        mutableStateOf(settingsRepository?.isRemoveMarksOnInput ?: true)
    }
    var tapSafetyZone by remember {
        mutableStateOf(settingsRepository?.tapSafetyZone ?: TapSafetyZone.OFF)
    }
    var tapSafetyZoneMode by remember {
        mutableStateOf(settingsRepository?.tapSafetyZoneMode ?: TapSafetyZoneMode.DEAD_ZONE)
    }
    var isClashingDigitRejected by remember {
        mutableStateOf(settingsRepository?.isClashingDigitRejected ?: false)
    }

    var skipTitleScreen by remember {
        mutableStateOf(settingsRepository?.isShowPuzzleListOnStartup ?: false)
    }
    var keepScreenOn by remember {
        mutableStateOf(settingsRepository?.keepScreenOn ?: true)
    }
    var screenBorderSize by remember {
        mutableStateOf(settingsRepository?.screenBorderSize ?: 0)
    }
    var bellEnabled by remember {
        mutableStateOf(settingsRepository?.bellEnabled ?: false)
    }
    var hapticFeedbackEnabled by remember {
        mutableStateOf(settingsRepository?.isHapticFeedbackEnabled ?: true)
    }
    var defaultHintLevel by remember {
        mutableStateOf(settingsRepository?.defaultHintLevel ?: HintLevels.LEVEL1)
    }
    var isCellColoringEnabled by remember {
        mutableStateOf(settingsRepository?.isBackgroundColorEnabled ?: true)
    }
    var importStrategy by remember {
        mutableStateOf(settingsRepository?.importStrategy ?: ImportStrategy.NO_DUPLICATES)
    }
    var scanPuzzleEnabled by remember {
        mutableStateOf(settingsRepository?.isScanPuzzleEnabled ?: false)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.background,
        topBar = {
            OpenSudokuTopBar(
                title = stringResource(Res.string.settings),
                onNavigateBack = onNavigateBack
            )
        }
    ) { paddingValues ->
        val listState = rememberLazyListState()
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScrollIndicator(listState, colors.uiTextSecondary, isInside = true)
                .remoteInitialFocus(),
            contentPadding = listContentPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // --- APPEARANCE & THEMES ---
            item {
                SectionHeader(stringResource(Res.string.appearance_themes))
            }

            // Theme mode with its light and dark palettes
            item {
                SettingsGroup {
                    SegmentedPickerRow(
                        grouped = true,
                        title = stringResource(Res.string.theme_mode),
                        options = listOf(
                            UI_MODE_SYSTEM to stringResource(Res.string.system),
                            UI_MODE_LIGHT to stringResource(Res.string.theme_light),
                            UI_MODE_DARK to stringResource(Res.string.theme_default)
                        ),
                        selected = uiMode,
                        onSelectedChange = { newMode ->
                            uiMode = newMode
                            settingsRepository?.uiMode = newMode
                            onSettingsChanged()
                        }
                    )

                    // Light Theme Variant
                    if (uiMode == UI_MODE_SYSTEM || uiMode == UI_MODE_LIGHT) {
                        val isCustomLight = currentLightThemeDef.code == "custom_light"
                        SettingsDivider()
                        SettingThemePickerRow(
                            title = stringResource(Res.string.light_theme_palette),
                            selectedThemeName = localizedThemeName(currentLightThemeDef.code, currentLightThemeDef.name),
                            colorsForTheme = currentLightThemeDef.colors,
                            onClick = { showLightThemePicker = true },
                            onEditClick = if (isCustomLight && onNavigateToCustomTheme != null) {
                                { onNavigateToCustomTheme(false) }
                            } else null
                        )
                    }

                    // Dark Theme Variant
                    if (uiMode == UI_MODE_SYSTEM || uiMode == UI_MODE_DARK) {
                        val isCustomDark = currentDarkThemeDef.code == "custom_dark"
                        SettingsDivider()
                        SettingThemePickerRow(
                            title = stringResource(Res.string.dark_theme_palette),
                            selectedThemeName = localizedThemeName(currentDarkThemeDef.code, currentDarkThemeDef.name),
                            colorsForTheme = currentDarkThemeDef.colors,
                            onClick = { showDarkThemePicker = true },
                            onEditClick = if (isCustomDark && onNavigateToCustomTheme != null) {
                                { onNavigateToCustomTheme(true) }
                            } else null
                        )
                    }
                }
            }

            // --- GAMEPLAY RULES ---
            item {
                SectionHeader(stringResource(Res.string.gameplay_highlighting))
            }

            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.keypadButtonBackground)
                        .padding(14.dp)
                ) {
                    Text(
                        text = stringResource(Res.string.highlight_incorrect_values),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.uiText
                    )

                    HighlightCardDivider()

                    Text(
                        text = stringResource(Res.string.highlight_wrong_values_summary),
                        fontSize = 12.sp,
                        lineHeight = 15.sp,
                        color = colors.keypadButtonContent.copy(alpha = 0.7f)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    HighlightOptionRow(
                        options = listOf(
                            WrongValueHighlightMode.OFF to stringResource(Res.string.secondary_marks_off),
                            WrongValueHighlightMode.DIRECT to stringResource(Res.string.highlight_wrong_values_conflicts),
                            WrongValueHighlightMode.INDIRECT to stringResource(Res.string.mistakes)
                        ),
                        selected = highlightWrong,
                        onSelect = { newMode ->
                            highlightWrong = newMode
                            settingsRepository?.highlightWrongValues = newMode
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = when (highlightWrong) {
                            WrongValueHighlightMode.OFF -> stringResource(Res.string.highlight_wrong_values_off_summary)
                            WrongValueHighlightMode.DIRECT -> stringResource(Res.string.highlight_wrong_values_conflicts_summary)
                            WrongValueHighlightMode.INDIRECT -> stringResource(Res.string.highlight_wrong_values_mistakes_summary)
                        },
                        fontSize = 12.sp,
                        lineHeight = 15.sp,
                        color = colors.keypadButtonContent.copy(alpha = 0.7f)
                    )

                    if (highlightWrong != WrongValueHighlightMode.OFF) {
                        HighlightCardDivider()

                        Text(
                            text = stringResource(Res.string.mistake_delay_summary),
                            fontSize = 12.sp,
                            lineHeight = 15.sp,
                            color = colors.keypadButtonContent.copy(alpha = 0.7f)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        HighlightOptionRow(
                            options = MistakeDelay.entries.map { delay ->
                                delay to if (delay == MistakeDelay.OFF) stringResource(Res.string.secondary_marks_off)
                                else stringResource(Res.string.mistake_delay_seconds, delay.seconds)
                            },
                            selected = mistakeDelay,
                            onSelect = { newDelay ->
                                mistakeDelay = newDelay
                                settingsRepository?.mistakeDelay = newDelay
                                onSettingsChanged()
                            }
                        )
                    }

                    HighlightCardDivider()

                    HighlightToggleRow(
                        text = stringResource(Res.string.highlight_conflicting_pencil_marks_in_row_column_or_block),
                        checked = validatePencilMarks,
                        onToggle = {
                            validatePencilMarks = !validatePencilMarks
                            settingsRepository?.isValidatePencilMarks = validatePencilMarks
                            onSettingsChanged()
                        }
                    )
                }
            }

            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.keypadButtonBackground)
                        .padding(14.dp)
                ) {
                    Text(
                        text = stringResource(Res.string.highlight_touched_cell_2),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.uiText
                    )

                    HighlightCardDivider()

                    Text(
                        text = stringResource(Res.string.touched_highlight_summary),
                        fontSize = 12.sp,
                        lineHeight = 15.sp,
                        color = colors.keypadButtonContent.copy(alpha = 0.7f)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    HighlightOptionRow(
                        options = listOf(
                            TouchHighlight.OFF to stringResource(Res.string.secondary_marks_off),
                            TouchHighlight.ROW_COLUMN to stringResource(Res.string.touched_highlight_row_column),
                            TouchHighlight.ROW_COLUMN_BOX to stringResource(Res.string.touched_highlight_row_column_box)
                        ),
                        selected = touchHighlight,
                        onSelect = { newHighlight ->
                            touchHighlight = newHighlight
                            settingsRepository?.touchHighlight = newHighlight
                            onSettingsChanged()
                        }
                    )

                    if (touchHighlight != TouchHighlight.OFF) {
                        HighlightCardDivider()
                        HighlightToggleRow(
                            text = stringResource(Res.string.keep_touched_highlight),
                            checked = isTouchHighlightKept,
                            onToggle = {
                                isTouchHighlightKept = !isTouchHighlightKept
                                settingsRepository?.isTouchHighlightKept = isTouchHighlightKept
                                onSettingsChanged()
                            }
                        )
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.keypadButtonBackground)
                        .padding(14.dp)
                ) {
                    Text(
                        text = stringResource(Res.string.same_value_highlighting),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.uiText
                    )

                    HighlightCardDivider()

                    HighlightToggleRow(
                        text = stringResource(Res.string.keypad_highlighting_summary),
                        checked = keypadHighlightingEnabled,
                        onToggle = {
                            keypadHighlightingEnabled = !keypadHighlightingEnabled
                            settingsRepository?.isKeypadHighlightingEnabled = keypadHighlightingEnabled
                            onSettingsChanged()
                        }
                    )

                    HighlightCardDivider()

                    HighlightToggleRow(
                        text = stringResource(Res.string.board_value_selected_highlighting_summary),
                        checked = boardValueHighlightingEnabled,
                        onToggle = {
                            boardValueHighlightingEnabled = !boardValueHighlightingEnabled
                            settingsRepository?.isHighlightSimilar = boardValueHighlightingEnabled
                            onSettingsChanged()
                        }
                    )

                    if (keypadHighlightingEnabled || boardValueHighlightingEnabled) {
                        val isPencilMarksStyle = highlightStyle != SameValueHighlightMode.NUMBERS

                        HighlightCardDivider()

                        Text(
                            text = if (isPencilMarksStyle) {
                                stringResource(Res.string.highlight_cells_and_marks_matching_selected_cell_value)
                            } else {
                                stringResource(Res.string.highlight_cells_containing_selected_cell_value)
                            },
                            fontSize = 12.sp,
                            lineHeight = 15.sp,
                            color = colors.keypadButtonContent.copy(alpha = 0.7f)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        HighlightOptionRow(
                            options = listOf(
                                false to stringResource(Res.string.values_only_2),
                                true to stringResource(Res.string.values_and_pencil_marks)
                            ),
                            selected = isPencilMarksStyle,
                            onSelect = { pencilMarks ->
                                val newStyle = if (pencilMarks) lastPencilMarkStyle else SameValueHighlightMode.NUMBERS
                                highlightStyle = newStyle
                                settingsRepository?.sameValueHighlightStyle = newStyle
                                onSettingsChanged()
                            }
                        )

                        if (isPencilMarksStyle) {
                            HighlightCardDivider()
                            Text(
                                text = stringResource(Res.string.choose_how_matching_pencil_marks_are_highlighted),
                                fontSize = 12.sp,
                                lineHeight = 15.sp,
                                color = colors.keypadButtonContent.copy(alpha = 0.7f)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            HighlightOptionRow(
                                options = listOf(
                                    SameValueHighlightMode.NUMBERS_AND_MARK_VALUES to stringResource(Res.string.values_only_2),
                                    SameValueHighlightMode.NUMBERS_AND_MARK_CELLS to stringResource(Res.string.whole_cells_2)
                                ),
                                selected = highlightStyle,
                                onSelect = { style ->
                                    lastPencilMarkStyle = style
                                    highlightStyle = style
                                    settingsRepository?.sameValueHighlightStyle = style
                                    onSettingsChanged()
                                }
                            )
                        }
                    }
                }
            }

            item {
                SegmentedPickerRow(
                    title = stringResource(Res.string.secondary_pencil_marks),
                    subtitle = stringResource(Res.string.secondary_pencil_marks_summary),
                    selectedDescription = when (doubleMarksMode) {
                        DoubleMarksMode.SINGLE -> stringResource(Res.string.secondary_pencil_marks_disabled)
                        DoubleMarksMode.WITH_POSITIONAL -> stringResource(Res.string.secondary_marks_positional_summary)
                        DoubleMarksMode.WITH_CORNER -> stringResource(Res.string.secondary_marks_corners_first_summary)
                    },
                    options = listOf(
                        DoubleMarksMode.SINGLE to stringResource(Res.string.secondary_marks_off),
                        DoubleMarksMode.WITH_POSITIONAL to stringResource(Res.string.secondary_marks_positional),
                        DoubleMarksMode.WITH_CORNER to stringResource(Res.string.secondary_marks_corners_first)
                    ),
                    selected = doubleMarksMode,
                    onSelectedChange = { newMode ->
                        doubleMarksMode = newMode
                        settingsRepository?.doubleMarksMode = newMode
                    }
                )
            }

            item {
                SegmentedPickerRow(
                    title = stringResource(Res.string.board_symbols_2),
                    subtitle = stringResource(Res.string.select_symbol_set_used_to_represent_digits_1_through_9),
                    options = listOf(
                        "123456789" to "123",
                        "ABCDEFGHI" to stringResource(Res.string.abc),
                        "١٢٣٤٥٦٧٨٩" to "١٢٣",
                        "一二三四五六七八九" to "一二三",
                        "αβγδεζηθι" to "αβγ"
                    ),
                    selected = selectedFont,
                    onSelectedChange = { newFont ->
                        selectedFont = newFont
                        settingsRepository?.selectedFont = newFont
                    }
                )
            }

            item {
                SettingSwitchRow(
                    title = stringResource(Res.string.highlight_completed_numbers),
                    subtitle = stringResource(Res.string.dim_numbers_on_keypad_once_all_9_are_placed),
                    checked = highlightCompleted,
                    onCheckedChange = { checked ->
                        highlightCompleted = checked
                        settingsRepository?.isHighlightCompletedValues = checked
                        onSettingsChanged()
                    }
                )
            }

            item {
                SettingSwitchRow(
                    title = stringResource(Res.string.auto_remove_pencil_marks),
                    subtitle = stringResource(Res.string.erase_pencil_marks_in_row_column_and_block_when_digit_is_placed),
                    checked = removeMarksOnInput,
                    onCheckedChange = { checked ->
                        removeMarksOnInput = checked
                        settingsRepository?.isRemoveMarksOnInput = checked
                        onSettingsChanged()
                    }
                )
            }

            item {
                SettingSwitchRow(
                    title = stringResource(Res.string.cell_background_coloring),
                    subtitle = stringResource(Res.string.enable_9_color_pastel_palette_for_cell_marking_and_advanced_solving_techniques),
                    checked = isCellColoringEnabled,
                    onCheckedChange = { checked ->
                        isCellColoringEnabled = checked
                        settingsRepository?.isBackgroundColorEnabled = checked
                        onSettingsChanged()
                    }
                )
            }

            // --- INPUT METHOD ---
            item {
                SectionHeader(stringResource(Res.string.input_method))
            }

            item {
                SettingsGroup {
                    SegmentedPickerRow(
                        grouped = true,
                        title = stringResource(Res.string.default_input_method),
                        options = listOf(
                            InputMethodMode.CONTROL_PANEL to stringResource(Res.string.cell_first),
                            InputMethodMode.INSERT_ON_TAP to stringResource(Res.string.digit_first),
                            InputMethodMode.POPUP_DIAL to stringResource(Res.string.popup_2)
                        ),
                        selected = activeInputMethod,
                        isOptionEnabled = { mode ->
                            when (mode) {
                                InputMethodMode.CONTROL_PANEL -> isControlPanelEnabled
                                InputMethodMode.INSERT_ON_TAP -> isInsertOnTapEnabled
                                InputMethodMode.POPUP_DIAL -> isPopupEnabled
                            }
                        },
                        onSelectedChange = { newMode ->
                            activeInputMethod = newMode
                            settingsRepository?.activeInputMethod = newMode
                            onSettingsChanged()
                        }
                    )

                    SettingsDivider()
                    SettingSwitchRow(
                        grouped = true,
                        title = stringResource(Res.string.cell_first_select_on_cell_tap),
                        subtitle = stringResource(Res.string.select_cell_first_then_choose_digit_from_keypad),
                        checked = isControlPanelEnabled,
                        enabled = !isControlPanelEnabled || isInsertOnTapEnabled || isPopupEnabled,
                        onCheckedChange = { checked ->
                            if (checked || isInsertOnTapEnabled || isPopupEnabled) {
                                isControlPanelEnabled = checked
                                settingsRepository?.isControlPanelEnabled = checked
                                if (!checked && activeInputMethod == InputMethodMode.CONTROL_PANEL) {
                                    val fallback = if (isInsertOnTapEnabled) InputMethodMode.INSERT_ON_TAP else InputMethodMode.POPUP_DIAL
                                    activeInputMethod = fallback
                                    settingsRepository?.activeInputMethod = fallback
                                }
                                onSettingsChanged()
                            }
                        }
                    )

                    SettingsDivider()
                    SettingSwitchRow(
                        grouped = true,
                        title = stringResource(Res.string.digit_first_insert_on_tap),
                        subtitle = stringResource(Res.string.select_digit_first_then_tap_cells_to_fill),
                        checked = isInsertOnTapEnabled,
                        enabled = !isInsertOnTapEnabled || isControlPanelEnabled || isPopupEnabled,
                        onCheckedChange = { checked ->
                            if (checked || isControlPanelEnabled || isPopupEnabled) {
                                isInsertOnTapEnabled = checked
                                settingsRepository?.isInsertOnTapEnabled = checked
                                if (!checked && activeInputMethod == InputMethodMode.INSERT_ON_TAP) {
                                    val fallback = if (isControlPanelEnabled) InputMethodMode.CONTROL_PANEL else InputMethodMode.POPUP_DIAL
                                    activeInputMethod = fallback
                                    settingsRepository?.activeInputMethod = fallback
                                }
                                onSettingsChanged()
                            }
                        }
                    )

                    SettingsDivider()
                    SettingSwitchRow(
                        grouped = true,
                        title = stringResource(Res.string.popup_pop_up_on_cell_tap),
                        subtitle = stringResource(Res.string.tap_a_cell_to_open_radial_pop_up_dial),
                        checked = isPopupEnabled,
                        enabled = !isPopupEnabled || isControlPanelEnabled || isInsertOnTapEnabled,
                        onCheckedChange = { checked ->
                            if (checked || isControlPanelEnabled || isInsertOnTapEnabled) {
                                isPopupEnabled = checked
                                settingsRepository?.isPopupEnabled = checked
                                if (!checked && activeInputMethod == InputMethodMode.POPUP_DIAL) {
                                    val fallback = if (isControlPanelEnabled) InputMethodMode.CONTROL_PANEL else InputMethodMode.INSERT_ON_TAP
                                    activeInputMethod = fallback
                                    settingsRepository?.activeInputMethod = fallback
                                }
                                onSettingsChanged()
                            }
                        }
                    )
                }
            }

            item {
                SettingsGroup {
                    SegmentedPickerRow(
                        grouped = true,
                        title = stringResource(Res.string.tap_safety_zone),
                        subtitle = stringResource(Res.string.tap_safety_zone_summary),
                        selectedDescription = when (tapSafetyZone) {
                            TapSafetyZone.OFF -> stringResource(Res.string.tap_safety_zone_off_summary)
                            TapSafetyZone.SMALL -> stringResource(Res.string.tap_safety_zone_small_summary)
                            TapSafetyZone.LARGE -> stringResource(Res.string.tap_safety_zone_large_summary)
                        },
                        options = listOf(
                            TapSafetyZone.OFF to stringResource(Res.string.tap_safety_zone_off),
                            TapSafetyZone.SMALL to stringResource(Res.string.tap_safety_zone_small),
                            TapSafetyZone.LARGE to stringResource(Res.string.tap_safety_zone_large)
                        ),
                        selected = tapSafetyZone,
                        onSelectedChange = { newZone ->
                            tapSafetyZone = newZone
                            settingsRepository?.tapSafetyZone = newZone
                            onSettingsChanged()
                        }
                    )
                    if (tapSafetyZone != TapSafetyZone.OFF) {
                        SettingsDivider()
                        SegmentedPickerRow(
                            grouped = true,
                            subtitle = stringResource(Res.string.tap_safety_zone_mode),
                            selectedDescription = when (tapSafetyZoneMode) {
                                TapSafetyZoneMode.DEAD_ZONE -> stringResource(Res.string.tap_safety_zone_dead_summary)
                                TapSafetyZoneMode.SMART_ZONE -> stringResource(Res.string.tap_safety_zone_smart_summary)
                            },
                            options = listOf(
                                TapSafetyZoneMode.DEAD_ZONE to stringResource(Res.string.tap_safety_zone_dead),
                                TapSafetyZoneMode.SMART_ZONE to stringResource(Res.string.tap_safety_zone_smart)
                            ),
                            selected = tapSafetyZoneMode,
                            onSelectedChange = { newMode ->
                                tapSafetyZoneMode = newMode
                                settingsRepository?.tapSafetyZoneMode = newMode
                                onSettingsChanged()
                            }
                        )
                    }
                }
            }

            item {
                SettingSwitchRow(
                    title = stringResource(Res.string.reject_clashing_digits),
                    subtitle = stringResource(Res.string.reject_clashing_digits_summary),
                    checked = isClashingDigitRejected,
                    onCheckedChange = { checked ->
                        isClashingDigitRejected = checked
                        settingsRepository?.isClashingDigitRejected = checked
                        onSettingsChanged()
                    }
                )
            }

            // --- DISPLAY & CONTROLS ---
            item {
                SectionHeader(stringResource(Res.string.display))
            }

            item {
                SettingSwitchRow(
                    title = stringResource(Res.string.show_time),
                    subtitle = stringResource(Res.string.track_and_show_elapsed_time_during_gameplay),
                    checked = showTime,
                    onCheckedChange = { checked ->
                        showTime = checked
                        settingsRepository?.isShowTime = checked
                        onSettingsChanged()
                    }
                )
            }

            item {
                SettingSwitchRow(
                    title = stringResource(Res.string.show_mistake_counter_2),
                    subtitle = stringResource(Res.string.count_and_display_number_of_incorrect_inputs),
                    checked = showMistakes,
                    onCheckedChange = { checked ->
                        showMistakes = checked
                        settingsRepository?.isShowMistakeCounter = checked
                        onSettingsChanged()
                    }
                )
            }

            item {
                SegmentedPickerRow(
                    title = stringResource(Res.string.show_number_totals),
                    selectedDescription = when (digitCountMode) {
                        DigitCountMode.OFF -> null
                        DigitCountMode.PLACED -> stringResource(Res.string.show_number_totals_summary)
                        DigitCountMode.REMAINING -> stringResource(Res.string.show_counts_of_remaining_digits_below_keypad)
                    },
                    options = listOf(
                        DigitCountMode.OFF to stringResource(Res.string.secondary_marks_off),
                        DigitCountMode.PLACED to stringResource(Res.string.digit_count_placed),
                        DigitCountMode.REMAINING to stringResource(Res.string.digit_count_remaining)
                    ),
                    selected = digitCountMode,
                    onSelectedChange = { newMode ->
                        digitCountMode = newMode
                        settingsRepository?.digitCountMode = newMode
                        onSettingsChanged()
                    }
                )
            }

            item {
                SettingSwitchRow(
                    title = stringResource(Res.string.skip_title_screen),
                    subtitle = stringResource(Res.string.open_puzzle_folders_directly_on_application_launch),
                    checked = skipTitleScreen,
                    onCheckedChange = { checked ->
                        skipTitleScreen = checked
                        settingsRepository?.isShowPuzzleListOnStartup = checked
                        onSettingsChanged()
                    }
                )
            }

            item {
                SettingSwitchRow(
                    title = stringResource(Res.string.keep_screen_awake),
                    subtitle = stringResource(Res.string.prevent_screen_timeout_while_playing_a_puzzle),
                    checked = keepScreenOn,
                    onCheckedChange = { checked ->
                        keepScreenOn = checked
                        settingsRepository?.keepScreenOn = checked
                        onSettingsChanged()
                    }
                )
            }

            item {
                SegmentedPickerRow(
                    title = stringResource(Res.string.screen_border_inset),
                    options = listOf(
                        0 to stringResource(Res.string.none_0_dp),
                        8 to stringResource(Res.string.standard_8_dp),
                        16 to stringResource(Res.string.wide_16_dp)
                    ),
                    selected = screenBorderSize,
                    onSelectedChange = { newInset ->
                        screenBorderSize = newInset
                        settingsRepository?.screenBorderSize = newInset
                        onSettingsChanged()
                    }
                )
            }

            // --- SOUND & HAPTICS ---
            item {
                SectionHeader(stringResource(Res.string.sound_haptics))
            }

            item {
                SettingSwitchRow(
                    title = stringResource(Res.string.haptic_feedback),
                    subtitle = stringResource(Res.string.tactile_feedback_on_button_presses_and_puzzle_completion),
                    checked = hapticFeedbackEnabled,
                    onCheckedChange = { checked ->
                        hapticFeedbackEnabled = checked
                        settingsRepository?.isHapticFeedbackEnabled = checked
                        onSettingsChanged()
                    }
                )
            }

            item {
                SettingSwitchRow(
                    title = stringResource(Res.string.sound),
                    subtitle = stringResource(Res.string.play_audio_feedback_for_mistakes_completed_digits_and_puzzle_completion),
                    checked = bellEnabled,
                    onCheckedChange = { checked ->
                        bellEnabled = checked
                        settingsRepository?.bellEnabled = checked
                        onSettingsChanged()
                    }
                )
            }

            // --- HINTS & ASSISTANCE ---
            item {
                SectionHeader(stringResource(Res.string.hints_assistance))
            }

            item {
                SettingSwitchRow(
                    title = stringResource(Res.string.show_hints),
                    subtitle = stringResource(Res.string.show_hints_summary),
                    checked = showTutorial,
                    onCheckedChange = { checked ->
                        showTutorial = checked
                        settingsRepository?.isShowTutorial = checked
                        onSettingsChanged()
                    }
                )
            }

            item {
                SettingSwitchRow(
                    title = stringResource(Res.string.enable_hints),
                    subtitle = stringResource(Res.string.show_hint_recommendations_and_solving_guidance_during_gameplay),
                    checked = showHints,
                    onCheckedChange = { checked ->
                        showHints = checked
                        settingsRepository?.isShowHints = checked
                        onSettingsChanged()
                    }
                )
            }

            if (showHints) {
                item {
                    SegmentedPickerRow(
                        title = stringResource(Res.string.default_hint_detail),
                        options = listOf(
                            HintLevels.LEVEL1 to stringResource(Res.string.text_1_nudge),
                            HintLevels.LEVEL2 to stringResource(Res.string.text_2_values),
                            HintLevels.LEVEL3 to stringResource(Res.string.text_3_cells),
                            HintLevels.LEVEL4 to stringResource(Res.string.text_4_full)
                        ),
                        selected = defaultHintLevel,
                        onSelectedChange = { newLevel ->
                            defaultHintLevel = newLevel
                            settingsRepository?.defaultHintLevel = newLevel
                            onSettingsChanged()
                        }
                    )
                }
            }

            // --- IMPORT & EXPORT ---
            item {
                SectionHeader(stringResource(Res.string.import_export))
            }

            item {
                SegmentedPickerRow(
                    title = stringResource(Res.string.default_import_strategy),
                    selectedDescription = localizedImportStrategySummary(importStrategy),
                    options = listOf(
                        ImportStrategy.NO_DUPLICATES to stringResource(Res.string.no_duplicates),
                        ImportStrategy.CLEAN to stringResource(Res.string.import_strategy_clean_name),
                        ImportStrategy.SYNCHRONIZE to stringResource(Res.string.sync)
                    ),
                    selected = importStrategy,
                    onSelectedChange = { newStrategy ->
                        importStrategy = newStrategy
                        settingsRepository?.importStrategy = newStrategy
                        onSettingsChanged()
                    }
                )
            }

            // --- EXPERIMENTAL FEATURES ---
            if (isScanPuzzleAvailable) {
                item {
                    SectionHeader(stringResource(Res.string.experimental_features))
                }

                item {
                    SettingSwitchRow(
                        title = stringResource(Res.string.scan_puzzle_with_camera),
                        subtitle = stringResource(Res.string.experimental_features_summary),
                        checked = scanPuzzleEnabled,
                        onCheckedChange = { checked ->
                            scanPuzzleEnabled = checked
                            settingsRepository?.isScanPuzzleEnabled = checked
                            onSettingsChanged()
                        }
                    )
                }
            }
        }
    }

    if (showLightThemePicker) {
        ThemePickerDialog(
            isDark = false,
            currentThemeCode = lightTheme,
            settingsRepository = settingsRepository,
            onThemeSelected = { newTheme ->
                lightTheme = newTheme
                settingsRepository?.theme = newTheme
                onSettingsChanged()
            },
            onEditCustomTheme = {
                onNavigateToCustomTheme?.invoke(false)
            },
            onDismiss = { showLightThemePicker = false }
        )
    }

    if (showDarkThemePicker) {
        ThemePickerDialog(
            isDark = true,
            currentThemeCode = darkTheme,
            settingsRepository = settingsRepository,
            onThemeSelected = { newDarkTheme ->
                darkTheme = newDarkTheme
                settingsRepository?.darkTheme = newDarkTheme
                onSettingsChanged()
            },
            onEditCustomTheme = {
                onNavigateToCustomTheme?.invoke(true)
            },
            onDismiss = { showDarkThemePicker = false }
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    val colors = LocalSudokuColors.current
    Text(
        text = title,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        color = colors.activeModeBackground,
        modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)
    )
}

/** Single card holding several related settings, separated by [SettingsDivider]. */
@Composable
private fun SettingsGroup(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.settingCard(grouped = false).fillMaxWidth(),
        content = content
    )
}

@Composable
private fun SettingsDivider(horizontalInset: Dp = 14.dp) {
    val colors = LocalSudokuColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalInset)
            .height(1.dp)
            .background(colors.gridLine.copy(alpha = 0.35f))
    )
}

/** Card background of a setting; omitted when the enclosing [SettingsGroup] already draws it. */
@Composable
private fun Modifier.settingCard(grouped: Boolean): Modifier =
    if (grouped) this else clip(RoundedCornerShape(12.dp)).background(LocalSudokuColors.current.keypadButtonBackground)

@Composable
private fun <T> SegmentedPickerRow(
    title: String? = null,
    subtitle: String? = null,
    selectedDescription: String? = null,
    options: List<Pair<T, String>>,
    selected: T,
    isOptionEnabled: (T) -> Boolean = { true },
    grouped: Boolean = false,
    onSelectedChange: (T) -> Unit
) {
    val colors = LocalSudokuColors.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .settingCard(grouped)
            .padding(14.dp)
    ) {
        if (title != null) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.uiText
            )
        }

        if (subtitle != null) {
            if (title != null) Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                fontSize = 12.sp,
                lineHeight = 15.sp,
                color = colors.uiTextSecondary
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for ((value, label) in options) {
                val isSelected = selected == value
                val isEnabled = isOptionEnabled(value)
                val clickModifier = if (isEnabled) Modifier.clickable { onSelectedChange(value) } else Modifier
                val selectedBg = colors.activeModeBackground
                val selectedText = getContrastingContentColor(selectedBg)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .alpha(if (isEnabled) 1f else 0.4f)
                        .background(if (isSelected) selectedBg else colors.background)
                        .border(
                            1.dp,
                            if (isSelected) selectedBg else colors.gridLine,
                            RoundedCornerShape(8.dp)
                        )
                        .then(clickModifier)
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        modifier = Modifier.fillMaxWidth(),
                        fontSize = 12.sp,
                        lineHeight = 14.sp,
                        textAlign = TextAlign.Center,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) selectedText else colors.keypadButtonContent
                    )
                }
            }
        }

        if (selectedDescription != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = selectedDescription,
                fontSize = 12.sp,
                lineHeight = 15.sp,
                color = colors.uiTextSecondary
            )
        }
    }
}

@Composable
private fun HighlightToggleRow(
    text: String,
    checked: Boolean,
    onToggle: () -> Unit
) {
    val colors = LocalSudokuColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            modifier = Modifier.weight(1f).padding(end = 16.dp),
            fontSize = 13.sp,
            color = colors.keypadButtonContent
        )
        Switch(
            checked = checked,
            onCheckedChange = null
        )
    }
}

@Composable
private fun HighlightCardDivider() {
    Spacer(modifier = Modifier.height(12.dp))
    SettingsDivider(horizontalInset = 0.dp)
    Spacer(modifier = Modifier.height(12.dp))
}

@Composable
private fun <T> HighlightOptionRow(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    val colors = LocalSudokuColors.current
    Row(
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        for ((value, label) in options) {
            val isSelected = selected == value
            val selectedBg = colors.activeModeBackground
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .heightIn(min = 52.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isSelected) selectedBg else colors.background)
                    .border(
                        1.dp,
                        if (isSelected) selectedBg else colors.gridLine,
                        RoundedCornerShape(8.dp)
                    )
                    .clickable { onSelect(value) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp),
                    fontSize = 12.sp,
                    lineHeight = 14.sp,
                    textAlign = TextAlign.Center,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) {
                        getContrastingContentColor(selectedBg)
                    } else {
                        colors.keypadButtonContent
                    }
                )
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    grouped: Boolean = false,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalSudokuColors.current
    val clickModifier = if (enabled) Modifier.clickable { onCheckedChange(!checked) } else Modifier

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .settingCard(grouped)
            .then(clickModifier)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .alpha(if (enabled) 1f else 0.5f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.uiText
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    color = colors.uiTextSecondary
                )
            }

            Switch(
                checked = checked,
                enabled = enabled,
                onCheckedChange = null
            )
        }
    }
}

@Composable
private fun SettingThemePickerRow(
    title: String,
    selectedThemeName: String,
    colorsForTheme: SudokuColorScheme,
    onClick: () -> Unit,
    onEditClick: (() -> Unit)? = null
) {
    val colors = LocalSudokuColors.current
    val remoteRow = rememberRemoteRow()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .remoteRow(remoteRow)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.uiText
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = selectedThemeName,
                    fontSize = 13.sp,
                    color = colors.activeModeBackground,
                    fontWeight = FontWeight.Medium
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onEditClick != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.surface)
                            .border(1.dp, colors.activeModeBackground, RoundedCornerShape(6.dp))
                            .remoteRowButton(remoteRow)
                            .clickable(onClick = onEditClick)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        IconLabel(
                            icon = SudokuIcons.Pencil,
                            text = stringResource(Res.string.edit),
                            fontSize = 12.sp,
                            lineHeight = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.activeModeBackground
                        )
                    }
                }
                ThemeSwatchChip(colors = colorsForTheme)
            }
        }
    }
}
