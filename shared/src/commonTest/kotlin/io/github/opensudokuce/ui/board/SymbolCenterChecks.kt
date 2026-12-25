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

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextPainter
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import kotlin.io.encoding.Base64

/**
 * A font with an uneven line box: 1400 units above the baseline and 200 below it, with 1000 units per em. Every digit is a rectangle:
 * 1 goes from 0 to 400, 3 from -200 to 500, the others from 0 to 700.
 */
internal val UNEVEN_FONT: ByteArray = Base64.decode(
    "AAEAAAAKAIAAAwAgT1MvMlk6V8oAAACsAAAAYGNtYXAADABsAAABDAAAACxnbHlmIrE0WAAAATgAAAFoaGVhZGF3QtoAAAKgAAAANmhoZWEH0gH/AAAC2AAAACRobXR4F3AD6AAAAvwA" +
    "AAAobG9jYQAAB7wAAAMkAAAALG1heHAADAAFAAADUAAAACBuYW1lCQAgfwAAA3AAAACecG9zdP+fADIAAAQQAAAAIAAEAlgBkAAFAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA" +
    "AAAAAAAAAAEAAAAAAAAAAAAAAABOT05FAEAAMQA5BXj/OAAABXgAyAAAAAEAAAAAAfQCvAAAADEAAQAAAAEAAwABAAAADAAEACAAAAAEAAQAAQAAADn//wAAADH////QAAEAAAAAAAEA" +
    "ZAAAAfQCvAADAAABAQEBAGQAAAGQAAAAAAK8AAD9RAAAAAEAZAAAAfQBkAADAAABAQEBAGQAAAGQAAAAAAGQAAD+cAAAAAEAZAAAAfQCvAADAAABAQEBAGQAAAGQAAAAAAK8AAD9RAAA" +
    "AAEAZP84AfQB9AADAAABAQEBAGQAAAGQAAD/OAK8AAD9RAAAAAEAZAAAAfQCvAADAAABAQEBAGQAAAGQAAAAAAK8AAD9RAAAAAEAZAAAAfQCvAADAAABAQEBAGQAAAGQAAAAAAK8AAD9" +
    "RAAAAAEAZAAAAfQCvAADAAABAQEBAGQAAAGQAAAAAAK8AAD9RAAAAAEAZAAAAfQCvAADAAABAQEBAGQAAAGQAAAAAAK8AAD9RAAAAAEAZAAAAfQCvAADAAABAQEBAGQAAAGQAAAAAAK8" +
    "AAD9RAAAAAEAZAAAAfQCvAADAAABAQEBAGQAAAGQAAAAAAK8AAD9RAAAAAEAAAABAACa4JTRXw889QALA+gAAAAAAAAAAAAAAAAAAAAAAGT/OAH0ArwAAAAIAAIAAQAAAAAAAQAABXj/" +
    "OAAAAlgAZABkAfQAAQAAAAAAAAAAAAAAAAAAAAoCWABkAlgAZAJYAGQCWABkAlgAZAJYAGQCWABkAlgAZAJYAGQCWABkAAAAAAAAACQAAABIAAAAbAAAAJAAAAC0AAAA2AAAAPwAAAEg" +
    "AAABRAAAAWgAAQAAAAoABAABAAAAAAABAAAAAAAAAAAAAAAAAAAAAAAAAAYATgADAAEECQABAAwAAAADAAEECQACAA4ADAADAAEECQADAAwAGgADAAEECQAEAAwAJgADAAEECQAFAAIA" +
    "MgADAAEECQAGABwANABVAG4AZQB2AGUAbgBSAGUAZwB1AGwAYQByAFUAbgBlAHYAZQBuAFUAbgBlAHYAZQBuADEAVQBuAGUAdgBlAG4ALQBSAGUAZwB1AGwAYQByAAAAAwAAAAAAAP+c" +
    "ADIAAAAAAAAAAAAAAAAAAAAAAAAAAA==")

/** Checks where the digits of a font land. The platform tests choose the resolver and load the font. */
internal class SymbolCenterChecks(resolver: FontFamily.Resolver, private val density: Density = Density(2f)) {
    private val textMeasurer = TextMeasurer(resolver, density, LayoutDirection.Ltr)

    /** First visible row and the one after the last of [digit] centered at the row 200. */
    private fun visibleRows(digit: Int, style: TextStyle, center: SymbolCenter): Pair<Int, Int> {
        val layout = textMeasurer.measure("$digit", style.copy(color = Color.Black))
        val image = ImageBitmap(400, 400)
        val topLeft = center.topLeft(layout, Offset(200f, 200f), density)
        val canvas = Canvas(image)
        canvas.translate(topLeft.x, topLeft.y)
        TextPainter.paint(canvas, layout)
        val pixels = image.toPixelMap()
        val rows = (0 until 400).filter { y -> (0 until 400).any { x -> pixels[x, y].alpha > 0.5f } }
        return rows.first() to rows.last() + 1
    }

    fun unevenFontIsCentered(fontFamily: FontFamily) {
        // 100 pixels per em
        val style = TextStyle(fontFamily = fontFamily, fontSize = 50.sp)
        val center = measureSymbolCenter(textMeasurer, "123456789", density, style)
        // All digits together go from -20 to 70 pixels above the baseline, so the baseline is 25 pixels below the middle.
        for ((digit, top, bottom) in listOf(Triple(1, 185, 225), Triple(3, 175, 245), Triple(8, 155, 225))) {
            val (first, end) = visibleRows(digit, style, center)
            first.toFloat() shouldBe (top.toFloat() plusOrMinus 1f)
            end.toFloat() shouldBe (bottom.toFloat() plusOrMinus 1f)
        }
    }

    /** The digits of the default font are centered too, and hardly move from the middle of the line box. */
    fun defaultFontStaysInPlace() {
        for (weight in listOf(FontWeight.Normal, FontWeight.SemiBold, FontWeight.Bold)) {
            val style = TextStyle(fontSize = 100.sp, fontWeight = weight)
            val center = measureSymbolCenter(textMeasurer, "123456789", density)
            val (first, end) = visibleRows(8, style, center)
            (first + end) / 2f shouldBe (200f plusOrMinus 2f)

            val layout = textMeasurer.measure("8", style)
            center.topLeft(layout, Offset.Zero, density).y shouldBe (-layout.size.height / 2f plusOrMinus 0.03f * 200f)
        }
    }
}
