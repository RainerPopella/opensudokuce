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

package io.github.opensudokuce.ui.dialog

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.text.AnnotatedString
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.game.definition.PuzzleBoard
import io.github.opensudokuce.game.definition.PuzzleDefinition
import io.github.opensudokuce.game.definition.PuzzleDefinitionCodec
import io.github.opensudokuce.game.io.SudokuImportExport
import io.github.opensudokuce.ui.theme.OpenSudokuTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class CopyToClipboardDialogTest {
    private val clues = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"
    private var copied: String? = null

    @Suppress("DEPRECATION")
    private val clipboard = object : ClipboardManager {
        override fun setText(annotatedString: AnnotatedString) {
            copied = annotatedString.text
        }

        override fun getText(): AnnotatedString? = copied?.let(::AnnotatedString)
    }

    private fun ComposeUiTest.showDialog(game: SudokuGame) = setContent {
        CompositionLocalProvider(LocalClipboardManager provides clipboard) {
            OpenSudokuTheme { CopyToClipboardDialog(game = game, onDismiss = {}, onCopied = {}) }
        }
    }

    private fun variant(board: PuzzleBoard) = PuzzleDefinition(board, List(board.cellCount) { if (it == 0) 1 else 0 }).let { definition ->
        SudokuGame(definition.givensText).apply {
            definitionData = PuzzleDefinitionCodec.encode(definition)
            definitionHash = PuzzleDefinitionCodec.identityHash(definition)
        }
    }

    @Test
    fun copiesALinkWithThePuzzle() = runComposeUiTest {
        showDialog(SudokuGame(clues).apply { title = "Linked" })
        onNodeWithText("f-puzzles link").performScrollTo().performClick()
        onNodeWithText("Copy").performClick()
        val puzzle = SudokuImportExport.parse(copied!!).single()
        assertEquals(clues, puzzle.originalValues)
        assertEquals("Linked", puzzle.title)
    }

    @Test
    fun theLinkIsOfferedForAVariant() = runComposeUiTest {
        showDialog(variant(PuzzleBoard.create(6, 6)))
        onNodeWithText("f-puzzles link").assertIsEnabled()
    }

    @Test
    fun theLinkIsNotOfferedForABoardThatItCannotHold() = runComposeUiTest {
        showDialog(variant(PuzzleBoard.create(6, 4)))
        onNodeWithText("f-puzzles link").assertIsNotEnabled()
    }
}
