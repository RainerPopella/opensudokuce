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

package io.github.opensudokuce.ui.tv

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import io.github.opensudokuce.gui.settings.InputMethodMode
import io.github.opensudokuce.ui.control.SudokuEditMode
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class BoardKeysTest {
    private val keys = BoardKeys()
    private var column = 7
    private var centerPresses = 0

    private fun send(key: Key, type: KeyEventType): Boolean = keys.handle(
        key,
        type,
        isCenter = key == Key.DirectionCenter,
        moveSelection = { dx, _ -> (column + dx in 0..8).also { if (it) column += dx } },
        onCenterPressed = { centerPresses++ }
    )

    private fun press(key: Key): Boolean = send(key, KeyEventType.KeyDown).also { if (it) send(key, KeyEventType.KeyUp) }

    @Test
    fun `an arrow selects the next cell and leaves the board at its edge`() {
        press(Key.DirectionRight) shouldBe true
        column shouldBe 8
        press(Key.DirectionRight) shouldBe false
        column shouldBe 8
    }

    @Test
    fun `a held arrow stops at the edge and only the next press leaves the board`() {
        repeat(5) { send(Key.DirectionRight, KeyEventType.KeyDown) shouldBe true }
        send(Key.DirectionRight, KeyEventType.KeyUp)
        press(Key.DirectionRight) shouldBe false
    }

    @Test
    fun `leaving the board twice works the same`() {
        press(Key.DirectionRight)
        press(Key.DirectionRight) shouldBe false
        press(Key.DirectionRight) shouldBe false
    }

    @Test
    fun `the centre key acts once when it is released`() {
        repeat(3) { send(Key.DirectionCenter, KeyEventType.KeyDown) shouldBe true }
        centerPresses shouldBe 0
        send(Key.DirectionCenter, KeyEventType.KeyUp)
        centerPresses shouldBe 1
    }

    @Test
    fun `releasing the centre key pressed elsewhere does nothing`() {
        send(Key.DirectionCenter, KeyEventType.KeyUp)
        centerPresses shouldBe 0
    }

    @Test
    fun `other keys are left alone`() {
        press(Key.Five) shouldBe false
    }

    @Test
    fun `the focus stays on the keypad only for pencil marks and for highlighting`() {
        fun returns(method: InputMethodMode) = SudokuEditMode.entries.filter { returnsToBoardAfterKeypad(method, it) }
        val notMarks = SudokuEditMode.entries - setOf(SudokuEditMode.CORNER_NOTE, SudokuEditMode.CENTER_NOTE)

        returns(InputMethodMode.CONTROL_PANEL) shouldBe notMarks
        returns(InputMethodMode.INSERT_ON_TAP) shouldBe SudokuEditMode.entries
        returns(InputMethodMode.POPUP_DIAL) shouldBe emptyList()
    }
}
