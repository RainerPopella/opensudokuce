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

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.russhwolf.settings.MapSettings
import io.kotest.matchers.shouldBe
import io.github.opensudokuce.settings.GameSettingsRepository
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class CustomThemeScreenTest {
    private val repository = GameSettingsRepository(MapSettings())

    private fun ComposeUiTest.showEditor() {
        setContent {
            OpenSudokuTheme(darkTheme = false, themeVariant = "custom_light", settingsRepository = repository) {
                CustomThemeScreen(
                    isDark = false,
                    settingsRepository = repository,
                    onNavigateBack = {},
                    onSettingsChanged = {},
                    onExportTheme = {},
                    onImportThemeFile = {},
                    onImportThemeText = {}
                )
            }
        }
    }

    private fun ComposeUiTest.pickColor(rowTitle: String, hex: String) {
        onNode(hasScrollToNodeAction()).performScrollToNode(hasText(rowTitle))
        onNode(hasText(rowTitle) and hasClickAction()).performClick()
        onNode(hasSetTextAction()).performTextReplacement(hex)
        onNodeWithText("OK").performClick()
        waitForIdle()
    }

    /** The color at the center of the round swatch at the right end of the row. */
    private fun ComposeUiTest.swatchColor(rowTitle: String): Color {
        val pixels = onNode(hasText(rowTitle) and hasClickAction()).captureToImage().toPixelMap()
        val swatchCenterInset = with(density) { (8 + 14).dp.roundToPx() }
        return pixels[pixels.width - swatchCenterInset, pixels.height / 2]
    }

    @Test
    fun `swatch shows the new color right after it is picked`() = runComposeUiTest {
        showEditor()
        for (title in listOf("Pencil Marks Text", "Touched Pencil Marks Text")) {
            pickColor(title, "#0000FF")
            swatchColor(title) shouldBe Color.Blue
        }
    }

    @Test
    fun `low contrast of highlighted pencil marks is reported and fixed only on request`() = runComposeUiTest {
        repository.setCustomColor(false, "HighlightedMarksBackground", Color.White)
        showEditor()
        pickColor("Highlighted Pencil Marks Text", "#FFFFFF")
        onNodeWithText("Low Contrast").assertExists()

        onNodeWithText("Keep My Colors").performClick()
        waitForIdle()
        repository.isLowContrastNoticeSeen(isDark = false) shouldBe true
        repository.getCustomColorScheme(isDark = false).textMarkHighlighted shouldBe Color.White

        onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Fix Automatically"))
        onNodeWithText("Fix Automatically").performClick()
        waitForIdle()
        repository.getCustomColorScheme(isDark = false).textMarkHighlighted shouldBe Color.Black
        onNodeWithText("Fix Automatically").assertDoesNotExist()
    }
}
