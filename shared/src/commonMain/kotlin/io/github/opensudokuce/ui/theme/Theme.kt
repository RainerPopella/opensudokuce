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

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.em
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

import io.github.opensudokuce.ui.common.ProvideWindowSizing
import io.github.opensudokuce.platform.SystemBarsAppearance
import io.github.opensudokuce.settings.GameSettingsRepository
import io.github.opensudokuce.settings.LocalGameSettingsRepository
import io.github.opensudokuce.settings.THEME_CUSTOM_DARK
import io.github.opensudokuce.settings.THEME_CUSTOM_LIGHT
import io.github.opensudokuce.ui.tv.TvWindow

fun resolveSudokuColors(
    darkTheme: Boolean,
    themeVariant: String = "",
    settingsRepository: GameSettingsRepository? = null
): SudokuColorScheme {
    val normalized = themeVariant.trim().lowercase()
    if (normalized == THEME_CUSTOM_LIGHT || normalized == THEME_CUSTOM_DARK) {
        if (settingsRepository != null) {
            return settingsRepository.getCustomColorScheme(darkTheme)
        }
        return if (darkTheme) AmoledSudokuColors else LightSudokuColors
    }
    return if (darkTheme) {
        when (normalized) {
            "amoled" -> AmoledSudokuColors
            "espresso" -> EspressoSudokuColors
            "honey_bee" -> HoneyBeeSudokuColors
            "midnight_blue" -> MidnightBlueSudokuColors
            "forest" -> ForestSudokuColors
            "ruby" -> RubySudokuColors
            "paper_dark" -> PaperDarkSudokuColors
            "graph_paper_dark" -> GraphPaperDarkSudokuColors
            "high_contrast_dark" -> HighContrastDarkSudokuColors
            else -> AmoledSudokuColors
        }
    } else {
        when (normalized) {
            "opensudoku" -> LightSudokuColors
            "latte" -> LatteSudokuColors
            "sunrise" -> SunriseSudokuColors
            "crystal" -> CrystalSudokuColors
            "emerald" -> EmeraldSudokuColors
            "amethyst" -> AmethystSudokuColors
            "paper_light" -> PaperSudokuColors
            "beige_paper" -> BeigePaperSudokuColors
            "graph_paper_light" -> GraphPaperLightSudokuColors
            "high_contrast_light" -> HighContrastSudokuColors
            else -> LightSudokuColors
        }
    }
}

@Composable
fun OpenSudokuTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    themeVariant: String = "opensudoku",
    settingsRepository: GameSettingsRepository? = null,
    settingsVersion: Int = 0,
    content: @Composable () -> Unit
) {
    val sudokuColors = remember(darkTheme, themeVariant, settingsRepository, settingsVersion) {
        resolveSudokuColors(
            darkTheme = darkTheme,
            themeVariant = themeVariant,
            settingsRepository = settingsRepository
        )
    }
    val materialColors = remember(darkTheme, sudokuColors) {
        val primaryColor = sudokuColors.activeModeBackground
        val onPrimaryColor = getContrastingContentColor(primaryColor)
        val contentColor = sudokuColors.uiText
        val contentSecondary = sudokuColors.uiTextSecondary
        if (darkTheme) {
            darkColorScheme(
                primary = primaryColor,
                onPrimary = onPrimaryColor,
                background = sudokuColors.background,
                onBackground = contentColor,
                surface = sudokuColors.surface,
                onSurface = contentColor,
                onSurfaceVariant = contentSecondary,
                error = sudokuColors.textInvalid
            )
        } else {
            lightColorScheme(
                primary = primaryColor,
                onPrimary = onPrimaryColor,
                background = sudokuColors.background,
                onBackground = contentColor,
                surface = sudokuColors.surface,
                onSurface = contentColor,
                onSurfaceVariant = contentSecondary,
                error = sudokuColors.textInvalid
            )
        }
    }

    val screenBackground = remember { mutableStateOf<Color?>(null) }

    CompositionLocalProvider(
        LocalSudokuColors provides sudokuColors,
        LocalGameSettingsRepository provides settingsRepository,
        LocalScreenBackground provides screenBackground
    ) {
        SystemBarsAppearance(isDarkBackground = (screenBackground.value ?: sudokuColors.background).luminance() < 0.5f)
        MaterialTheme(
            colorScheme = materialColors,
            typography = proportionalTypography,
            content = { ProvideWindowSizing { TvWindow(sudokuColors.background, content) } }
        )
    }
}

/**
 * Material typography with line heights relative to the font size, so text that overrides
 * `fontSize` (e.g. a 12sp description) gets matching line spacing instead of the style's
 * fixed line height (24sp for bodyLarge).
 */
private val proportionalTypography: Typography = Typography().let { t ->
    fun TextStyle.proportional() = copy(lineHeight = (minOf(lineHeight.value / fontSize.value, 1.3f)).em)
    Typography(
        displayLarge = t.displayLarge.proportional(),
        displayMedium = t.displayMedium.proportional(),
        displaySmall = t.displaySmall.proportional(),
        headlineLarge = t.headlineLarge.proportional(),
        headlineMedium = t.headlineMedium.proportional(),
        headlineSmall = t.headlineSmall.proportional(),
        titleLarge = t.titleLarge.proportional(),
        titleMedium = t.titleMedium.proportional(),
        titleSmall = t.titleSmall.proportional(),
        bodyLarge = t.bodyLarge.proportional(),
        bodyMedium = t.bodyMedium.proportional(),
        bodySmall = t.bodySmall.proportional(),
        labelLarge = t.labelLarge.proportional(),
        labelMedium = t.labelMedium.proportional(),
        labelSmall = t.labelSmall.proportional(),
    )
}

/** Background of the shown screen, or null while it is that of the app theme. */
private val LocalScreenBackground = compositionLocalOf<MutableState<Color?>?> { null }

/** Keeps the system bar icons visible on a screen whose [background] is not that of the app theme, for as long as it is shown. */
@Composable
internal fun SystemBarsBackground(background: Color) {
    val screenBackground = LocalScreenBackground.current ?: return
    DisposableEffect(screenBackground, background) {
        screenBackground.value = background
        onDispose { screenBackground.value = null }
    }
}
