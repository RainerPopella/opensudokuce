/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2026 by Open Sudoku authors.
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License for more details.
 */

package io.github.opensudokuce.platform

import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class FileNamesTest {
    @Test
    fun `letters and digits of every script stay`() {
        val names = listOf(
            "Difícil", "Łódź 2", "Очень сложно", "Δύσκολο", "ยากมาก", "கடினம்", "कठिन", "صعب جدا", "קשה", "困难", "むずかしい", "어려움", "٣٤٥", "🎄 Święta",
            "می\u200Cخواهم", "👨\u200D👩\u200D👧", "50% off (new) #1, v1.5 & more"
        )
        for (name in names) withClue(name) { cleanFileName(name) shouldBe name }
    }

    @Test
    fun `characters that a system refuses are replaced`() {
        cleanFileName("a/b\\c:d*e?f\"g<h>i|j\nk\u0007l\u007Fm") shouldBe "a_b_c_d_e_f_g_h_i_j_k_l_m"
        cleanFileName("a\uD83Cb\uDF84c") shouldBe "a_b_c"
        cleanFileName("a\u00A0b\u3000c") shouldBe "a b c"
        // Marks for the direction of the text.
        cleanFileName("\u202Eabc\u200F\uFEFF") shouldBe "abc"
    }

    @Test
    fun `separate accents are joined with their letters`() {
        cleanFileName("Difi\u0301cil") shouldBe "Dif\u00EDcil"
        // There is no single character for this one.
        cleanFileName("x\u0301y") shouldBe "x\u0301y"
    }

    @Test
    fun `names without anything usable are empty`() {
        for (name in listOf("", " ", "???", "../..", "_", "\u202E", " . ")) withClue(name) { cleanFileName(name) shouldBe "" }
    }

    @Test
    fun `dots and spaces at the ends are left out`() {
        cleanFileName("../a:b?/Łódź. ") shouldBe "a_b__Łódź"
        cleanFileName(".hidden") shouldBe "hidden"
    }

    @Test
    fun `names reserved by Windows get a sign more`() {
        cleanFileName("con") shouldBe "_con"
        cleanFileName("LPT1.old") shouldBe "_LPT1.old"
        cleanFileName("Console") shouldBe "Console"
    }

    @Test
    fun `long names are cut between characters`() {
        cleanFileName("한".repeat(100)) shouldBe "한".repeat(60)
        cleanFileName("a" + "🎄".repeat(100)) shouldBe "a" + "🎄".repeat(29)
        cleanFileName("a".repeat(58) + "x\u0301\u0302y") shouldBe "a".repeat(58)
        cleanFileName("a".repeat(59) + " b") shouldBe "a".repeat(59)
        // Nothing but accents still gives a short name.
        cleanFileName("x" + "\u0301".repeat(100)).length shouldBe 60
    }
}
