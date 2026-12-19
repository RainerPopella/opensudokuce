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

package io.github.opensudokuce.ui.common

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import opensudoku.shared.generated.resources.Res
import opensudoku.shared.generated.resources.import_strategy_clean
import opensudoku.shared.generated.resources.import_strategy_clean_name
import opensudoku.shared.generated.resources.import_strategy_no_duplicates
import opensudoku.shared.generated.resources.import_strategy_no_duplicates_name
import opensudoku.shared.generated.resources.import_strategy_sync
import opensudoku.shared.generated.resources.import_strategy_sync_name
import opensudoku.shared.generated.resources.input_mode_control_panel_short
import opensudoku.shared.generated.resources.input_mode_insert_on_tap_short
import opensudoku.shared.generated.resources.input_mode_popup_dial_short
import opensudoku.shared.generated.resources.theme_classic_opensudoku
import opensudoku.shared.generated.resources.theme_latte
import opensudoku.shared.generated.resources.theme_sunrise
import opensudoku.shared.generated.resources.theme_crystal
import opensudoku.shared.generated.resources.theme_emerald
import opensudoku.shared.generated.resources.theme_amethyst
import opensudoku.shared.generated.resources.theme_beige_paper
import opensudoku.shared.generated.resources.theme_paper_light
import opensudoku.shared.generated.resources.theme_graph_paper_light
import opensudoku.shared.generated.resources.theme_high_contrast
import opensudoku.shared.generated.resources.theme_amoled_pure_black
import opensudoku.shared.generated.resources.theme_espresso
import opensudoku.shared.generated.resources.theme_honey_bee
import opensudoku.shared.generated.resources.theme_midnight_blue
import opensudoku.shared.generated.resources.theme_forest
import opensudoku.shared.generated.resources.theme_ruby
import opensudoku.shared.generated.resources.theme_paper_dark
import opensudoku.shared.generated.resources.theme_graph_paper_dark
import opensudoku.shared.generated.resources.theme_high_contrast_dark
import opensudoku.shared.generated.resources.theme_custom_light
import opensudoku.shared.generated.resources.theme_custom_dark
import io.github.opensudokuce.gui.settings.ImportStrategy
import io.github.opensudokuce.gui.settings.InputMethodMode

data class LocalizedUiMessage(
    val resource: StringResource,
    val arguments: List<Any> = emptyList(),
    val prefix: String = "",
    val durationMillis: Long = 2000L
)

@Composable
fun localizedUiMessageText(message: LocalizedUiMessage): String =
    message.prefix + stringResource(message.resource, *message.arguments.toTypedArray())

@Composable
fun localizedImportStrategyTitle(strategy: ImportStrategy): String = when (strategy) {
    ImportStrategy.NO_DUPLICATES -> stringResource(Res.string.import_strategy_no_duplicates_name)
    ImportStrategy.CLEAN -> stringResource(Res.string.import_strategy_clean_name)
    ImportStrategy.SYNCHRONIZE -> stringResource(Res.string.import_strategy_sync_name)
}

@Composable
fun localizedImportStrategySummary(strategy: ImportStrategy): String = when (strategy) {
    ImportStrategy.NO_DUPLICATES -> stringResource(Res.string.import_strategy_no_duplicates)
    ImportStrategy.CLEAN -> stringResource(Res.string.import_strategy_clean)
    ImportStrategy.SYNCHRONIZE -> stringResource(Res.string.import_strategy_sync)
}

@Composable
fun localizedInputMethodShortName(mode: InputMethodMode): String = when (mode) {
    InputMethodMode.CONTROL_PANEL -> stringResource(Res.string.input_mode_control_panel_short)
    InputMethodMode.INSERT_ON_TAP -> stringResource(Res.string.input_mode_insert_on_tap_short)
    InputMethodMode.POPUP_DIAL -> stringResource(Res.string.input_mode_popup_dial_short)
}

@Composable
fun localizedThemeName(code: String, fallback: String): String = when (code) {
    "opensudoku" -> stringResource(Res.string.theme_classic_opensudoku)
    "latte" -> stringResource(Res.string.theme_latte)
    "sunrise" -> stringResource(Res.string.theme_sunrise)
    "crystal" -> stringResource(Res.string.theme_crystal)
    "emerald" -> stringResource(Res.string.theme_emerald)
    "amethyst" -> stringResource(Res.string.theme_amethyst)
    "paper_light" -> stringResource(Res.string.theme_paper_light)
    "beige_paper" -> stringResource(Res.string.theme_beige_paper)
    "graph_paper_light" -> stringResource(Res.string.theme_graph_paper_light)
    "high_contrast_light" -> stringResource(Res.string.theme_high_contrast)
    "amoled" -> stringResource(Res.string.theme_amoled_pure_black)
    "espresso" -> stringResource(Res.string.theme_espresso)
    "honey_bee" -> stringResource(Res.string.theme_honey_bee)
    "midnight_blue" -> stringResource(Res.string.theme_midnight_blue)
    "forest" -> stringResource(Res.string.theme_forest)
    "ruby" -> stringResource(Res.string.theme_ruby)
    "paper_dark" -> stringResource(Res.string.theme_paper_dark)
    "graph_paper_dark" -> stringResource(Res.string.theme_graph_paper_dark)
    "high_contrast_dark" -> stringResource(Res.string.theme_high_contrast_dark)
    "custom_light" -> stringResource(Res.string.theme_custom_light)
    "custom_dark" -> stringResource(Res.string.theme_custom_dark)
    else -> fallback
}

/**
 * Shows the digit values of a hint text, which are always written in braces, with the chosen board symbols.
 * Digits outside of braces are row and column numbers and stay as they are.
 */
internal fun replaceDigitsInBraces(text: String, symbols: String): String {
    var isInBraces = false
    return buildString(text.length) {
        for (char in text) {
            when (char) {
                '{' -> isInBraces = true
                '}' -> isInBraces = false
            }
            append(if (isInBraces && char in '1'..'9') symbols.getOrElse(char - '1') { char } else char)
        }
    }
}
