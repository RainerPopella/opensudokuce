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

package io.github.opensudokuce.game.rating

import io.github.opensudokuce.game.nextstep.StrategyIds

fun ratingStrategiesSerialize(ratingStrategies: Map<StrategyIds, Int>): String {
    val sb = StringBuilder()
    for (entry in ratingStrategies) {
        sb.append("S").append(entry.key.id).append("*").append(entry.value)
    }
    return sb.toString()
}

/** The SQL `LIKE` pattern of the serialized strategies that contain [strategy]. */
fun ratingStrategyPattern(strategy: StrategyIds): String = "%S${strategy.id}*%"

fun ratingStrategiesDeserialize(ratingStrategiesTxt: String): Map<StrategyIds, Int> {
    val ratingStrategies = mutableMapOf<StrategyIds, Int>()
    if (ratingStrategiesTxt.length < 4) return ratingStrategies
    for (mapEntry in ratingStrategiesTxt.split("S")) {
        val mapEntryElements = mapEntry.split("*")
        if (mapEntryElements.size == 2) {
            val strategy = StrategyIds.fromId(mapEntryElements.first().toIntOrNull() ?: -1)
            val count = mapEntryElements.last().toIntOrNull() ?: 0
            if (strategy != null && count > 0) {
                ratingStrategies[strategy] = count
            }
        }
    }
    return ratingStrategies
}
