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

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.runComposeUiTest
import com.russhwolf.settings.MapSettings
import io.kotest.matchers.shouldBe
import io.github.opensudokuce.gui.settings.MistakeDelay
import io.github.opensudokuce.gui.settings.TouchHighlight
import io.github.opensudokuce.gui.settings.WrongValueHighlightMode
import io.github.opensudokuce.settings.GameSettingsRepository
import io.github.opensudokuce.ui.theme.OpenSudokuTheme
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class TouchHighlightSettingsTest {
    @Test
    fun `mistakes can be delayed`() = runComposeUiTest {
        val settings = GameSettingsRepository(MapSettings())
        setContent {
            OpenSudokuTheme { SettingsScreen(settingsRepository = settings, onNavigateBack = {}) }
        }
        onNode(hasScrollToNodeAction()).performScrollToNode(hasText("1 s"))
        for ((label, delay) in listOf("1 s" to MistakeDelay.ONE_SECOND, "2 s" to MistakeDelay.TWO_SECONDS, "3 s" to MistakeDelay.THREE_SECONDS)) {
            onNodeWithText(label).performClick()
            settings.mistakeDelay shouldBe delay
        }
    }

    @Test
    fun `a delay is not offered when incorrect values are not highlighted`() = runComposeUiTest {
        val settings = GameSettingsRepository(MapSettings()).apply { highlightWrongValues = WrongValueHighlightMode.OFF }
        setContent {
            OpenSudokuTheme { SettingsScreen(settingsRepository = settings, onNavigateBack = {}) }
        }
        onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Incorrect values are not highlighted"))
        onNodeWithText("1 s").assertDoesNotExist()
    }

    @Test
    fun `clashing digits can be rejected`() = runComposeUiTest {
        val settings = GameSettingsRepository(MapSettings())
        var changes = 0
        setContent {
            OpenSudokuTheme { SettingsScreen(settingsRepository = settings, onSettingsChanged = { changes++ }, onNavigateBack = {}) }
        }
        onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Reject Clashing Digits"))
        onNodeWithText("Reject Clashing Digits").performClick()
        settings.isClashingDigitRejected shouldBe true
        changes shouldBe 1
    }

    @Test
    fun `the touch highlight is chosen and kept only when it is on`() = runComposeUiTest {
        val settings = GameSettingsRepository(MapSettings())
        var changes = 0
        setContent {
            OpenSudokuTheme { SettingsScreen(settingsRepository = settings, onSettingsChanged = { changes++ }, onNavigateBack = {}) }
        }
        val keep = "Keep the highlight after lifting the finger"
        onNode(hasScrollToNodeAction()).performScrollToNode(hasText(keep))
        onNodeWithText("Row, Column and Box").performClick()
        settings.touchHighlight shouldBe TouchHighlight.ROW_COLUMN_BOX
        onNodeWithText(keep, useUnmergedTree = false).performClick()
        settings.isTouchHighlightKept shouldBe true
        changes shouldBe 2
    }
}
