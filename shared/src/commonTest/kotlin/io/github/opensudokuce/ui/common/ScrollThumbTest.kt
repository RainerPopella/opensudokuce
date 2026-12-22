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

import io.kotest.matchers.shouldBe
import kotlin.test.Test

class ScrollThumbTest {
    @Test
    fun coversTheShareOfItemsInView() {
        resolveScrollThumb(start = 0f, end = 5f, total = 10, viewport = 100f, minHeight = 10f) shouldBe (0f to 50f)
        resolveScrollThumb(start = 5f, end = 10f, total = 10, viewport = 100f, minHeight = 10f) shouldBe (50f to 50f)
    }

    @Test
    fun keepsItsMinimumHeightInLongLists() {
        resolveScrollThumb(start = 0f, end = 5f, total = 100_000, viewport = 100f, minHeight = 10f) shouldBe (0f to 10f)
        resolveScrollThumb(start = 99_995f, end = 100_000f, total = 100_000, viewport = 100f, minHeight = 10f) shouldBe (90f to 10f)
    }
}
