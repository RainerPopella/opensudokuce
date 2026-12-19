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

package io.github.opensudokuce.game.nextstep

import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlin.test.Test

class DefaultStringResolverTest {

    @Test
    fun `should resolve hidden group candidates string`() {
        val resolved = DefaultStringResolver.getString(
            "hint_strategy_hidden_group_candidates",
            "{1, 2}"
        )
        resolved shouldBe " ⊞ Candidates ➠ {1, 2}"
    }

    @Test
    fun `should resolve all strategy detail strings defined in R string`() {
        val keysToTest = listOf(
            "hint_strategy_hidden_group_candidates" to arrayOf("{1, 2}"),
            "hint_strategy_hidden_group_house" to arrayOf("Box 1"),
            "hint_strategy_hidden_group_cells" to arrayOf("[1,1]"),
            "hint_strategy_naked_group_candidates" to arrayOf("{3, 4}"),
            "hint_strategy_pointing_candidate" to arrayOf("5"),
            "hint_strategy_pointing_extra" to arrayOf("1", "2"),
            "hint_strategy_claiming_candidate" to arrayOf("6"),
            "hint_strategy_claiming_extra" to arrayOf("3", "4"),
            "hint_strategy_xy_wing_candidates" to arrayOf("{1, 2, 3}"),
            "hint_strategy_turbot_skyscraper_base" to arrayOf("[1,1]", "[1,2]"),
            "hint_strategy_empty_rectangle_box" to arrayOf("1", "2", "3"),
            "hint_strategy_bug1_candidate" to arrayOf("7")
        )

        for ((key, args) in keysToTest) {
            val result = DefaultStringResolver.getString(key, *args)
            result shouldNotBe key
        }
    }
}
