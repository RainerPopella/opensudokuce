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

package io.github.opensudokuce.gui.settings

import io.kotest.matchers.shouldBe
import kotlin.test.Test

class TouchHighlightTest {
    private fun TouchHighlight.count(touchedRow: Int, touchedCol: Int) =
        (0..80).count { includes(it / 9, it % 9, touchedRow, touchedCol) }

    @Test
    fun `highlights the chosen cells around the touched one`() {
        TouchHighlight.OFF.count(4, 4) shouldBe 0
        TouchHighlight.ROW_COLUMN.count(4, 4) shouldBe 17
        TouchHighlight.ROW_COLUMN_BOX.count(4, 4) shouldBe 21
        TouchHighlight.ROW_COLUMN.includes(3, 3, 4, 4) shouldBe false
        TouchHighlight.ROW_COLUMN_BOX.includes(3, 3, 4, 4) shouldBe true
        TouchHighlight.ROW_COLUMN_BOX.includes(2, 3, 4, 4) shouldBe false
    }

    @Test
    fun `highlights nothing when no cell is touched`() {
        TouchHighlight.entries.forEach { it.count(-1, -1) shouldBe 0 }
    }
}
