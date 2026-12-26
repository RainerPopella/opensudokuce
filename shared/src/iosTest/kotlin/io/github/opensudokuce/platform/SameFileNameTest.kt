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

import io.kotest.matchers.shouldBe
import platform.Foundation.NSURL
import kotlin.test.Test

class SameFileNameTest {
    private val name = "Dif\u00EDcil-2026-12-25.opensudokuce"

    @Test
    fun `a name given by the system is recognized`() {
        val url = NSURL.fileURLWithPath("/tmp/$name")
        url.lastPathComponent.isSameFileNameAs(name) shouldBe true
        url.path.isSameFileNameAs("/tmp/$name") shouldBe true
        "Difi\u0301cil-2026-12-25.opensudokuce".isSameFileNameAs(name) shouldBe true
    }

    @Test
    fun `other names are different`() {
        "Dificil-2026-12-25.opensudokuce".isSameFileNameAs(name) shouldBe false
        null.isSameFileNameAs(name) shouldBe false
    }
}
