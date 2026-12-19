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

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import com.russhwolf.settings.MapSettings
import io.kotest.matchers.shouldBe
import io.github.opensudokuce.settings.GameSettingsRepository
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class LowContrastNoticeTest {
    private val repository = GameSettingsRepository(MapSettings())
    private var isNoticeOpen = false
    private var isInGame by mutableStateOf(true)

    private fun ComposeUiTest.showGame(themeVariant: String) {
        var version by mutableIntStateOf(0)
        setContent {
            OpenSudokuTheme(
                darkTheme = false,
                themeVariant = themeVariant,
                settingsRepository = repository,
                settingsVersion = version
            ) {
                if (isInGame) {
                    LowContrastNotice(
                        settingsRepository = repository,
                        isCustomTheme = themeVariant == "custom_light",
                        settingsVersion = version,
                        onSettingsChanged = { version++ },
                        onOpenChanged = { isNoticeOpen = it }
                    )
                }
            }
        }
    }

    private fun useUnreadableCustomTheme() {
        repository.setCustomColor(false, "HighlightedMarksText", Color.White)
        repository.setCustomColor(false, "HighlightedMarksBackground", Color.White)
    }

    @Test
    fun `an unreadable custom theme is reported once`() = runComposeUiTest {
        useUnreadableCustomTheme()
        showGame("custom_light")
        waitForIdle()
        isNoticeOpen shouldBe true
        onNodeWithText("Keep My Colors").performClick()
        waitForIdle()
        isNoticeOpen shouldBe false
        onNodeWithText("Low Contrast").assertDoesNotExist()
        repository.getCustomColorScheme(isDark = false).textMarkHighlighted shouldBe Color.White

        isInGame = false
        waitForIdle()
        isInGame = true
        waitForIdle()
        onNodeWithText("Low Contrast").assertDoesNotExist()
    }

    @Test
    fun `the notice fixes the color on request`() = runComposeUiTest {
        useUnreadableCustomTheme()
        showGame("custom_light")
        onNodeWithText("Fix Automatically").performClick()
        waitForIdle()
        repository.getCustomColorScheme(isDark = false).textMarkHighlighted shouldBe Color.Black
        repository.isLowContrastNoticeSeen(isDark = false) shouldBe true
        onNodeWithText("Low Contrast").assertDoesNotExist()
    }

    @Test
    fun `an unused custom theme is not reported`() = runComposeUiTest {
        useUnreadableCustomTheme()
        showGame("opensudoku")
        onNodeWithText("Low Contrast").assertDoesNotExist()
        repository.isLowContrastNoticeSeen(isDark = false) shouldBe false
    }
}
