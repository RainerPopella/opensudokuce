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

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class ScaledDialogsTest {
    private class FakeWindow(override val containerSize: IntSize) : WindowInfo {
        override val isWindowFocused = true
    }

    /** Sizes in pixels of 100.dp on the screen, in a dialog and in a menu, as a multiple of the ordinary size. */
    private fun scalesIn(widthDp: Int, heightDp: Int): List<Float> {
        val scales = mutableMapOf<String, Float>()
        runComposeUiTest {
            setContent {
                val ordinary = LocalDensity.current
                val window = with(ordinary) { FakeWindow(IntSize(widthDp.dp.roundToPx(), heightDp.dp.roundToPx())) }
                CompositionLocalProvider(LocalWindowInfo provides window) {
                    ProvideWindowSizing {
                        scales["screen"] = LocalDensity.current.density / ordinary.density
                        AlertDialog(
                            onDismissRequest = {},
                            confirmButton = {},
                            text = { scales["dialog"] = LocalDensity.current.density / ordinary.density }
                        )
                        Box {
                            DropdownMenu(expanded = true, onDismissRequest = {}, maxHeight = 200.dp) {
                                scales["menu"] = LocalDensity.current.density / ordinary.density
                                Box(Modifier.size(100.dp))
                            }
                        }
                    }
                }
            }
            waitForIdle()
        }
        return listOf("screen", "dialog", "menu").map { scales.getValue(it) }
    }

    @Test
    fun dialogsAndMenusAreEnlargedOnceLikeTheScreen() {
        scalesIn(1032, 1376).forEach { it shouldBe (1.25f plusOrMinus 0.001f) }
    }

    @Test
    fun phonesAreNotEnlarged() {
        scalesIn(402, 874).forEach { it shouldBe (1f plusOrMinus 0.001f) }
    }
}
