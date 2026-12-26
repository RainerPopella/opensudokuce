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

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.platform.Font
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensudokuce.game.CellMarks
import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.gui.settings.DoubleMarksMode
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

    /** Rows of [pixels] that differ from the pixel in the corner. */
    private fun visibleRows(pixels: PixelMap): List<Int> =
        (0 until pixels.height).filter { y -> (0 until pixels.width).any { x -> pixels[x, y] != pixels[0, 0] } }

    @Test
    fun `a text with uneven space is centered in its place`() = runSkikoComposeUiTest(size = Size(400f, 800f)) {
        val style = TextStyle(fontFamily = FontFamily(Font("Uneven", UNEVEN_FONT)), fontSize = 100.sp)
        setContent {
            val center = measureSymbolCenter(rememberTextMeasurer(), ORDINARY_DIGITS, LocalDensity.current, style)
            Column {
                for (digit in listOf(1, 3, 8)) {
                    Box(Modifier.size(200.dp).testTag("$digit"), contentAlignment = Alignment.Center) {
                        BasicText("$digit", modifier = center.center(style.fontSize), style = style)
                    }
                }
            }
        }
        // All digits together go from -20 to 70 pixels above the baseline, so the baseline is 25 pixels below the middle.
        for ((digit, top, bottom) in listOf(Triple(1, 85, 125), Triple(3, 75, 145), Triple(8, 55, 125))) {
            val rows = visibleRows(onNodeWithTag("$digit").captureToImage().toPixelMap())
            rows.first().toFloat() shouldBe (top.toFloat() plusOrMinus 1f)
            rows.last() + 1f shouldBe (bottom.toFloat() plusOrMinus 1f)
        }
    }

    @Test
    fun `the board does not change with the font size of the system`() {
        val pictures = listOf(1f, 1.3f, 2f).flatMap { fontScale ->
            DoubleMarksMode.entries.map { mode ->
                lateinit var pixels: PixelMap
                runSkikoComposeUiTest(size = Size(900f, 900f)) {
                    val board = SudokuBoard.createEmpty(false)
                    board.getCell(0, 0).value = 8
                    board.getCell(1, 1).primaryMarks = CellMarks(0).addNumber(3).addNumber(4).addNumber(6).addNumber(7).addNumber(9)
                    board.getCell(1, 1).secondaryMarks = CellMarks(0).addNumber(2).addNumber(5)
                    setContent {
                        CompositionLocalProvider(LocalDensity provides Density(1f, fontScale)) {
                            SudokuBoardCanvas(board = board, doubleMarksMode = mode, modifier = Modifier.size(900.dp).testTag("board"))
                        }
                    }
                    pixels = onNodeWithTag("board").captureToImage().toPixelMap()
                }
                mode to pixels
            }
        }
        for ((mode, pixels) in pictures) {
            val ordinary = pictures.first { it.first == mode }.second
            (0 until 900).all { y -> (0 until 900).all { x -> pixels[x, y] == ordinary[x, y] } } shouldBe true
        }
    }
}
