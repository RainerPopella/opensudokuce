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

import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlin.test.Test

class ChainArrowPositioningTest {

    @Test
    fun testVerticalLinesEarlierInChainIsOnTheLeft() {
        // Arrow 0 goes down from (1, 3) to (5, 3) (earlier in chain, index = 0)
        // Arrow 1 goes up from (5, 3) to (1, 3) (later in chain, index = 1)
        val chain = listOf(1 to 3, 5 to 3, 1 to 3)
        val segments = calculateChainArrowSegments(chain)
        val lanes = calculateChainArrowLanes(segments)

        segments.size shouldBe 2
        lanes[0] shouldBe 1
        lanes[1] shouldBe -1

        val (nx, ny) = getCanonicalLaneNormal(segments[0].dr, segments[0].dc, 100f, 100f)
        // Normal points LEFT (nx < 0, ny == 0)
        (nx < 0f) shouldBe true
        ny shouldBe 0f

        val shift0X = lanes[0]!! * 10f * nx
        val shift1X = lanes[1]!! * 10f * nx

        // Arrow 0 (earlier) shifted left (negative x), Arrow 1 (later) shifted right (positive x)
        (shift0X < 0f) shouldBe true
        (shift1X > 0f) shouldBe true
        (shift0X < shift1X) shouldBe true
    }

    @Test
    fun testVerticalLinesEarlierInChainGoingUpIsOnTheLeft() {
        // Arrow 0 goes UP from (5, 3) to (1, 3) (earlier in chain, index = 0)
        // Arrow 1 goes DOWN from (1, 3) to (5, 3) (later in chain, index = 1)
        val chain = listOf(5 to 3, 1 to 3, 5 to 3)
        val segments = calculateChainArrowSegments(chain)
        val lanes = calculateChainArrowLanes(segments)

        lanes[0] shouldBe 1
        lanes[1] shouldBe -1

        val (nx, _) = getCanonicalLaneNormal(segments[0].dr, segments[0].dc, 100f, 100f)
        val shift0X = lanes[0]!! * 10f * nx
        val shift1X = lanes[1]!! * 10f * nx

        // Earlier arrow is strictly on the left regardless of travel direction
        (shift0X < shift1X) shouldBe true
    }

    @Test
    fun testHorizontalLinesEarlierInChainIsUpper() {
        // Arrow 0 goes right across row 3 from col 1 to 6 (earlier in chain, index = 0)
        // Arrow 1 goes left across row 3 from col 6 to 1 (later in chain, index = 1)
        val chain = listOf(3 to 1, 3 to 6, 3 to 1)
        val segments = calculateChainArrowSegments(chain)
        val lanes = calculateChainArrowLanes(segments)

        segments.size shouldBe 2
        lanes[0] shouldBe 1
        lanes[1] shouldBe -1

        val (nx, ny) = getCanonicalLaneNormal(segments[0].dr, segments[0].dc, 100f, 100f)
        nx shouldBe 0f
        // Normal points UPPER (ny < 0)
        (ny < 0f) shouldBe true

        val shift0Y = lanes[0]!! * 10f * ny
        val shift1Y = lanes[1]!! * 10f * ny

        // Arrow 0 (earlier) shifted UPPER (negative y), Arrow 1 (later) shifted LOWER (positive y)
        (shift0Y < 0f) shouldBe true
        (shift1Y > 0f) shouldBe true
        (shift0Y < shift1Y) shouldBe true
    }

    @Test
    fun testHorizontalLinesEarlierInChainGoingLeftIsUpper() {
        // Arrow 0 goes left across row 3 from col 6 to 1 (earlier in chain, index = 0)
        // Arrow 1 goes right across row 3 from col 1 to 6 (later in chain, index = 1)
        val chain = listOf(3 to 6, 3 to 1, 3 to 6)
        val segments = calculateChainArrowSegments(chain)
        val lanes = calculateChainArrowLanes(segments)

        lanes[0] shouldBe 1
        lanes[1] shouldBe -1

        val (_, ny) = getCanonicalLaneNormal(segments[0].dr, segments[0].dc, 100f, 100f)
        val shift0Y = lanes[0]!! * 10f * ny
        val shift1Y = lanes[1]!! * 10f * ny

        // Earlier arrow is strictly UPPER regardless of travel direction
        (shift0Y < shift1Y) shouldBe true
    }

    @Test
    fun testSameDirectionOverlappingArrowsEarlierIsLeft() {
        // Arrow 0: (1, 3) -> (5, 3) (downward, index = 0)
        // Arrow 1: (2, 3) -> (4, 3) (also downward, overlapping, index = 1)
        val segments = calculateChainArrowSegments(listOf(1 to 3, 5 to 3)) +
                calculateChainArrowSegments(listOf(2 to 3, 4 to 3)).map { it.copy(index = 1) }
        val lanes = calculateChainArrowLanes(segments)

        lanes[0] shouldBe 1
        lanes[1] shouldBe -1
    }

    @Test
    fun testCrossingArrowsNotOffset() {
        // Arrow 0: horizontal across row 3 from col 1 to 7
        // Arrow 1: vertical down col 4 from row 1 to 7
        // They cross at (3, 4)
        val seg0 = calculateChainArrowSegments(listOf(3 to 1, 3 to 7)).first().copy(index = 0)
        val seg1 = calculateChainArrowSegments(listOf(1 to 4, 7 to 4)).first().copy(index = 1)
        val lanes = calculateChainArrowLanes(listOf(seg0, seg1))

        lanes[0] shouldBe 0
        lanes[1] shouldBe 0
    }

    @Test
    fun testParallelArrowsDifferentLinesNotOffset() {
        // Arrow 0: row 2 from col 1 to 5
        // Arrow 1: row 5 from col 1 to 5
        // Parallel but different rows -> neither is shifted
        val seg0 = calculateChainArrowSegments(listOf(2 to 1, 2 to 5)).first().copy(index = 0)
        val seg1 = calculateChainArrowSegments(listOf(5 to 1, 5 to 5)).first().copy(index = 1)
        val lanes = calculateChainArrowLanes(listOf(seg0, seg1))

        lanes[0] shouldBe 0
        lanes[1] shouldBe 0
    }

    @Test
    fun testCollinearNonOverlappingArrowsNotOffset() {
        // Arrow 0: col 2 from row 1 to 3
        // Arrow 1: col 2 from row 5 to 7
        // Same line, but intervals [1, 3] and [5, 7] do not overlap
        val seg0 = calculateChainArrowSegments(listOf(1 to 2, 3 to 2)).first().copy(index = 0)
        val seg1 = calculateChainArrowSegments(listOf(5 to 2, 7 to 2)).first().copy(index = 1)
        val lanes = calculateChainArrowLanes(listOf(seg0, seg1))

        lanes[0] shouldBe 0
        lanes[1] shouldBe 0
    }

    @Test
    fun testCollinearTouchingOnlyAtEndpointNotOffset() {
        // Arrow 0: (1, 2) -> (3, 2)
        // Arrow 1: (3, 2) -> (5, 2)
        // Continuous chain going down col 2, touching only at endpoint (3, 2)
        val chain = listOf(1 to 2, 3 to 2, 5 to 2)
        val segments = calculateChainArrowSegments(chain)
        val lanes = calculateChainArrowLanes(segments)

        lanes[0] shouldBe 0
        lanes[1] shouldBe 0
    }

    @Test
    fun testPartialOverlapInOppositeDirections() {
        // Arrow 0: (1, 2) -> (6, 2) (earlier, index = 0)
        // Arrow 1: (5, 2) -> (2, 2) (later, index = 1)
        // Overlap on interval [2, 5]
        val seg0 = calculateChainArrowSegments(listOf(1 to 2, 6 to 2)).first().copy(index = 0)
        val seg1 = calculateChainArrowSegments(listOf(5 to 2, 2 to 2)).first().copy(index = 1)
        val lanes = calculateChainArrowLanes(listOf(seg0, seg1))

        lanes[0] shouldBe 1
        lanes[1] shouldBe -1
    }
}
