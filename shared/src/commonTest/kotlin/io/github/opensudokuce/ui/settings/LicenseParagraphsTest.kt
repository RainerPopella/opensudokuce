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

import io.kotest.matchers.shouldBe
import kotlin.test.Test

class LicenseParagraphsTest {
    @Test
    fun `wrapped lines are joined and rules left out`() {
        licenseParagraphs("=====\nTitle\n=====\n\n  First line\r\n  second line\n\n\n---\nEnd") shouldBe
            listOf("Title", "First line second line", "End")
    }

    @Test
    fun `list items and copyright lines keep their own lines`() {
        licenseParagraphs("Copyright A\nCopyright B\n\nList:\n* one\n  more\n- two") shouldBe
            listOf("Copyright A\nCopyright B", "List:\n* one more\n- two")
    }
}
