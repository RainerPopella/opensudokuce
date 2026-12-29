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
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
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
    fun `own keypad colors show in the sample keys`() = runComposeUiTest {
        showEditor()
        pickColor("Selected Keys", "#FF0000")
        pickColor("Keypad Background", "#FFFF00")
        swatchColor("Selected Keys") shouldBe Color.Red

        val pixels = onNodeWithTag(KEYPAD_PREVIEW_TAG, useUnmergedTree = true).captureToImage().toPixelMap()
        val colors = (0 until pixels.width).flatMap { x -> (0 until pixels.height).map { y -> pixels[x, y] } }.toSet()
        (Color.Yellow in colors) shouldBe true
        (Color.Red in colors) shouldBe true
        repository.getCustomColorScheme(isDark = false).keypadButtonBackground shouldBe LightSudokuColors.keypadButtonBackground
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

    @Test
    fun `a theme to copy can be any built-in one but not the custom one itself`() = runComposeUiTest {
        repository.setCustomColor(false, "ValueText", Color.Blue)
        showEditor()
        onNodeWithContentDescription("More options").performClick()
        onNodeWithText("Copy from Existing Theme", ignoreCase = true).performClick()
        waitForIdle()

        val list = onAllNodes(hasScrollToNodeAction()).onLast()
        list.performScrollToNode(hasText("High Contrast"))
        onNodeWithText("Custom", substring = true, ignoreCase = true).assertDoesNotExist()

        list.performScrollToNode(hasText("Caramel Latte"))
        onNode(hasText("Caramel Latte") and hasClickAction()).performClick()
        waitForIdle()
        repository.getCustomBaseTheme(isDark = false) shouldBe "latte"
        repository.getCustomColorScheme(isDark = false).textValue shouldBe LatteSudokuColors.textValue
    }

    @Test
    fun `reset brings back all colors and turns the shading off but keeps the base theme`() = runComposeUiTest {
        repository.setCustomBaseTheme(isDark = false, themeCode = "latte")
        val defaults = repository.getCustomColorScheme(isDark = false)
        val defaultCellColor = repository.getCustomCellColor(1, isDark = false, fallback = Color.Unspecified)
        repository.setCustomColor(false, "ValueText", Color.Blue)
        repository.setCustomColor(false, "EvenBackground", Color.Yellow)
        repository.setCustomCellColor(1, isDark = false, color = Color.Red)
        repository.setCustomCellColor(1, isDark = true, color = Color.Green)
        repository.setEvenBoxColoringEnabled(isDark = false, enabled = true)
        showEditor()

        onNodeWithContentDescription("More options").performClick()
        onNodeWithText("Reset to default colors").performClick()
        onNodeWithText("Reset").performClick()
        waitForIdle()

        repository.getCustomColorScheme(isDark = false) shouldBe defaults
        repository.getCustomCellColor(1, isDark = false, fallback = Color.Unspecified) shouldBe defaultCellColor
        repository.isEvenBoxColoringEnabled(isDark = false) shouldBe false
        repository.getCustomBaseTheme(isDark = false) shouldBe "latte"
        repository.getCustomCellColor(1, isDark = true, fallback = Color.Unspecified) shouldBe Color.Green
    }
}
