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

package io.github.opensudokuce.ui.startup

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.runComposeUiTest
import io.github.opensudokuce.ui.theme.OpenSudokuTheme
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class DatabaseProgressScreenTest {
    @Test
    fun `the message is shown only during an update`() = runComposeUiTest {
        var isUpdating by mutableStateOf(false)
        // The spinner never becomes idle, so the clock is moved by hand.
        mainClock.autoAdvance = false
        setContent { OpenSudokuTheme { DatabaseProgressScreen(isUpdating) } }
        val message = onNode(hasText("Updating the puzzle database", substring = true))
        mainClock.advanceTimeBy(100)
        message.assertDoesNotExist()
        isUpdating = true
        mainClock.advanceTimeBy(100)
        message.assertExists()
    }
}
