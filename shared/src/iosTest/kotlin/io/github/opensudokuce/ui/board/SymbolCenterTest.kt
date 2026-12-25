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

package io.github.opensudokuce.ui.board

import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.platform.Font
import androidx.compose.ui.unit.dp
import io.github.opensudokuce.game.CellMarks
import io.github.opensudokuce.game.SudokuBoard
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class SymbolCenterTest {
    /** The text system of Compose starts with the first composition. */
    private fun check(checks: SymbolCenterChecks.() -> Unit) = runSkikoComposeUiTest {
        lateinit var resolver: FontFamily.Resolver
        setContent { resolver = LocalFontFamilyResolver.current }
        runOnIdle { SymbolCenterChecks(resolver).checks() }
    }

    @Test
    fun `digits of a font with uneven space are centered on a common baseline`() =
        check { unevenFontIsCentered(FontFamily(Font("Uneven", UNEVEN_FONT))) }

    @Test
    fun `digits of the default font stay in place`() = check { defaultFontStaysInPlace() }

    @Test
    fun `values and pencil marks of the board are centered`() = runSkikoComposeUiTest(size = Size(1800f, 1800f)) {
        val board = SudokuBoard.createEmpty(false)
        board.getCell(4, 4).value = 8
        board.getCell(6, 7).primaryMarks = CellMarks(0).addNumber(5)
        setContent { SudokuBoardCanvas(board = board, modifier = Modifier.size(1800.dp).testTag("board")) }
        val pixels = onNodeWithTag("board").captureToImage().toPixelMap()

        for ((row, col) in listOf(4 to 4, 6 to 7)) {
            val background = pixels[col * 200 + 20, row * 200 + 20]
            val rows = (row * 200 + 20 until row * 200 + 180).filter { y ->
                (col * 200 + 20 until col * 200 + 180).any { x -> pixels[x, y] != background }
            }
            (rows.first() + rows.last() + 1) / 2f shouldBe (row * 200 + 100f plusOrMinus 1f)
        }
    }
}
