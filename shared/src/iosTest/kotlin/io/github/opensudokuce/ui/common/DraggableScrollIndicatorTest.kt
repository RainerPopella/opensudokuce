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

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.kotest.matchers.ints.shouldBeInRange
import io.kotest.matchers.shouldBe
import kotlin.test.Test

/** The density of the test window is 1, so pixels are dp. */
@OptIn(ExperimentalTestApi::class)
class DraggableScrollIndicatorTest {
    private val state = LazyListState()
    private val clicks = mutableListOf<Int>()

    private fun ComposeUiTest.showList(itemCount: Int = 10_000) = setContent {
        LazyColumn(Modifier.testTag("list").size(200.dp, 400.dp).draggableScrollIndicator(state, Color.Gray, Color.Red), state) {
            items(itemCount) { Box(Modifier.fillMaxWidth().height(40.dp).clickable { clicks += it }) }
        }
    }

    @Test
    fun `dragging the bar moves through the whole list`() = runComposeUiTest {
        showList()
        val list = onNodeWithTag("list")
        list.performTouchInput {
            down(Offset(195f, 20f))
            moveTo(Offset(195f, 60f))
            moveTo(Offset(195f, 196f))
        }
        waitForIdle()
        state.firstVisibleItemIndex shouldBeInRange 4_990..5_000
        list.captureToImage().toPixelMap()[194, 200] shouldBe Color.Red

        list.performTouchInput { moveTo(Offset(195f, 399f)) }
        waitForIdle()
        state.canScrollForward shouldBe false
        list.performTouchInput { moveTo(Offset(195f, 0f)) }
        waitForIdle()
        state.canScrollBackward shouldBe false
        list.performTouchInput { up() }
        waitForIdle()
        list.captureToImage().toPixelMap()[195, 20] shouldBe Color.Gray
        clicks shouldBe emptyList()
    }

    @Test
    fun `a tap on the bar and a swipe beside it reach the list`() = runComposeUiTest {
        showList()
        val list = onNodeWithTag("list")
        list.performTouchInput {
            down(Offset(195f, 20f))
            up()
        }
        waitForIdle()
        clicks shouldBe listOf(0)

        list.performTouchInput {
            down(Offset(195f, 300f))
            moveTo(Offset(195f, 250f))
            moveTo(Offset(195f, 200f))
        }
        waitForIdle()
        // Read before the finger is lifted, because the list then moves on by itself.
        state.firstVisibleItemIndex shouldBeInRange 1..3
        list.performTouchInput { up() }
    }

    @Test
    fun `a list that fits has no bar`() = runComposeUiTest {
        showList(itemCount = 5)
        onNodeWithTag("list").performTouchInput {
            down(Offset(195f, 20f))
            moveTo(Offset(195f, 200f))
            up()
        }
        waitForIdle()
        state.firstVisibleItemIndex shouldBe 0
    }
}
