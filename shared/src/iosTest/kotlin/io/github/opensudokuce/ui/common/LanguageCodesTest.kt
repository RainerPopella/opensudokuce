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

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import opensudoku.shared.generated.resources.Res
import opensudoku.shared.generated.resources.hint
import org.jetbrains.compose.resources.stringResource
import platform.Foundation.NSArgumentDomain
import platform.Foundation.NSUserDefaults
import kotlin.test.Test

/** Indonesian and Hebrew have an old and a new language code, and iOS reports the new one. */
@OptIn(ExperimentalTestApi::class)
class LanguageCodesTest {
    /** The language is set only in the memory of this process: a stored one may stay on the simulator and break the next test run. */
    private fun hintIn(language: String): String {
        val defaults = NSUserDefaults.standardUserDefaults
        val arguments = defaults.volatileDomainForName(NSArgumentDomain)
        var text = ""
        defaults.setVolatileDomain(arguments + ("AppleLanguages" to listOf(language)), NSArgumentDomain)
        try {
            runComposeUiTest {
                setContent { text = stringResource(Res.string.hint) }
                waitForIdle()
            }
        } finally {
            defaults.setVolatileDomain(arguments, NSArgumentDomain)
        }
        return text
    }

    @Test
    fun `Indonesian is loaded`() {
        for (language in listOf("id", "id-ID", "in")) withClue(language) { hintIn(language) shouldBe "Petunjuk" }
    }

    @Test
    fun `Hebrew is loaded`() {
        for (language in listOf("he", "he-IL", "iw")) withClue(language) { hintIn(language) shouldBe "רמז" }
    }
}
